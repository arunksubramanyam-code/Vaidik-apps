package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astrology.panchanga.CalendarDayCell
import com.example.astrology.panchanga.MonthCalendarGrid
import com.example.astrology.panchanga.PanchangaMonthSystem
import com.example.ephemeris.CivilDate
import com.example.ui.components.PanchangaIconKind
import com.example.ui.components.PanchangaVectorIcon
import com.example.ui.components.getFestivalIconKind
import com.example.ui.components.resolveCalendarCellIcons

private val CalMaroon = Color(0xFF4D1514)
private val CalMaroonDark = Color(0xFF3E1211)
private val CalCrimson = Color(0xFF8B2320)
private val CalSunRed = Color(0xFFB3261E)
private val CalGold = Color(0xFFC79A3B)
private val CalGoldBright = Color(0xFFFCD34D)
private val CalIvory = Color(0xFFFFFDF7)
private val CalWarm = Color(0xFFF5ECE0)
private val CalBorder = Color(0xFFDECBB5)
private val CalInk = Color(0xFF201A17)
private val CalMuted = Color(0xFF62534A)
private val CalEmpty = Color(0xFFF1E8DA)
private val CalSunBg = Color(0xFFFBF1EE)
private val CalSelectedBg = Color(0xFFF6DFB0)
private val CalPurnimaBg = Brush.verticalGradient(listOf(Color(0xFFFFF5CC), Color(0xFFFDE9A8), Color(0xFFF7DA82)))
private val CalAmavasyaBg = Brush.verticalGradient(listOf(Color(0xFFEAE1E8), Color(0xFFD9CCD7)))
private val CalAmavasyaSwatch = Color(0xFFD9CCD7)
private val CalAmavasyaText = Color(0xFF3D1A22)
private val CalAmavasyaSub = Color(0xFF512835)
private val CalAmavasyaSun = Color(0xFF9E1F1E)
private val CalPurnimaInk = Color(0xFF4A1219)
private val CalTodayRing = Color(0xFFC79A3B)
private val CalSelectedRing = Color(0xFFB8522A)
private val CalGridCanvas = Color(0xFFF4ECE0)
private val CalEmptyTile = Color(0x47DECBB5)

