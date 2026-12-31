package com.example

import com.example.data.pdf.PdfLinkAnnotation
import com.example.data.pdf.PdfLinkInjector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

class PdfLinkInjectorTest {

    private fun buildMinimalPdf(pageCount: Int): ByteArray {
        val objects = mutableListOf<String>()
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        val kidsRefs = (0 until pageCount).joinToString(" ") { "${3 + it} 0 R" }
        objects.add("2 0 obj\n<< /Type /Pages /Kids [$kidsRefs] /Count $pageCount >>\nendobj\n")

        for (i in 0 until pageCount) {
            objects.add(
                "${3 + i} 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] >>\nendobj\n"
            )
        }

        val out = ByteArrayOutputStream()
        out.write("%PDF-1.4\n".toByteArray(StandardCharsets.ISO_8859_1))

        val offsets = mutableListOf<Int>()
        for (obj in objects) {
            offsets.add(out.size())
            out.write(obj.toByteArray(StandardCharsets.ISO_8859_1))
        }

        val xrefOffset = out.size()
        val totalSize = objects.size + 1
        val sb = StringBuilder()
        sb.append("xref\n")
        sb.append("0 $totalSize\n")
        sb.append("0000000000 65535 f \n")
        for (off in offsets) {
            sb.append(String.format("%010d 00000 n \n", off))
        }
        sb.append("trailer\n")
        sb.append("<< /Size $totalSize /Root 1 0 R >>\n")
        sb.append("startxref\n")
        sb.append("$xrefOffset\n")
        sb.append("%%EOF\n")
        out.write(sb.toString().toByteArray(StandardCharsets.ISO_8859_1))
        return out.toByteArray()
    }

    @Test
    fun emptyLinksReturnsOriginalBytesUnchanged() {
        val pdf = buildMinimalPdf(1)
        val result = PdfLinkInjector.injectLinks(pdf, emptyList())
        assertSame(pdf, result)
    }

    @Test
    fun injectsValidClickableLinksAndExactXrefOffsetsAcrossMultiplePages() {
        val pdf = buildMinimalPdf(2)
        val url1 = "https://www.navalnews.com/naval-news/2026/05/frigate(alpha)?a=1&b=2"
        val url2 = "https://example.org/marine-royale?ref=maroc\\test"
        val links = listOf(
            PdfLinkAnnotation(pageIndex = 0, left = 125f, bottom = 500f, right = 555f, top = 518f, url = url1),
            PdfLinkAnnotation(pageIndex = 1, left = 125f, bottom = 320f, right = 555f, top = 338f, url = url2),
            PdfLinkAnnotation(pageIndex = 0, left = 10f, bottom = 10f, right = 50f, top = 20f, url = "javascript:alert(1)")
        )

        val result = PdfLinkInjector.injectLinks(pdf, links)
        val iso = String(result, StandardCharsets.ISO_8859_1)

        // Two valid URI link annotations injected, javascript URL rejected
        assertTrue(iso.contains("/Subtype /Link"))
        assertTrue(iso.contains("/S /URI"))
        assertTrue(iso.contains("/URI (https://www.navalnews.com/naval-news/2026/05/frigate\\(alpha\\)?a=1&b=2)"))
        assertTrue(iso.contains("/URI (https://example.org/marine-royale?ref=maroc%5Ctest)"))
        assertFalse(iso.contains("javascript:"))

        // Incremental update links back to original xref via /Prev
        val origStartXref = Regex("""startxref\s+(\d+)\s+%%EOF""")
            .findAll(String(pdf, StandardCharsets.ISO_8859_1))
            .last()
            .groupValues[1]
            .toInt()
        assertTrue(iso.contains("/Prev $origStartXref"))
        assertTrue(iso.contains("/Annots ["))

        // Verify the latest startxref offset and every 20-byte xref entry points directly to `<objNum> 0 obj`
        val newStartXref = Regex("""startxref\s+(\d+)\s+%%EOF""")
            .findAll(iso)
            .last()
            .groupValues[1]
            .toInt()
        assertTrue(iso.substring(newStartXref).startsWith("xref\n"))

        val xrefBody = iso.substring(newStartXref + 5, iso.indexOf("trailer", startIndex = newStartXref))
        val lines = xrefBody.trimEnd('\n').lines()
        var i = 0
        var verifiedObjects = 0
        while (i < lines.size) {
            val header = lines[i].split(" ")
            val firstObj = header[0].toInt()
            val count = header[1].toInt()
            i++
            for (k in 0 until count) {
                val entry = lines[i + k]
                assertEquals(19, entry.length) // 20 bytes including trailing \n
                val offset = entry.substring(0, 10).toInt()
                val objNum = firstObj + k
                val slice = iso.substring(offset, (offset + 20).coerceAtMost(iso.length))
                assertTrue("Expected '$objNum 0 obj' at offset $offset, got: $slice", slice.startsWith("$objNum 0 obj"))
                verifiedObjects++
            }
            i += count
        }
        // 2 updated pages + 2 new link annotation objects
        assertEquals(4, verifiedObjects)
    }

    @Test
    fun encodesSpacesAndNonAsciiSafely() {
        val encoded = PdfLinkInjector.encodeNonAsciiUrl("https://example.org/actualité maritime/1")
        assertEquals("https://example.org/actualit%C3%A9%20maritime/1", encoded)
        assertEquals("a\\(b\\)\\\\c", PdfLinkInjector.escapePdfLiteralString("a(b)\\c"))
    }
}
