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
private val CalPurnimaBg = Brush.verticalGradient(listOf(Color(0xFFFFF3C4), Color(0xFFFDE9A8), Color(0xFFF9DD89)))
private val CalAmavasyaBg = Color(0xFF2B1B1E)
private val CalAmavasyaText = Color(0xFFFAF3E3)
private val CalAmavasyaGold = Color(0xFFEBC86E)
private val CalAmavasyaSun = Color(0xFFFCA5A5)
private val CalPurnimaInk = Color(0xFF4A1219)
private val CalTodayRing = Color(0xFFC79A3B)
private val CalSelectedRing = Color(0xFFB8522A)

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
                            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                                for (col in 0 until 7) {
                                    val slot = row * 7 + col
                                    val dayIndex = slot - grid.firstWeekday
                                    val cell = if (dayIndex in grid.days.indices) grid.days[dayIndex] else null
                                    if (cell == null) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .heightIn(min = if (isExpanded) 104.dp else 72.dp)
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
                    LegendSwatch(CalAmavasyaBg, CalGold, "Amāvāsyā")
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
                                Surface(shape = RoundedCornerShape(999.dp), color = CalAmavasyaBg, border = BorderStroke(1.dp, CalGold)) {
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
    modifier: Modifier = Modifier
) {
    val isSun = cell.dow == 0
    val isPurnima = cell.markers.any { it.kind == "purnima" }
    val isAmavasya = cell.markers.any { it.kind == "amavasya" }
    val icons = resolveCalendarCellIcons(cell)
    val primaryIcon = icons.firstOrNull()
    val extraCount = (icons.size - 1).coerceAtLeast(0)

    val numColor = when {
        isAmavasya && isSun -> CalAmavasyaSun
        isAmavasya -> CalAmavasyaText
        isPurnima && isSun -> Color(0xFF9A1B1B)
        isPurnima -> CalPurnimaInk
        isSun -> CalSunRed
        else -> CalInk
    }
    val subColor = when {
        isAmavasya -> CalAmavasyaGold
        isPurnima -> CalPurnimaInk
        else -> CalMuted
    }
    val nakColor = when {
        isAmavasya -> CalAmavasyaText.copy(alpha = 0.82f)
        isPurnima -> CalPurnimaInk
        else -> CalMuted
    }

    val bgMod = when {
        isPurnima -> Modifier.background(CalPurnimaBg)
        isAmavasya -> Modifier.background(CalAmavasyaBg)
        isSelected -> Modifier.background(CalSelectedBg)
        isSun -> Modifier.background(CalSunBg)
        else -> Modifier.background(CalIvory)
    }

    val outerRing = when {
        isSelected -> Modifier.border(2.5.dp, CalSelectedRing)
        isToday -> Modifier.border(2.dp, CalTodayRing)
        else -> Modifier.border(0.5.dp, CalBorder)
    }

    val ariaDesc = buildString {
        append(cell.dateIso)
        if (isPurnima) append(" — Pūrṇimā (Full Moon)")
        if (isAmavasya) append(" — Amāvāsyā (New Moon)")
        if (primaryIcon != null) append(" — ${primaryIcon.label}")
        if (cell.anadhyayanaLabel != null) append(" — ${cell.anadhyayanaLabel}")
    }

    Box(
        modifier = modifier
            .heightIn(min = if (isExpanded) 104.dp else 72.dp)
            .then(bgMod)
            .then(outerRing)
            .clickable(onClick = onClick)
            .semantics { contentDescription = ariaDesc }
            .testTag("dp_cal_day_${cell.dateIso}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isExpanded) 6.dp else 3.dp,
                    end = if (isExpanded) 6.dp else 3.dp,
                    top = if (isExpanded) 6.dp else 4.dp,
                    bottom = if (cell.anadhyayanaLabel != null) 8.dp else 5.dp
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = cell.day.toString(),
                    color = numColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isExpanded) 16.sp else 13.sp,
                    lineHeight = 14.sp
                )
                if (verified && !isExpanded) {
                    Text(
                        text = cell.shortCode,
                        color = subColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (verified && primaryIcon != null) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box {
                        PanchangaVectorIcon(
                            kind = primaryIcon.kind,
                            size = if (isExpanded) 34.dp else 26.dp,
                            inverted = isAmavasya
                        )
                        if (extraCount > 0) {
                            Surface(
                                modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp),
                                shape = RoundedCornerShape(999.dp),
                                color = if (isAmavasya) CalGoldBright else CalPurnimaInk,
                                border = BorderStroke(1.dp, if (isAmavasya) CalAmavasyaBg else CalGoldBright)
                            ) {
                                Text(
                                    text = "+$extraCount",
                                    color = if (isAmavasya) CalAmavasyaBg else CalGoldBright,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(if (isExpanded) 34.dp else 26.dp))
            }

            if (verified && isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(cell.tithiLabel, color = subColor, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(cell.nakshatraLabel, color = nakColor, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (primaryIcon != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isAmavasya) CalAmavasyaGold else CalMaroon, RoundedCornerShape(3.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = primaryIcon.label,
                                color = if (isAmavasya) CalAmavasyaBg else Color(0xFFFFF8EC),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Slim bottom Anadhyayana bar (never crowds the numeral or icon)
        if (cell.anadhyayanaLabel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(if (isAmavasya) Color(0xFFD6CBC0) else Color(0xFF78716C))
            )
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
