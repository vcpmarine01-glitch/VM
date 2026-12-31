package com.example.data.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.data.model.Article
import com.example.data.model.MaritimeCopy
import com.example.data.model.VolumeId
import com.example.data.network.UrlSafety
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class GeneratedPdfResult(
    val file: File,
    val fileName: String,
    val savedToDownloads: Boolean,
    val htmlPreview: String
)

class BulletinPdfGenerator(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    // A4 at 72 dpi = 595 x 842 pt
    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 34f
    private val contentWidth = pageWidth - 2 * margin
    // 28mm ≈ 79.4 pt square thumbnail
    private val thumbSize = 79f

    // Bright royal-marine & luminous azure palette matching app UI
    private val royalMarine = Color.parseColor("#0C234B")
    private val cobaltDeep = Color.parseColor("#1356E8")
    private val azurePrimary = Color.parseColor("#0E64F1")
    private val azureBright = Color.parseColor("#2B95FF")
    private val gold = Color.parseColor("#C8A24A")
    private val goldLight = Color.parseColor("#DFBE68")
    private val inkDark = Color.parseColor("#0C234B")
    private val inkMuted = Color.parseColor("#475569")
    private val borderLight = Color.parseColor("#CEE0F5")
    private val cardBg = Color.parseColor("#F3F8FF")
    private val emptyNoticeBg = Color.parseColor("#EDF5FF")

    private var arabic = false
    private fun tr(fr: String, ar: String) = if (arabic) ar else fr

    private val casablancaTz = TimeZone.getTimeZone(MaritimeCopy.TIMEZONE_ID)

    suspend fun generateBulletinPdf(
        articles: List<Article>,
        windowLabel: String,
        selectedVolumes: Set<VolumeId>,
        isArabic: Boolean = false
    ): GeneratedPdfResult = withContext(Dispatchers.IO) {
        arabic = isArabic
        // Selected volumes in order; volumes without news are left out
        val targetVolumes = if (selectedVolumes.isEmpty()) {
            VolumeId.entries.toList()
        } else {
            selectedVolumes.sortedBy { it.ordinal }
        }
        val grouped = targetVolumes.map { vol ->
            val list = articles.filter { it.volumeEnum == vol }
                .sortedByDescending { it.publishedAtMs }
            vol to list
        }.filter { it.second.isNotEmpty() }
        val includedArticlesCount = grouped.sumOf { it.second.size }

        // Prefetch square thumbnails safely via SSRF-checked OkHttp client
        val thumbnails = mutableMapOf<String, Bitmap>()
        grouped.flatMap { it.second }.take(150).forEach { art ->
            val imgUrl = art.imageUrl
            if (!imgUrl.isNullOrBlank()) {
                fetchBitmapSafe(imgUrl)?.let { bmp ->
                    thumbnails[art.id] = bmp
                }
            }
        }

        val now = Date()
        val dateFmt = SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.FRANCE).apply {
            timeZone = casablancaTz
        }
        val editionStamp = "${dateFmt.format(now)} (Africa/Casablanca)"
        val fileStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.ROOT).apply {
            timeZone = casablancaTz
        }.format(now)
        val fileName = "point_de_presse_marines_$fileStamp.pdf"

        val doc = PdfDocument()
        val linkAnnotations = mutableListOf<PdfLinkAnnotation>()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 0f

        fun finishAndStartNextPage() {
            drawFooter(canvas, pageNum, editionStamp)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            drawMiniHeader(canvas, windowLabel)
            y = 58f
        }

        // Cover header in royal marine / cobalt / sky wave aesthetic
        drawCoverHeader(canvas, editionStamp, windowLabel, includedArticlesCount)
        y = 196f

        // Table of Contents card (lists ALL selected volumes, including empty ones)
        val tocHeight = 32f + grouped.size * 18f + 16f
        drawTocBox(canvas, y, grouped, includedArticlesCount)
        y += tocHeight + 12f

        // Legend box
        drawLegendBox(canvas, y)
        y += 44f

        for ((volume, volArticles) in grouped) {
            // Keep volume header with first card
            val firstCardH = measureArticleCardHeight(volArticles.first())
            if (y + 34f + minOf(firstCardH, 120f) > pageHeight - 48f) {
                finishAndStartNextPage()
            }
            drawVolumeHeader(canvas, y, volume, volArticles.size)
            y += 32f

            for (art in volArticles) {
                val cardHeight = measureArticleCardHeight(art)
                if (y + cardHeight > pageHeight - 48f) {
                    finishAndStartNextPage()
                }
                val linkAnnot = drawArticleCard(
                    canvas = canvas,
                    pageIndex = pageNum - 1,
                    y = y,
                    height = cardHeight,
                    art = art,
                    thumb = thumbnails[art.id]
                )
                if (linkAnnot != null) {
                    linkAnnotations.add(linkAnnot)
                }
                y += cardHeight + 10f
            }
            y += 6f
        }

        drawFooter(canvas, pageNum, editionStamp)
        doc.finishPage(page)

        val rawPdfBytes = ByteArrayOutputStream().use { baos ->
            doc.writeTo(baos)
            baos.toByteArray()
        }
        doc.close()
        thumbnails.values.forEach { if (!it.isRecycled) it.recycle() }

        // Inject real clickable PDF /Subtype /Link URI annotations
        val finalPdfBytes = PdfLinkInjector.injectLinks(rawPdfBytes, linkAnnotations)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { fos ->
            fos.write(finalPdfBytes)
        }

        // Save directly to Downloads via MediaStore (zero storage permission on API 29+)
        val savedToDownloads = saveToDownloads(outFile, fileName)

        GeneratedPdfResult(
            file = outFile,
            fileName = fileName,
            savedToDownloads = savedToDownloads,
            htmlPreview = buildHtmlBulletin(grouped, editionStamp, windowLabel, includedArticlesCount)
        )
    }

    private fun saveToDownloads(file: File, fileName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/VeilleMaritime")
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
                resolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                }
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun fetchBitmapSafe(rawUrl: String): Bitmap? {
        if (!UrlSafety.isSafeExternalUrl(rawUrl)) return null
        return try {
            val req = Request.Builder()
                .url(rawUrl)
                .header("User-Agent", "VeilleMaritimeIntel/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                if (bytes.size > 4 * 1024 * 1024) return null
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                options.inSampleSize = maxOf(1, minOf(options.outWidth, options.outHeight) / 240)
                options.inJustDecodeBounds = false
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun drawCoverHeader(canvas: Canvas, editionStamp: String, windowLabel: String, count: Int) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, pageWidth.toFloat(), 176f,
                intArrayOf(royalMarine, cobaltDeep, azureBright),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 176f, bgPaint)

        // Luminous sky-white wave ribbons across bottom edge
        val waveFill = Path().apply {
            moveTo(0f, 148f)
            cubicTo(150f, 128f, 340f, 166f, pageWidth.toFloat(), 134f)
            lineTo(pageWidth.toFloat(), 176f)
            lineTo(0f, 176f)
            close()
        }
        canvas.drawPath(waveFill, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
        })

        val waveLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
        }
        for (i in 0..2) {
            val wave = Path()
            val baseY = 132f + i * 11f
            wave.moveTo(0f, baseY)
            wave.cubicTo(170f, baseY - 16f, 370f, baseY + 14f, pageWidth.toFloat(), baseY - 10f)
            canvas.drawPath(wave, waveLinePaint)
        }

        // Subtle antique gold crest trim lines
        val goldPaint = Paint().apply { color = gold }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 4f, goldPaint)
        canvas.drawRect(0f, 174f, pageWidth.toFloat(), 177f, goldPaint)

        val kickerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0F2FE")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText(tr("VEILLE MARITIME INTEL", "اليقظة البحرية"), margin, 44f, kickerPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText(tr(MaritimeCopy.PDF_TITLE, "نشرة الصحافة البحرية والجيوسياسية"), margin, 82f, titlePaint)

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F0F7FF")
            textSize = 9.3f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        canvas.drawText(
            tr("Édition : $editionStamp  |  Fenêtre : $windowLabel  |  $count dépêche(s)", "الإصدار: $editionStamp  |  الفترة: $windowLabel  |  الأخبار: $count"),
            margin,
            154f,
            metaPaint
        )
    }

    private fun drawMiniHeader(canvas: Canvas, windowLabel: String) {
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, pageWidth.toFloat(), 36f,
                royalMarine, cobaltDeep, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 36f, bg)
        val goldPaint = Paint().apply { color = gold }
        canvas.drawRect(0f, 36f, pageWidth.toFloat(), 38f, goldPaint)
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(tr("${MaritimeCopy.PDF_TITLE}  •  FENÊTRE $windowLabel", "اليقظة البحرية  •  الفترة $windowLabel"), margin, 22f, p)
    }

    private fun drawTocBox(
        canvas: Canvas,
        y: Float,
        grouped: List<Pair<VolumeId, List<Article>>>,
        totalCount: Int
    ) {
        val h = 32f + grouped.size * 18f + 16f
        val rect = RectF(margin, y, pageWidth - margin, y + h)
        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderLight
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })
        canvas.drawRect(margin, y + 4f, margin + 3.5f, y + h - 4f, Paint().apply { color = azurePrimary })

        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(tr("SOMMAIRE ($totalCount article(s))", "الفهرس ($totalCount)"), margin + 14f, y + 20f, headPaint)

        val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 9.5f
        }
        var rowY = y + 39f
        for ((vol, list) in grouped) {
            canvas.drawText(
                "${vol.code} — ${tr(vol.titleFr, vol.titleAr)}  (${list.size})",
                margin + 14f,
                rowY,
                rowPaint
            )
            rowY += 18f
        }
    }

    private fun drawLegendBox(canvas: Canvas, y: Float) {
        val rect = RectF(margin, y, pageWidth - margin, y + 32f)
        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emptyNoticeBg })
        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderLight
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        })
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 7.9f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        canvas.drawText(
            tr("FIABILITÉ : [A] Maximale  [B] Fiable  [C] Assez fiable  [D] À recouper  [E] À vérifier  •  Liens sources cliquables", "الموثوقية: [A] قصوى  [B] موثوق  [C] نسبي  [D] يتطلب التقاطع  [E] للتحقق  •  الروابط قابلة للنقر"),
            margin + 10f,
            y + 20f,
            p
        )
    }

    private fun drawVolumeHeader(canvas: Canvas, y: Float, vol: VolumeId, count: Int) {
        val rect = RectF(margin, y, pageWidth - margin, y + 26f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                margin, y, pageWidth - margin, y,
                royalMarine, cobaltDeep, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, 6f, 6f, headerPaint)
        canvas.drawRect(margin, y + 3f, margin + 4f, y + 23f, Paint().apply { color = azureBright })
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "${vol.code}  —  ${tr(vol.titleFr.uppercase(Locale.FRANCE), vol.titleAr)}  ($count)",
            margin + 12f,
            y + 17f,
            p
        )
    }

    private fun buildTextLayout(text: String, paint: TextPaint, width: Int, rtl: Boolean): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.0f)
            .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .build()

    private fun measureArticleCardHeight(art: Article): Float {
        val textW = (contentWidth - thumbSize - 32f).toInt()
        val titleFrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleArPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.8f
        }
        val hTitle = buildTextLayout(tr(art.titleFr, art.titleAr), if (arabic) titleArPaint else titleFrPaint, textW, arabic).height
        val hSummary = buildTextLayout(tr(art.summaryFr, art.summaryAr), bodyPaint, textW, arabic).height
        // Reserve generous room at bottom for the clickable underlined source link line
        val contentH = 22f + hTitle + 5f + hSummary + 26f
        return maxOf(thumbSize + 26f, contentH)
    }

    private fun drawArticleCard(
        canvas: Canvas,
        pageIndex: Int,
        y: Float,
        height: Float,
        art: Article,
        thumb: Bitmap?
    ): PdfLinkAnnotation? {
        val rect = RectF(margin, y, pageWidth - margin, y + height)
        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderLight
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        })

        // Square 28mm x 28mm thumbnail with refined border
        val thumbLeft = margin + 10f
        val thumbTop = y + 10f
        val thumbRect = RectF(thumbLeft, thumbTop, thumbLeft + thumbSize, thumbTop + thumbSize)
        if (thumb != null) {
            val side = minOf(thumb.width, thumb.height)
            val srcLeft = (thumb.width - side) / 2
            val srcTop = (thumb.height - side) / 2
            val srcRect = Rect(srcLeft, srcTop, srcLeft + side, srcTop + side)
            canvas.drawBitmap(thumb, srcRect, thumbRect, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawRect(thumbRect, Paint().apply {
                shader = LinearGradient(
                    thumbRect.left, thumbRect.top, thumbRect.right, thumbRect.bottom,
                    royalMarine, cobaltDeep, Shader.TileMode.CLAMP
                )
            })
            val phPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.5f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            canvas.drawText(art.volumeEnum.code, thumbRect.centerX(), thumbRect.centerY() + 3f, phPaint)
        }
        canvas.drawRect(thumbRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = azurePrimary
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        })

        val textX = thumbLeft + thumbSize + 12f
        val textW = (contentWidth - thumbSize - 32f).toInt()
        var cy = y + 14f

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = azurePrimary
            textSize = 7.6f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val alertTag = if (art.breaking) "  •  ${tr("ALERTE", "عاجل")}" else ""
        canvas.drawText(
            "${art.sourceName}  |  ${tr("FIABILITÉ", "الموثوقية")} ${art.reliability}  |  ${if (arabic) "" else art.country}$alertTag",
            textX,
            cy + 6f,
            metaPaint
        )
        cy += 16f

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleLayout = buildTextLayout(tr(art.titleFr, art.titleAr), titlePaint, textW, arabic)
        canvas.save(); canvas.translate(textX, cy); titleLayout.draw(canvas); canvas.restore()
        cy += titleLayout.height + 4f

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 8.8f
        }
        val summaryLayout = buildTextLayout(tr(art.summaryFr, art.summaryAr), bodyPaint, textW, arabic)
        canvas.save(); canvas.translate(textX, cy); summaryLayout.draw(canvas); canvas.restore()

        val canonicalUrl = UrlSafety.unwrapPublisherUrl(art.url).trim()
        val hasValidUrl = UrlSafety.isSafeDisplayUrl(canonicalUrl)
        if (!hasValidUrl) return null

        val linkBaselineY = minOf(y + height - 9f, cy + summaryLayout.height + 15f)
        val displayUrl = if (canonicalUrl.length > 74) {
            canonicalUrl.take(71) + "..."
        } else {
            canonicalUrl
        }
        val linkLabel = "Source : $displayUrl"
        val urlPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = azurePrimary
            textSize = 7.6f
            isUnderlineText = true
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(linkLabel, textX, linkBaselineY, urlPaint)

        // Convert Android top-left coordinates to PDF bottom-left coordinates with generous tap box
        val androidTop = (linkBaselineY - 12f).coerceAtLeast(y + 4f)
        val androidBottom = (linkBaselineY + 6f).coerceAtMost(y + height - 2f)
        return PdfLinkAnnotation(
            pageIndex = pageIndex,
            left = textX - 2f,
            bottom = pageHeight - androidBottom,
            right = pageWidth - margin - 6f,
            top = pageHeight - androidTop,
            url = canonicalUrl
        )
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int, editionStamp: String) {
        val linePaint = Paint().apply { color = borderLight; strokeWidth = 0.8f }
        canvas.drawLine(margin, pageHeight - 30f, pageWidth - margin, pageHeight - 30f, linePaint)
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 7.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        canvas.drawText("Veille Maritime Intel — اليقظة البحرية  •  $editionStamp", margin, pageHeight - 16f, p)
        val pRight = TextPaint(p).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Page $pageNum", pageWidth - margin, pageHeight - 16f, pRight)
    }

    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun buildHtmlBulletin(
        grouped: List<Pair<VolumeId, List<Article>>>,
        editionStamp: String,
        windowLabel: String,
        totalCount: Int
    ): String = buildString {
        append("<!DOCTYPE html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>")
        append("<style>")
        append("body{font-family:sans-serif;background:linear-gradient(180deg,#F3F8FF,#E0EFFC);color:#0C234B;margin:0;padding:12px;}")
        append(".cover{background:linear-gradient(135deg,#0C234B,#1356E8,#2B95FF);color:#fff;padding:18px;border-bottom:3px solid #C8A24A;border-radius:14px;}")
        append(".kicker{color:#E0F2FE;font-size:10px;letter-spacing:1.4px;font-weight:700;}")
        append("h1{font-family:serif;font-size:19px;margin:8px 0 4px;}")
        append(".ar-title{color:#DFBE68;font-size:14px;direction:rtl;margin-bottom:8px;}")
        append(".meta{font-size:10px;color:#F0F7FF;font-family:monospace;}")
        append(".toc{background:#fff;border:1px solid #CEE0F5;border-left:4px solid #0E64F1;border-radius:10px;padding:10px 12px;margin:12px 0;font-size:11px;}")
        append(".toc-empty{color:#64748B;font-style:italic;}")
        append("h2{background:linear-gradient(90deg,#0C234B,#1356E8);color:#fff;font-size:12px;padding:8px 12px;border-left:4px solid #2B95FF;border-radius:8px;margin:16px 0 8px;}")
        append(".empty-vol{background:#EDF5FF;border:1px solid #CEE0F5;border-left:3px solid #2B95FF;border-radius:10px;padding:10px 12px;font-size:11px;color:#475569;font-style:italic;margin-bottom:10px;}")
        append(".empty-vol-ar{direction:rtl;text-align:right;font-style:normal;margin-top:4px;}")
        append(".card{display:flex;gap:10px;background:#fff;border:1px solid #CEE0F5;border-radius:12px;padding:10px;margin-bottom:8px;}")
        append(".thumb{width:72px;height:72px;min-width:72px;border:1.5px solid #0E64F1;object-fit:cover;border-radius:8px;background:linear-gradient(135deg,#0C234B,#1356E8);color:#fff;display:flex;align-items:center;justify-content:center;font-size:9px;font-weight:bold;}")
        append(".src{font-size:9px;color:#0E64F1;font-family:monospace;font-weight:bold;}")
        append(".tfr{font-size:12px;font-weight:700;margin:3px 0;}")
        append(".tar{font-size:11.5px;font-weight:700;color:#1356E8;direction:rtl;text-align:right;margin:2px 0 4px;}")
        append(".sfr{font-size:10.5px;color:#475569;margin:2px 0;}")
        append(".sar{font-size:10.5px;color:#334155;direction:rtl;text-align:right;margin:2px 0;}")
        append(".src-link{display:inline-block;margin-top:6px;font-size:10px;color:#0E64F1;font-family:monospace;font-weight:700;text-decoration:underline;word-break:break-all;}")
        append("</style></head><body>")
        append("<div class='cover'><div class='kicker'>${tr("VEILLE MARITIME INTEL", "اليقظة البحرية")}</div>")
        append("<h1>${escapeHtml(tr(MaritimeCopy.PDF_TITLE, "نشرة الصحافة البحرية والجيوسياسية"))}</h1>")
        append("<div class='meta'>Édition: ${escapeHtml(editionStamp)} | Fenêtre: ${escapeHtml(windowLabel)} | $totalCount dépêche(s)</div></div>")
        append("<div class='toc'><strong>${tr("SOMMAIRE", "الفهرس")} ($totalCount)</strong><br/>")
        for ((vol, list) in grouped) {
            append("<div>${escapeHtml(vol.code)} — ${escapeHtml(tr(vol.titleFr, vol.titleAr))} (${list.size})</div>")
        }
        append("</div>")
        for ((vol, list) in grouped) {
            append("<h2>${escapeHtml(vol.code)} — ${escapeHtml(tr(vol.titleFr, vol.titleAr))} (${list.size})</h2>")
                for (a in list) {
                    val canonicalUrl = UrlSafety.unwrapPublisherUrl(a.url).trim()
                    append("<div class='card'>")
                    if (!a.imageUrl.isNullOrBlank() && UrlSafety.isSafeDisplayUrl(a.imageUrl)) {
                        append("<img class='thumb' src='${escapeHtml(a.imageUrl)}' alt='photo'/>")
                    } else {
                        append("<div class='thumb'>${escapeHtml(vol.code)}</div>")
                    }
                    append("<div style='flex:1;min-width:0'>")
                    append("<div class='src'>${escapeHtml(a.sourceName)} • ${escapeHtml(a.reliability)} • ${escapeHtml(a.country)}</div>")
                    append("<div class='${if (arabic) "tar" else "tfr"}'>${escapeHtml(tr(a.titleFr, a.titleAr))}</div>")
                    append("<div class='${if (arabic) "sar" else "sfr"}'>${escapeHtml(tr(a.summaryFr, a.summaryAr))}</div>")
                    if (UrlSafety.isSafeDisplayUrl(canonicalUrl)) {
                        val safeHref = escapeHtml(canonicalUrl)
                        append("<a class='src-link' href='$safeHref' target='_blank' rel='noopener'>Source : $safeHref</a>")
                    }
                    append("</div></div>")
                }
        }
        append("</body></html>")
    }
}
