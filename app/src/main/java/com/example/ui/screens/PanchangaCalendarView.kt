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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astrology.panchanga.CalendarDayCell
import com.example.astrology.panchanga.MonthCalendarGrid
import com.example.astrology.panchanga.PanchangaMonthSystem
import com.example.ephemeris.CivilDate

private val CalMaroon = Color(0xFF4D1514)
private val CalMaroonDark = Color(0xFF3E1211)
private val CalCrimson = Color(0xFF8B2320)
private val CalSunRed = Color(0xFFB3261E)
private val CalGold = Color(0xFFC79A3B)
private val CalGoldBright = Color(0xFFFCD34D)
private val CalIvory = Color(0xFFFAF6EE)
private val CalWarm = Color(0xFFF5ECE0)
private val CalBorder = Color(0xFFDECBB5)
private val CalInk = Color(0xFF201A17)
private val CalMuted = Color(0xFF62534A)
private val CalEmpty = Color(0xFFF1E8DA)
private val CalSunBg = Color(0xFFFBF1EE)
private val CalSelectedBg = Color(0xFFF6DFB0)
private val CalTodayBg = Color(0xFFFFF9EB)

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

                // Sun–Sat Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CalWarm)
                        .border(width = 0.5.dp, color = CalBorder)
                ) {
                    DOW_LABELS.forEachIndexed { idx, label ->
                        Text(
                            text = label,
                            color = if (idx == 0) CalSunRed else CalMaroon,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 7.dp)
                        )
                    }
                }

                // Responsive Sun–Sat Calendar Grid (compact < 600.dp vs expanded >= 600.dp)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isExpanded = maxWidth >= 600.dp
                    val totalSlots = grid.firstWeekday + grid.totalDays
                    val numRows = (totalSlots + 6) / 7

                    Column(modifier = Modifier.fillMaxWidth()) {
                        for (row in 0 until numRows) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (col in 0 until 7) {
                                    val slot = row * 7 + col
                                    val dayIndex = slot - grid.firstWeekday
                                    val cell = if (dayIndex in grid.days.indices) grid.days[dayIndex] else null
                                    if (cell == null) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = if (isExpanded) 86.dp else 56.dp)
                                                .background(CalEmpty)
                                                .border(0.5.dp, CalBorder)
                                        )
                                    } else {
                                        WallCalendarDayCell(
                                            cell = cell,
                                            isToday = cell.dateIso == todayIso,
                                            isSelected = cell.dateIso == selectedIso,
                                            isExpanded = isExpanded,
                                            verified = grid.engineVerified,
                                            onClick = { onSelectDate(cell.dateIso) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Symbol Legend
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CalWarm)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LegendDot("●", "Amāvāsyā", CalInk)
                    LegendDot("○", "Pūrṇimā", Color(0xFF7C5200))
                    LegendDot("◆", "Ekādaśī", Color(0xFF9A5B06))
                    LegendDot("☾", "Saṅkaṣṭahara", CalMaroon)
                    LegendDot("✦", "Saṅkrānti", Color(0xFFB45309))
                    LegendDot("▪", "Anadhyayana", Color(0xFF78716C))
                    LegendDot("★", "Major Festival", CalCrimson)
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

                    if (grid.engineVerified && (day.festivals.isNotEmpty() || day.isSankranti || day.anadhyayanaLabel != null)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            day.festivals.forEach { f ->
                                val major = f.tier == 1
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (major) CalMaroon else CalWarm,
                                    border = BorderStroke(1.dp, if (major) CalGold else CalBorder)
                                ) {
                                    Text(
                                        text = if (!f.moonriseLabel.isNullOrBlank()) "${f.shortTitle} · ☾ ${f.moonriseLabel}" else f.shortTitle,
                                        color = if (major) Color(0xFFFFF8EC) else CalMaroon,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (day.isSankranti) {
                                Surface(shape = RoundedCornerShape(999.dp), color = CalWarm, border = BorderStroke(1.dp, CalBorder)) {
                                    Text("✦ Sūrya Saṅkrānti", color = CalMaroon, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                                }
                            }
                            day.anadhyayanaLabel?.let { ana ->
                                Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFF4EFE9), border = BorderStroke(1.dp, Color(0xFFD6CBC0))) {
                                    Text("▪ $ana", color = Color(0xFF57534E), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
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
                                HighlightRow("${cell.day} $monthShort", f.fullTitle, f.subtitle, cell.dateIso == selectedIso) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.ekadashis.isNotEmpty()) {
                        HighlightGroup("Ekādaśīs") {
                            hl.ekadashis.forEach { (cell, f) ->
                                HighlightRow("${cell.day} $monthShort", f.fullTitle, "◆", cell.dateIso == selectedIso) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.sankashtaharas.isNotEmpty()) {
                        HighlightGroup("Saṅkaṣṭahara Caturthīs") {
                            hl.sankashtaharas.forEach { (cell, f) ->
                                HighlightRow("${cell.day} $monthShort", f.shortTitle, f.moonriseLabel?.let { "☾ $it" } ?: "☾", cell.dateIso == selectedIso) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.pradoshas.isNotEmpty()) {
                        HighlightGroup("Pradoṣas") {
                            hl.pradoshas.forEach { (cell, f) ->
                                HighlightRow("${cell.day} $monthShort", f.fullTitle, "Pradoṣa", cell.dateIso == selectedIso) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.parvas.isNotEmpty()) {
                        HighlightGroup("Amāvāsyā & Pūrṇimā") {
                            hl.parvas.forEach { (cell, lbl) ->
                                HighlightRow("${cell.day} $monthShort", lbl, "", cell.dateIso == selectedIso) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.sankrantis.isNotEmpty()) {
                        HighlightGroup("Saṅkrāntis") {
                            hl.sankrantis.forEach { cell ->
                                HighlightRow("${cell.day} $monthShort", "Sūrya Saṅkrānti", "✦", cell.dateIso == selectedIso) { onSelectDate(cell.dateIso) }
                            }
                        }
                    }
                    if (hl.anadhyayanaRuns.isNotEmpty()) {
                        val prefix = "${grid.year}-${grid.month.toString().padStart(2, '0')}-"
                        HighlightGroup("Anadhyayana Clusters") {
                            hl.anadhyayanaRuns.forEach { run ->
                                val targetIso = if (run.startIso.startsWith(prefix)) run.startIso else "$prefix${run.day.toString().padStart(2, '0')}"
                                val range = if (run.startIso == run.endIso) run.startIso.takeLast(5) else "${run.startIso.takeLast(5)}→${run.endIso.takeLast(5)}"
                                HighlightRow(range, run.label, "${run.runLen}d", targetIso == selectedIso) { onSelectDate(targetIso) }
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
    modifier: Modifier = Modifier
) {
    val isSun = cell.dow == 0
    val bg = when {
        isSelected -> CalSelectedBg
        isToday -> CalTodayBg
        isSun -> CalSunBg
        else -> CalIvory
    }
    val borderColor = when {
        isSelected -> CalMaroon
        isToday -> CalGold
        else -> CalBorder
    }
    val borderWidth = if (isSelected || isToday) 1.5.dp else 0.5.dp
    val topFest = cell.festivals.firstOrNull { it.tier == 1 } ?: cell.festivals.firstOrNull()

    Column(
        modifier = modifier
            .heightIn(min = if (isExpanded) 86.dp else 56.dp)
            .background(bg)
            .border(borderWidth, borderColor)
            .clickable(onClick = onClick)
            .padding(horizontal = if (isExpanded) 6.dp else 3.dp, vertical = 4.dp)
            .testTag("dp_cal_day_${cell.dateIso}"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = cell.day.toString(),
                color = if (isSun) CalSunRed else CalInk,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (isExpanded) 15.sp else 13.sp,
                lineHeight = 14.sp
            )
            if (cell.markers.isNotEmpty()) {
                val glyphText = cell.markers.take(2).joinToString("") { it.glyph }
                Text(
                    text = glyphText,
                    color = CalCrimson,
                    fontSize = if (isExpanded) 11.sp else 9.sp,
                    maxLines = 1
                )
            }
        }
        if (verified) {
            if (isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(cell.tithiLabel, color = CalInk, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(cell.nakshatraLabel, color = CalMuted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (topFest != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CalMaroon, RoundedCornerShape(3.dp))
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        ) {
                            Text(topFest.shortTitle, color = Color(0xFFFFF8EC), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                Text(
                    text = cell.shortCode,
                    color = CalMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LegendDot(glyph: String, label: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(glyph, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(label, color = CalMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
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
private fun HighlightRow(dateLabel: String, title: String, trailing: String, isSelected: Boolean, onClick: () -> Unit) {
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
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(dateLabel, color = CalMaroon, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold))
            Text(title, color = CalInk, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing.isNotBlank()) {
            Text(trailing, color = CalMuted, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
        }
    }
}
