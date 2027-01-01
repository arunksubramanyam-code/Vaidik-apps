package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.astrology.panchanga.CalendarDayCell

enum class PanchangaIconKind {
    GANESHA,
    GANESHA_SANKASHTAHARA,
    SHIVA_LINGA,
    BILVA_LINGA,
    PONGAL_POT,
    KALASHA,
    DIYA,
    FLUTE_FEATHER,
    TULASI,
    BOW_ARROW,
    SANKRANTI_SUN,
    MOON_FULL,
    MOON_NEW
}

data class CalendarResolvedIcon(
    val id: String,
    val kind: PanchangaIconKind,
    val label: String,
    val priority: Int
)

/**
 * Resolves festival icons strictly by ID/event type (never translated text)
 * so switching scripts never breaks icon matching.
 */
fun getFestivalIconKind(festivalId: String, eventType: String = ""): PanchangaIconKind {
    val id = festivalId.lowercase()
    val type = eventType.lowercase()
    return when {
        id == "makara_sankranti" || id == "pongal" || type == "makara_sankranti" -> PanchangaIconKind.PONGAL_POT
        id == "ugadi" || id == "navaratri_start" -> PanchangaIconKind.KALASHA
        id == "deepavali" || id == "kartika_purnima" -> PanchangaIconKind.DIYA
        id == "janmashtami" -> PanchangaIconKind.FLUTE_FEATHER
        id == "mahashivaratri" -> PanchangaIconKind.BILVA_LINGA
        id == "vijayadashami" || id == "ramanavami" -> PanchangaIconKind.BOW_ARROW
        id == "sankashtahara" || id == "angaraka_sankashtahara" -> PanchangaIconKind.GANESHA_SANKASHTAHARA
        id == "shukla_chaturthi" || id == "ganesha_chaturthi" -> PanchangaIconKind.GANESHA
        id == "pradosha" || id == "masa_shivaratri" -> PanchangaIconKind.SHIVA_LINGA
        id == "ekadashi_shukla" || id == "ekadashi_krishna" || id == "ekadashi" -> PanchangaIconKind.TULASI
        id == "sankranti" || type == "sankranti" -> PanchangaIconKind.SANKRANTI_SUN
        id == "purnima" -> PanchangaIconKind.MOON_FULL
        id == "amavasya" -> PanchangaIconKind.MOON_NEW
        type == "major" || type == "festival" -> PanchangaIconKind.DIYA
        else -> PanchangaIconKind.KALASHA
    }
}

fun resolveCalendarCellIcons(cell: CalendarDayCell): List<CalendarResolvedIcon> {
    val list = mutableListOf<CalendarResolvedIcon>()
    val seen = mutableSetOf<String>()
    fun add(priority: Int, id: String, type: String, label: String) {
        if (seen.add(id)) {
            list += CalendarResolvedIcon(id, getFestivalIconKind(id, type), label, priority)
        }
    }

    cell.festivals.forEach { f ->
        val fid = f.id.lowercase()
        val label = f.fullTitle.ifBlank { f.shortTitle }
        when {
            fid in setOf("ugadi", "janmashtami", "navaratri_start", "vijayadashami", "deepavali", "mahashivaratri", "ramanavami", "ganesha_chaturthi") ->
                add(1, fid, "major", label)
            fid == "sankashtahara" || fid == "angaraka_sankashtahara" ->
                add(2, fid, "vrata", label)
            fid == "pradosha" || fid == "masa_shivaratri" ->
                add(3, fid, "vrata", label)
            fid == "ekadashi_shukla" || fid == "ekadashi_krishna" ->
                add(4, fid, "vrata", label)
            f.tier == 1 ->
                add(1, fid, "major", label)
        }
    }

    if (cell.isSankranti) {
        if (cell.sunSign == 8) {
            add(1, "makara_sankranti", "makara_sankranti", "Makara Saṅkrānti / Pongal")
        } else {
            add(5, "sankranti", "sankranti", "Sūrya Saṅkrānti")
        }
    }

    if (cell.tithiLabel.contains("Śukla") && cell.tithiLabel.contains("Caturthī")) {
        add(2, "shukla_chaturthi", "vrata", "Śukla Caturthī")
    }

    return list.sortedBy { it.priority }
}

