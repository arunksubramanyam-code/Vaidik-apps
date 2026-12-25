package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.astrology.JanmaPatrikaData
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pixel-perfect single-page A4 portrait (210mm x 297mm) traditional Kannada Janma Patrika renderer.
 * Draws via Android HarfBuzz Canvas + StaticLayout with bundled Noto Serif Kannada and
 * Noto Serif Devanagari fonts, then embeds the high-DPI page into a single-page PdfDocument
 * so every Kannada ligature (ottakshara), ornamental border, Om emblem, and South Indian chart
 * renders identically across all PDF viewers without broken Unicode shaping.
 */
object JanmaPatrikaPdfRenderer {

    // Logical A4 coordinate grid (1000 x 1414.2 -> exact 210:297 ratio)
    private const val LOGICAL_W = 1000f
    private const val LOGICAL_H = 1414.2857f
    private const val PDF_PAGE_W = 595 // A4 width in pt (72 dpi)
    private const val PDF_PAGE_H = 842 // A4 height in pt (72 dpi)

    // South Indian chart cell positions: (row, col) -> Rashi number (1..12)
    private val SOUTH_INDIAN_CELLS = listOf(
        Triple(0, 0, 12), Triple(0, 1, 1), Triple(0, 2, 2), Triple(0, 3, 3),
        Triple(1, 0, 11),                                     Triple(1, 3, 4),
        Triple(2, 0, 10),                                     Triple(2, 3, 5),
        Triple(3, 0, 9),  Triple(3, 1, 8), Triple(3, 2, 7), Triple(3, 3, 6)
    )

    private data class MarkedRange(val start: Int, val end: Int)

