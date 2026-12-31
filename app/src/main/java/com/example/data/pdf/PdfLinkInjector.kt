package com.example.data.pdf

import java.io.ByteArrayOutputStream
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Clickable URI link annotation defined in PDF coordinate space (origin at bottom-left, units in pt).
 */
data class PdfLinkAnnotation(
    val pageIndex: Int,
    val left: Float,
    val bottom: Float,
    val right: Float,
    val top: Float,
    val url: String
)

/**
 * Injects standards-compliant clickable `/Subtype /Link` URI annotations into PDF bytes generated
 * by Android's `PdfDocument` (which emits flattened graphics/text with no hyperlink support).
 *
 * Uses a pure incremental PDF update (`xref` + `trailer << ... /Prev ... >>` + `startxref`),
 * keeping all original binary/compressed streams untouched byte-for-byte.
 */
object PdfLinkInjector {

    private val OBJ_HEADER_REGEX = Regex("""(?<![0-9])(\d+)\s+(\d+)\s+obj\b""")
    private val STARTXREF_REGEX = Regex("""startxref\s+(\d+)\s+%%EOF""")
    private val SIZE_REGEX = Regex("""/Size\s+(\d+)""")
    private val ROOT_REGEX = Regex("""/Root\s+(\d+\s+\d+\s+R)""")
    private val INFO_REGEX = Regex("""/Info\s+(\d+\s+\d+\s+R)""")
    private val TYPE_PAGES_REGEX = Regex("""/Type\s*/Pages(?![a-zA-Z])""")
    private val TYPE_PAGE_REGEX = Regex("""/Type\s*/Page(?![a-zA-Z])""")
    private val PAGES_REF_REGEX = Regex("""/Pages\s+(\d+)\s+\d+\s+R""")
    private val KIDS_ARRAY_REGEX = Regex("""/Kids\s*\[(.*?)]""", setOf(RegexOption.DOT_MATCHES_ALL))
    private val REF_REGEX = Regex("""(\d+)\s+(\d+)\s+R""")
    private val ANNOTS_ARRAY_REGEX = Regex("""/Annots\s*\[(.*?)]""", setOf(RegexOption.DOT_MATCHES_ALL))
    private val ANNOTS_REF_REGEX = Regex("""/Annots\s+(\d+)\s+\d+\s+R""")

    private data class PdfObjSpan(
        val objNum: Int,
        val genNum: Int,
        val bodyStart: Int,
        val bodyEnd: Int
    )

