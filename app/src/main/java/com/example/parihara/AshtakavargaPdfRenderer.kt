package com.example.parihara

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.astrology.AshtakavargaData
import com.example.astrology.AshtakavargaEngine
import com.example.astrology.JanmaPatrikaData
import com.example.astrology.JyotishaLocalizer
import com.example.astrology.PatrikaLanguage
import com.example.ephemeris.EphemerisEngine.Planet
import com.example.astrology.Rashi

/**
 * Draws a clean A4 portrait (595×842pt) Ashtakavarga page containing:
 *  - Sarvashtakavarga (SAV) South Indian grid with high (≥30) & low (<25) highlights
 *  - Visual SAV bar chart across all 12 Rashis
 *  - Full Bhinnashtakavarga (BAV) table for Sun..Saturn across all 12 Rashis + SAV Total (337)
 *  - Lagna-based house-wise bindu summary
 */
object AshtakavargaPdfRenderer {

    private const val PAGE_W = 595f
    private const val PAGE_H = 842f
    private const val MARGIN_X = 36f
    private const val CONTENT_W = PAGE_W - MARGIN_X * 2f

    private val COLOR_MAROON = Color.rgb(77, 21, 20)
    private val COLOR_CRIMSON = Color.rgb(139, 35, 32)
    private val COLOR_GOLD = Color.rgb(199, 154, 59)
    private val COLOR_INK = Color.rgb(32, 26, 23)
    private val COLOR_MUTED = Color.rgb(98, 83, 74)
    private val COLOR_BORDER = Color.rgb(222, 203, 181)
    private val COLOR_HIGH_BG = Color.rgb(226, 242, 232)
    private val COLOR_HIGH_BORDER = Color.rgb(78, 143, 105)
    private val COLOR_HIGH_TEXT = Color.rgb(20, 90, 50)
    private val COLOR_LOW_BG = Color.rgb(251, 230, 229)
    private val COLOR_LOW_BORDER = Color.rgb(194, 91, 86)
    private val COLOR_LOW_TEXT = Color.rgb(146, 43, 33)

    private data class AvLabels(
        val title: String,
        val subtitle: String,
        val savGridTitle: String,
        val bavTitle: String,
        val insightsTitle: String,
        val colGraha: String,
        val colTotal: String,
        val rowSav: String,
        val highLabel: String,
        val avgLabel: String,
        val lowLabel: String,
        val grandTotal: String,
        val housePrefix: String,
        val lblName: String,
        val lblDob: String,
        val lblPlace: String,
        val lblLagna: String,
        val lblRashi: String,
        val footer: String
    )