private data class IconPalette(
    val fg: Color,
    val accent: Color,
    val soft: Color,
    val flame: Color,
    val leaf: Color,
    val crimson: Color,
    val rice: Color
)

private fun iconPalette(inverted: Boolean): IconPalette = if (inverted) {
    IconPalette(
        fg = Color(0xFFFDE68A),
        accent = Color(0xFFFFF8EC),
        soft = Color(0xFF3E262A),
        flame = Color(0xFFFCD34D),
        leaf = Color(0xFFA7F3D0),
        crimson = Color(0xFFFCA5A5),
        rice = Color(0xFFFFF8EC)
    )
} else {
    IconPalette(
        fg = Color(0xFF4A1219),
        accent = Color(0xFFC79A3B),
        soft = Color(0xFFFFFDF7),
        flame = Color(0xFFD97706),
        leaf = Color(0xFF2D6A4F),
        crimson = Color(0xFF8B2320),
        rice = Color(0xFFFFFFFF)
    )
}

@Composable
fun PanchangaVectorIcon(
    kind: PanchangaIconKind,
    size: Dp = 28.dp,
    inverted: Boolean = false,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val pal = iconPalette(inverted)
    val baseMod = modifier
        .size(size)
        .let { m ->
            if (contentDescription != null) m.semantics { this.contentDescription = contentDescription }
            else m
        }

    Canvas(modifier = baseMod) {
        val u = this.size.minDimension / 32f
        when (kind) {
            PanchangaIconKind.GANESHA -> drawGanesha(u, pal, sankashtahara = false)
            PanchangaIconKind.GANESHA_SANKASHTAHARA -> drawGanesha(u, pal, sankashtahara = true)
            PanchangaIconKind.SHIVA_LINGA -> drawShivaLinga(u, pal, withBilva = false)
            PanchangaIconKind.BILVA_LINGA -> drawShivaLinga(u, pal, withBilva = true)
            PanchangaIconKind.PONGAL_POT -> drawPongalPot(u, pal)
            PanchangaIconKind.KALASHA -> drawKalasha(u, pal)
            PanchangaIconKind.DIYA -> drawDiya(u, pal)
            PanchangaIconKind.FLUTE_FEATHER -> drawFluteFeather(u, pal)
            PanchangaIconKind.TULASI -> drawTulasi(u, pal)
            PanchangaIconKind.BOW_ARROW -> drawBowArrow(u, pal)
            PanchangaIconKind.SANKRANTI_SUN -> drawSun(u, pal)
            PanchangaIconKind.MOON_FULL -> {
                drawCircle(Color(0xFFFDE9A8), radius = 11f * u, center = Offset(16f * u, 16f * u))
                drawCircle(Color(0xFF4A1219), radius = 11f * u, center = Offset(16f * u, 16f * u), style = Stroke(2f * u))
            }
            PanchangaIconKind.MOON_NEW -> {
                drawCircle(Color(0xFF2B1B1E), radius = 11f * u, center = Offset(16f * u, 16f * u))
                drawCircle(Color(0xFFEBC86E), radius = 11f * u, center = Offset(16f * u, 16f * u), style = Stroke(2f * u))
            }
        }
    }
}