    fun renderBitmap(
        context: Context,
        data: JanmaPatrikaData,
        useParchment: Boolean,
        targetWidthPx: Int = 1200
    ): Bitmap {
        val scale = targetWidthPx / LOGICAL_W
        val targetHeightPx = (LOGICAL_H * scale).toInt()
        val bitmap = Bitmap.createBitmap(targetWidthPx, targetHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        drawPatrikaPage(context, canvas, data, useParchment)
        return bitmap
    }

    fun exportAndSavePdf(
        context: Context,
        data: JanmaPatrikaData,
        useParchment: Boolean,
        shareAfterSave: Boolean = true
    ): Result<String> = runCatching {
        // High-DPI (approx 216 DPI / scale 3 relative to 595pt) for razor-sharp print quality
        val highDpiBitmap = renderBitmap(context, data, useParchment, targetWidthPx = 1785)
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PDF_PAGE_W, PDF_PAGE_H, 1).create()
        val page = document.startPage(pageInfo)
        val destRect = Rect(0, 0, PDF_PAGE_W, PDF_PAGE_H)
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        page.canvas.drawBitmap(highDpiBitmap, null, destRect, imgPaint)
        document.finishPage(page)

        val fileName = data.safePdfFileName()
        var savedLabel = fileName

        // Always write to app cache for reliable FileProvider sharing
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val cacheFile = File(reportsDir, fileName)
        FileOutputStream(cacheFile).use { out -> document.writeTo(out) }

        // Save directly into device Downloads folder on Android 10+ (zero permissions required)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Arunodaya")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        cacheFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    savedLabel = "Downloads/Arunodaya/$fileName"
                }
            }
        }

        document.close()
        highDpiBitmap.recycle()

        if (shareAfterSave) {
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, "Janma Patrika — ${data.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "Save or Share $fileName").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
        savedLabel
    }

    private fun drawPatrikaPage(
        context: Context,
        canvas: Canvas,
        data: JanmaPatrikaData,
        useParchment: Boolean
    ) {
        val knTypeface = ResourcesCompat.getFont(context, R.font.noto_serif_kannada) ?: Typeface.SERIF
        val knBold = Typeface.create(knTypeface, Typeface.BOLD)
        val devTypeface = ResourcesCompat.getFont(context, R.font.noto_serif_devanagari) ?: Typeface.SERIF
        val enSerif = ResourcesCompat.getFont(context, R.font.noto_serif) ?: Typeface.SERIF

        // Palette matching attached traditional print sample (deep indigo-slate / antique parchment)
        val bgColor = if (useParchment) Color.parseColor("#FAF6EE") else Color.parseColor("#FFFFFF")
        val borderColor = Color.parseColor("#2B3452")
        val borderAccent = Color.parseColor("#546082")
        val inkColor = Color.parseColor("#1A1F2E")
        val valueColor = Color.parseColor("#111728")
        val mutedColor = Color.parseColor("#4D566E")
        val dottedColor = Color.parseColor("#5A647E")

        // 1. Background
        canvas.drawColor(bgColor)

        // 2. Ornamental Floral Border (matching attached image)
        drawOrnamentalBorder(canvas, borderColor, borderAccent)

        val contentLeft = 82f
        val contentRight = LOGICAL_W - 82f
        val contentW = contentRight - contentLeft
        val centerX = LOGICAL_W / 2f

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knTypeface
            textSize = 18.5f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dottedColor
            style = Paint.Style.STROKE
            strokeWidth = 1.15f
            pathEffect = DashPathEffect(floatArrayOf(2.4f, 3.2f), 0f)
        }

        // 3. Top Center: ॥ ಶ್ರೀಃ ॥
        val shreePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knBold
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("॥ ಶ್ರೀಃ ॥", centerX, 114f, shreePaint)

        // 4. Circular Sunburst Om (ॐ) Emblem
        drawSunburstOmEmblem(canvas, centerX, 168f, 38f, borderColor, bgColor, devTypeface)

        // 5. Header Left & Right Metadata with dotted underlines
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knTypeface
            textSize = 17f
        }
        val metaValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColor
            typeface = knBold
            textSize = 16.5f
        }
        drawDottedMetaField(canvas, contentLeft, 146f, 345f, "ಜನ್ಮ ನಾಮ :", data.name, metaPaint, metaValuePaint, dotPaint)
        drawDottedMetaField(canvas, contentLeft, 184f, 345f, "ಜನ್ಮ ನಕ್ಷತ್ರ :", data.janmaNakshatraKn, metaPaint, metaValuePaint, dotPaint)

        val rightColX = centerX + 74f
        val rightColRight = contentRight
        drawDottedMetaField(canvas, rightColX, 146f, rightColRight, "ಜನ್ಮ ಸ್ಥಳ :", data.birthPlace, metaPaint, metaValuePaint, dotPaint)
        drawDottedMetaField(canvas, rightColX, 184f, rightColRight, "ಜನನ ತಾ. :", data.dobAndTimeDisplay, metaPaint, metaValuePaint, dotPaint)

        // 6. Main Title: ಜನ್ಮ ಪತ್ರಿಕಾ
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            typeface = knBold
            textSize = 33f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ಜನ್ಮ ಪತ್ರಿಕಾ", centerX, 240f, titlePaint)

        // 7. Shloka
        val shlokaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knTypeface
            textSize = 15.2f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "ಜನನೀ ಜನ್ಮ ಸೌಖ್ಯಾನಾಂ ವರ್ಧನೀ ಕುಲಸಂಪದಾಂ । ಪದವೀ ಪೂರ್ವ ಪುಣ್ಯಾನಾಂ ಲಿಖ್ಯತೇ ಜನ್ಮ ಪತ್ರಿಕಾ ॥",
            centerX, 270f, shlokaPaint
        )

        // 8. Panchanga & Birth Details Continuous Paragraph with Dotted Underlines
        val ayanaDisplay = when {
            data.ayanaKn.contains("ಉತ್ತರ") -> "ಉತ್ತರಾ"
            data.ayanaKn.contains("ದಕ್ಷಿಣ") -> "ದಕ್ಷಿಣಾ"
            else -> data.ayanaKn
        }

        val paraBuilder = SpannableStringBuilder()
        val markedRanges = mutableListOf<MarkedRange>()
        fun addText(s: String) {
            paraBuilder.append(s)
        }
        fun addVal(s: String) {
            val start = paraBuilder.length
            paraBuilder.append(" $s ")
            val end = paraBuilder.length
            paraBuilder.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            paraBuilder.setSpan(ForegroundColorSpan(valueColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            markedRanges.add(MarkedRange(start, end))
        }

        addText("ಸ್ವಸ್ತಿಶ್ರೀ ವಿಜಯಾಭ್ಯುದಯ ಶಾಲಿವಾಹನ ಶಕಾಬ್ದಾಃ")
        addVal(data.shakaYear.toString())
        addText("ಶ್ರೀ")
        addVal(data.samvatsaraKn)
        addText("ನಾಮ ಸಂವತ್ಸರದ")
        addVal(ayanaDisplay)
        addText("ಯನೇ")
        addVal(data.rituKn)
        addText("ಋತೌ")
        addVal(data.masaKn)
        addText("ಮಾಸೇ")
        addVal(data.pakshaKn)
        addText("ಪಕ್ಷೇ")
        addVal(data.tithiKn)
        addText("ತಿಥೌ")
        addVal(data.vasaraKn)
        addText("ವಾಸರೇ ಘಟಿಕಾಃ")
        addVal(data.tithiEndGv.ghatiStr())
        addText("ವಿಘಟಿಕಾಃ")
        addVal(data.tithiEndGv.vighatiStr())
        addText("ನಕ್ಷತ್ರ ಘಟಿಕಾಃ")
        addVal(data.nakEndGv.ghatiStr())
        addText("ವಿಘಟಿಕಾಃ")
        addVal(data.nakEndGv.vighatiStr())
        addText("ಯೋಗ ಘಟಿಕಾಃ")
        addVal(data.yogaEndGv.ghatiStr())
        addText("ವಿಘಟಿಕಾಃ")
        addVal(data.yogaEndGv.vighatiStr())
        addText("ಕರಣ ಘಟಿಕಾಃ")
        addVal(data.karanaEndGv.ghatiStr())
        addText("ವಿಘಟಿಕಾಃ")
        addVal(data.karanaEndGv.vighatiStr())
        addText("ಅಹಃ ಪ್ರಮಾಣ ಘಟಿಕಾಃ")
        addVal(data.ahahPramanaGv.format())
        addText("ಭುಕ್ತ ಘಟಿಕಾಃ")
        addVal(data.bhuktaGv.format())
        addText("ಈ ಶುಭ ದಿವಸ ಸೂರ್ಯೋದಯಾದಿ ಜನನ ಕಾಲ ಘಟಿಕಾಃ")
        addVal(data.birthFromSunriseGv.ghatiStr())
        addText("ವಿಘಟಿಕಾಃ")
        addVal(data.birthFromSunriseGv.vighatiStr())
        addText("ಲಗ್ನೇ")
        addVal(data.lagnaKn)
        addText("ಹೋರಾಯಾಂ")
        addVal(data.horaKn)
        addText("ದ್ರೇಕ್ಕಾಣೇ")
        addVal(data.drekkanaKn)
        addText("ನವಾಂಶೇ")
        addVal(data.navamshaKn)
        addText("ದ್ವಾದಶಾಂಶೇ")
        addVal(data.dwadashamshaKn)
        addText("ತ್ರಿಂಶಾಂಶೇ")
        addVal(data.trimshamshaKn)
        addText("ನಕ್ಷತ್ರೇ")
        addVal(data.janmaNakshatraKn)
        addText("ಚರಣೇ")
        addVal(data.janmaPada.toString())
        addText("ರಾಶೌ")
        addVal(data.janmaRashiKn)
        addText("ಮ॥ ರಾ॥ ಶ್ರೀ")
        addVal(data.fatherName)
        if (data.gotra.isNotBlank()) {
            addVal(data.gotra)
            addText("ಗೋತ್ರ")
        }
        addText("ಧರ್ಮಪತ್ನಿ ಚಿ॥ ಸೌ॥")
        addVal(data.motherName)
        addText("ಗರ್ಭಸುಧಾಂಬುಧಿಯಲ್ಲಿ")
        addVal(data.childGenderAndNameKn)
        addText("ಜನನ.")

        val paraPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knTypeface
            textSize = 18.2f
        }
        val paraLayout = StaticLayout.Builder.obtain(
            paraBuilder, 0, paraBuilder.length, paraPaint, contentW.toInt()
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(10f, 1.32f)
            .setIncludePad(false)
            .build()

        val paraTop = 294f
        canvas.save()
        canvas.translate(contentLeft, paraTop)
        drawDottedUnderlinesForRanges(canvas, paraLayout, markedRanges, dotPaint)
        paraLayout.draw(canvas)
        canvas.restore()

        var y = paraTop + paraLayout.height + 26f

        // 9. Planetary Positions Table Heading: ತತ್ಕಾಲ ಗ್ರಹ ಸಂಪತ್ತಿಃ
        val subHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            typeface = knBold
            textSize = 23f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ತತ್ಕಾಲ ಗ್ರಹ ಸಂಪತ್ತಿಃ", centerX, y, subHeadingPaint)
        y += 18f

        // 10. 3-Row x 10-Column Bordered Table
        val tableH = 122f
        val rowH = tableH / 3f
        val labelColW = 92f
        val planetColW = (contentW - labelColW) / 9f

        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knTypeface
            textSize = 16.5f
            textAlign = Paint.Align.CENTER
        }
        val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            typeface = knBold
            textSize = 17f
            textAlign = Paint.Align.CENTER
        }

        // Outer rect + inner grid lines
        canvas.drawRect(contentLeft, y, contentRight, y + tableH, linePaint)
        canvas.drawLine(contentLeft, y + rowH, contentRight, y + rowH, linePaint)
        canvas.drawLine(contentLeft, y + rowH * 2, contentRight, y + rowH * 2, linePaint)
        canvas.drawLine(contentLeft + labelColW, y, contentLeft + labelColW, y + tableH, linePaint)
        for (i in 1..8) {
            val cx = contentLeft + labelColW + planetColW * i
            canvas.drawLine(cx, y, cx, y + tableH, linePaint)
        }

        // Row labels
        val rLabelX = contentLeft + labelColW / 2f
        canvas.drawText("ನಕ್ಷತ್ರ", rLabelX, y + rowH * 0.65f, cellBoldPaint)
        canvas.drawText("ಪಾದ", rLabelX, y + rowH * 1.65f, cellBoldPaint)
        canvas.drawText("ಗ್ರಹ", rLabelX, y + rowH * 2.65f, cellBoldPaint)

        // 9 Planet columns
        data.planetRows.forEachIndexed { idx, row ->
            val colCx = contentLeft + labelColW + planetColW * (idx + 0.5f)
            canvas.drawText(row.nakshatraKnShort, colCx, y + rowH * 0.65f, cellPaint)
            canvas.drawText(row.pada.toString(), colCx, y + rowH * 1.65f, cellBoldPaint)
            canvas.drawText(row.kannadaHeader, colCx, y + rowH * 2.65f, cellBoldPaint)
        }

        y += tableH + 24f

        // 11. Side-by-Side South Indian Charts (4x4 square grids)
        val chartGap = 32f
        val chartSize = (contentW - chartGap) / 2f
        drawSouthIndianChart(
            canvas = canvas,
            left = contentLeft,
            top = y,
            size = chartSize,
            centerTitle = "ರಾಶಿ ಕುಂಡಲಿ",
            occupancy = data.rashiChartOccupancy,
            linePaint = linePaint,
            knBold = knBold,
            borderColor = borderColor,
            inkColor = valueColor
        )
        drawSouthIndianChart(
            canvas = canvas,
            left = contentLeft + chartSize + chartGap,
            top = y,
            size = chartSize,
            centerTitle = "ಅಂಶ ಕುಂಡಲಿ",
            occupancy = data.navamshaChartOccupancy,
            linePaint = linePaint,
            knBold = knBold,
            borderColor = borderColor,
            inkColor = valueColor
        )

        y += chartSize + 36f

        // 12. Dasha Balance & Closing Section
        val dashaMarks1 = mutableListOf<MarkedRange>()
        val dashaLine1 = SpannableStringBuilder().also { b ->
            b.append("ಜನ್ಮ ನಕ್ಷತ್ರಾದ್ಯಂತ ಘಟಿಕಾಃ ")
            val s1 = b.length
            b.append(" ${data.totalNakGv.format()} ")
            val e1 = b.length
            b.setSpan(StyleSpan(Typeface.BOLD), s1, e1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            dashaMarks1.add(MarkedRange(s1, e1))
            b.append("    ಗತ ಘಟಿಕಾಃ ")
            val s2 = b.length
            b.append(" ${data.elapsedNakGv.format()} ")
            val e2 = b.length
            b.setSpan(StyleSpan(Typeface.BOLD), s2, e2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            dashaMarks1.add(MarkedRange(s2, e2))
        }
        drawMarkedSingleBlock(canvas, contentLeft, y, contentW, dashaLine1, dashaMarks1, paraPaint, dotPaint)
        y += 40f

        val dashaLine2 = SpannableStringBuilder()
        val dashaMarks2 = mutableListOf<MarkedRange>()
        dashaLine2.append("ಜನನ ಕಾಲೇ ಉದುದಶಾರಿತ್ಯಾ")
        var ds = dashaLine2.length
        dashaLine2.append(" ${data.birthMahadashaLordKn} ")
        dashaLine2.setSpan(StyleSpan(Typeface.BOLD), ds, dashaLine2.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        dashaMarks2.add(MarkedRange(ds, dashaLine2.length))
        dashaLine2.append("ಮಹಾದಶಾಯಾಂ ಗತವರ್ಷಾಃ")
        ds = dashaLine2.length
        dashaLine2.append(" ${data.elapsedDashaYmd.format()} ")
        dashaLine2.setSpan(StyleSpan(Typeface.BOLD), ds, dashaLine2.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        dashaMarks2.add(MarkedRange(ds, dashaLine2.length))
        dashaLine2.append("ಏಷ್ಯವರ್ಷಾಃ")
        ds = dashaLine2.length
        dashaLine2.append(" ${data.balanceDashaYmd.format()} ")
        dashaLine2.setSpan(StyleSpan(Typeface.BOLD), ds, dashaLine2.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        dashaMarks2.add(MarkedRange(ds, dashaLine2.length))

        val dashaLayout2 = StaticLayout.Builder.obtain(
            dashaLine2, 0, dashaLine2.length, paraPaint, contentW.toInt()
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(8f, 1.3f)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(contentLeft, y)
        drawDottedUnderlinesForRanges(canvas, dashaLayout2, dashaMarks2, dotPaint)
        dashaLayout2.draw(canvas)
        canvas.restore()
        y += dashaLayout2.height + 28f

        // Centered Closing: ॥ ಶ್ರೀರಸ್ತು ॥
        val closingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            typeface = knBold
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        val closingY = y.coerceAtMost(LOGICAL_H - 122f)
        canvas.drawText("॥ ಶ್ರೀರಸ್ತು ॥", centerX, closingY, closingPaint)

        // Footer inside bottom margin (subtle Arunodaya App branding replacing old printed address)
        val footerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderAccent
            strokeWidth = 0.9f
        }
        canvas.drawLine(contentLeft + 80f, LOGICAL_H - 68f, contentRight - 80f, LOGICAL_H - 68f, footerLinePaint)
        val footerBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            typeface = Typeface.create(enSerif, Typeface.BOLD)
            textSize = 14f
            textAlign = Paint.Align.CENTER
        }
        val footerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            typeface = enSerif
            textSize = 11.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Arunodaya App  ·  Vedic Matchmaking & Muhurtha Suite", centerX, LOGICAL_H - 46f, footerBrandPaint)
        canvas.drawText("Calculated via High-Precision VSOP87D / ELP-2000 / Lahiri & KP Ephemeris", centerX, LOGICAL_H - 28f, footerSubPaint)

        // Suppress unused parameter lint cleanly
        textPaint.color = inkColor
    }

    private fun drawMarkedSingleBlock(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        text: SpannableStringBuilder,
        ranges: List<MarkedRange>,
        paint: TextPaint,
        dotPaint: Paint
    ) {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(left, top)
        drawDottedUnderlinesForRanges(canvas, layout, ranges, dotPaint)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawDottedUnderlinesForRanges(
        canvas: Canvas,
        layout: StaticLayout,
        ranges: List<MarkedRange>,
        dotPaint: Paint
    ) {
        for (range in ranges) {
            val startLine = layout.getLineForOffset(range.start.coerceIn(0, layout.text.length))
            val endLine = layout.getLineForOffset((range.end - 1).coerceIn(0, layout.text.length))
            for (line in startLine..endLine) {
                val segStart = if (line == startLine) range.start else layout.getLineStart(line)
                val segEnd = if (line == endLine) range.end else layout.getLineEnd(line)
                val x1 = layout.getPrimaryHorizontal(segStart.coerceIn(0, layout.text.length))
                val x2 = layout.getPrimaryHorizontal(segEnd.coerceIn(0, layout.text.length))
                val startX = minOf(x1, x2)
                val endX = maxOf(x1, x2)
                val baseY = layout.getLineBaseline(line) + 5.5f
                if (endX > startX + 2f) {
                    canvas.drawLine(startX, baseY, endX, baseY, dotPaint)
                }
            }
        }
    }

    private fun drawDottedMetaField(
        canvas: Canvas,
        left: Float,
        baselineY: Float,
        right: Float,
        label: String,
        value: String,
        labelPaint: TextPaint,
        valuePaint: TextPaint,
        dotPaint: Paint
    ) {
        canvas.drawText(label, left, baselineY, labelPaint)
        val labelW = labelPaint.measureText(label)
        val valStartX = left + labelW + 8f
        canvas.drawLine(valStartX, baselineY + 5f, right, baselineY + 5f, dotPaint)
        val maxValW = (right - valStartX - 6f).coerceAtLeast(10f)
        val clipped = android.text.TextUtils.ellipsize(value, valuePaint, maxValW, android.text.TextUtils.TruncateAt.END).toString()
        canvas.drawText(clipped, valStartX + 4f, baselineY, valuePaint)
    }

    private fun drawSouthIndianChart(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        centerTitle: String,
        occupancy: Map<Int, List<String>>,
        linePaint: Paint,
        knBold: Typeface,
        borderColor: Int,
        inkColor: Int
    ) {
        val cell = size / 4f
        canvas.drawRect(left, top, left + size, top + size, linePaint)

        // Internal grid lines skipping the center 2x2 merged box
        for (i in 1..3) {
            val x = left + cell * i
            if (i == 2) {
                canvas.drawLine(x, top, x, top + cell, linePaint)
                canvas.drawLine(x, top + cell * 3, x, top + size, linePaint)
            } else {
                canvas.drawLine(x, top, x, top + size, linePaint)
            }
            val y = top + cell * i
            if (i == 2) {
                canvas.drawLine(left, y, left + cell, y, linePaint)
                canvas.drawLine(left + cell * 3, y, left + size, y, linePaint)
            } else {
                canvas.drawLine(left, y, left + size, y, linePaint)
            }
        }

        // Center 2x2 title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            typeface = knBold
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(centerTitle, left + size / 2f, top + size / 2f + 8f, titlePaint)

        // Populate each sign square with Kannada symbols
        val symPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knBold
            textSize = 18f
        }
        SOUTH_INDIAN_CELLS.forEach { (row, col, rashiNum) ->
            val planets = occupancy[rashiNum].orEmpty()
            if (planets.isNotEmpty()) {
                val cellText = planets.joinToString(" ")
                val cx = left + col * cell + 6f
                val cy = top + row * cell
                val layout = StaticLayout.Builder.obtain(
                    cellText, 0, cellText.length, symPaint, (cell - 12f).toInt().coerceAtLeast(20)
                )
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(2f, 1.05f)
                    .setIncludePad(false)
                    .build()
                val textY = cy + (cell - layout.height) / 2f
                canvas.save()
                canvas.translate(cx, textY)
                layout.draw(canvas)
                canvas.restore()
            }
        }
    }

    private fun drawSunburstOmEmblem(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        color: Int,
        bgColor: Int,
        devTypeface: Typeface
    ) {
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 1.6f
        }
        val numRays = 28
        for (i in 0 until numRays) {
            val angle = i * (2.0 * PI / numRays)
            val innerR = radius * 0.66f
            val outerR = if (i % 2 == 0) radius * 1.08f else radius * 0.88f
            canvas.drawLine(
                cx + (innerR * cos(angle)).toFloat(),
                cy + (innerR * sin(angle)).toFloat(),
                cx + (outerR * cos(angle)).toFloat(),
                cy + (outerR * sin(angle)).toFloat(),
                rayPaint
            )
        }
        val circleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius * 0.66f, circleFill)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = bgColor
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        canvas.drawCircle(cx, cy, radius * 0.56f, ringPaint)

        val omPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = bgColor
            typeface = Typeface.create(devTypeface, Typeface.BOLD)
            textSize = 31f
            textAlign = Paint.Align.CENTER
        }
        val fm = omPaint.fontMetrics
        val baseline = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText("ॐ", cx, baseline, omPaint)
    }

    private fun drawOrnamentalBorder(canvas: Canvas, primaryColor: Int, accentColor: Int) {
        val outer = 34f
        val inner = 62f
        val outerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
        }
        val innerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRect(outer, outer, LOGICAL_W - outer, LOGICAL_H - outer, outerFrame)
        canvas.drawRect(inner, inner, LOGICAL_W - inner, LOGICAL_H - inner, innerFrame)

        // Traditional repeating 4-petal lotus motif band around all 4 edges
        val motifFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.FILL
        }
        val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        val bandMid = (outer + inner) / 2f

        fun drawLotusMotif(mx: Float, my: Float) {
            val r = 6.2f
            val path = Path().apply {
                moveTo(mx, my - r)
                quadTo(mx + r * 0.45f, my - r * 0.45f, mx + r, my)
                quadTo(mx + r * 0.45f, my + r * 0.45f, mx, my + r)
                quadTo(mx - r * 0.45f, my + r * 0.45f, mx - r, my)
                quadTo(mx - r * 0.45f, my - r * 0.45f, mx, my - r)
                close()
            }
            canvas.drawPath(path, motifFill)
            canvas.drawCircle(mx, my, 1.8f, dotFill)
        }

        val step = 28f
        // Top & Bottom bands
        var x = inner + 14f
        while (x <= LOGICAL_W - inner - 14f) {
            drawLotusMotif(x, bandMid)
            drawLotusMotif(x, LOGICAL_H - bandMid)
            if (x + step / 2f <= LOGICAL_W - inner - 14f) {
                canvas.drawCircle(x + step / 2f, bandMid, 2.1f, dotFill)
                canvas.drawCircle(x + step / 2f, LOGICAL_H - bandMid, 2.1f, dotFill)
            }
            x += step
        }
        // Left & Right bands
        var y = inner + 14f
        while (y <= LOGICAL_H - inner - 14f) {
            drawLotusMotif(bandMid, y)
            drawLotusMotif(LOGICAL_W - bandMid, y)
            if (y + step / 2f <= LOGICAL_H - inner - 14f) {
                canvas.drawCircle(bandMid, y + step / 2f, 2.1f, dotFill)
                canvas.drawCircle(LOGICAL_W - bandMid, y + step / 2f, 2.1f, dotFill)
            }
            y += step
        }
        // Four corner rosettes
        listOf(
            bandMid to bandMid,
            (LOGICAL_W - bandMid) to bandMid,
            bandMid to (LOGICAL_H - bandMid),
            (LOGICAL_W - bandMid) to (LOGICAL_H - bandMid)
        ).forEach { (cx, cy) ->
            canvas.drawCircle(cx, cy, 9.5f, motifFill)
            canvas.drawCircle(cx, cy, 4.2f, dotFill)
        }
    }
}