    private fun labelsFor(lang: PatrikaLanguage): AvLabels = when (lang) {
        PatrikaLanguage.KN -> AvLabels(
            title = "ಅಷ್ಟಕವರ್ಗ ಚಕ್ರ (SAV & BAV)",
            subtitle = "ಪಾರಾಶರೀಯ ಬಿಂದು ವಿಶ್ಲೇಷಣೆ",
            savGridTitle = "ಸರ್ವಾಷ್ಟಕವರ್ಗ (SAV) — ರಾಶಿ ಮತ್ತು ಭಾವ ಬಿಂದುಗಳು",
            bavTitle = "ಭಿನ್ನಾಷ್ಟಕವರ್ಗ (BAV) — 7 ಗ್ರಹಗಳ 12 ರಾಶಿ ಬಿಂದುಗಳು",
            insightsTitle = "ಲಗ್ನದಿಂದ ಭಾವಾವಾರು ಬಿಂದು ಸಾರಾಂಶ",
            colGraha = "ಗ್ರಹ",
            colTotal = "ಒಟ್ಟು",
            rowSav = "ಸರ್ವಾಷ್ಟಕ",
            highLabel = "ಬಲಯುತ (≥ 30)",
            avgLabel = "ಮಧ್ಯಮ (25–29)",
            lowLabel = "ಅಲ್ಪ (< 25)",
            grandTotal = "ಒಟ್ಟು ಬಿಂದುಗಳು",
            housePrefix = "ಭಾ",
            lblName = "ನಾಮ",
            lblDob = "ಜನನ ತಾ.",
            lblPlace = "ಸ್ಥಳ",
            lblLagna = "ಲಗ್ನ",
            lblRashi = "ರಾಶಿ",
            footer = "ಅರುಣೋದಯ ದರ್ಪಣ · ಪಾರಾಶರೀಯ ಅಷ್ಟಕವರ್ಗ"
        )
        PatrikaLanguage.HI -> AvLabels(
            title = "अष्टकवर्ग चक्र (SAV & BAV)",
            subtitle = "पाराशरीय बिन्दु विश्लेषण",
            savGridTitle = "सर्वाष्टकवर्ग (SAV) — राशि एवं भाव बिन्दु",
            bavTitle = "भिन्नाष्टकवर्ग (BAV) — 7 ग्रहों के 12 राशि बिन्दु",
            insightsTitle = "लग्न से भावानुसार बिन्दु सारांश",
            colGraha = "ग्रह",
            colTotal = "योग",
            rowSav = "सर्वाष्टक",
            highLabel = "बली (≥ 30)",
            avgLabel = "मध्यम (25–29)",
            lowLabel = "न्यून (< 25)",
            grandTotal = "कुल बिन्दु",
            housePrefix = "भा",
            lblName = "नाम",
            lblDob = "जन्म तिथि",
            lblPlace = "स्थान",
            lblLagna = "लग्न",
            lblRashi = "राशि",
            footer = "अरुणोदय दर्पण · पाराशरीय अष्टकवर्ग"
        )
        PatrikaLanguage.TE -> AvLabels(
            title = "అష్టకవర్గ చక్రం (SAV & BAV)",
            subtitle = "పారాశరీయ బిందు విశ్లేషణ",
            savGridTitle = "సర్వాష్టకవర్గం (SAV) — రాశి & భావ బిందువులు",
            bavTitle = "భిన్నాష్టకవర్గం (BAV) — 7 గ్రహాల 12 రాశి బిందువులు",
            insightsTitle = "లగ్నం నుండి భావాల వారీగా బిందు సారాంశం",
            colGraha = "గ్రహం",
            colTotal = "మొత్తం",
            rowSav = "సర్వాష్టక",
            highLabel = "బలమైనవి (≥ 30)",
            avgLabel = "మధ్యమం (25–29)",
            lowLabel = "తక్కువ (< 25)",
            grandTotal = "మొత్తం బిందువులు",
            housePrefix = "భా",
            lblName = "పేరు",
            lblDob = "జనన తేదీ",
            lblPlace = "స్థలం",
            lblLagna = "లగ్నం",
            lblRashi = "రాశి",
            footer = "అరుణోదయ దర్పణ · పారాశరీయ అష్టకవర్గం"
        )
        PatrikaLanguage.TA -> AvLabels(
            title = "அஷ்டகவர்க்க சக்கரம் (SAV & BAV)",
            subtitle = "பராசரர் பரல் பகுப்பாய்வு",
            savGridTitle = "சர்வாஷ்டகவர்க்கம் (SAV) — ராசி & பாவ பரல்கள்",
            bavTitle = "பின்னாஷ்டகவர்க்கம் (BAV) — 7 கிரகங்களின் 12 ராசி பரல்கள்",
            insightsTitle = "லக்னத்திலிருந்து பாவ வாரியான பரல் சுருக்கம்",
            colGraha = "கிரகம்",
            colTotal = "மொத்தம்",
            rowSav = "சர்வாஷ்டகம்",
            highLabel = "பலம் (≥ 30)",
            avgLabel = "சராசரி (25–29)",
            lowLabel = "குறைவு (< 25)",
            grandTotal = "மொத்த பரல்கள்",
            housePrefix = "பா",
            lblName = "பெயர்",
            lblDob = "பிறந்த தேதி",
            lblPlace = "இடம்",
            lblLagna = "லக்னம்",
            lblRashi = "ராசி",
            footer = "அருணோதய தர்ப்பணம் · பராசரர் அஷ்டகவர்க்கம்"
        )
        PatrikaLanguage.SA -> AvLabels(
            title = "अष्टकवर्गचक्रम् (SAV & BAV)",
            subtitle = "पाराशरीय बिन्दु विश्लेषणम्",
            savGridTitle = "सर्वाष्टकवर्गः (SAV) — राशिभावबिन्दवः",
            bavTitle = "भिन्नाष्टकवर्गः (BAV) — सप्तग्रहाणां द्वादशराशिबिन्दवः",
            insightsTitle = "लग्नात् भावानुसार बिन्दुसारांशः",
            colGraha = "ग्रहः",
            colTotal = "योगः",
            rowSav = "सर्वाष्टक",
            highLabel = "बलयुक्तम् (≥ 30)",
            avgLabel = "मध्यमम् (25–29)",
            lowLabel = "अल्पम् (< 25)",
            grandTotal = "सकलबिन्दवः",
            housePrefix = "भा",
            lblName = "नाम",
            lblDob = "जन्मतिथिः",
            lblPlace = "स्थानम्",
            lblLagna = "लग्नम्",
            lblRashi = "राशिः",
            footer = "अरुणोदयदर्पणः · पाराशरीय अष्टकवर्गः"
        )
        PatrikaLanguage.EN -> AvLabels(
            title = "Ashtakavarga Chakra (SAV & BAV)",
            subtitle = "Classical Parashari Bindu Analysis",
            savGridTitle = "Sarvashtakavarga (SAV) — South Indian Rashi & House Totals",
            bavTitle = "Bhinnashtakavarga (BAV) — 7 Grahas across 12 Rashis",
            insightsTitle = "House-wise Bindu Summary (from Lagna)",
            colGraha = "Graha",
            colTotal = "Total",
            rowSav = "SAV Total",
            highLabel = "Strong (≥ 30)",
            avgLabel = "Average (25–29)",
            lowLabel = "Low (< 25)",
            grandTotal = "Grand Total",
            housePrefix = "H",
            lblName = "Name",
            lblDob = "Birth",
            lblPlace = "Place",
            lblLagna = "Lagna",
            lblRashi = "Rashi",
            footer = "Arunodaya Darpana · Classical BPHS Ashtakavarga"
        )
    }

