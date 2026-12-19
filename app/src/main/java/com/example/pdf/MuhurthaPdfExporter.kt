package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.astrology.VivahaScannerService
import com.example.ephemeris.formatDegMin
import java.io.File
import java.io.FileOutputStream

/**
 * Generates an editorial A4 PDF report of the selected Vivaha Muhurtha scan
 * using Android's native PdfDocument API (zero extra dependencies) and shares it via FileProvider.
 */
object MuhurthaPdfExporter {

    private const val PAGE_WIDTH = 595  // A4 at 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun exportAndShareReport(
        context: Context,
        dateResult: VivahaScannerService.AuspiciousDateResult,
        coupleReport: VivahaScannerService.CoupleCompatibilityReport?,
        muhurthaReport: VivahaScannerService.MuhurthaScanReport
    ): Result<File> {
        return runCatching {
            val document = PdfDocument()
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = 0f

            val headerBgPaint = Paint().apply { color = Color.parseColor("#4D1514") }
            val accentLinePaint = Paint().apply { color = Color.parseColor("#C79A3B"); strokeWidth = 2f }
            val cardBgPaint = Paint().apply { color = Color.parseColor("#F7F1E7") }
            val borderPaint = Paint().apply {
                color = Color.parseColor("#D9C9B8")
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E9C788")
                textSize = 10f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8B2320")
                textSize = 12.5f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#201A17")
                textSize = 9.5f
            }
            val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#201A17")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#5C4E46")
                textSize = 8.5f
            }
            val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E6B45")
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B3261E")
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > PAGE_HEIGHT - 44f) {
                    drawFooter(canvas, pageNumber, mutedPaint)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN
                }
            }

            // Hero Header Band
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 88f, headerBgPaint)
            canvas.drawLine(0f, 88f, PAGE_WIDTH.toFloat(), 88f, accentLinePaint)
            canvas.drawText("Vivaha Muhurtha Report", MARGIN, 38f, titlePaint)
            canvas.drawText(
                "Vedic Panchanga · Pushkara Navamsha · KP Astrology · BPHS Shashtiamsha (D60)",
                MARGIN, 56f, subtitlePaint
            )
            canvas.drawText(
                "${dateResult.date.formatShort()} (${dateResult.date.varaSanskrit()})  |  ${muhurthaReport.location.name}  |  ${muhurthaReport.ayanamsha.displayName}",
                MARGIN, 74f, subtitlePaint
            )
            y = 108f

            // Section 1: Panchanga Summary
            canvas.drawText("1. Selected Date Panchanga", MARGIN, y, sectionPaint)
            y += 8f
            canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 48f, 6f, 6f, cardBgPaint)
            canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 48f, 6f, 6f, borderPaint)
            canvas.drawText(
                "Tithi: ${dateResult.tithi.fullLabel()}    |    Nakshatra: ${dateResult.nakshatra.displayName} (Pada ${dateResult.nakshatraPada})    |    Moon Rashi: ${dateResult.moonRashi.displayLabel()}",
                MARGIN + 12f, y + 19f, bodyPaint
            )
            canvas.drawText(
                "Sunrise: ${dateResult.sunriseLocalText} ${muhurthaReport.location.tzLabel}    |    " +
                    "Guru–Sun: ${String.format("%.1f°", dateResult.guruSunSeparationDeg)}    |    " +
                    "Shukra–Sun: ${String.format("%.1f°", dateResult.shukraSunSeparationDeg)}    |    " +
                    "Coords: ${muhurthaReport.location.formatCoordinates()}",
                MARGIN + 12f, y + 36f, mutedPaint
            )
            y += 66f

            // Section 2: Couple Birth Details, Tarabala, Chandrabala & Ashtama Shuddhi
            if (coupleReport != null) {
                canvas.drawText("2. Couple Compatibility & Ashtama Shuddhi (${coupleReport.overallStatus.label})", MARGIN, y, sectionPaint)
                y += 8f
                val cardHeight = 96f
                canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + cardHeight, 6f, 6f, cardBgPaint)
                canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + cardHeight, 6f, 6f, borderPaint)
                listOf(coupleReport.groom to 18f, coupleReport.bride to 60f).forEach { (p, offset) ->
                    val statusPaint = if (p.tarabala.status == VivahaScannerService.MatchStatus.INAUSPICIOUS ||
                        p.chandrabala.status == VivahaScannerService.MatchStatus.INAUSPICIOUS ||
                        p.ashtamaShuddhi.status == VivahaScannerService.MatchStatus.INAUSPICIOUS
                    ) redPaint else greenPaint

                    val birthLine = p.birthDetails?.let { bd ->
                        if (bd.birthDate != null) {
                            val lagnaStr = p.natalChart?.let { " | Lagna: ${it.janmaLagnaRashi.sanskritName} ${formatDegMin(it.janmaLagnaDeg % 30.0)}" }.orEmpty()
                            "Born: ${bd.birthDate.formatIso()} ${bd.formattedBirthTime()}, ${bd.birthPlace.name}$lagnaStr"
                        } else {
                            "Manual Nakshatra/Rashi (add birth date, time & place for Lagna Ashtama)"
                        }
                    } ?: "Manual Nakshatra/Rashi"

                    canvas.drawText(
                        "${p.displayLabel} (${p.role}): ${p.janmaNakshatra.displayName} / ${p.janmaRashi.sanskritName}",
                        MARGIN + 12f, y + offset, bodyBoldPaint
                    )
                    canvas.drawText(
                        "Tara #${p.tarabala.index} ${p.tarabala.name}  |  Chandra H${p.chandrabala.houseFromJanma}  |  Ashtama: ${p.ashtamaShuddhi.status.label}",
                        MARGIN + 225f, y + offset, statusPaint
                    )
                    canvas.drawText(birthLine, MARGIN + 12f, y + offset + 13f, mutedPaint)
                    canvas.drawText(
                        "Ashtama Shuddhi: ${p.ashtamaShuddhi.summaryText}",
                        MARGIN + 12f, y + offset + 25f, mutedPaint
                    )
                }
                y += cardHeight + 16f
            }

            // Section 3: Placidus Audit Diagnostics
            val d = muhurthaReport.diagnostics
            canvas.drawText(
                "3. Exact Muhurtha Audit (${String.format("%02d:00–%02d:00", muhurthaReport.startHour, muhurthaReport.endHour)} ${muhurthaReport.location.tzLabel}, min ${muhurthaReport.minDurationMinutes}m)",
                MARGIN, y, sectionPaint
            )
            y += 8f
            canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 32f, 6f, 6f, cardBgPaint)
            canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 32f, 6f, 6f, borderPaint)
            canvas.drawText(
                "Scanned: ${d.totalMinutesScanned}m   |   Pushkara+D60: ${d.passedPushkaraAndD60}m   |   7th CSL 2/7/11: ${d.passedSeventhCsl}m   |   D60 Chain≥0: ${d.passedD60Chain}m   |   Clean H7/H8: ${d.passedCleanHouses78}m",
                MARGIN + 12f, y + 20f, mutedPaint
            )
            y += 48f

            // Section 4: Passing Windows
            canvas.drawText("4. Passing Muhurtha Windows (${muhurthaReport.windows.size})", MARGIN, y, sectionPaint)
            y += 12f

            if (muhurthaReport.windows.isEmpty()) {
                canvas.drawText(
                    "No contiguous window of at least ${muhurthaReport.minDurationMinutes} minutes passed all 4 criteria in this range.",
                    MARGIN, y + 10f, mutedPaint
                )
            } else {
                muhurthaReport.windows.forEachIndexed { idx, w ->
                    ensureSpace(88f)
                    canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 76f, 6f, 6f, cardBgPaint)
                    canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 76f, 6f, 6f, borderPaint)

                    val scoreStr = if (w.d60Chain.totalScore > 0) "+${w.d60Chain.totalScore}" else "${w.d60Chain.totalScore}"
                    canvas.drawText(
                        "${idx + 1}.  ${w.timeRangeText()} ${muhurthaReport.location.tzLabel} (${w.durationMinutes} min)",
                        MARGIN + 12f, y + 18f, bodyBoldPaint
                    )
                    canvas.drawText(
                        "D60 Chain Score: $scoreStr",
                        MARGIN + CONTENT_WIDTH - 125f, y + 18f, greenPaint
                    )
                    canvas.drawText(
                        "Lagna: ${w.lagnaSpanText()}  |  Pushkara D9 #${w.lagnaNavamsha.navamshaInSign} (${w.lagnaNavamsha.navamshaRashi.sanskritName})  |  D60: ${w.lagnaD60Deities.joinToString { "${it.name}#${it.number}" }}",
                        MARGIN + 12f, y + 34f, bodyPaint
                    )
                    canvas.drawText(
                        "7th Cusp: ${w.seventhCuspRashi.shortCode} ${formatDegMin(w.seventhCuspDeg % 30.0)}  |  7th CSL: ${w.seventhCsl.displayName} (Star: ${w.seventhCslSignification.starLord.displayName})  |  Vivaha Houses: ${w.seventhCslSignification.vivahaMatches.joinToString(",")}",
                        MARGIN + 12f, y + 50f, bodyPaint
                    )
                    val h7Text = if (w.house7Planets.isEmpty()) "Empty" else w.house7Planets.joinToString { it.displayName }
                    val h8Text = if (w.house8Planets.isEmpty()) "Empty" else w.house8Planets.joinToString { it.displayName }
                    val chainText = listOf(w.d60Chain.planetLayer, w.d60Chain.starLordLayer, w.d60Chain.d9LordLayer)
                        .joinToString(" · ") { "${it.planet.shortCode}:${it.deity.name}(${if (it.deity.isSaumya) "+1" else "-1"})" }
                    canvas.drawText(
                        "D60 Chain: $chainText    |    H7: $h7Text  ·  H8: $h8Text",
                        MARGIN + 12f, y + 66f, mutedPaint
                    )
                    y += 84f
                }
            }

            drawFooter(canvas, pageNumber, mutedPaint)
            document.finishPage(page)

            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val fileName = "Vivaha_Muhurtha_${dateResult.date.formatIso()}.pdf"
            val outputFile = File(reportsDir, fileName)
            FileOutputStream(outputFile).use { out ->
                document.writeTo(out)
            }
            document.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outputFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Vivaha Muhurtha Report — ${dateResult.date.formatShort()}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, "Share Vivaha Muhurtha PDF").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            outputFile
        }
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, paint: Paint) {
        canvas.drawText(
            "Generated by Vivaha Muhurtha  ·  On-device VSOP87 / ELP-2000 / Placidus Ephemeris",
            MARGIN, PAGE_HEIGHT - 20f, paint
        )
        canvas.drawText(
            "Page $pageNumber",
            PAGE_WIDTH - MARGIN - 36f, PAGE_HEIGHT - 20f, paint
        )
    }
}