private fun DrawScope.drawGanesha(u: Float, p: IconPalette, sankashtahara: Boolean) {
    // Crown
    val crown = Path().apply {
        moveTo(12f * u, 10.5f * u)
        lineTo(16f * u, 3.6f * u)
        lineTo(20f * u, 10.5f * u)
        close()
    }
    drawPath(crown, p.accent)
    drawPath(crown, p.fg, style = Stroke(1.5f * u, join = StrokeJoin.Round))
    // Ears
    drawOval(p.fg, topLeft = Offset(3.4f * u, 10.6f * u), size = Size(8.2f * u, 10.8f * u))
    drawOval(p.fg, topLeft = Offset(20.4f * u, 10.6f * u), size = Size(8.2f * u, 10.8f * u))
    // Head
    drawCircle(p.fg, radius = 6.5f * u, center = Offset(16f * u, 15.2f * u))
    // Trunk
    val trunk = Path().apply {
        moveTo(14.5f * u, 18.2f * u)
        cubicTo(14.2f * u, 22.8f * u, 14.8f * u, 26.2f * u, 18.2f * u, 26.5f * u)
        cubicTo(21.2f * u, 26.8f * u, 22.5f * u, 24.4f * u, 20.6f * u, 23f * u)
    }
    drawPath(trunk, p.fg, style = Stroke(3.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Tilak + eyes
    drawLine(p.accent, Offset(16f * u, 11.4f * u), Offset(16f * u, 14.4f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
    drawCircle(p.soft, radius = 1.1f * u, center = Offset(13.4f * u, 15.2f * u))
    drawCircle(p.soft, radius = 1.1f * u, center = Offset(18.6f * u, 15.2f * u))
    if (sankashtahara) {
        drawCircle(p.accent, radius = 3.2f * u, center = Offset(26.5f * u, 6.2f * u))
        drawCircle(p.soft, radius = 2.6f * u, center = Offset(27.8f * u, 5.2f * u))
    }
}

private fun DrawScope.drawShivaLinga(u: Float, p: IconPalette, withBilva: Boolean) {
    val lx = if (withBilva) 9.5f else 10.5f
    val lw = if (withBilva) 10.4f else 11f
    val linga = Path().apply {
        moveTo(lx * u, 21f * u)
        lineTo(lx * u, 11.6f * u)
        cubicTo(lx * u, 5.4f * u, (lx + lw) * u, 5.4f * u, (lx + lw) * u, 11.6f * u)
        lineTo((lx + lw) * u, 21f * u)
        close()
    }
    drawPath(linga, p.fg)
    listOf(11.6f, 14.1f, 16.6f).forEach { y ->
        drawLine(p.accent, Offset((lx + 2f) * u, y * u), Offset((lx + lw - 2f) * u, y * u), strokeWidth = 1.45f * u, cap = StrokeCap.Round)
    }
    drawCircle(p.soft, radius = 1.1f * u, center = Offset((lx + lw / 2f) * u, 14.1f * u))
    // Pedestal
    drawRoundRect(p.fg, topLeft = Offset(4f * u, 20.5f * u), size = Size(23.5f * u, 3.2f * u), cornerRadius = CornerRadius(1.2f * u))
    drawRoundRect(p.accent, topLeft = Offset(7f * u, 23.7f * u), size = Size(16.5f * u, 3.2f * u), cornerRadius = CornerRadius(1.2f * u))
    drawRoundRect(p.fg, topLeft = Offset(7f * u, 23.7f * u), size = Size(16.5f * u, 3.2f * u), cornerRadius = CornerRadius(1.2f * u), style = Stroke(1.2f * u))
    drawLine(p.fg, Offset(5.2f * u, 28.2f * u), Offset(25.2f * u, 28.2f * u), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
    if (withBilva) {
        drawOval(p.leaf, topLeft = Offset(22.4f * u, 3f * u), size = Size(4.2f * u, 6.2f * u))
        drawOval(p.leaf, topLeft = Offset(19.6f * u, 6.8f * u), size = Size(4.4f * u, 3.4f * u))
        drawOval(p.leaf, topLeft = Offset(25f * u, 6.8f * u), size = Size(4.4f * u, 3.4f * u))
        drawLine(p.leaf, Offset(24.5f * u, 9f * u), Offset(24.5f * u, 13f * u), strokeWidth = 1.5f * u, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawPongalPot(u: Float, p: IconPalette) {
    // Sugarcane stalks
    drawLine(p.leaf, Offset(4f * u, 27f * u), Offset(10.5f * u, 4.5f * u), strokeWidth = 3f * u, cap = StrokeCap.Round)
    drawLine(p.leaf, Offset(28f * u, 27f * u), Offset(21.5f * u, 4.5f * u), strokeWidth = 3f * u, cap = StrokeCap.Round)
    // Overflowing foam
    drawCircle(p.rice, radius = 4.6f * u, center = Offset(16f * u, 11.4f * u))
    drawCircle(p.rice, radius = 3f * u, center = Offset(11.6f * u, 13f * u))
    drawCircle(p.rice, radius = 3f * u, center = Offset(20.4f * u, 13f * u))
    drawCircle(p.fg, radius = 4.6f * u, center = Offset(16f * u, 11.4f * u), style = Stroke(1.2f * u))
    // Pot body
    drawOval(p.crimson, topLeft = Offset(7f * u, 15.6f * u), size = Size(18f * u, 13f * u))
    drawOval(p.fg, topLeft = Offset(7f * u, 15.6f * u), size = Size(18f * u, 13f * u), style = Stroke(1.6f * u))
    // Rim
    drawRoundRect(p.accent, topLeft = Offset(9.5f * u, 13.8f * u), size = Size(13f * u, 3f * u), cornerRadius = CornerRadius(1.3f * u))
    drawRoundRect(p.fg, topLeft = Offset(9.5f * u, 13.8f * u), size = Size(13f * u, 3f * u), cornerRadius = CornerRadius(1.3f * u), style = Stroke(1.3f * u))
}

private fun DrawScope.drawKalasha(u: Float, p: IconPalette) {
    // Mango leaves
    val leftLeaf = Path().apply {
        moveTo(16f * u, 12.2f * u); lineTo(7.8f * u, 7f * u); lineTo(12.2f * u, 12.6f * u); close()
    }
    val rightLeaf = Path().apply {
        moveTo(16f * u, 12.2f * u); lineTo(24.2f * u, 7f * u); lineTo(19.8f * u, 12.6f * u); close()
    }
    drawPath(leftLeaf, p.leaf)
    drawPath(rightLeaf, p.leaf)
    // Coconut
    drawOval(p.crimson, topLeft = Offset(11.6f * u, 3.6f * u), size = Size(8.8f * u, 9.6f * u))
    drawOval(p.fg, topLeft = Offset(11.6f * u, 3.6f * u), size = Size(8.8f * u, 9.6f * u), style = Stroke(1.4f * u))
    // Rim + pot
    drawRoundRect(p.accent, topLeft = Offset(10.4f * u, 11.6f * u), size = Size(11.2f * u, 2.8f * u), cornerRadius = CornerRadius(1.2f * u))
    drawRoundRect(p.fg, topLeft = Offset(10.4f * u, 11.6f * u), size = Size(11.2f * u, 2.8f * u), cornerRadius = CornerRadius(1.2f * u), style = Stroke(1.3f * u))
    drawOval(p.accent, topLeft = Offset(7.8f * u, 14.2f * u), size = Size(16.4f * u, 14.2f * u))
    drawOval(p.fg, topLeft = Offset(7.8f * u, 14.2f * u), size = Size(16.4f * u, 14.2f * u), style = Stroke(1.6f * u))
    drawCircle(p.fg, radius = 2.2f * u, center = Offset(16f * u, 21.2f * u))
}

private fun DrawScope.drawDiya(u: Float, p: IconPalette) {
    val flame = Path().apply {
        moveTo(16f * u, 3.4f * u)
        cubicTo(21.4f * u, 9.2f * u, 21.2f * u, 16.5f * u, 16f * u, 17.5f * u)
        cubicTo(10.8f * u, 16.5f * u, 10.6f * u, 9.2f * u, 16f * u, 3.4f * u)
        close()
    }
    drawPath(flame, p.flame)
    drawPath(flame, p.fg, style = Stroke(1.4f * u, join = StrokeJoin.Round))
    drawCircle(p.rice, radius = 2.1f * u, center = Offset(16f * u, 13.4f * u))
    val bowl = Path().apply {
        moveTo(4.2f * u, 19.2f * u)
        lineTo(27.8f * u, 19.2f * u)
        cubicTo(26.5f * u, 25.8f * u, 22.2f * u, 28.2f * u, 16f * u, 28.2f * u)
        cubicTo(9.8f * u, 28.2f * u, 5.5f * u, 25.8f * u, 4.2f * u, 19.2f * u)
        close()
    }
    drawPath(bowl, p.crimson)
    drawPath(bowl, p.fg, style = Stroke(1.6f * u, join = StrokeJoin.Round))
    drawOval(p.accent, topLeft = Offset(5.8f * u, 17.2f * u), size = Size(20.4f * u, 4f * u))
    drawOval(p.fg, topLeft = Offset(5.8f * u, 17.2f * u), size = Size(20.4f * u, 4f * u), style = Stroke(1.2f * u))
}

private fun DrawScope.drawFluteFeather(u: Float, p: IconPalette) {
    drawLine(p.leaf, Offset(21.5f * u, 15.5f * u), Offset(24.8f * u, 7.2f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
    drawOval(p.leaf, topLeft = Offset(19.6f * u, 2.8f * u), size = Size(8.4f * u, 9.6f * u))
    drawOval(p.accent, topLeft = Offset(21.6f * u, 4.8f * u), size = Size(4.4f * u, 5.4f * u))
    drawCircle(p.fg, radius = 1.25f * u, center = Offset(23.8f * u, 7.8f * u))
    rotate(degrees = -14f, pivot = Offset(16f * u, 20.6f * u)) {
        drawRoundRect(p.accent, topLeft = Offset(2.8f * u, 18.2f * u), size = Size(26.4f * u, 4.8f * u), cornerRadius = CornerRadius(2.4f * u))
        drawRoundRect(p.fg, topLeft = Offset(2.8f * u, 18.2f * u), size = Size(26.4f * u, 4.8f * u), cornerRadius = CornerRadius(2.4f * u), style = Stroke(1.6f * u))
    }
    listOf(10.5f to 22f, 14.6f to 21f, 18.7f to 20f, 22.8f to 19f).forEach { (cx, cy) ->
        drawCircle(p.fg, radius = 1.15f * u, center = Offset(cx * u, cy * u))
    }
}

private fun DrawScope.drawTulasi(u: Float, p: IconPalette) {
    drawLine(p.fg, Offset(16f * u, 28.4f * u), Offset(16f * u, 10.5f * u), strokeWidth = 2f * u, cap = StrokeCap.Round)
    val top = Path().apply {
        moveTo(16f * u, 3.5f * u)
        cubicTo(20.6f * u, 7f * u, 20.6f * u, 11.4f * u, 16f * u, 15f * u)
        cubicTo(11.4f * u, 11.4f * u, 11.4f * u, 7f * u, 16f * u, 3.5f * u)
        close()
    }
    val left = Path().apply {
        moveTo(4.2f * u, 14.5f * u)
        cubicTo(9.4f * u, 13.8f * u, 13.6f * u, 16.4f * u, 15.5f * u, 21.5f * u)
        cubicTo(9.8f * u, 23f * u, 5.4f * u, 20.2f * u, 4.2f * u, 14.5f * u)
        close()
    }
    val right = Path().apply {
        moveTo(27.8f * u, 14.5f * u)
        cubicTo(22.6f * u, 13.8f * u, 18.4f * u, 16.4f * u, 16.5f * u, 21.5f * u)
        cubicTo(22.2f * u, 23f * u, 26.6f * u, 20.2f * u, 27.8f * u, 14.5f * u)
        close()
    }
    listOf(top, left, right).forEach { path ->
        drawPath(path, p.leaf)
        drawPath(path, p.fg, style = Stroke(1.4f * u, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawBowArrow(u: Float, p: IconPalette) {
    val bow = Path().apply {
        moveTo(10.5f * u, 4.2f * u)
        cubicTo(22f * u, 8.2f * u, 22f * u, 23.8f * u, 10.5f * u, 27.8f * u)
    }
    drawPath(bow, p.fg, style = Stroke(3.2f * u, cap = StrokeCap.Round))
    drawLine(p.accent, Offset(10.5f * u, 4.8f * u), Offset(10.5f * u, 27.2f * u), strokeWidth = 1.5f * u)
    drawLine(p.crimson, Offset(5f * u, 16f * u), Offset(26.5f * u, 16f * u), strokeWidth = 2.4f * u, cap = StrokeCap.Round)
    val head = Path().apply {
        moveTo(22.8f * u, 12f * u); lineTo(27.6f * u, 16f * u); lineTo(22.8f * u, 20f * u)
    }
    drawPath(head, p.fg, style = Stroke(2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawSun(u: Float, p: IconPalette) {
    drawCircle(p.accent, radius = 6.4f * u, center = Offset(16f * u, 16f * u))
    drawCircle(p.fg, radius = 6.4f * u, center = Offset(16f * u, 16f * u), style = Stroke(1.8f * u))
    val rays = listOf(
        16f to 3f to (16f to 7.2f),
        16f to 24.8f to (16f to 29f),
        3f to 16f to (7.2f to 16f),
        24.8f to 16f to (29f to 16f),
        6.8f to 6.8f to (9.8f to 9.8f),
        22.2f to 22.2f to (25.2f to 25.2f),
        25.2f to 6.8f to (22.2f to 9.8f),
        9.8f to 22.2f to (6.8f to 25.2f)
    )
    rays.forEach { (start, end) ->
        drawLine(p.flame, Offset(start.first * u, start.second * u), Offset(end.first * u, end.second * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
    }
}