private val DOW_LABELS = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanchangaCalendarView(
    grid: MonthCalendarGrid,
    todayIso: String,
    selectedIso: String,
    onSelectDate: (String) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenFullPanchanga: (CivilDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDay = grid.days.firstOrNull { it.dateIso == selectedIso } ?: grid.days.firstOrNull()
    val monthShort = grid.gregTitle.take(3)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!grid.engineVerified) {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("dp_vakya_pending_card"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF2A1612),
                border = BorderStroke(1.dp, Color(0xFFE9C06B))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Vākya Pañcāṅga — Pending Verified Table",
                        color = CalGoldBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${grid.engineNotice ?: "Vākya 248-row Candravākya table pending verified import"}. Switch to Dṛg Gaṇita or Sūrya Siddhānta to view the populated Kāladarśaka wall calendar.",
                        color = Color(0xFFFFF8EC),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Printed Karnataka Wall-Calendar Sheet
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = CalIvory,
            border = BorderStroke(1.5.dp, CalGold)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Deep Maroon Masthead Band
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(CalMaroonDark, CalMaroon, CalCrimson)))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onPrevMonth,
                            modifier = Modifier
                                .border(1.dp, CalGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .testTag("dp_cal_prev_month_btn")
                        ) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month", tint = CalGoldBright)
                        }
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = grid.gregTitle,
                                color = CalGoldBright,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (grid.overlapLabel.isNotBlank()) {
                                val sysSuffix = if (grid.monthSystem == PanchangaMonthSystem.SAURAMANA) "Sauramāna" else "Amānta"
                                Text(
                                    text = "${grid.overlapLabel} ($sysSuffix)",
                                    color = Color(0xFFFFF8EC),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier
                                .border(1.dp, CalGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .testTag("dp_cal_next_month_btn")
                        ) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month", tint = CalGoldBright)
                        }
                    }
                    HorizontalDivider(color = CalGold.copy(alpha = 0.3f), thickness = 1.dp)
                    Text(
                        text = grid.samvLine.ifBlank { grid.engineId.displayName },
                        color = Color(0xFFFDE68A),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Vertical-column calendar grid: weekdays on the LEFT, dates flow top-to-bottom per week
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CalGridCanvas)
                        .padding(5.dp)
                ) {
                    val isExpanded = maxWidth >= 600.dp
                    val dowColWidth = if (isExpanded) 74.dp else 42.dp
                    val tileGap = if (isExpanded) 7.dp else 3.dp
                    val totalSlots = grid.firstWeekday + grid.totalDays
                    val numWeeks = (totalSlots + 6) / 7
                    val rowMinHeight = if (isExpanded) 92.dp else 76.dp

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(tileGap)
                    ) {
                        for (row in 0 until 7) {
                            val isSunRow = row == 0
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(tileGap)
                            ) {
                                // Left weekday pill
                                Box(
                                    modifier = Modifier
                                        .width(dowColWidth)
                                        .fillMaxHeight()
                                        .heightIn(min = rowMinHeight)
                                        .background(
                                            brush = if (isSunRow) {
                                                Brush.verticalGradient(listOf(Color(0xFFA12420), Color(0xFF7F1815)))
                                            } else {
                                                Brush.verticalGradient(listOf(CalMaroon, CalMaroonDark))
                                            },
                                            shape = RoundedCornerShape(if (isExpanded) 13.dp else 11.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = DOW_LABELS[row],
                                        color = if (isSunRow) Color(0xFFFFF8EC) else Color(0xFFFDE68A),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (isExpanded) 13.sp else 10.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }

                                // Week columns
                                for (col in 0 until numWeeks) {
                                    val dayIndex = col * 7 + row - grid.firstWeekday
                                    val cell = if (dayIndex in grid.days.indices) grid.days[dayIndex] else null
                                    if (cell == null) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .heightIn(min = rowMinHeight)
                                                .background(
                                                    CalEmptyTile,
                                                    RoundedCornerShape(if (isExpanded) 14.dp else 10.dp)
                                                )
                                        )
                                    } else {
                                        WallCalendarDayCell(
                                            cell = cell,
                                            isToday = cell.dateIso == todayIso,
                                            isSelected = cell.dateIso == selectedIso,
                                            isExpanded = isExpanded,
                                            numWeeks = numWeeks,
                                            verified = grid.engineVerified,
                                            onClick = { onSelectDate(cell.dateIso) },
                                            modifier = Modifier.weight(1f).fillMaxHeight()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Visual Swatch & Vector Icon Legend
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CalWarm)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LegendSwatch(Color(0xFFFDE9A8), CalPurnimaInk, "Full Moon")
                    LegendSwatch(CalAmavasyaSwatch, Color(0xFF6D4B58), "Amāvāsyā")
                    LegendIcon(PanchangaIconKind.GANESHA_SANKASHTAHARA, "Caturthī")
                    LegendIcon(PanchangaIconKind.SHIVA_LINGA, "Pradoṣa")
                    LegendIcon(PanchangaIconKind.PONGAL_POT, "Makara Saṅkrānti")
                    LegendIcon(PanchangaIconKind.TULASI, "Ekādaśī")
                    LegendIcon(PanchangaIconKind.DIYA, "Festivals")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(width = 18.dp, height = 5.dp).background(Color(0xFF78716C), RoundedCornerShape(3.dp)))
                        Text("Anadhyayana", color = CalInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Inline Selected-Day Preview Strip
        selectedDay?.let { day ->
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("dp_cal_preview_strip"),
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, CalGold)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${day.dateIso} · ${DOW_LABELS.getOrElse(day.dow) { "" }}",
                                color = CalMaroon,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            if (grid.engineVerified) {
                                Text(
                                    text = buildString {
                                        append("Tithi: ${day.tithiLabel}  •  Nakṣatra: ${day.nakshatraLabel}")
                                        if (!day.moonriseLabel.isNullOrBlank()) append("  •  Moonrise: ${day.moonriseLabel}")
                                    },
                                    color = CalInk,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                Text(
                                    text = grid.engineNotice ?: "Vākya table pending import",
                                    color = CalMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onOpenFullPanchanga(CivilDate(grid.year, grid.month, day.day)) },
                            colors = ButtonDefaults.buttonColors(containerColor = CalMaroon, contentColor = CalGoldBright),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("dp_cal_open_full_btn")
                        ) {
                            Text("Open Full →", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                    }

                    val selIcons = resolveCalendarCellIcons(day)
                    val isSelPurnima = day.markers.any { it.kind == "purnima" }
                    val isSelAmavasya = day.markers.any { it.kind == "amavasya" }
                    if (grid.engineVerified && (selIcons.isNotEmpty() || isSelPurnima || isSelAmavasya || day.anadhyayanaLabel != null)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSelPurnima) {
                                Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFFDE9A8), border = BorderStroke(1.dp, CalGold)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        PanchangaVectorIcon(PanchangaIconKind.MOON_FULL, size = 22.dp)
                                        Text("Pūrṇimā (Full Moon)", color = CalPurnimaInk, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                            if (isSelAmavasya) {
                                Surface(shape = RoundedCornerShape(999.dp), color = CalAmavasyaSwatch, border = BorderStroke(1.dp, CalGold)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        PanchangaVectorIcon(PanchangaIconKind.MOON_NEW, size = 22.dp)
                                        Text("Amāvāsyā (New Moon)", color = CalAmavasyaText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                            selIcons.forEach { ic ->
                                val major = ic.priority == 1
                                val matchFest = day.festivals.firstOrNull { it.id == ic.id }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (major) CalMaroon else CalWarm,
                                    border = BorderStroke(1.dp, if (major) CalGold else CalBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        PanchangaVectorIcon(ic.kind, size = 24.dp, inverted = major)
                                        Text(
                                            text = if (!matchFest?.moonriseLabel.isNullOrBlank()) "${ic.label} · ${matchFest?.moonriseLabel}" else ic.label,
                                            color = if (major) Color(0xFFFFF8EC) else CalMaroon,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                            day.anadhyayanaLabel?.let { ana ->
                                Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFF4EFE9), border = BorderStroke(1.dp, Color(0xFFD6CBC0))) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(Modifier.size(width = 14.dp, height = 5.dp).background(Color(0xFF78716C), RoundedCornerShape(3.dp)))
                                        Text(ana, color = Color(0xFF57534E), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clickable Month Highlights Margin
        if (grid.engineVerified) {
            val hl = grid.highlights
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("dp_cal_highlights_card"),
                shape = RoundedCornerShape(14.dp),
                color = CalIvory,
                border = BorderStroke(1.dp, CalBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Month Highlights · ${grid.gregTitle}",
                        color = CalMaroon,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    HorizontalDivider(color = CalGold, thickness = 1.5.dp)

                    if (hl.festivals.isNotEmpty()) {
                        HighlightGroup("Major Festivals") {
                            hl.festivals.forEach { (cell, f) ->
                                HighlightRow("${cell.day} $monthShort", f.fullTitle, f.subtitle, cell.dateIso == selectedIso, getFestivalIconKind(f.id, "major")) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.ekadashis.isNotEmpty()) {
                        HighlightGroup("Ekādaśīs") {
                            hl.ekadashis.forEach { (cell, f) ->
                                HighlightRow("${cell.day} $monthShort", f.fullTitle, "Ekādaśī", cell.dateIso == selectedIso, getFestivalIconKind(f.id, "vrata")) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.sankashtaharas.isNotEmpty()) {
                        HighlightGroup("Saṅkaṣṭahara Caturthīs") {
                            hl.sankashtaharas.forEach { (cell, f) ->
                                HighlightRow("${cell.day} $monthShort", f.shortTitle, f.moonriseLabel ?: "", cell.dateIso == selectedIso, getFestivalIconKind(f.id, "vrata")) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.pradoshas.isNotEmpty()) {
                        HighlightGroup("Pradoṣas") {
                            hl.pradoshas.forEach { (cell, f) ->
                                HighlightRow("${cell.day} $monthShort", f.fullTitle, "Pradoṣa", cell.dateIso == selectedIso, PanchangaIconKind.SHIVA_LINGA) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.parvas.isNotEmpty()) {
                        HighlightGroup("Amāvāsyā & Pūrṇimā") {
                            hl.parvas.forEach { (cell, lbl) ->
                                val isNew = lbl.contains("Amāvāsyā", ignoreCase = true)
                                HighlightRow("${cell.day} $monthShort", lbl, if (isNew) "New Moon" else "Full Moon", cell.dateIso == selectedIso, if (isNew) PanchangaIconKind.MOON_NEW else PanchangaIconKind.MOON_FULL) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.sankrantis.isNotEmpty()) {
                        HighlightGroup("Saṅkrāntis") {
                            hl.sankrantis.forEach { cell ->
                                val isMakara = cell.sunSign == 8
                                HighlightRow("${cell.day} $monthShort", if (isMakara) "Makara Saṅkrānti / Pongal" else "Sūrya Saṅkrānti", if (isMakara) "Pongal" else "Saṅkrānti", cell.dateIso == selectedIso, if (isMakara) PanchangaIconKind.PONGAL_POT else PanchangaIconKind.SANKRANTI_SUN) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.anadhyayanaRuns.isNotEmpty()) {
                        val prefix = "${grid.year}-${grid.month.toString().padStart(2, '0')}-"
                        HighlightGroup("Anadhyayana Clusters") {
                            hl.anadhyayanaRuns.forEach { run ->
                                val targetIso = if (run.startIso.startsWith(prefix)) run.startIso else "$prefix${run.day.toString().padStart(2, '0')}"
                                val range = if (run.startIso == run.endIso) run.startIso.takeLast(5) else "${run.startIso.takeLast(5)}→${run.endIso.takeLast(5)}"
                                HighlightRow(range, run.label, "${run.runLen}d", targetIso == selectedIso, null) { onSelectDate(targetIso) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallCalendarDayCell(
    cell: CalendarDayCell,
    isToday: Boolean,
    isSelected: Boolean,
    isExpanded: Boolean,
    verified: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    numWeeks: Int = 5
) {
    val isSun = cell.dow == 0
    val isPurnima = cell.markers.any { it.kind == "purnima" }
    val isAmavasya = cell.markers.any { it.kind == "amavasya" }
    val icons = resolveCalendarCellIcons(cell)
    val primaryIcon = icons.firstOrNull()
    val extraCount = (icons.size - 1).coerceAtLeast(0)

    val tileShape = RoundedCornerShape(if (isExpanded) 14.dp else 10.dp)

    val numColor = when {
        isAmavasya && isSun -> CalAmavasyaSun
        isAmavasya -> CalAmavasyaText
        isPurnima && isSun -> Color(0xFF9A1B1B)
        isPurnima -> CalPurnimaInk
        isSun -> CalSunRed
        else -> CalMaroon
    }
    val subColor = when {
        isAmavasya -> CalAmavasyaSub
        isPurnima -> CalPurnimaInk
        else -> CalMuted
    }
    val nakColor = when {
        isAmavasya -> CalAmavasyaSub.copy(alpha = 0.85f)
        isPurnima -> CalPurnimaInk
        else -> CalMuted
    }

    val ringStroke: BorderStroke? = when {
        isSelected -> BorderStroke(2.5.dp, CalSelectedRing)
        isToday -> BorderStroke(2.dp, CalTodayRing)
        else -> null
    }

    val ariaDesc = buildString {
        append(cell.dateIso)
        if (isPurnima) append(" — Pūrṇimā (Full Moon)")
        if (isAmavasya) append(" — Amāvāsyā (New Moon)")
        if (primaryIcon != null) append(" — ${primaryIcon.label}")
        if (cell.anadhyayanaLabel != null) append(" — ${cell.anadhyayanaLabel}")
    }

    val bgMod = when {
        isPurnima -> Modifier.background(CalPurnimaBg, tileShape)
        isAmavasya -> Modifier.background(CalAmavasyaBg, tileShape)
        isSelected -> Modifier.background(Color(0xFFF9E8C4), tileShape)
        isSun -> Modifier.background(Color(0xFFFCF2F0), tileShape)
        else -> Modifier.background(CalIvory, tileShape)
    }

    val baseColor = when {
        isPurnima -> Color(0xFFFFF6D6)
        isAmavasya -> CalAmavasyaSwatch
        isSelected -> Color(0xFFF9E8C4)
        isSun -> Color(0xFFFCF2F0)
        else -> CalIvory
    }

    Surface(
        modifier = modifier
            .heightIn(min = if (isExpanded) 92.dp else 66.dp)
            .semantics { contentDescription = ariaDesc }
            .testTag("dp_cal_day_${cell.dateIso}"),
        shape = tileShape,
        color = baseColor,
        border = ringStroke,
        shadowElevation = if (isSelected) 3.dp else 1.dp,
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxSize().then(bgMod)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (isExpanded) 9.dp else 4.dp,
                        end = if (isExpanded) 9.dp else 4.dp,
                        top = if (isExpanded) 7.dp else 4.dp,
                        bottom = if (cell.anadhyayanaLabel != null) 8.dp else 6.dp
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top area: short tithi on mobile, full tithi + festival/nakshatra on expanded
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (verified && !isExpanded) {
                        Text(
                            text = cell.shortCode,
                            color = subColor,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (verified && isExpanded) {
                        Text(
                            text = cell.tithiLabel,
                            color = subColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (primaryIcon != null) {
                            Box(
                                modifier = Modifier
                                    .background(if (isAmavasya) CalAmavasyaSub else CalMaroon, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = primaryIcon.label,
                                    color = Color(0xFFFFF8EC),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = cell.nakshatraLabel,
                                color = nakColor,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isExpanded) {
                    // Expanded: Icon anchored bottom-left, BIG date numeral bottom-right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (verified && primaryIcon != null) {
                            Box(modifier = Modifier.padding(bottom = 1.dp)) {
                                PanchangaVectorIcon(
                                    kind = primaryIcon.kind,
                                    size = 30.dp,
                                    inverted = false
                                )
                                if (extraCount > 0) {
                                    Surface(
                                        modifier = Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-4).dp),
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isAmavasya) CalAmavasyaSub else CalPurnimaInk,
                                        border = BorderStroke(1.dp, if (isAmavasya) Color(0xFFFFF8EC) else CalGoldBright)
                                    ) {
                                        Text(
                                            text = "+$extraCount",
                                            color = if (isAmavasya) Color(0xFFFFF8EC) else CalGoldBright,
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.size(1.dp))
                        }

                        Text(
                            text = cell.day.toString(),
                            color = numColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 30.sp,
                            lineHeight = 30.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    // Compact mobile: full-width unclipped date numeral stacked above bottom-left icon
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = cell.day.toString(),
                            color = numColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (numWeeks >= 6) 19.sp else 22.sp,
                            lineHeight = if (numWeeks >= 6) 20.sp else 23.sp,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.fillMaxWidth().padding(end = 1.dp)
                        )
                        if (verified && primaryIcon != null) {
                            Box(modifier = Modifier.align(Alignment.Start).padding(bottom = 1.dp)) {
                                PanchangaVectorIcon(
                                    kind = primaryIcon.kind,
                                    size = 20.dp,
                                    inverted = false
                                )
                                if (extraCount > 0) {
                                    Surface(
                                        modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-3).dp),
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isAmavasya) CalAmavasyaSub else CalPurnimaInk,
                                        border = BorderStroke(1.dp, if (isAmavasya) Color(0xFFFFF8EC) else CalGoldBright)
                                    ) {
                                        Text(
                                            text = "+$extraCount",
                                            color = if (isAmavasya) Color(0xFFFFF8EC) else CalGoldBright,
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Slim bottom Anadhyayana bar inset cleanly inside the rounded tile
            if (cell.anadhyayanaLabel != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp)
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(
                            if (isAmavasya) Color(0xFF6D4B58) else Color(0xFF78716C),
                            RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                        )
                )
            }
        }
    }
}

@Composable
private fun LegendSwatch(fill: Color, border: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .background(fill, RoundedCornerShape(4.dp))
                .border(1.5.dp, border, RoundedCornerShape(4.dp))
        )
        Text(label, color = CalInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LegendIcon(kind: PanchangaIconKind, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        PanchangaVectorIcon(kind = kind, size = 22.dp)
        Text(label, color = CalInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun HighlightGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CalBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title.uppercase(), color = CalCrimson, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold))
            content()
        }
    }
}

@Composable
private fun HighlightRow(
    dateLabel: String,
    title: String,
    trailing: String,
    isSelected: Boolean,
    iconKind: PanchangaIconKind?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(if (isSelected) CalSelectedBg else CalWarm, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconKind != null) {
                PanchangaVectorIcon(kind = iconKind, size = 22.dp)
            } else {
                Box(Modifier.size(width = 14.dp, height = 5.dp).background(Color(0xFF78716C), RoundedCornerShape(3.dp)))
            }
            Text(dateLabel, color = CalMaroon, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold))
            Text(title, color = CalInk, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing.isNotBlank()) {
            Text(trailing, color = CalMuted, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
        }
    }
}
