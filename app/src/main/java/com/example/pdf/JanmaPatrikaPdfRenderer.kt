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
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.astrology.ChartPlanetEntry
import com.example.astrology.JanmaPatrikaData
import com.example.astrology.JyotishaLocalizer
import com.example.astrology.PatrikaLanguage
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

    // Logical A4 coordinate grid (1000 x 1414.2857 -> exact 210:297 ratio, uniformly scaled inside 190mm x 277mm)
    private const val LOGICAL_W = 1000f
    private const val LOGICAL_H = 1414.2857f
    private const val PDF_PAGE_W = 595 // A4 width in pt (210mm at 72 dpi)
    private const val PDF_PAGE_H = 842 // A4 height in pt (297mm at 72 dpi)
    private const val PRINT_MARGIN_MM = 10f
    private const val PRINT_MARGIN_PT = PRINT_MARGIN_MM / 25.4f * 72f // ~28.35pt -> 190mm x 277mm printable area

    // South Indian chart cell positions: (row, col) -> Rashi number (1..12)
    private val SOUTH_INDIAN_CELLS = listOf(
        Triple(0, 0, 12), Triple(0, 1, 1), Triple(0, 2, 2), Triple(0, 3, 3),
        Triple(1, 0, 11),                                     Triple(1, 3, 4),
        Triple(2, 0, 10),                                     Triple(2, 3, 5),
        Triple(3, 0, 9),  Triple(3, 1, 8), Triple(3, 2, 7), Triple(3, 3, 6)
    )

    private data class MarkedRange(val start: Int, val end: Int)
    private data class DashaLabels(
        val totalNak: String,
        val elapsedNak: String,
        val ududasha: String,
        val elapsedY: String,
        val balanceY: String
    )

    fun renderBitmap(
        context: Context,
        data: JanmaPatrikaData,
        useParchment: Boolean,
        targetWidthPx: Int = 1200,
        language: PatrikaLanguage = PatrikaLanguage.KN
    ): Bitmap {
        val scale = targetWidthPx / LOGICAL_W
        val targetHeightPx = (LOGICAL_H * scale).toInt()
        val bitmap = Bitmap.createBitmap(targetWidthPx, targetHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        drawPatrikaPage(context, canvas, data, useParchment, language)
        return bitmap
    }

    fun exportAndSavePdf(
        context: Context,
        data: JanmaPatrikaData,
        useParchment: Boolean,
        shareAfterSave: Boolean = true,
        language: PatrikaLanguage = PatrikaLanguage.KN
    ): Result<String> = runCatching {
        // High-DPI (approx 216 DPI / scale 3 relative to 595pt) for razor-sharp print quality
        val highDpiBitmap = renderBitmap(context, data, useParchment, targetWidthPx = 1785, language = language)
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PDF_PAGE_W, PDF_PAGE_H, 1).create()
        val page = document.startPage(pageInfo)
        val pageCanvas = page.canvas
        val outerBgColor = if (useParchment) Color.parseColor("#FAF6EE") else Color.parseColor("#FFFFFF")
        pageCanvas.drawColor(outerBgColor)

        // Safe physical printer margins: 10mm on all four sides (190mm x 277mm printable box)
        val printableW = PDF_PAGE_W - (2f * PRINT_MARGIN_PT)
        val printableH = PDF_PAGE_H - (2f * PRINT_MARGIN_PT)
        val scale = minOf(
            printableW / highDpiBitmap.width.toFloat(),
            printableH / highDpiBitmap.height.toFloat()
        )
        val drawW = highDpiBitmap.width * scale
        val drawH = highDpiBitmap.height * scale
        val destLeft = (PDF_PAGE_W - drawW) / 2f
        val destTop = (PDF_PAGE_H - drawH) / 2f
        val destRect = RectF(destLeft, destTop, destLeft + drawW, destTop + drawH)
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        pageCanvas.drawBitmap(highDpiBitmap, null, destRect, imgPaint)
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
        useParchment: Boolean,
        language: PatrikaLanguage
    ) {
        val enSerif = ResourcesCompat.getFont(context, R.font.noto_serif) ?: Typeface.SERIF
        val devSerif = ResourcesCompat.getFont(context, R.font.noto_serif_devanagari) ?: Typeface.SERIF
        val scriptTypeface = when (language) {
            PatrikaLanguage.EN -> enSerif
            PatrikaLanguage.KN -> ResourcesCompat.getFont(context, R.font.noto_serif_kannada) ?: Typeface.SERIF
            PatrikaLanguage.HI -> ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: devSerif
            PatrikaLanguage.TE -> ResourcesCompat.getFont(context, R.font.noto_serif_telugu) ?: Typeface.SERIF
            PatrikaLanguage.TA -> ResourcesCompat.getFont(context, R.font.noto_serif_tamil) ?: Typeface.SERIF
            PatrikaLanguage.SA -> devSerif
        }
        val knTypeface = scriptTypeface
        val knBold = Typeface.create(scriptTypeface, Typeface.BOLD)
        val devTypeface = devSerif
        val labels = JyotishaLocalizer.patrikaLabels(language)
        val markers = JyotishaLocalizer.markersFor(language)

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

        val contentLeft = 62f
        val contentRight = LOGICAL_W - 62f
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
            textSize = 18.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(labels.topShree, centerX, 86f, shreePaint)

        // 4. Circular Sunburst Om (ॐ) Emblem
        drawSunburstOmEmblem(canvas, centerX, 134f, 33f, borderColor, bgColor, devTypeface)

        // 5. Header Left & Right Metadata with dotted underlines
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knTypeface
            textSize = 15.2f
        }
        val metaValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColor
            typeface = knBold
            textSize = 15f
        }
        val locJanmaNak = JyotishaLocalizer.nakshatraByKn(data.janmaNakshatraKn, language)
        drawDottedMetaField(canvas, contentLeft, 118f, centerX - 66f, labels.lblName, data.name, metaPaint, metaValuePaint, dotPaint)
        drawDottedMetaField(canvas, contentLeft, 152f, centerX - 66f, labels.lblNak, locJanmaNak, metaPaint, metaValuePaint, dotPaint)

        val rightColX = centerX + 66f
        val rightColRight = contentRight
        drawDottedMetaField(canvas, rightColX, 118f, rightColRight, labels.lblPlace, data.birthPlace, metaPaint, metaValuePaint, dotPaint)
        drawDottedMetaField(canvas, rightColX, 152f, rightColRight, labels.lblDob, data.dobAndTimeDisplay, metaPaint, metaValuePaint, dotPaint)

        // 6. Main Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            typeface = knBold
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(labels.title, centerX, 200f, titlePaint)

        // 7. Shloka
        val shlokaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knTypeface
            textSize = 13.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(labels.shloka, centerX, 224f, shlokaPaint)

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

        val locSamvatsara = JyotishaLocalizer.samvatsara(data, language)
        val isUttara = data.ayanaKn.contains("ಉತ್ತರ")
        val locAyana = JyotishaLocalizer.ayana(isUttara, true, language)
        val locRitu = JyotishaLocalizer.rituByKn(data.rituKn, language)
        val locMasa = JyotishaLocalizer.masaByKn(data.masaKn, language)
        val locPaksha = JyotishaLocalizer.paksha(data.pakshaKn.contains("ಶುಕ್ಲ"), language)
        val locTithi = JyotishaLocalizer.tithiByKn(data.tithiKn, language)
        val locVasara = JyotishaLocalizer.varaByKn(data.vasaraKn, language)
        val locLagna = JyotishaLocalizer.rashiByKn(data.lagnaKn, language)
        val locHora = JyotishaLocalizer.planetByKn(data.horaKn, language)
        val locDrekkana = JyotishaLocalizer.rashiByKn(data.drekkanaKn, language)
        val locNavamsha = JyotishaLocalizer.rashiByKn(data.navamshaKn, language)
        val locDwadashamsha = JyotishaLocalizer.rashiByKn(data.dwadashamshaKn, language)
        val locTrimshamsha = JyotishaLocalizer.planetByKn(data.trimshamshaKn, language)
        val locRashi = JyotishaLocalizer.rashiByKn(data.janmaRashiKn, language)
        val locChild = JyotishaLocalizer.childDisplay(data.name, data.gender, language)

        when (language) {
            PatrikaLanguage.HI -> {
                addText("स्वस्तिश्री विजयाभ्युदय शालिवाहन शकाब्दाः"); addVal(data.shakaYear.toString())
                addText("श्री"); addVal(locSamvatsara); addText("नाम संवत्सर"); addVal(locAyana)
                addVal(locRitu); addText("ऋतौ"); addVal(locMasa); addText("मासे"); addVal(locPaksha); addText("पक्षे")
                addVal(locTithi); addText("तिथौ"); addVal(locVasara); addText("वासरे घटिकाः"); addVal(data.tithiEndGv.ghatiStr())
                addText("विघटिकाः"); addVal(data.tithiEndGv.vighatiStr()); addText("नक्षत्र घटिकाः"); addVal(data.nakEndGv.ghatiStr())
                addText("विघटिकाः"); addVal(data.nakEndGv.vighatiStr()); addText("योग घटिकाः"); addVal(data.yogaEndGv.ghatiStr())
                addText("विघटिकाः"); addVal(data.yogaEndGv.vighatiStr()); addText("करण घटिकाः"); addVal(data.karanaEndGv.ghatiStr())
                addText("विघटिकाः"); addVal(data.karanaEndGv.vighatiStr()); addText("अहः प्रमाण"); addVal(data.ahahPramanaGv.format())
                addText("भुक्त घटिकाः"); addVal(data.bhuktaGv.format()); addText("सूर्योदयादि जन्म घटिकाः"); addVal(data.birthFromSunriseGv.ghatiStr())
                addText("विघटिकाः"); addVal(data.birthFromSunriseGv.vighatiStr())
                addText("लग्ने"); addVal(locLagna)
                addVal(locHora); addText("होरायां")
                addVal(locDrekkana); addText("द्रेक्काणे")
                addVal(locNavamsha); addText("नवांशे")
                addVal(locDwadashamsha); addText("द्वादशांशे")
                addVal(locTrimshamsha); addText("त्रिंशांशे")
                addVal(locJanmaNak); addText("नक्षत्रे"); addVal(data.janmaPada.toString()); addText("चरणे"); addVal(locRashi); addText("राशौ श्री")
                addVal(data.fatherName)
                if (data.gotra.isNotBlank()) { addVal(data.gotra); addText("गोत्र") }
                addText("धर्मपत्नी श्रीमती"); addVal(data.motherName); addText("के गर्भ से"); addVal(locChild); addText("का जन्म।")
            }
            PatrikaLanguage.TE -> {
                addText("స్వస్తిశ్రీ విజయాభ్యుదయ శాలివాహన శకాబ్దాః"); addVal(data.shakaYear.toString())
                addText("శ్రీ"); addVal(locSamvatsara); addText("నామ సంవత్సర"); addVal(locAyana)
                addVal(locRitu); addText("ఋతౌ"); addVal(locMasa); addText("మాసే"); addVal(locPaksha); addText("పక్షే")
                addVal(locTithi); addText("తిథౌ"); addVal(locVasara); addText("వాసరే ఘటికాః"); addVal(data.tithiEndGv.ghatiStr())
                addText("విఘటికాః"); addVal(data.tithiEndGv.vighatiStr()); addText("నక్షత్ర ఘటికాః"); addVal(data.nakEndGv.ghatiStr())
                addText("విఘటికాః"); addVal(data.nakEndGv.vighatiStr()); addText("యోగ ఘటికాః"); addVal(data.yogaEndGv.ghatiStr())
                addText("విఘటికాః"); addVal(data.yogaEndGv.vighatiStr()); addText("కరణ ఘటికాః"); addVal(data.karanaEndGv.ghatiStr())
                addText("విఘటికాః"); addVal(data.karanaEndGv.vighatiStr()); addText("అహః ప్రమాణ"); addVal(data.ahahPramanaGv.format())
                addText("భుక్త ఘటికాః"); addVal(data.bhuktaGv.format()); addText("సూర్యోదయాది జనన ఘటికాః"); addVal(data.birthFromSunriseGv.ghatiStr())
                addText("విఘటికాః"); addVal(data.birthFromSunriseGv.vighatiStr())
                addText("లగ్నే"); addVal(locLagna)
                addVal(locHora); addText("హోరాయాం")
                addVal(locDrekkana); addText("ద్రేక్కాణే")
                addVal(locNavamsha); addText("నవాంశే")
                addVal(locDwadashamsha); addText("ద్వాదశాంశే")
                addVal(locTrimshamsha); addText("త్రింశాంశే")
                addVal(locJanmaNak); addText("నక్షత్రే"); addVal(data.janmaPada.toString()); addText("చరణే"); addVal(locRashi); addText("రాశౌ శ్రీ")
                addVal(data.fatherName)
                if (data.gotra.isNotBlank()) { addVal(data.gotra); addText("గోత్రం") }
                addText("ధర్మపత్ని శ్రీమతి"); addVal(data.motherName); addText("గర్భసుధాంబుధియందు"); addVal(locChild); addText("జననం.")
            }
            PatrikaLanguage.TA -> {
                addText("ஸ்வஸ்திஸ்ரீ சாலிவாஹன சகாப்தம்"); addVal(data.shakaYear.toString())
                addText("ஸ்ரீ"); addVal(locSamvatsara); addText("நாம சம்வத்ஸரம்"); addVal(locAyana)
                addVal(locRitu); addText("ருது"); addVal(locMasa); addText("மாதம்"); addVal(locPaksha); addText("பக்ஷம்")
                addVal(locTithi); addText("திதி"); addVal(locVasara); addText("கிழமை கடிகை"); addVal(data.tithiEndGv.ghatiStr())
                addText("விகடிகை"); addVal(data.tithiEndGv.vighatiStr()); addText("நட்சத்திர கடிகை"); addVal(data.nakEndGv.ghatiStr())
                addText("விகடிகை"); addVal(data.nakEndGv.vighatiStr()); addText("யோக கடிகை"); addVal(data.yogaEndGv.ghatiStr())
                addText("விகடிகை"); addVal(data.yogaEndGv.vighatiStr()); addText("கரண கடிகை"); addVal(data.karanaEndGv.ghatiStr())
                addText("விகடிகை"); addVal(data.karanaEndGv.vighatiStr()); addText("அஹப் பிரமாணம்"); addVal(data.ahahPramanaGv.format())
                addText("புக்த கடிகை"); addVal(data.bhuktaGv.format()); addText("சூரியோதயம் முதல் ஜன்ம கடிகை"); addVal(data.birthFromSunriseGv.ghatiStr())
                addText("விகடிகை"); addVal(data.birthFromSunriseGv.vighatiStr())
                addText("லக்னம்"); addVal(locLagna)
                addVal(locHora); addText("ஹோரையில்")
                addVal(locDrekkana); addText("த்ரேக்காணத்தில்")
                addVal(locNavamsha); addText("நவாம்சத்தில்")
                addVal(locDwadashamsha); addText("த்வாதசாம்சத்தில்")
                addVal(locTrimshamsha); addText("த்ரிம்சாம்சத்தில்")
                addVal(locJanmaNak); addText("நட்சத்திரம்"); addVal(data.janmaPada.toString()); addText("பாதம்"); addVal(locRashi); addText("ராசியில் ஸ்ரீ")
                addVal(data.fatherName)
                if (data.gotra.isNotBlank()) { addVal(data.gotra); addText("கோத்திரம்") }
                addText("தர்மபத்தினி ஸ்ரீமதி"); addVal(data.motherName); addText("தம்பதியருக்கு"); addVal(locChild); addText("திருஅவதாரம்.")
            }
            PatrikaLanguage.SA -> {
                addText("स्वस्तिश्री विजयाभ्युदय शालिवाहन शकाब्दाः"); addVal(data.shakaYear.toString())
                addText("श्री"); addVal(locSamvatsara); addText("नाम संवत्सरे"); addVal(locAyana)
                addVal(locRitu); addText("ऋतौ"); addVal(locMasa); addText("मासे"); addVal(locPaksha); addText("पक्षे")
                addVal(locTithi); addText("तिथौ"); addVal(locVasara); addText("वासरे घटिकाः"); addVal(data.tithiEndGv.ghatiStr())
                addText("विघटिकाः"); addVal(data.tithiEndGv.vighatiStr()); addText("नक्षत्र घटिकाः"); addVal(data.nakEndGv.ghatiStr())
                addText("विघटिकाः"); addVal(data.nakEndGv.vighatiStr()); addText("योग घटिकाः"); addVal(data.yogaEndGv.ghatiStr())
                addText("विघटिकाः"); addVal(data.yogaEndGv.vighatiStr()); addText("करण घटिकाः"); addVal(data.karanaEndGv.ghatiStr())
                addText("विघटिकाः"); addVal(data.karanaEndGv.vighatiStr()); addText("अहः प्रमाण"); addVal(data.ahahPramanaGv.format())
                addText("भुक्त घटिकाः"); addVal(data.bhuktaGv.format()); addText("सूर्योदयादि जन्म घटिकाः"); addVal(data.birthFromSunriseGv.ghatiStr())
                addText("विघटिकाः"); addVal(data.birthFromSunriseGv.vighatiStr())
                addText("लग्ने"); addVal(locLagna)
                addVal(locHora); addText("होरायां")
                addVal(locDrekkana); addText("द्रेक्काणे")
                addVal(locNavamsha); addText("नवांशे")
                addVal(locDwadashamsha); addText("द्वादशांशे")
                addVal(locTrimshamsha); addText("त्रिंशांशे")
                addVal(locJanmaNak); addText("नक्षत्रे"); addVal(data.janmaPada.toString()); addText("चरणे"); addVal(locRashi); addText("राशौ श्री")
                addVal(data.fatherName)
                if (data.gotra.isNotBlank()) { addVal(data.gotra); addText("गोत्रस्य") }
                addText("धर्मपत्नी श्रीमती"); addVal(data.motherName); addText("गर्भसुधाम्बुधौ"); addVal(locChild); addText("जननम्।")
            }
            PatrikaLanguage.EN -> {
                addText("Swastishree Shalivahana Shaka"); addVal(data.shakaYear.toString())
                addVal(locSamvatsara); addText("Samvatsara"); addVal(locAyana)
                addVal(locRitu); addText("Ritu"); addVal(locMasa); addText("Masa"); addVal(locPaksha); addText("Paksha")
                addVal(locTithi); addText("Tithi"); addVal(locVasara); addText("Vasara Ghati"); addVal(data.tithiEndGv.ghatiStr())
                addText("Vighati"); addVal(data.tithiEndGv.vighatiStr()); addText("Nakshatra Ghati"); addVal(data.nakEndGv.ghatiStr())
                addText("Vighati"); addVal(data.nakEndGv.vighatiStr()); addText("Yoga Ghati"); addVal(data.yogaEndGv.ghatiStr())
                addText("Vighati"); addVal(data.yogaEndGv.vighatiStr()); addText("Karana Ghati"); addVal(data.karanaEndGv.ghatiStr())
                addText("Vighati"); addVal(data.karanaEndGv.vighatiStr()); addText("Day Span"); addVal(data.ahahPramanaGv.format())
                addText("Elapsed"); addVal(data.bhuktaGv.format()); addText("From Sunrise Ghati"); addVal(data.birthFromSunriseGv.ghatiStr())
                addText("Vighati"); addVal(data.birthFromSunriseGv.vighatiStr())
                addText("Lagna"); addVal(locLagna)
                addVal(locHora); addText("Hora")
                addVal(locDrekkana); addText("Drekkana")
                addVal(locNavamsha); addText("Navamsha")
                addVal(locDwadashamsha); addText("Dwadashamsha")
                addVal(locTrimshamsha); addText("Trimshamsha")
                addVal(locJanmaNak); addText("Nakshatra Pada"); addVal(data.janmaPada.toString()); addVal(locRashi); addText("Rashi. Born to Sri")
                addVal(data.fatherName)
                if (data.gotra.isNotBlank()) { addVal(data.gotra); addText("Gotra") }
                addText("and Smt."); addVal(data.motherName); addText(":"); addVal(locChild); addText(".")
            }
            PatrikaLanguage.KN -> {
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
                addVal(data.horaKn)
                addText("ಹೋರಾಯಾಂ")
                addVal(data.drekkanaKn)
                addText("ದ್ರೇಕ್ಕಾಣೇ")
                addVal(data.navamshaKn)
                addText("ನವಾಂಶೇ")
                addVal(data.dwadashamshaKn)
                addText("ದ್ವಾದಶಾಂಶೇ")
                addVal(data.trimshamshaKn)
                addText("ತ್ರಿಂಶಾಂಶೇ")
                addVal(data.janmaNakshatraKn)
                addText("ನಕ್ಷತ್ರೇ")
                addVal(data.janmaPada.toString())
                addText("ಚರಣೇ")
                addVal(data.janmaRashiKn)
                addText("ರಾಶೌ")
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
            }
        }

        val paraTextSize = when (language) {
            PatrikaLanguage.TA -> 15.2f
            PatrikaLanguage.TE, PatrikaLanguage.KN -> 16.0f
            PatrikaLanguage.HI, PatrikaLanguage.SA -> 16.4f
            PatrikaLanguage.EN -> 16.8f
        }
        val paraPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knTypeface
            textSize = paraTextSize
        }
        val paraLayout = StaticLayout.Builder.obtain(
            paraBuilder, 0, paraBuilder.length, paraPaint, contentW.toInt()
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(5.5f, 1.18f)
            .setIncludePad(false)
            .build()

        val paraTop = 244f
        canvas.save()
        canvas.translate(contentLeft, paraTop)
        drawDottedUnderlinesForRanges(canvas, paraLayout, markedRanges, dotPaint)
        paraLayout.draw(canvas)
        canvas.restore()

        var y = paraTop + paraLayout.height + 24f

        // 9. Planetary Positions Table Heading: ತತ್ಕಾಲ ಗ್ರಹ ಸಂಪತ್ತಿಃ
        val subHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            typeface = knBold
            textSize = 21f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(labels.tableTitle, centerX, y, subHeadingPaint)
        y += 14f

        // 10. 3-Row x 10-Column Bordered Table
        val tableH = 104f
        val rowH = tableH / 3f
        val labelColW = 90f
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
        canvas.drawText(labels.rowNak, rLabelX, y + rowH * 0.65f, cellBoldPaint)
        canvas.drawText(labels.rowPada, rLabelX, y + rowH * 1.65f, cellBoldPaint)
        canvas.drawText(labels.rowGraha, rLabelX, y + rowH * 2.65f, cellBoldPaint)

        val retroColor = Color.parseColor("#3949AB")
        val combustColor = Color.parseColor("#B3261E")
        val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            typeface = knBold
            textSize = 15.8f
        }

        // 9 Planet columns
        data.planetRows.forEachIndexed { idx, row ->
            val colCx = contentLeft + labelColW + planetColW * (idx + 0.5f)
            val locNakShort = JyotishaLocalizer.nakshatra(
                JyotishaLocalizer.nakshatraByKn(row.nakshatraKnFull, PatrikaLanguage.EN).let {
                    com.example.astrology.Nakshatra.entries.indexOfFirst { n -> n.displayName.equals(it, true) }.coerceAtLeast(0)
                },
                language
            ).second.takeIf { language != PatrikaLanguage.KN } ?: row.nakshatraKnShort
            val locHeader = JyotishaLocalizer.planet(row.planet, language).header
            canvas.drawText(locNakShort, colCx, y + rowH * 0.65f, cellPaint)
            canvas.drawText(row.pada.toString(), colCx, y + rowH * 1.65f, cellBoldPaint)
            val sb = buildStyledPlanetToken(locHeader, row.isRetrograde, row.isCombust, borderColor, retroColor, combustColor, language)
            val cellLayout = StaticLayout.Builder.obtain(sb, 0, sb.length, headerTextPaint, (planetColW - 4f).toInt().coerceAtLeast(24))
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .build()
            val textY = y + rowH * 2f + (rowH - cellLayout.height) / 2f
            canvas.save()
            canvas.translate(contentLeft + labelColW + planetColW * idx + 2f, textY)
            cellLayout.draw(canvas)
            canvas.restore()
        }

        y += tableH

        val hasAnyStatus = data.planetRows.any { it.isRetrograde || it.isCombust }
        if (hasAnyStatus) {
            val legendSb = SpannableStringBuilder()
            val rs = legendSb.length
            legendSb.append("(${markers.retro})")
            legendSb.setSpan(ForegroundColorSpan(retroColor), rs, legendSb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            legendSb.setSpan(StyleSpan(Typeface.BOLD), rs, legendSb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            legendSb.append(" = ${markers.retroLabel}   ·   ")
            val cs = legendSb.length
            legendSb.append("(${markers.combust})")
            legendSb.setSpan(ForegroundColorSpan(combustColor), cs, legendSb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            legendSb.setSpan(StyleSpan(Typeface.BOLD), cs, legendSb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            legendSb.append(" = ${markers.combustLabel}")
            val legendPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                typeface = knTypeface
                textSize = 12.2f
            }
            val legendLayout = StaticLayout.Builder.obtain(legendSb, 0, legendSb.length, legendPaint, contentW.toInt())
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .build()
            canvas.save()
            canvas.translate(contentLeft, y + 4f)
            legendLayout.draw(canvas)
            canvas.restore()
            y += legendLayout.height + 14f
        } else {
            y += 18f
        }

        // 11. Side-by-Side South Indian Charts (4x4 square grids, dynamically capped so footer never clips)
        val hasAstrologer = data.astrologerName.isNotBlank() || data.astrologerTitle.isNotBlank() || data.astrologerContact.isNotBlank()
        val footerLineY = if (hasAstrologer) LOGICAL_H - 114f else LOGICAL_H - 90f
        val reservedBelowCharts = 196f // Dasha (2 blocks) + Closing + Footer line clearance
        val maxChartH = (footerLineY - y - reservedBelowCharts).coerceAtLeast(240f)
        val chartGap = 30f
        val chartSize = minOf((contentW - chartGap) / 2f, maxChartH)
        val chartsTotalW = chartSize * 2f + chartGap
        val chartsStartX = contentLeft + (contentW - chartsTotalW) / 2f
        drawSouthIndianChart(
            canvas = canvas,
            left = chartsStartX,
            top = y,
            size = chartSize,
            centerTitle = labels.rashiChart,
            entriesMap = data.rashiChartEntries,
            occupancyFallback = data.rashiChartOccupancy,
            linePaint = linePaint,
            knBold = knBold,
            borderColor = borderColor,
            inkColor = valueColor,
            retroColor = retroColor,
            combustColor = combustColor,
            language = language
        )
        drawSouthIndianChart(
            canvas = canvas,
            left = chartsStartX + chartSize + chartGap,
            top = y,
            size = chartSize,
            centerTitle = labels.navamshaChart,
            entriesMap = data.navamshaChartEntries,
            occupancyFallback = data.navamshaChartOccupancy,
            linePaint = linePaint,
            knBold = knBold,
            borderColor = borderColor,
            inkColor = valueColor,
            retroColor = retroColor,
            combustColor = combustColor,
            language = language
        )

        y += chartSize + 20f

        // 12. Dasha Balance & Closing Section
        val (lblTotalNakGv, lblElapsedNakGv, lblUdudasha, lblElapsedY, lblBalanceY) = when (language) {
            PatrikaLanguage.EN -> DashaLabels("Janma Nakshatra Duration:", "Elapsed Ghatis:", "Vimshottari Mahadasha at Birth:", "Elapsed:", "Balance:")
            PatrikaLanguage.KN -> DashaLabels("ಜನ್ಮ ನಕ್ಷತ್ರಾದ್ಯಂತ ಘಟಿಕಾಃ", "ಗತ ಘಟಿಕಾಃ", "ಜನನ ಕಾಲೇ ಉದುದಶಾರಿತ್ಯಾ", "ಮಹಾದಶಾಯಾಂ ಗತವರ್ಷಾಃ", "ಏಷ್ಯವರ್ಷಾಃ")
            PatrikaLanguage.HI -> DashaLabels("जन्म नक्षत्राद्यन्त घटिकाः", "गत घटिकाः", "जन्म काल में उदुदशारीत्या", "महादशा में गत वर्ष:", "शेष वर्ष:")
            PatrikaLanguage.TE -> DashaLabels("జన్మ నక్షత్రాద్యంత ఘటికాః", "గత ఘటికాః", "జనన కాలే ఉదుదశారీత్యా", "మహాదశాయాం గతవర్షాః", "శేషవర్షాః")
            PatrikaLanguage.TA -> DashaLabels("ஜன்ம நட்சத்திர கடிகை:", "கடந்த கடிகை:", "பிறப்பு தசை இருப்பு:", "மகாதசையில் கடந்தது:", "இருப்பு:")
            PatrikaLanguage.SA -> DashaLabels("जन्म नक्षत्राद्यन्त घटिकाः", "गत घटिकाः", "जनन काले उदुदशारीत्या", "महादशायां गतवर्षाः", "एष्यवर्षाः")
        }
        val locMdLord = JyotishaLocalizer.planetByKn(data.birthMahadashaLordKn, language)
        val locElapsedDasha = JyotishaLocalizer.dashaFormatted(data.elapsedDashaYmd, language)
        val locBalanceDasha = JyotishaLocalizer.dashaFormatted(data.balanceDashaYmd, language)

        val dashaMarks1 = mutableListOf<MarkedRange>()
        val dashaLine1 = SpannableStringBuilder().also { b ->
            b.append("$lblTotalNakGv ")
            val s1 = b.length
            b.append(" ${data.totalNakGv.format()} ")
            val e1 = b.length
            b.setSpan(StyleSpan(Typeface.BOLD), s1, e1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            dashaMarks1.add(MarkedRange(s1, e1))
            b.append("    $lblElapsedNakGv ")
            val s2 = b.length
            b.append(" ${data.elapsedNakGv.format()} ")
            val e2 = b.length
            b.setSpan(StyleSpan(Typeface.BOLD), s2, e2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            dashaMarks1.add(MarkedRange(s2, e2))
        }
        drawMarkedSingleBlock(canvas, contentLeft, y, contentW, dashaLine1, dashaMarks1, paraPaint, dotPaint)
        y += 32f

        val dashaLine2 = SpannableStringBuilder()
        val dashaMarks2 = mutableListOf<MarkedRange>()
        dashaLine2.append(lblUdudasha)
        var ds = dashaLine2.length
        dashaLine2.append(" $locMdLord ")
        dashaLine2.setSpan(StyleSpan(Typeface.BOLD), ds, dashaLine2.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        dashaMarks2.add(MarkedRange(ds, dashaLine2.length))
        dashaLine2.append(lblElapsedY)
        ds = dashaLine2.length
        dashaLine2.append(" $locElapsedDasha ")
        dashaLine2.setSpan(StyleSpan(Typeface.BOLD), ds, dashaLine2.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        dashaMarks2.add(MarkedRange(ds, dashaLine2.length))
        dashaLine2.append(lblBalanceY)
        ds = dashaLine2.length
        dashaLine2.append(" $locBalanceDasha ")
        dashaLine2.setSpan(StyleSpan(Typeface.BOLD), ds, dashaLine2.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        dashaMarks2.add(MarkedRange(ds, dashaLine2.length))

        val dashaLayout2 = StaticLayout.Builder.obtain(
            dashaLine2, 0, dashaLine2.length, paraPaint, contentW.toInt()
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(5f, 1.18f)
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
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        val closingY = y.coerceAtMost(footerLineY - 22f)
        canvas.drawText(labels.closing, centerX, closingY, closingPaint)

        // Footer strictly inside bottom ornamental border (optional Astrologer details + subtle brand credit)
        val footerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderAccent
            strokeWidth = 0.9f
        }
        canvas.drawLine(contentLeft + 80f, footerLineY, contentRight - 80f, footerLineY, footerLinePaint)
        val footerBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            typeface = Typeface.create(enSerif, Typeface.BOLD)
            textSize = 12.8f
            textAlign = Paint.Align.CENTER
        }
        val footerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            typeface = enSerif
            textSize = 10.6f
            textAlign = Paint.Align.CENTER
        }
        if (hasAstrologer) {
            val astroHeadline = listOfNotNull(
                data.astrologerName.trim().takeIf { it.isNotEmpty() },
                data.astrologerTitle.trim().takeIf { it.isNotEmpty() }
            ).joinToString(", ")
            val astroLine = listOfNotNull(
                astroHeadline.takeIf { it.isNotEmpty() },
                data.astrologerContact.trim().takeIf { it.isNotEmpty() }
            ).joinToString("  ·  ")
            val astroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                typeface = knBold
                textSize = 13.8f
                textAlign = Paint.Align.CENTER
            }
            val clippedAstro = android.text.TextUtils.ellipsize(
                astroLine,
                TextPaint(astroPaint),
                contentW - 40f,
                android.text.TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(clippedAstro, centerX, LOGICAL_H - 93f, astroPaint)
        }
        canvas.drawText(labels.brandFooter, centerX, LOGICAL_H - 71f, footerBrandPaint)
        canvas.drawText("Calculated via High-Precision VSOP87D / ELP-2000 / Lahiri & KP Ephemeris", centerX, LOGICAL_H - 54f, footerSubPaint)

        // Suppress unused parameter lint cleanly
        textPaint.color = inkColor
    }

    private fun buildStyledPlanetToken(
        label: String,
        isRetro: Boolean,
        isCombust: Boolean,
        baseColor: Int,
        retroColor: Int,
        combustColor: Int,
        language: PatrikaLanguage = PatrikaLanguage.KN
    ): SpannableStringBuilder {
        val sb = SpannableStringBuilder()
        sb.append(label)
        sb.setSpan(ForegroundColorSpan(baseColor), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (!isRetro && !isCombust) return sb

        val m = JyotishaLocalizer.markersFor(language)
        val tagStart = sb.length
        when {
            isRetro && isCombust -> {
                sb.append("(")
                val rs = sb.length
                sb.append(m.retro)
                sb.setSpan(ForegroundColorSpan(retroColor), rs, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.append(",")
                val cs = sb.length
                sb.append(m.combust)
                sb.setSpan(ForegroundColorSpan(combustColor), cs, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.append(")")
            }
            isRetro -> {
                val rs = sb.length
                sb.append("(${m.retro})")
                sb.setSpan(ForegroundColorSpan(retroColor), rs, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            else -> {
                val cs = sb.length
                sb.append("(${m.combust})")
                sb.setSpan(ForegroundColorSpan(combustColor), cs, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        sb.setSpan(RelativeSizeSpan(0.68f), tagStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return sb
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
        entriesMap: Map<Int, List<ChartPlanetEntry>>,
        occupancyFallback: Map<Int, List<String>>,
        linePaint: Paint,
        knBold: Typeface,
        borderColor: Int,
        inkColor: Int,
        retroColor: Int,
        combustColor: Int,
        language: PatrikaLanguage = PatrikaLanguage.KN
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
            textSize = 20.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(centerTitle, left + size / 2f, top + size / 2f + 8f, titlePaint)

        // Populate each sign square with localized symbols + styled retro/combust markers
        val symPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = knBold
            textSize = 16.5f
        }
        SOUTH_INDIAN_CELLS.forEach { (row, col, rashiNum) ->
            val entries = entriesMap[rashiNum].takeIf { !it.isNullOrEmpty() }
                ?: occupancyFallback[rashiNum].orEmpty().map { ChartPlanetEntry(it) }
            if (entries.isNotEmpty()) {
                val cellBuilder = SpannableStringBuilder()
                entries.forEachIndexed { idx, entry ->
                    if (idx > 0) cellBuilder.append(" ")
                    val locSym = JyotishaLocalizer.chartSymbolFor(entry.symbol, language)
                    cellBuilder.append(
                        buildStyledPlanetToken(
                            label = locSym,
                            isRetro = entry.isRetrograde,
                            isCombust = entry.isCombust,
                            baseColor = inkColor,
                            retroColor = retroColor,
                            combustColor = combustColor,
                            language = language
                        )
                    )
                }
                val cx = left + col * cell + 5f
                val cy = top + row * cell
                val layout = StaticLayout.Builder.obtain(
                    cellBuilder, 0, cellBuilder.length, symPaint, (cell - 10f).toInt().coerceAtLeast(20)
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
        val outer = 16f
        val inner = 40f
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