    fun injectLinks(originalPdf: ByteArray, links: List<PdfLinkAnnotation>): ByteArray {
        val validLinks = links.filter { isSafeHttpUrl(it.url) && it.right > it.left && it.top > it.bottom }
        if (originalPdf.isEmpty() || validLinks.isEmpty()) return originalPdf

        val iso = String(originalPdf, StandardCharsets.ISO_8859_1)

        val startXrefMatch = STARTXREF_REGEX.findAll(iso).lastOrNull() ?: return originalPdf
        val prevStartXref = startXrefMatch.groupValues[1].toIntOrNull() ?: return originalPdf

        val trailerIdx = iso.lastIndexOf("trailer", startIndex = startXrefMatch.range.first)
        if (trailerIdx < 0) return originalPdf
        val trailerSection = iso.substring(trailerIdx, startXrefMatch.range.first)

        val origSize = SIZE_REGEX.find(trailerSection)?.groupValues?.get(1)?.toIntOrNull() ?: return originalPdf
        val rootRef = ROOT_REGEX.find(trailerSection)?.groupValues?.get(1) ?: return originalPdf
        val rootObjNum = REF_REGEX.find(rootRef)?.groupValues?.get(1)?.toIntOrNull() ?: return originalPdf
        val infoRef = INFO_REGEX.find(trailerSection)?.groupValues?.get(1)

        // Index latest definition of every indirect object (handles PDFs that already had updates).
        val objects = parseIndirectObjects(iso)
        if (objects.isEmpty()) return originalPdf

        val pageObjNums = resolveOrderedPageObjNums(iso, objects, rootObjNum)
        if (pageObjNums.isEmpty()) return originalPdf

        val maxExistingObjNum = objects.keys.maxOrNull() ?: 0
        var nextObjNum = maxOf(origSize, maxExistingObjNum + 1)

        val linksByPage = validLinks.groupBy { it.pageIndex }
        val updatedEntries = linkedMapOf<Int, String>() // objNum -> serialized "N 0 obj ... endobj\n"

        for ((pageIndex, pageLinks) in linksByPage.toSortedMap()) {
            val pageObjNum = pageObjNums.getOrNull(pageIndex) ?: continue
            val pageSpan = objects[pageObjNum] ?: continue
            val rawPageBody = iso.substring(pageSpan.bodyStart, pageSpan.bodyEnd)

            // Skip stream objects if malformed
            if (rawPageBody.contains("stream\n") || rawPageBody.contains("stream\r\n")) continue

            val newAnnotRefs = mutableListOf<String>()
            for (link in pageLinks) {
                val annotObjNum = nextObjNum++
                val safeUri = escapePdfLiteralString(encodeNonAsciiUrl(link.url.trim()))
                val rectStr = String.format(
                    Locale.US,
                    "%.2f %.2f %.2f %.2f",
                    link.left,
                    link.bottom,
                    link.right,
                    link.top
                )
                val annotObj = buildString {
                    append(annotObjNum).append(" 0 obj\n")
                    append("<< /Type /Annot /Subtype /Link ")
                    append("/Rect [").append(rectStr).append("] ")
                    append("/Border [0 0 0] ")
                    append("/F 4 ")
                    append("/A << /Type /Action /S /URI /URI (").append(safeUri).append(") >> ")
                    append(">>\n")
                    append("endobj\n")
                }
                updatedEntries[annotObjNum] = annotObj
                newAnnotRefs.add("$annotObjNum 0 R")
            }

            if (newAnnotRefs.isNotEmpty()) {
                val patchedBody = insertAnnotsIntoPageDict(rawPageBody, newAnnotRefs, iso, objects)
                if (patchedBody != null) {
                    val pageObj = buildString {
                        append(pageObjNum).append(' ').append(pageSpan.genNum).append(" obj\n")
                        append(patchedBody.trim())
                        append("\nendobj\n")
                    }
                    updatedEntries[pageObjNum] = pageObj
                }
            }
        }

        if (updatedEntries.isEmpty()) return originalPdf

        val out = ByteArrayOutputStream(originalPdf.size + updatedEntries.size * 240)
        out.write(originalPdf)
        if (originalPdf.last() != '\n'.code.toByte() && originalPdf.last() != '\r'.code.toByte()) {
            out.write('\n'.code)
        }

        val offsets = sortedMapOf<Int, Int>()
        for ((objNum, serialized) in updatedEntries) {
            offsets[objNum] = out.size()
            out.write(serialized.toByteArray(StandardCharsets.ISO_8859_1))
        }

        val newXrefOffset = out.size()
        val xrefBuilder = StringBuilder()
        xrefBuilder.append("xref\n")

        // Group contiguous object numbers into valid xref subsections
        val sortedNums = offsets.keys.toList()
        var idx = 0
        while (idx < sortedNums.size) {
            val startObj = sortedNums[idx]
            var count = 1
            while (idx + count < sortedNums.size && sortedNums[idx + count] == startObj + count) {
                count++
            }
            xrefBuilder.append(startObj).append(' ').append(count).append('\n')
            for (k in 0 until count) {
                val objNum = sortedNums[idx + k]
                val off = offsets[objNum] ?: 0
                val gen = if (objNum in objects) objects[objNum]!!.genNum else 0
                // Strictly 20 bytes per xref entry: "%010d %05d n \n"
                xrefBuilder.append(String.format(Locale.US, "%010d %05d n \n", off, gen))
            }
            idx += count
        }

        xrefBuilder.append("trailer\n")
        xrefBuilder.append("<< /Size ").append(nextObjNum)
        xrefBuilder.append(" /Root ").append(rootRef)
        if (infoRef != null) {
            xrefBuilder.append(" /Info ").append(infoRef)
        }
        xrefBuilder.append(" /Prev ").append(prevStartXref)
        xrefBuilder.append(" >>\n")
        xrefBuilder.append("startxref\n")
        xrefBuilder.append(newXrefOffset).append('\n')
        xrefBuilder.append("%%EOF\n")

        out.write(xrefBuilder.toString().toByteArray(StandardCharsets.ISO_8859_1))
        return out.toByteArray()
    }

    private fun parseIndirectObjects(iso: String): Map<Int, PdfObjSpan> {
        val map = linkedMapOf<Int, PdfObjSpan>()
        for (match in OBJ_HEADER_REGEX.findAll(iso)) {
            val objNum = match.groupValues[1].toIntOrNull() ?: continue
            val genNum = match.groupValues[2].toIntOrNull() ?: continue
            val bodyStart = match.range.last + 1
            // Skip false matches inside binary streams by checking whether this header sits at start of file or after whitespace/newline
            if (match.range.first > 0) {
                val prev = iso[match.range.first - 1]
                if (prev != '\n' && prev != '\r' && prev != ' ' && prev != '\t') continue
            }
            val endIdx = iso.indexOf("endobj", startIndex = bodyStart)
            if (endIdx < 0) continue
            map[objNum] = PdfObjSpan(objNum, genNum, bodyStart, endIdx)
        }
        return map
    }

    private fun resolveOrderedPageObjNums(
        iso: String,
        objects: Map<Int, PdfObjSpan>,
        rootObjNum: Int
    ): List<Int> {
        val result = mutableListOf<Int>()
        val catalogSpan = objects[rootObjNum]
        if (catalogSpan != null) {
            val catalogBody = iso.substring(catalogSpan.bodyStart, catalogSpan.bodyEnd)
            val pagesRootNum = PAGES_REF_REGEX.find(catalogBody)?.groupValues?.get(1)?.toIntOrNull()
            if (pagesRootNum != null) {
                val visited = mutableSetOf<Int>()
                collectPagesFromTree(iso, objects, pagesRootNum, visited, result)
            }
        }
        if (result.isNotEmpty()) return result

        // Fallback: scan objects declaring `/Type /Page` (not `/Pages`) in appearance order
        return objects.values
            .filter { span ->
                val body = iso.substring(span.bodyStart, span.bodyEnd)
                TYPE_PAGE_REGEX.containsMatchIn(body) && !TYPE_PAGES_REGEX.containsMatchIn(body)
            }
            .map { it.objNum }
    }

