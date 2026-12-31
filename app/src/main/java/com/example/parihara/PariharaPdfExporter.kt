package com.example.parihara

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.astrology.AstrologerProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class PariharaPdfResult(
    val file: File,
    val pageCount: Int,
    val failedAttachments: List<String>
)

/**
 * Builds a unified A4 Prescription PDF (`Parihara_[PrichakaName].pdf`) using Android's
 * native PdfDocument (with StaticLayout for full Indic Unicode shaping) and appends pages
 * from attached HTTPS Cloudflare R2 PDFs via PdfRenderer.
 */
object PariharaPdfExporter {
    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842
    private const val MARGIN_X = 40f
    private const val BOTTOM_LIMIT = 776f
    private const val MAX_PDF_BYTES = 25L * 1024L * 1024L // 25 MB safety limit
    private const val MAX_ATTACHED_PAGES = 60

    private val COLOR_MAROON = Color.rgb(77, 21, 20)
    private val COLOR_CRIMSON = Color.rgb(139, 35, 32)
    private val COLOR_GOLD = Color.rgb(199, 154, 59)
    private val COLOR_INK = Color.rgb(32, 26, 23)
    private val COLOR_MUTED = Color.rgb(98, 83, 74)
    private val COLOR_PARCHMENT = Color.rgb(255, 253, 248)
    private val COLOR_WARM_BG = Color.rgb(250, 243, 230)
    private val COLOR_BORDER = Color.rgb(222, 203, 181)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    suspend fun generateUnifiedPdf(
        context: Context,
        prichakaName: String,
        nakshatraRashi: String,
        consultationDate: String,
        astrologerProfile: AstrologerProfile,
        includeAstrologer: Boolean,
        textItems: List<PrescribedTextItem>,
        generalNotes: String,
        pdfItems: List<AttachedPdfItem>,
        patrikaData: com.example.astrology.JanmaPatrikaData? = null,
        includeHoroscope: Boolean = false,
        includeAshtakavarga: Boolean = false,
        useParchment: Boolean = true,
        language: com.example.astrology.PatrikaLanguage = com.example.astrology.PatrikaLanguage.EN,
        caseDisplayId: String = ""
    ): PariharaPdfResult = withContext(Dispatchers.IO) {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val filename = if (caseDisplayId.isNotBlank()) {
            "Parihara_${caseDisplayId.replace(Regex("[^A-Za-z0-9_-]+"), "_")}.pdf"
        } else {
            "Parihara_Prescription.pdf"
        }
        val outFile = File(reportsDir, filename)

        val pdfDoc = PdfDocument()
        val tempFiles = mutableListOf<File>()
        val failedAttachments = mutableListOf<String>()
        var pageNum = 0

        try {
            val failedLinkEntries = mutableListOf<Triple<String, String, String>>()

            // 1. Prescribed Parihara (ALWAYS FIRST)
            val contentWidth = (A4_WIDTH - MARGIN_X * 2).toInt()
            var page = startPage(pdfDoc, ++pageNum, caseDisplayId)
            var canvas = page.canvas
            var y = drawHeader(canvas, astrologerProfile, includeAstrologer, prichakaName, nakshatraRashi, consultationDate, caseDisplayId)

            fun nextCoverPage() {
                pdfDoc.finishPage(page)
                page = startPage(pdfDoc, ++pageNum, caseDisplayId)
                canvas = page.canvas
                y = 54f
                val contPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_MAROON
                    textSize = 13f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                }
                canvas.drawText("Parihara Prescription (Continued) — ${prichakaName.trim()}", MARGIN_X, y, contPaint)
                y += 10f
                canvas.drawLine(MARGIN_X, y, A4_WIDTH - MARGIN_X, y, Paint().apply {
                    color = COLOR_GOLD; strokeWidth = 1.2f
                })
                y += 18f
            }

            // Section Title
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MAROON
                textSize = 12.5f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText("Prescribed Remedies (Parihara)", MARGIN_X, y, sectionPaint)
            y += 8f
            canvas.drawLine(MARGIN_X, y, A4_WIDTH - MARGIN_X, y, Paint().apply {
                color = COLOR_BORDER; strokeWidth = 1f
            })
            y += 14f

            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_INK
                textSize = 10.2f
            }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MAROON
                textSize = 11.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CRIMSON
                textSize = 9.0f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MUTED
                textSize = 9.2f
            }
            val barPaint = Paint().apply { color = COLOR_GOLD }

            if (textItems.isEmpty()) {
                val emptyLayout = buildLayout("See the attached Parihara reference PDF document(s) following this cover sheet.", notePaint, contentWidth)
                drawLayout(canvas, emptyLayout, MARGIN_X, y)
                y += emptyLayout.height + 14f
            } else {
                textItems.forEachIndexed { idx, item ->
                    val tLayout = buildLayout("${idx + 1}. ${item.title.ifBlank { "Parihara" }}", titlePaint, contentWidth)
                    val metaParts = buildList {
                        if (item.category.isNotBlank()) add(item.category)
                        if (item.repetitions.isNotBlank()) add("Count: ${item.repetitions.trim()}")
                        if (item.durationDays.isNotBlank()) add("Duration: ${item.durationDays.trim()}")
                    }
                    val mLayout = if (metaParts.isNotEmpty()) buildLayout(metaParts.joinToString("  ·  "), metaPaint, contentWidth - 14) else null
                    val bLayout = buildLayout(item.resolvedText(language.code).trim(), bodyPaint, contentWidth - 18)
                    val nLayout = if (item.notes.isNotBlank()) buildLayout("Note: ${item.notes.trim()}", notePaint, contentWidth - 18) else null

                    val needed = tLayout.height + (mLayout?.height ?: 0) + bLayout.height + (nLayout?.height ?: 0) + 26
                    if (y + needed > BOTTOM_LIMIT && y > 220f) nextCoverPage()

                    drawLayout(canvas, tLayout, MARGIN_X, y)
                    y += tLayout.height + 3f
                    if (mLayout != null) {
                        drawLayout(canvas, mLayout, MARGIN_X + 10f, y)
                        y += mLayout.height + 4f
                    }
                    val bodyStartY = y
                    if (bLayout.height > 0 && y + bLayout.height > BOTTOM_LIMIT) {
                        nextCoverPage()
                        drawLayout(canvas, bLayout, MARGIN_X + 14f, y)
                        canvas.drawRect(MARGIN_X + 5f, y + 2f, MARGIN_X + 7.5f, y + bLayout.height - 2f, barPaint)
                        y += bLayout.height + 5f
                    } else {
                        drawLayout(canvas, bLayout, MARGIN_X + 14f, bodyStartY)
                        canvas.drawRect(MARGIN_X + 5f, bodyStartY + 2f, MARGIN_X + 7.5f, bodyStartY + bLayout.height - 2f, barPaint)
                        y += bLayout.height + 5f
                    }
                    if (nLayout != null) {
                        if (y + nLayout.height > BOTTOM_LIMIT) nextCoverPage()
                        drawLayout(canvas, nLayout, MARGIN_X + 14f, y)
                        y += nLayout.height + 4f
                    }
                    y += 10f
                    if (idx < textItems.lastIndex) {
                        canvas.drawLine(MARGIN_X, y - 4f, A4_WIDTH - MARGIN_X, y - 4f, Paint().apply {
                            color = Color.rgb(234, 224, 210); strokeWidth = 0.8f
                        })
                        y += 6f
                    }
                }
            }

            if (generalNotes.isNotBlank()) {
                val gLayout = buildLayout(generalNotes.trim(), bodyPaint, contentWidth)
                if (y + gLayout.height + 32f > BOTTOM_LIMIT) nextCoverPage()
                y += 8f
                canvas.drawText("General Guidance", MARGIN_X, y, sectionPaint)
                y += 10f
                drawLayout(canvas, gLayout, MARGIN_X, y)
                y += gLayout.height + 14f
            }

            if (pdfItems.isNotEmpty()) {
                val boxH = 30f + pdfItems.size * 15f
                if (y + boxH + 10f > BOTTOM_LIMIT) nextCoverPage()
                y += 8f
                val boxRect = RectF(MARGIN_X, y, A4_WIDTH - MARGIN_X, y + boxH)
                canvas.drawRect(boxRect, Paint().apply { color = COLOR_WARM_BG })
                canvas.drawRect(boxRect, Paint().apply { color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.9f })
                canvas.drawText("Attached Parihara Reference Documents", MARGIN_X + 12f, y + 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_MAROON; textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                })
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_INK; textSize = 9.2f }
                pdfItems.forEachIndexed { i, att ->
                    canvas.drawText("${i + 1}. ${att.title} (${att.category})", MARGIN_X + 14f, y + 34f + i * 15f, linePaint)
                }
            }

            pdfDoc.finishPage(page)

            // 2. Single-Page Horoscope (if checked & birth details present)
            if (includeHoroscope && patrikaData != null) {
                val bmp = com.example.pdf.JanmaPatrikaPdfRenderer.renderBitmap(
                    context = context,
                    data = patrikaData,
                    useParchment = useParchment,
                    targetWidthPx = 1785,
                    language = language
                )
                try {
                    val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, ++pageNum).create()
                    val hpPage = pdfDoc.startPage(info)
                    val hpCanvas = hpPage.canvas
                    hpCanvas.drawColor(if (useParchment) Color.rgb(250, 246, 238) else Color.WHITE)
                    val marginPt = 10f / 25.4f * 72f
                    val printableW = A4_WIDTH - 2f * marginPt
                    val printableH = A4_HEIGHT - 2f * marginPt
                    val sc = minOf(printableW / bmp.width.toFloat(), printableH / bmp.height.toFloat())
                    val dw = bmp.width * sc
                    val dh = bmp.height * sc
                    val left = (A4_WIDTH - dw) / 2f
                    val top = (A4_HEIGHT - dh) / 2f
                    hpCanvas.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    pdfDoc.finishPage(hpPage)
                } finally {
                    bmp.recycle()
                }
            }

            // 3. Ashtakavarga (SAV & BAV) (if checked & birth details present)
            if (includeAshtakavarga && patrikaData != null) {
                val avData = com.example.astrology.AshtakavargaEngine.calculate(patrikaData)
                val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, ++pageNum).create()
                val avPage = pdfDoc.startPage(info)
                AshtakavargaPdfRenderer.drawPage(
                    context = context,
                    canvas = avPage.canvas,
                    data = patrikaData,
                    av = avData,
                    useParchment = useParchment,
                    language = language,
                    pageLabel = "Ashtakavarga · SAV ${avData.savTotal}"
                )
                pdfDoc.finishPage(avPage)
            }

            // 4. Download & merge attached PDFs safely via PdfRenderer
            var appendedTotal = 0
            for (att in pdfItems) {
                if (appendedTotal >= MAX_ATTACHED_PAGES) {
                    val reason = "page limit reached"
                    failedAttachments.add("${att.title} ($reason)")
                    failedLinkEntries.add(Triple(att.title, att.pdfUrl, reason))
                    continue
                }
                try {
                    val tmp = downloadSafePdf(context, att.pdfUrl)
                    tempFiles.add(tmp)
                    ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            for (i in 0 until renderer.pageCount) {
                                if (appendedTotal >= MAX_ATTACHED_PAGES) break
                                renderer.openPage(i).use { srcPage ->
                                    val renderScale = 2.0f
                                    val bmpW = (srcPage.width * renderScale).toInt().coerceIn(400, 1400)
                                    val bmpH = (srcPage.height * renderScale).toInt().coerceIn(400, 2000)
                                    val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                    try {
                                        bmp.eraseColor(Color.WHITE)
                                        srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                        val destInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, ++pageNum).create()
                                        val destPage = pdfDoc.startPage(destInfo)
                                        val destCanvas = destPage.canvas
                                        destCanvas.drawColor(Color.WHITE)
                                        val scale = minOf(A4_WIDTH.toFloat() / bmpW, A4_HEIGHT.toFloat() / bmpH)
                                        val drawW = bmpW * scale
                                        val drawH = bmpH * scale
                                        val left = (A4_WIDTH - drawW) / 2f
                                        val top = (A4_HEIGHT - drawH) / 2f
                                        destCanvas.drawBitmap(
                                            bmp,
                                            Rect(0, 0, bmpW, bmpH),
                                            RectF(left, top, left + drawW, top + drawH),
                                            Paint(Paint.FILTER_BITMAP_FLAG)
                                        )
                                        pdfDoc.finishPage(destPage)
                                        appendedTotal++
                                    } finally {
                                        bmp.recycle()
                                    }
                                }
                            }
                        }
                    }
                } catch (t: Throwable) {
                    val reason = t.message ?: "fetch / CORS failed"
                    failedAttachments.add("${att.title} ($reason)")
                    failedLinkEntries.add(Triple(att.title, att.pdfUrl, reason))
                }
            }

            if (failedLinkEntries.isNotEmpty()) {
                appendFallbackLinksPage(pdfDoc, failedLinkEntries, { ++pageNum }, caseDisplayId)
            }

            FileOutputStream(outFile).use { fos -> pdfDoc.writeTo(fos) }
            PariharaPdfResult(outFile, pageNum, failedAttachments)
        } finally {
            pdfDoc.close()
            tempFiles.forEach { runCatching { it.delete() } }
        }
    }

    private fun appendFallbackLinksPage(
        pdfDoc: PdfDocument,
        entries: List<Triple<String, String, String>>,
        nextPageNum: () -> Int,
        caseDisplayId: String
    ) {
        val contentWidth = (A4_WIDTH - MARGIN_X * 2 - 20f).toInt()
        var p = startPage(pdfDoc, nextPageNum(), caseDisplayId)
        var c = p.canvas
        var y = 58f
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MAROON; textSize = 15f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_MUTED; textSize = 9.5f }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MAROON; textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val urlPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 86, 166); textSize = 9f }
        val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(140, 64, 14); textSize = 8.8f }

        fun drawHeaderBlock() {
            c.drawText("Attached PDF Links", MARGIN_X, y, headingPaint)
            y += 14f
            val subLayout = buildLayout(
                "The following external PDF document(s) could not be merged automatically. Open or copy each URL below to download directly:",
                subPaint,
                (A4_WIDTH - MARGIN_X * 2).toInt()
            )
            drawLayout(c, subLayout, MARGIN_X, y)
            y += subLayout.height + 16f
        }

        drawHeaderBlock()

        entries.forEachIndexed { idx, (title, url, reason) ->
            val tLayout = buildLayout("${idx + 1}. $title", titlePaint, contentWidth)
            val rLayout = buildLayout("Note: $reason", notePaint, contentWidth)
            val uLayout = buildLayout(url.ifBlank { "No URL provided" }, urlPaint, contentWidth)
            val boxH = tLayout.height + rLayout.height + uLayout.height + 24f
            if (y + boxH > BOTTOM_LIMIT) {
                pdfDoc.finishPage(p)
                p = startPage(pdfDoc, nextPageNum(), caseDisplayId)
                c = p.canvas
                y = 58f
                drawHeaderBlock()
            }
            val rect = RectF(MARGIN_X, y, A4_WIDTH - MARGIN_X, y + boxH)
            c.drawRect(rect, Paint().apply { color = COLOR_WARM_BG })
            c.drawRect(rect, Paint().apply { color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.8f })
            var innerY = y + 8f
            drawLayout(c, tLayout, MARGIN_X + 10f, innerY)
            innerY += tLayout.height + 3f
            drawLayout(c, rLayout, MARGIN_X + 10f, innerY)
            innerY += rLayout.height + 4f
            drawLayout(c, uLayout, MARGIN_X + 10f, innerY)
            y += boxH + 10f
        }
        pdfDoc.finishPage(p)
    }

    private fun downloadSafePdf(context: Context, initialUrl: String): File {
        var currentUrl = initialUrl.trim()
        var redirects = 0
        while (redirects < 4) {
            if (!PariharaHelpers.isSafePdfUrl(currentUrl)) {
                throw IllegalArgumentException("Unsafe or non-HTTPS URL")
            }
            val request = Request.Builder()
                .url(currentUrl)
                .header("Accept", "application/pdf,*/*")
                .build()
            httpClient.newCall(request).execute().use { resp ->
                if (resp.code in listOf(301, 302, 303, 307, 308)) {
                    val loc = resp.header("Location") ?: throw IllegalStateException("Redirect missing location")
                    currentUrl = java.net.URI(currentUrl).resolve(loc).toString()
                    redirects++
                    return@use
                }
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code}")
                }
                val body = resp.body ?: throw IllegalStateException("Empty response")
                val declaredLen = body.contentLength()
                if (declaredLen > MAX_PDF_BYTES) {
                    throw IllegalStateException("PDF exceeds 25 MB limit")
                }
                val tmp = File.createTempFile("parihara_att_", ".pdf", context.cacheDir)
                var totalRead = 0L
                body.byteStream().use { input ->
                    FileOutputStream(tmp).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n == -1) break
                            totalRead += n
                            if (totalRead > MAX_PDF_BYTES) {
                                tmp.delete()
                                throw IllegalStateException("PDF exceeds 25 MB limit")
                            }
                            output.write(buf, 0, n)
                        }
                    }
                }
                if (totalRead < 5) {
                    tmp.delete()
                    throw IllegalStateException("Downloaded file is empty")
                }
                val header = tmp.inputStream().use { s -> ByteArray(5).also { s.read(it) } }
                if (String(header, Charsets.US_ASCII) != "%PDF-") {
                    tmp.delete()
                    throw IllegalStateException("URL did not return a valid PDF")
                }
                return tmp
            }
        }
        throw IllegalStateException("Too many redirects")
    }

    private fun startPage(pdfDoc: PdfDocument, pageNum: Int, caseDisplayId: String = ""): PdfDocument.Page {
        val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create()
        val page = pdfDoc.startPage(info)
        val c = page.canvas
        c.drawColor(COLOR_PARCHMENT)

        val outer = Paint().apply { color = COLOR_MAROON; style = Paint.Style.STROKE; strokeWidth = 2.6f }
        c.drawRect(18f, 18f, A4_WIDTH - 18f, A4_HEIGHT - 18f, outer)

        val inner = Paint().apply { color = COLOR_GOLD; style = Paint.Style.STROKE; strokeWidth = 0.9f }
        c.drawRect(24f, 24f, A4_WIDTH - 24f, A4_HEIGHT - 24f, inner)

        // Footer
        c.drawLine(MARGIN_X, A4_HEIGHT - 50f, A4_WIDTH - MARGIN_X, A4_HEIGHT - 50f, Paint().apply {
            color = COLOR_BORDER; strokeWidth = 0.8f
        })
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_MUTED; textSize = 8.5f }
        val footText = if (caseDisplayId.isNotBlank()) {
            "Arunodaya Darpana · Case $caseDisplayId"
        } else {
            "Arunodaya Darpana · Parihara Prescription"
        }
        c.drawText(footText, MARGIN_X, A4_HEIGHT - 36f, footPaint)
        footPaint.textAlign = Paint.Align.RIGHT
        c.drawText("Page $pageNum", A4_WIDTH - MARGIN_X, A4_HEIGHT - 36f, footPaint)
        return page
    }

    private fun drawHeader(
        canvas: Canvas,
        astro: AstrologerProfile,
        includeAstro: Boolean,
        prichakaName: String,
        nakshatraRashi: String,
        consultationDate: String,
        caseDisplayId: String = ""
    ): Float {
        var y = 52f
        val kirtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CRIMSON
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("॥ ಶ್ರೀ ॥  ARUNODAYA DARPANA  ॥ श्री ॥", A4_WIDTH / 2f, y, kirtPaint)
        y += 22f

        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MAROON
            textSize = 18.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Parihara Prescription Patrika", A4_WIDTH / 2f, y, headingPaint)

        if (includeAstro && astro.hasAnyDetails) {
            y += 16f
            val headline = astro.displayHeadline()
            if (headline.isNotBlank()) {
                canvas.drawText(headline, A4_WIDTH / 2f, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_INK; textSize = 10.8f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
                })
                y += 13f
            }
            val contact = astro.displayContactLine()
            if (contact.isNotBlank()) {
                canvas.drawText(contact, A4_WIDTH / 2f, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_MUTED; textSize = 9.5f; textAlign = Paint.Align.CENTER
                })
                y += 10f
            }
        } else {
            y += 8f
        }

        canvas.drawLine(MARGIN_X, y, A4_WIDTH - MARGIN_X, y, Paint().apply {
            color = COLOR_GOLD; strokeWidth = 1.4f
        })
        y += 12f

        val boxH = if (caseDisplayId.isNotBlank()) 62f else 56f
        val rect = RectF(MARGIN_X, y, A4_WIDTH - MARGIN_X, y + boxH)
        canvas.drawRect(rect, Paint().apply { color = COLOR_WARM_BG })
        canvas.drawRect(rect, Paint().apply { color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.9f })

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MAROON; textSize = 8.2f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("YAJAMANA (CONSULTANT)", MARGIN_X + 12f, y + 16f, labelPaint)
        canvas.drawText(prichakaName.trim().ifBlank { "—" }, MARGIN_X + 12f, y + 33f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK; textSize = 12.2f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        val nakLine = if (nakshatraRashi.isNotBlank()) "Janma Nakshatra / Rashi: ${nakshatraRashi.trim()}" else "Janma Nakshatra / Rashi: —"
        canvas.drawText(nakLine, MARGIN_X + 12f, y + 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED; textSize = 9.0f
        })

        labelPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(if (caseDisplayId.isNotBlank()) "CASE ID & VISIT DATE" else "VISIT DATE", A4_WIDTH - MARGIN_X - 12f, y + 16f, labelPaint)
        canvas.drawText(CaseId.isoToDdMmYyyy(consultationDate.trim()), A4_WIDTH - MARGIN_X - 12f, y + 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK; textSize = 10.6f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.RIGHT
        })
        if (caseDisplayId.isNotBlank()) {
            canvas.drawText(caseDisplayId, A4_WIDTH - MARGIN_X - 12f, y + 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CRIMSON; textSize = 8.6f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD); textAlign = Paint.Align.RIGHT
            })
        }

        return y + boxH + 18f
    }

    private fun buildLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .setIncludePad(false)
            .build()

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share or Save ${file.name}")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