    private fun typefaceFor(context: Context, lang: PatrikaLanguage): Typeface {
        val resId = when (lang) {
            PatrikaLanguage.EN -> R.font.noto_serif
            PatrikaLanguage.KN -> R.font.noto_serif_kannada
            PatrikaLanguage.HI, PatrikaLanguage.SA -> R.font.noto_serif_devanagari
            PatrikaLanguage.TE -> R.font.noto_serif_telugu
            PatrikaLanguage.TA -> R.font.noto_serif_tamil
        }
        return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: Typeface.SERIF
    }

    private fun rashiShort(rIdx: Int, lang: PatrikaLanguage): String {
        if (lang == PatrikaLanguage.EN) {
            return listOf("Me", "Vr", "Mi", "Ka", "Si", "Kn", "Tu", "Vs", "Dh", "Mk", "Ku", "Mn")[rIdx]
        }
        val full = JyotishaLocalizer.rashi(rIdx, lang)
        return if (full.length > 3) full.take(3) else full
    }

    private fun planetEnum(pid: String): Planet = when (pid) {
        "SUN" -> Planet.SUN
        "MOON" -> Planet.MOON
        "MARS" -> Planet.MARS
        "MERCURY" -> Planet.MERCURY
        "JUPITER" -> Planet.JUPITER
        "VENUS" -> Planet.VENUS
        else -> Planet.SATURN
    }

