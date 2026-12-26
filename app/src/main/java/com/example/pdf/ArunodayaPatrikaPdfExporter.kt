package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.astrology.BusinessOpeningMode
import com.example.astrology.MuhurthaProfiles
import com.example.astrology.MuhurthaSuiteEngine
import com.example.astrology.PatrikaLanguage
import com.example.ephemeris.formatDegMin
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a print-ready, multi-option A4 Muhurtha Patrika PDF for Arunodaya Studio
 * using embedded Noto Serif, Noto Serif Kannada, and Noto Serif Devanagari fonts
 * so English, Kannada, and Sanskrit Sankalpa render crisply with a decorative border.
 */
object ArunodayaPatrikaPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 at 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val OUTER_BORDER = 16f
    private const val INNER_BORDER = 22f
    private const val MARGIN = 38f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun exportAndSharePatrika(
        context: Context,
        shortlist: List<MuhurthaSuiteEngine.SuiteMuhurthaWindow>,
        metadata: MuhurthaSuiteEngine.PatrikaMetadata,
        language: PatrikaLanguage
    ): Result<File> = runCatching {
        val serifEn = ResourcesCompat.getFont(context, R.font.noto_serif) ?: Typeface.SERIF
        val serifKn = ResourcesCompat.getFont(context, R.font.noto_serif_kannada) ?: serifEn
        val sansHi = ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: serifEn
        val serifTe = ResourcesCompat.getFont(context, R.font.noto_serif_telugu) ?: serifEn
        val serifTa = ResourcesCompat.getFont(context, R.font.noto_serif_tamil) ?: serifEn
        val serifSa = ResourcesCompat.getFont(context, R.font.noto_serif_devanagari) ?: serifEn

        val scriptTypeface = when (language) {
            PatrikaLanguage.EN -> serifEn
            PatrikaLanguage.KN -> serifKn
            PatrikaLanguage.HI -> sansHi
            PatrikaLanguage.TE -> serifTe
            PatrikaLanguage.TA -> serifTa
            PatrikaLanguage.SA -> serifSa
        }

        val maroon = Color.parseColor("#4D1514")
        val crimson = Color.parseColor("#8B2320")
        val gold = Color.parseColor("#B8892C")
        val ivoryCard = Color.parseColor("#FBF6EE")
        val borderTan = Color.parseColor("#D9C4A8")
        val ink = Color.parseColor("#201A17")
        val muted = Color.parseColor("#5C4E46")
        val green = Color.parseColor("#1E6B45")

        val bgPaint = Paint().apply { color = Color.parseColor("#FFFDF9") }
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = maroon
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
        }
        val cornerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            style = Paint.Style.FILL
        }
        val headerBgPaint = Paint().apply { color = maroon }
        val cardBgPaint = Paint().apply { color = ivoryCard }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderTan
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2D290")
            textSize = 9.5f
            typeface = Typeface.create(serifEn, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val titleTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(scriptTypeface, Typeface.BOLD)
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F7E6C4")
            textSize = 9.2f
            typeface = serifEn
            textAlign = Paint.Align.CENTER
        }
        val sectionTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crimson
            textSize = 11.5f
            typeface = Typeface.create(scriptTypeface, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 9.2f
            typeface = serifEn
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 9.6f
            typeface = Typeface.create(serifEn, Typeface.BOLD)
        }
        val sankalpaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = maroon
            textSize = if (language == PatrikaLanguage.EN) 9.8f else 9.6f
            typeface = scriptTypeface
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 8.4f
            typeface = serifEn
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = green
            textSize = 9.0f
            typeface = Typeface.create(serifEn, Typeface.BOLD)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 7.8f
            typeface = serifEn
        }

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        fun drawFrameAndBg(c: Canvas) {
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)
            c.drawRect(
                OUTER_BORDER, OUTER_BORDER,
                PAGE_WIDTH - OUTER_BORDER, PAGE_HEIGHT - OUTER_BORDER,
                outerBorderPaint
            )
            c.drawRect(
                INNER_BORDER, INNER_BORDER,
                PAGE_WIDTH - INNER_BORDER, PAGE_HEIGHT - INNER_BORDER,
                innerBorderPaint
            )
            // Corner diamond flourishes
            val corners = listOf(
                INNER_BORDER to INNER_BORDER,
                (PAGE_WIDTH - INNER_BORDER) to INNER_BORDER,
                INNER_BORDER to (PAGE_HEIGHT - INNER_BORDER),
                (PAGE_WIDTH - INNER_BORDER) to (PAGE_HEIGHT - INNER_BORDER)
            )
            corners.forEach { (cx, cy) ->
                c.drawCircle(cx, cy, 3.2f, cornerFillPaint)
            }
        }

        fun drawFooter(c: Canvas, pNum: Int) {
            c.drawLine(MARGIN, PAGE_HEIGHT - 44f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 44f, innerBorderPaint)
            val sigText = if (metadata.includeAstrologerInPdf) metadata.astrologerSignature.trim() else ""
            val footerLeft = if (sigText.isNotEmpty()) {
                "Arunodaya Darpana — Complete Muhurtha Engine  ·  $sigText"
            } else {
                "Arunodaya Darpana — Complete Muhurtha Engine"
            }
            c.drawText(footerLeft, MARGIN, PAGE_HEIGHT - 30f, footerPaint)
            val pLabel = "Page $pNum"
            c.drawText(pLabel, PAGE_WIDTH - MARGIN - footerPaint.measureText(pLabel), PAGE_HEIGHT - 30f, footerPaint)
        }

        fun buildWrappedLayout(text: String, paint: TextPaint, widthPx: Int, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(100))
                .setAlignment(align)
                .setLineSpacing(2.5f, 1.18f)
                .setIncludePad(false)
                .build()

        var y = INNER_BORDER + 8f

        fun startFreshPage() {
            drawFooter(canvas, pageNumber)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            drawFrameAndBg(canvas)
            y = MARGIN + 8f
        }

        drawFrameAndBg(canvas)

        // Hero Header Banner
        val bannerTop = INNER_BORDER + 6f
        val bannerBottom = bannerTop + 86f
        canvas.drawRect(INNER_BORDER + 6f, bannerTop, PAGE_WIDTH - INNER_BORDER - 6f, bannerBottom, headerBgPaint)
        canvas.drawLine(INNER_BORDER + 6f, bannerBottom, PAGE_WIDTH - INNER_BORDER - 6f, bannerBottom, innerBorderPaint)

        val headerTitle = when (language) {
            PatrikaLanguage.EN -> "Shubha Muhurtha Patrika"
            PatrikaLanguage.KN -> "ಶುಭ ಮುಹೂರ್ತ ಪತ್ರಿಕಾ"
            PatrikaLanguage.HI -> "शुभ मुहूर्त पत्रिका"
            PatrikaLanguage.TE -> "శుభ ముహూర్త పత్రిక"
            PatrikaLanguage.TA -> "சுப முகூர்த்த பத்திரிகை"
            PatrikaLanguage.SA -> "शुभ मुहूर्त पत्रिका"
        }
        canvas.drawText("ARUNODAYA DARPANA · COMPLETE MUHURTHA ENGINE", PAGE_WIDTH / 2f, bannerTop + 20f, brandPaint)
        val titleLayout = buildWrappedLayout(headerTitle, titleTextPaint, (CONTENT_WIDTH).toInt(), Layout.Alignment.ALIGN_CENTER)
        canvas.save()
        canvas.translate(MARGIN, bannerTop + 30f)
        titleLayout.draw(canvas)
        canvas.restore()

        val firstProfile = shortlist.firstOrNull()?.let { MuhurthaProfiles.byId(it.profileId) }
        val profileHeaderText = firstProfile?.let {
            "${it.englishTitle}  ·  ${shortlist.size} Preferred Option(s)"
        } ?: "Muhurtha Patrika"
        canvas.drawText(profileHeaderText, PAGE_WIDTH / 2f, bannerBottom - 14f, subHeaderPaint)
        y = bannerBottom + 18f

        // Metadata / Family Card
        val hasMeta = metadata.yajamanaName.isNotBlank() || metadata.gotra.isNotBlank() || metadata.venueCity.isNotBlank()
        if (hasMeta) {
            val metaHeight = 46f
            canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + metaHeight, 5f, 5f, cardBgPaint)
            canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + metaHeight, 5f, 5f, cardBorderPaint)
            val line1 = buildString {
                if (metadata.yajamanaName.isNotBlank()) append("Yajamana: ${metadata.yajamanaName}    ")
                if (metadata.gotra.isNotBlank()) append("Gotra: ${metadata.gotra}")
            }.trim().ifEmpty { "Yajamana Patrika" }
            val line2 = buildString {
                if (metadata.venueCity.isNotBlank()) append("Venue / City: ${metadata.venueCity}    ")
                shortlist.firstOrNull()?.let {
                    append("${it.ayanamsha.displayName} · ${it.masaSystem.shortLabel} Masa · Script: ${language.label}")
                }
            }
            canvas.drawText(line1, MARGIN + 12f, y + 18f, bodyBoldPaint)
            canvas.drawText(line2, MARGIN + 12f, y + 34f, mutedPaint)
            y += metaHeight + 14f
        }

        val sectionTitle = when (language) {
            PatrikaLanguage.EN -> "Selected Auspicious Muhurtha Options"
            PatrikaLanguage.KN -> "ಆಯ್ಕೆ ಮಾಡಿದ ಶುಭ ಮುಹೂರ್ತಗಳು"
            PatrikaLanguage.HI -> "चयनित शुभ मुहूर्त विकल्प"
            PatrikaLanguage.TE -> "ఎంచుకున్న శుభ ముహూర్తాలు"
            PatrikaLanguage.TA -> "தேர்ந்தெடுக்கப்பட்ட சுப முகூர்த்தங்கள்"
            PatrikaLanguage.SA -> "चयनित शुभ मुहूर्ताः"
        }
        canvas.drawText(sectionTitle, MARGIN, y + 10f, sectionTextPaint)
        y += 22f

        shortlist.forEachIndexed { idx, w ->
            val profile = MuhurthaProfiles.byId(w.profileId)
            val sankalpaText = w.sankalpa(language)
            val sankalpaLayout = buildWrappedLayout(sankalpaText, sankalpaPaint, (CONTENT_WIDTH - 24f).toInt())
            val evalLines: List<String> = when (val bc = w.businessContext) {
                null -> if (w.participantEvals.isNotEmpty()) {
                    listOf(
                        w.participantEvals.joinToString("  |  ") {
                            "${it.displayLabel}: Tara #${it.tarabala.index} ${it.tarabala.name}, Chandra H${it.chandrabala.houseFromJanma}"
                        }
                    )
                } else emptyList()
                else -> when (bc.mode) {
                    BusinessOpeningMode.PROPRIETOR -> {
                        val ev = w.participantEvals.firstOrNull()
                        if (ev != null) {
                            listOf(
                                "Mode: Proprietor · Owner: ${ev.displayLabel} (${ev.janmaNakshatra.displayName} / ${ev.janmaRashi.sanskritName}) · Tara #${ev.tarabala.index} ${ev.tarabala.name} · Ch H${ev.chandrabala.houseFromJanma}"
                            )
                        } else listOf("Mode: Proprietor")
                    }
                    BusinessOpeningMode.PARTNERSHIP -> buildList {
                        add("Mode: Partnership (2 Key Partners)")
                        w.participantEvals.forEach { ev ->
                            add("${ev.role}: ${ev.displayLabel} (${ev.janmaNakshatra.displayName} / ${ev.janmaRashi.sanskritName}) · Tara #${ev.tarabala.index} ${ev.tarabala.name} · Ch H${ev.chandrabala.houseFromJanma}")
                        }
                    }
                    BusinessOpeningMode.COMPANY -> {
                        val ev = w.participantEvals.firstOrNull()
                        val label = bc.companyName.ifBlank { ev?.displayLabel ?: "Company / Brand" }
                        val syl = if (bc.detectedSyllable.isNotBlank()) {
                            ", syllable \"${bc.detectedSyllable}\" [${if (bc.isManualOverride) "Manual" else "Auto"}]"
                        } else ""
                        if (ev != null) {
                            listOf(
                                "Mode: Company · $label · Nama Nakshatra: ${ev.janmaNakshatra.displayName} (${ev.janmaRashi.sanskritName}$syl) · Tara #${ev.tarabala.index} ${ev.tarabala.name} · Ch H${ev.chandrabala.houseFromJanma}"
                            )
                        } else listOf("Mode: Company · $label")
                    }
                }
            }
            val evalLayouts = evalLines.map { line ->
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = green
                    textSize = 8.4f
                    typeface = Typeface.create(serifEn, Typeface.BOLD)
                }
                buildWrappedLayout(line, tp, (CONTENT_WIDTH - 24f).toInt())
            }
            val evalHeight = if (evalLayouts.isNotEmpty()) {
                evalLayouts.sumOf { it.height + 3 }.toFloat() + 4f
            } else 0f
            val cardHeight = 40f + sankalpaLayout.height.toFloat() + 58f + evalHeight

            if (y + cardHeight > PAGE_HEIGHT - 60f) {
                startFreshPage()
            }

            canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + cardHeight, 6f, 6f, cardBgPaint)
            canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + cardHeight, 6f, 6f, cardBorderPaint)

            // Option header row
            val heading = "Option ${idx + 1} · ${w.date.formatShort()} (${w.date.varaSanskrit()}) · ${w.timeRangeText()} ${w.location.tzLabel}"
            canvas.drawText(heading, MARGIN + 12f, y + 17f, bodyBoldPaint)
            val badge = "${w.durationMinutes} min · D60 ${if (w.d60Chain.totalScore >= 0) "+" else ""}${w.d60Chain.totalScore}"
            canvas.drawText(badge, MARGIN + CONTENT_WIDTH - 12f - badgePaint.measureText(badge), y + 17f, badgePaint)
            canvas.drawText("${profile.englishTitle} · ${w.location.name} (${w.location.formatCoordinates()})", MARGIN + 12f, y + 30f, mutedPaint)

            // Sankalpa block (shaped Unicode via StaticLayout)
            val sankTop = y + 38f
            canvas.save()
            canvas.translate(MARGIN + 12f, sankTop)
            sankalpaLayout.draw(canvas)
            canvas.restore()

            var detailY = sankTop + sankalpaLayout.height + 16f
            canvas.drawText(
                "Lagna: ${w.lagnaSpanText()}  |  Pushkara D9 #${w.lagnaNavamsha.navamshaInSign} (${w.lagnaNavamsha.navamshaRashi.sanskritName})  |  D60: ${w.representativeLagnaD60.name} #${w.representativeLagnaD60.number} (${w.representativeLagnaD60.polarityLabel})",
                MARGIN + 12f, detailY, bodyPaint
            )
            detailY += 14f
            canvas.drawText(
                "KP Cusp ${w.targetCuspNumber} (${w.targetCuspRashi.shortCode} ${formatDegMin(w.targetCuspDeg % 30.0)}) CSL: ${w.targetCsl.displayName} → H${w.matchedRequiredHouses.joinToString(",")}  |  Panchaka: ${w.panchaka.type.englishName} (Rem ${w.panchaka.remainderDisplay})",
                MARGIN + 12f, detailY, bodyPaint
            )
            detailY += 14f
            val chainText = listOf(w.d60Chain.planetLayer, w.d60Chain.starLordLayer, w.d60Chain.d9LordLayer)
                .joinToString(" · ") { "${it.planet.shortCode}:${it.deity.name}(${if (it.deity.isSaumya) "+1" else "-1"})" }
            canvas.drawText(
                "D60 Chain: $chainText  |  Yoga: ${w.fullPanchanga.yoga.en}  |  Karana: ${w.fullPanchanga.karana.en}",
                MARGIN + 12f, detailY, mutedPaint
            )
            if (evalLayouts.isNotEmpty()) {
                detailY += 8f
                evalLayouts.forEach { layout ->
                    canvas.save()
                    canvas.translate(MARGIN + 12f, detailY)
                    layout.draw(canvas)
                    canvas.restore()
                    detailY += layout.height + 3f
                }
            }
            y += cardHeight + 12f
        }

        // Signature block only when astrologer details are enabled and provided
        val sig = if (metadata.includeAstrologerInPdf) metadata.astrologerSignature.trim() else ""
        if (sig.isNotEmpty()) {
            if (y + 52f > PAGE_HEIGHT - 56f) {
                startFreshPage()
            }
            y += 12f
            canvas.drawLine(PAGE_WIDTH - MARGIN - 190f, y + 18f, PAGE_WIDTH - MARGIN, y + 18f, innerBorderPaint)
            canvas.drawText(sig, PAGE_WIDTH - MARGIN - mutedPaint.measureText(sig), y + 32f, mutedPaint)
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val fileName = "Arunodaya_Patrika_${shortlist.firstOrNull()?.date?.formatIso() ?: "muhurtha"}.pdf"
        val outFile = File(reportsDir, fileName)
        FileOutputStream(outFile).use { out -> document.writeTo(out) }
        document.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Arunodaya Darpana — Muhurtha Patrika")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Share Muhurtha Patrika PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        outFile
    }
}