    private fun collectPagesFromTree(
        iso: String,
        objects: Map<Int, PdfObjSpan>,
        nodeObjNum: Int,
        visited: MutableSet<Int>,
        out: MutableList<Int>
    ) {
        if (!visited.add(nodeObjNum)) return
        val span = objects[nodeObjNum] ?: return
        val body = iso.substring(span.bodyStart, span.bodyEnd)
        if (TYPE_PAGES_REGEX.containsMatchIn(body)) {
            val kidsMatch = KIDS_ARRAY_REGEX.find(body) ?: return
            val kidsContent = kidsMatch.groupValues[1]
            for (refMatch in REF_REGEX.findAll(kidsContent)) {
                val childObj = refMatch.groupValues[1].toIntOrNull() ?: continue
                collectPagesFromTree(iso, objects, childObj, visited, out)
            }
        } else if (TYPE_PAGE_REGEX.containsMatchIn(body)) {
            out.add(nodeObjNum)
        }
    }

    private fun insertAnnotsIntoPageDict(
        rawPageBody: String,
        newAnnotRefs: List<String>,
        iso: String,
        objects: Map<Int, PdfObjSpan>
    ): String? {
        val refsJoined = newAnnotRefs.joinToString(" ")

        // Case 1: Existing inline `/Annots [...]`
        val inlineMatch = ANNOTS_ARRAY_REGEX.find(rawPageBody)
        if (inlineMatch != null) {
            val existing = inlineMatch.groupValues[1].trim()
            val merged = if (existing.isEmpty()) refsJoined else "$existing $refsJoined"
            return rawPageBody.replaceRange(inlineMatch.range, "/Annots [$merged]")
        }

        // Case 2: Existing indirect `/Annots N 0 R`
        val refMatch = ANNOTS_REF_REGEX.find(rawPageBody)
        if (refMatch != null) {
            val arrObjNum = refMatch.groupValues[1].toIntOrNull()
            val existingRefs = if (arrObjNum != null && arrObjNum in objects) {
                val span = objects[arrObjNum]!!
                val body = iso.substring(span.bodyStart, span.bodyEnd).trim()
                if (body.startsWith("[") && body.endsWith("]")) {
                    body.substring(1, body.length - 1).trim()
                } else ""
            } else ""
            val merged = if (existingRefs.isEmpty()) refsJoined else "$existingRefs $refsJoined"
            return rawPageBody.replaceRange(refMatch.range, "/Annots [$merged]")
        }

        // Case 3: No `/Annots` yet — insert right before the closing `>>` of the root page dictionary
        val closingIdx = findTopLevelDictClose(rawPageBody) ?: return null
        return buildString {
            append(rawPageBody.substring(0, closingIdx))
            if (closingIdx > 0 && !rawPageBody[closingIdx - 1].isWhitespace()) append(' ')
            append("/Annots [").append(refsJoined).append("] ")
            append(rawPageBody.substring(closingIdx))
        }
    }

    private fun findTopLevelDictClose(body: String): Int? {
        var i = 0
        var depth = 0
        var inString = false
        while (i < body.length - 1) {
            val c = body[i]
            if (inString) {
                if (c == '\\') {
                    i += 2
                    continue
                }
                if (c == ')') inString = false
                i++
                continue
            }
            if (c == '(') {
                inString = true
                i++
                continue
            }
            if (c == '<' && body[i + 1] == '<') {
                depth++
                i += 2
                continue
            }
            if (c == '>' && body[i + 1] == '>') {
                depth--
                if (depth == 0) return i
                i += 2
                continue
            }
            i++
        }
        return null
    }

    internal fun escapePdfLiteralString(input: String): String = buildString(input.length + 8) {
        for (ch in input) {
            when (ch) {
                '\\' -> append("\\\\")
                '(' -> append("\\(")
                ')' -> append("\\)")
                '\r' -> append("\\r")
                '\n' -> append("\\n")
                else -> if (ch.code in 0x20..0x7E) append(ch)
            }
        }
    }

    internal fun encodeNonAsciiUrl(url: String): String = buildString(url.length + 16) {
        val bytes = url.toByteArray(StandardCharsets.UTF_8)
        for (b in bytes) {
            val u = b.toInt() and 0xFF
            if (u == '\\'.code) {
                append("%5C")
            } else if (u in 0x21..0x7E) {
                append(u.toChar())
            } else if (u == 0x20) {
                append("%20")
            } else if (u > 0x7E) {
                append(String.format(Locale.US, "%%%02X", u))
            }
            // Strip ASCII control characters < 0x20
        }
    }

    internal fun isSafeHttpUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val encoded = encodeNonAsciiUrl(trimmed)
        return try {
            val uri = URI(encoded)
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }
}