    fun drawPage(
        context: Context,
        canvas: Canvas,
        data: JanmaPatrikaData,
        av: AshtakavargaData,
        useParchment: Boolean,
        language: PatrikaLanguage,
        pageLabel: String
    ) {
        val tf = typefaceFor(context, language)
        val lbl = labelsFor(language)
        val bg = if (useParchment) Color.rgb(250, 246, 238) else Color.WHITE
        canvas.drawColor(bg)

        // Frame
        canvas.drawRect(18f, 18f, PAGE_W - 18f, PAGE_H - 18f, Paint().apply {
            color = COLOR_MAROON; style = Paint.Style.STROKE; strokeWidth = 2.4f
        })
        canvas.drawRect(24f, 24f, PAGE_W - 24f, PAGE_H - 24f, Paint().apply {
            color = COLOR_GOLD; style = Paint.Style.STROKE; strokeWidth = 0.9f
        })

        // Footer
        canvas.drawLine(MARGIN_X, PAGE_H - 46f, PAGE_W - MARGIN_X, PAGE_H - 46f, Paint().apply {
            color = COLOR_BORDER; strokeWidth = 0.8f
        })
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_MUTED; textSize = 8.2f; typeface = tf }
        canvas.drawText(lbl.footer, MARGIN_X, PAGE_H - 33f, footPaint)
        footPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(pageLabel, PAGE_W - MARGIN_X, PAGE_H - 33f, footPaint)

        // Header
        var y = 48f
        val kirtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CRIMSON; textSize = 10f; typeface = Typeface.create(tf, Typeface.BOLD); textAlign = Paint.Align.CENTER
        }
        canvas.drawText("॥ ಶ್ರೀ ॥  ARUNODAYA DARPANA  ॥ श्री ॥", PAGE_W / 2f, y, kirtPaint)
        y += 21f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MAROON; textSize = 16.5f; typeface = Typeface.create(tf, Typeface.BOLD); textAlign = Paint.Align.CENTER
        }
        canvas.drawText(lbl.title, PAGE_W / 2f, y, titlePaint)
        y += 14f

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED; textSize = 9.5f; typeface = tf; textAlign = Paint.Align.CENTER
        }
        canvas.drawText(lbl.subtitle, PAGE_W / 2f, y, subPaint)
        y += 9f
        canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, Paint().apply { color = COLOR_GOLD; strokeWidth = 1.2f })
        y += 10f

        // Metadata box
        val boxH = 40f
        canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + boxH, Paint().apply { color = Color.rgb(245, 237, 224) })
        canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + boxH, Paint().apply {
            color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.8f
        })
        val lagnaName = JyotishaLocalizer.rashi(av.lagnaRashiIndex, language)
        val kvPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_INK; textSize = 8.8f; typeface = tf }
        canvas.drawText("${lbl.lblName}: ${data.name.ifBlank { "—" }}", MARGIN_X + 10f, y + 15f, kvPaint)
        canvas.drawText("${lbl.lblDob}: ${data.dobAndTimeDisplay}", MARGIN_X + CONTENT_W * 0.48f, y + 15f, kvPaint)
        canvas.drawText("${lbl.lblPlace}: ${data.birthPlace.take(28)}", MARGIN_X + 10f, y + 31f, kvPaint)
        canvas.drawText("${lbl.lblLagna}: $lagnaName   ·   ${lbl.lblRashi}: ${data.janmaRashiKn}", MARGIN_X + CONTENT_W * 0.48f, y + 31f, kvPaint)
        y += boxH + 16f

        // Section 1: SAV South Indian Grid
        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MAROON; textSize = 11f; typeface = Typeface.create(tf, Typeface.BOLD)
        }
        canvas.drawText(lbl.savGridTitle, MARGIN_X, y, secPaint)
        y += 8f

        val gridW = 336f
        val gridH = 216f
        val gx = (PAGE_W - gridW) / 2f
        val cw = gridW / 4f
        val ch = gridH / 4f

        val cells = listOf(
            Triple(0, 0, 11), Triple(0, 1, 0), Triple(0, 2, 1), Triple(0, 3, 2),
            Triple(1, 0, 10),                                    Triple(1, 3, 3),
            Triple(2, 0, 9),                                     Triple(2, 3, 4),
            Triple(3, 0, 8),  Triple(3, 1, 7), Triple(3, 2, 6), Triple(3, 3, 5)
        )
        cells.forEach { (r, c, rIdx) ->
            val cx = gx + c * cw
            val cy = y + r * ch
            val bindus = av.savByRashi[rIdx]
            val house = ((rIdx - av.lagnaRashiIndex + 12) % 12) + 1
            val isHigh = bindus >= 30
            val isLow = bindus < 25

            canvas.drawRect(cx, cy, cx + cw, cy + ch, Paint().apply {
                color = when {
                    isHigh -> COLOR_HIGH_BG
                    isLow -> COLOR_LOW_BG
                    else -> Color.rgb(255, 253, 249)
                }
            })
            canvas.drawRect(cx, cy, cx + cw, cy + ch, Paint().apply {
                color = when {
                    isHigh -> COLOR_HIGH_BORDER
                    isLow -> COLOR_LOW_BORDER
                    else -> Color.rgb(138, 115, 94)
                }
                style = Paint.Style.STROKE
                strokeWidth = if (isHigh || isLow) 1.3f else 0.8f
            })

            val rLabel = JyotishaLocalizer.rashi(rIdx, language)
            canvas.drawText(rLabel.take(8), cx + 5f, cy + 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MAROON; textSize = 7.4f; typeface = Typeface.create(tf, Typeface.BOLD)
            })
            canvas.drawText("${lbl.housePrefix}$house", cx + cw - 5f, cy + 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (house == 1) COLOR_CRIMSON else COLOR_MUTED
                textSize = 7.0f; typeface = tf; textAlign = Paint.Align.RIGHT
            })
            canvas.drawText(bindus.toString(), cx + cw / 2f, cy + ch / 2f + 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    isHigh -> COLOR_HIGH_TEXT
                    isLow -> COLOR_LOW_TEXT
                    else -> COLOR_INK
                }
                textSize = 18.5f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER
            })
            if (isHigh || isLow) {
                canvas.drawText(if (isHigh) "≥30 ★" else "<25 ▼", cx + cw / 2f, cy + ch - 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isHigh) COLOR_HIGH_TEXT else COLOR_LOW_TEXT
                    textSize = 6.4f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
                })
            }
        }
        // Center box
        canvas.drawRect(gx + cw, y + ch, gx + cw * 3f, y + ch * 3f, Paint().apply { color = Color.rgb(250, 243, 230) })
        canvas.drawRect(gx + cw, y + ch, gx + cw * 3f, y + ch * 3f, Paint().apply {
            color = Color.rgb(138, 115, 94); style = Paint.Style.STROKE; strokeWidth = 0.9f
        })
        canvas.drawText("SAV", gx + gridW / 2f, y + gridH / 2f - 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MAROON; textSize = 13.5f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER
        })
        canvas.drawText("${lbl.grandTotal}: ${av.savTotal}", gx + gridW / 2f, y + gridH / 2f + 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK; textSize = 11f; typeface = Typeface.create(tf, Typeface.BOLD); textAlign = Paint.Align.CENTER
        })
        canvas.drawText("(${lbl.lblLagna}: $lagnaName)", gx + gridW / 2f, y + gridH / 2f + 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED; textSize = 8f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        y += gridH + 10f

        // Legend pills
        var lx = MARGIN_X + 74f
        fun drawPill(bgC: Int, borderC: Int, textC: Int, text: String) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textC; textSize = 7.8f; typeface = Typeface.create(tf, Typeface.BOLD) }
            val pw = p.measureText(text) + 16f
            canvas.drawRect(lx, y, lx + pw, y + 15f, Paint().apply { color = bgC })
            canvas.drawRect(lx, y, lx + pw, y + 15f, Paint().apply { color = borderC; style = Paint.Style.STROKE; strokeWidth = 0.8f })
            canvas.drawText(text, lx + 8f, y + 10.5f, p)
            lx += pw + 14f
        }
        drawPill(COLOR_HIGH_BG, COLOR_HIGH_BORDER, COLOR_HIGH_TEXT, lbl.highLabel)
        drawPill(Color.rgb(255, 253, 249), COLOR_BORDER, COLOR_INK, lbl.avgLabel)
        drawPill(COLOR_LOW_BG, COLOR_LOW_BORDER, COLOR_LOW_TEXT, lbl.lowLabel)
        y += 28f

        // Section 2: Bar Chart
        val barBoxH = 74f
        canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + barBoxH, Paint().apply { color = Color.rgb(255, 253, 249) })
        canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + barBoxH, Paint().apply {
            color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.8f
        })
        val baseline = y + 54f
        val maxBar = 38f
        val step = (CONTENT_W - 20f) / 12f
        val refY = baseline - (28f / 44f) * maxBar
        canvas.drawLine(MARGIN_X + 8f, refY, PAGE_W - MARGIN_X - 8f, refY, Paint().apply {
            color = Color.rgb(122, 104, 85); strokeWidth = 0.7f; pathEffect = DashPathEffect(floatArrayOf(3f, 3f), 0f)
        })
        for (r in 0..11) {
            val b = av.savByRashi[r]
            val bh = (b / 44f * maxBar).coerceIn(5f, maxBar)
            val bx = MARGIN_X + 10f + r * step + step * 0.22f
            val bw = step * 0.56f
            canvas.drawRect(bx, baseline - bh, bx + bw, baseline, Paint().apply {
                color = when {
                    b >= 30 -> Color.rgb(46, 125, 82)
                    b < 25 -> Color.rgb(176, 58, 46)
                    else -> Color.rgb(184, 148, 86)
                }
            })
            canvas.drawText(b.toString(), bx + bw / 2f, baseline - bh - 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    b >= 30 -> COLOR_HIGH_TEXT
                    b < 25 -> COLOR_LOW_TEXT
                    else -> COLOR_INK
                }
                textSize = 7.6f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
            })
            canvas.drawText(rashiShort(r, language), bx + bw / 2f, baseline + 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MAROON; textSize = 7.1f; typeface = tf; textAlign = Paint.Align.CENTER
            })
        }
        y += barBoxH + 18f

        // Section 3: BAV Table
        canvas.drawText(lbl.bavTitle, MARGIN_X, y, secPaint)
        y += 8f

        val firstW = 72f
        val totalW = 42f
        val rColW = (CONTENT_W - firstW - totalW) / 12f
        val headerH = 22f
        val rowH = 21f

        canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + headerH, Paint().apply { color = COLOR_MAROON })
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 253, 248); textSize = 7.8f; typeface = Typeface.create(tf, Typeface.BOLD)
        }
        canvas.drawText(lbl.colGraha, MARGIN_X + 6f, y + 14.5f, thPaint)
        thPaint.textAlign = Paint.Align.CENTER
        for (r in 0..11) {
            canvas.drawText(rashiShort(r, language), MARGIN_X + firstW + r * rColW + rColW / 2f, y + 14.5f, thPaint)
        }
        canvas.drawText(lbl.colTotal, MARGIN_X + firstW + 12 * rColW + totalW / 2f, y + 14.5f, thPaint)
        y += headerH

        av.bavRows.forEachIndexed { idx, row ->
            canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + rowH, Paint().apply {
                color = if (idx % 2 == 0) Color.rgb(255, 253, 249) else Color.rgb(250, 243, 230)
            })
            canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + rowH, Paint().apply {
                color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.6f
            })
            val pName = JyotishaLocalizer.planet(planetEnum(row.planetId), language).full
            canvas.drawText(pName, MARGIN_X + 6f, y + 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MAROON; textSize = 8.0f; typeface = Typeface.create(tf, Typeface.BOLD)
            })
            for (r in 0..11) {
                val v = row.bindus[r]
                val cx = MARGIN_X + firstW + r * rColW
                if (v >= 5 || v <= 2) {
                    canvas.drawRect(cx + 0.5f, y + 0.5f, cx + rColW - 0.5f, y + rowH - 0.5f, Paint().apply {
                        color = if (v >= 5) Color.rgb(232, 244, 236) else Color.rgb(252, 235, 234)
                    })
                }
                canvas.drawText(v.toString(), cx + rColW / 2f, y + 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = when {
                        v >= 5 -> COLOR_HIGH_TEXT
                        v <= 2 -> COLOR_LOW_TEXT
                        else -> COLOR_INK
                    }
                    textSize = 8.5f; typeface = Typeface.create(Typeface.DEFAULT, if (v >= 5 || v <= 2) Typeface.BOLD else Typeface.NORMAL); textAlign = Paint.Align.CENTER
                })
                canvas.drawLine(cx, y, cx, y + rowH, Paint().apply { color = Color.rgb(231, 216, 197); strokeWidth = 0.5f })
            }
            val totX = MARGIN_X + firstW + 12 * rColW
            canvas.drawLine(totX, y, totX, y + rowH, Paint().apply { color = COLOR_BORDER; strokeWidth = 0.7f })
            canvas.drawText(row.total.toString(), totX + totalW / 2f, y + 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MAROON; textSize = 8.6f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
            })
            y += rowH
        }

        // SAV Total row
        val savRowH = 24f
        canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + savRowH, Paint().apply { color = Color.rgb(239, 227, 207) })
        canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + savRowH, Paint().apply {
            color = COLOR_MAROON; style = Paint.Style.STROKE; strokeWidth = 1.2f
        })
        canvas.drawText(lbl.rowSav, MARGIN_X + 6f, y + 15.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MAROON; textSize = 8.0f; typeface = Typeface.create(tf, Typeface.BOLD)
        })
        for (r in 0..11) {
            val v = av.savByRashi[r]
            val cx = MARGIN_X + firstW + r * rColW
            val isHigh = v >= 30
            val isLow = v < 25
            if (isHigh || isLow) {
                canvas.drawRect(cx + 0.5f, y + 0.8f, cx + rColW - 0.5f, y + savRowH - 0.8f, Paint().apply {
                    color = if (isHigh) Color.rgb(211, 236, 217) else Color.rgb(246, 215, 213)
                })
            }
            canvas.drawText(v.toString(), cx + rColW / 2f, y + 15.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    isHigh -> COLOR_HIGH_TEXT
                    isLow -> COLOR_LOW_TEXT
                    else -> COLOR_INK
                }
                textSize = 9.0f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
            })
        }
        val totX = MARGIN_X + firstW + 12 * rColW
        canvas.drawText(av.savTotal.toString(), totX + totalW / 2f, y + 15.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MAROON; textSize = 9.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
        })
        y += savRowH + 20f

        // Section 4: House-wise summary
        canvas.drawText(lbl.insightsTitle, MARGIN_X, y, secPaint)
        y += 8f

        fun formatGroup(list: List<com.example.astrology.AshtakavargaHouseSummary>): String =
            if (list.isEmpty()) "—"
            else list.joinToString("   ·   ") {
                val rn = JyotishaLocalizer.rashi(it.rashiIndex, language)
                "${lbl.housePrefix}${it.house} ($rn: ${it.bindus})"
            }

        fun drawBox(title: String, body: String, bgC: Int, borderC: Int, titleC: Int) {
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_INK; textSize = 8.4f; typeface = tf }
            val layout = StaticLayout.Builder.obtain(body, 0, body.length, bodyPaint, (CONTENT_W - 20f).toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(1.5f, 1.15f)
                .setIncludePad(false)
                .build()
            val bh = 22f + layout.height + 8f
            canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + bh, Paint().apply { color = bgC })
            canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + bh, Paint().apply {
                color = borderC; style = Paint.Style.STROKE; strokeWidth = 0.9f
            })
            canvas.drawText(title, MARGIN_X + 10f, y + 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = titleC; textSize = 8.4f; typeface = Typeface.create(tf, Typeface.BOLD)
            })
            canvas.save()
            canvas.translate(MARGIN_X + 10f, y + 19f)
            layout.draw(canvas)
            canvas.restore()
            y += bh + 7f
        }

        drawBox(lbl.highLabel, formatGroup(av.highHouses), Color.rgb(235, 246, 238), COLOR_HIGH_BORDER, COLOR_HIGH_TEXT)
        drawBox(lbl.avgLabel, formatGroup(av.avgHouses), Color.rgb(255, 253, 249), COLOR_BORDER, COLOR_MUTED)
        drawBox(lbl.lowLabel, formatGroup(av.lowHouses), Color.rgb(253, 238, 238), COLOR_LOW_BORDER, COLOR_LOW_TEXT)
    }
}
