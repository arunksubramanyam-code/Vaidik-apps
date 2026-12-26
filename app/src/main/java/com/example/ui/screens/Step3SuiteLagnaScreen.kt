package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astrology.MuhurthaSuiteEngine.SuiteMuhurthaWindow
import com.example.ephemeris.formatDegMin
import com.example.ui.ArunodayaUiState
import com.example.ui.components.ScoreBadge
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.TabularMono
import java.util.Locale

@Composable
fun Step3SuiteLagnaScreen(
    state: ArunodayaUiState,
    onHourRangeChange: (Int, Int) -> Unit,
    onApplyHourPreset: (Int, Int) -> Unit,
    onMinDurationChange: (Int) -> Unit,
    onToggleStrictPanchaka: (Boolean) -> Unit,
    onScanLagna: () -> Unit,
    onToggleExpanded: (String) -> Unit,
    onToggleShortlist: (SuiteMuhurthaWindow) -> Unit,
    onBackToStep2: () -> Unit,
    onProceedToPatrika: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = state.selectedDateResult ?: return
    val report = state.muhurthaReport
    val shortlistedKeys = state.shortlistedKeys
    val statusColors = LocalStatusColors.current

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Context Banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${state.activeProfile.englishTitle} · ${selected.date.formatShort()} (${selected.date.varaSanskrit()})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${selected.fullPanchanga.masaEn} · ${selected.tithi.fullLabel()} · ${selected.nakshatra.displayName} · ${state.location.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Scanner Controls Card
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Step 3 · Exact Lagna & Panchaka Rahita Scanner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        // Strict vs Contextual Panchaka Rahita toggle
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.strictPanchakaRahita,
                                onClick = { onToggleStrictPanchaka(true) },
                                label = { Text("Strict Panchaka Rahita (All 5 Off)") },
                                modifier = Modifier.testTag("panchaka_strict_chip")
                            )
                            FilterChip(
                                selected = !state.strictPanchakaRahita,
                                onClick = { onToggleStrictPanchaka(false) },
                                label = { Text("Contextual Exceptions") },
                                modifier = Modifier.testTag("panchaka_contextual_chip")
                            )
                        }

                        // Hour Range Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HourMiniStepper(
                                label = "FROM",
                                hour = state.scanStartHour,
                                onDec = { onHourRangeChange(state.scanStartHour - 1, state.scanEndHour) },
                                onInc = { onHourRangeChange(state.scanStartHour + 1, state.scanEndHour) },
                                modifier = Modifier.weight(1f)
                            )
                            HourMiniStepper(
                                label = "TO",
                                hour = state.scanEndHour,
                                onDec = { onHourRangeChange(state.scanStartHour, state.scanEndHour - 1) },
                                onInc = { onHourRangeChange(state.scanStartHour, state.scanEndHour + 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(Triple("05–12", 5, 12), Triple("05–21", 5, 21), Triple("00–24", 0, 24)).forEach { (l, s, e) ->
                                FilterChip(
                                    selected = state.scanStartHour == s && state.scanEndHour == e,
                                    onClick = { onApplyHourPreset(s, e) },
                                    label = { Text(l) }
                                )
                            }
                            listOf(4, 8, 12).forEach { mins ->
                                FilterChip(
                                    selected = state.minDurationMinutes == mins,
                                    onClick = { onMinDurationChange(mins) },
                                    label = { Text("≥${mins}m") }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onBackToStep2,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Dates")
                            }
                            Button(
                                onClick = onScanLagna,
                                enabled = !state.isScanningLagna,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("scan_lagna_button")
                            ) {
                                if (state.isScanningLagna) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Scanning Minutes...")
                                } else {
                                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan 5 Gates")
                                }
                            }
                        }
                    }
                }
            }

            // Daytime 15-min Lagna Audit + Collapsible Filter Diagnostics
            if (report != null) {
                item {
                    val d = report.diagnostics
                    var showDiagnostics by remember(report.date, report.windows.size) {
                        mutableStateOf(report.windows.size <= 2)
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Daytime Audit (${d.totalSlotsScanned} × ${d.intervalMinutes}m)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${report.windows.size} window(s)",
                                    fontFamily = TabularMono,
                                    fontWeight = FontWeight.Bold,
                                    color = if (report.windows.isNotEmpty()) statusColors.auspicious else statusColors.caution
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GateStat("Tier-1", d.passedTier1Shastric)
                                GateStat("Push+D60", d.passedPushkaraAndD60)
                                GateStat("KP CSL", d.passedTargetCsl)
                                GateStat("Chain≥0", d.passedD60Chain)
                                GateStat("Pure H", d.passedPureHouses)
                                GateStat("Panchaka", d.passedPanchaka)
                            }
                            if (d.trimmedGandantaSlices > 0 || d.trimmedDurmuhurthaSlices > 0) {
                                Text(
                                    text = "Trimmed slices — Gandanta: ${d.trimmedGandantaSlices}, Durmuhurtha: ${d.trimmedDurmuhurthaSlices} (adjacent Lagna preserved).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColors.caution
                                )
                            }
                            if (d.shieldedWindows > 0) {
                                Text(
                                    text = "Dosha Nullification Shield active on ${d.shieldedWindows} window(s).",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = statusColors.auspicious
                                )
                            }

                            // Collapsible Filter Diagnostics Summary
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showDiagnostics = !showDiagnostics }
                                    .padding(horizontal = 4.dp)
                                    .testTag("filter_diagnostics_toggle"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Filter Diagnostics (${d.rejectionCounts.values.sum()} rule hits)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = if (showDiagnostics) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (showDiagnostics) "Collapse filter diagnostics" else "Expand filter diagnostics",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            AnimatedVisibility(visible = showDiagnostics) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (d.rejectionCounts.isEmpty()) {
                                        Text(
                                            text = "No slots were rejected by Tier 1 core rules or slice trims.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        d.rejectionCounts.entries
                                            .sortedByDescending { it.value }
                                            .forEach { (rule, count) ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = rule,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = "$count",
                                                        fontFamily = TabularMono,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = statusColors.dosha
                                                    )
                                                }
                                            }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Passing Windows with Shortlist Checkbox
            if (report != null && report.windows.isNotEmpty()) {
                items(report.windows, key = { it.shortlistKey }) { window ->
                    val isChecked = window.shortlistKey in shortlistedKeys
                    val isExpanded = state.expandedWindowKey == window.shortlistKey
                    SuiteWindowCard(
                        window = window,
                        language = state.patrikaLanguage,
                        isShortlisted = isChecked,
                        isExpanded = isExpanded,
                        onToggleShortlist = { onToggleShortlist(window) },
                        onToggleExpand = { onToggleExpanded(window.shortlistKey) }
                    )
                }
            } else if (report != null && !state.isScanningLagna) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No Passing Windows ≥${report.minDurationMinutes}m", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Try switching to Contextual Exceptions, expanding hours to 00–24, or picking another auspicious date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (state.strictPanchakaRahita) {
                                    OutlinedButton(onClick = { onToggleStrictPanchaka(false) }) {
                                        Text("Contextual Panchaka")
                                    }
                                }
                                Button(onClick = { onApplyHourPreset(0, 24) }) {
                                    Text("Scan 00–24")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Persistent Shortlist Tray Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primaryContainer,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Selected Muhurthas: ${state.shortlist.size}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (state.shortlist.isEmpty()) "Check windows above to add to your Patrika" else "Ready for Swastishree PDF Patrika",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
                Button(
                    onClick = onProceedToPatrika,
                    modifier = Modifier.height(48.dp).testTag("open_patrika_button")
                ) {
                    Text("Patrika (${state.shortlist.size})")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun HourMiniStepper(
    label: String,
    hour: Int,
    onDec: () -> Unit,
    onInc: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDec) { Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label hour") }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(String.format(Locale.US, "%02d:00", hour), fontFamily = TabularMono, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onInc) { Icon(Icons.Outlined.Add, contentDescription = "Increase $label hour") }
        }
    }
}

@Composable
private fun GateStat(label: String, count: Int) {
    val statusColors = LocalStatusColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$count",
            fontFamily = TabularMono,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = if (count > 0) statusColors.auspicious else statusColors.dosha
        )
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
    }
}

@Composable
private fun SuiteWindowCard(
    window: SuiteMuhurthaWindow,
    language: com.example.astrology.PatrikaLanguage,
    isShortlisted: Boolean,
    isExpanded: Boolean,
    onToggleShortlist: () -> Unit,
    onToggleExpand: () -> Unit
) {
    val statusColors = LocalStatusColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onToggleExpand)
            .testTag("suite_window_${window.startMinuteOfDay}"),
        color = if (isShortlisted) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (isShortlisted) 1.5.dp else 1.dp,
            color = if (isShortlisted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = isShortlisted,
                    onCheckedChange = { onToggleShortlist() },
                    modifier = Modifier.testTag("shortlist_check_${window.startMinuteOfDay}")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${window.timeRangeText()} ${window.location.tzLabel} (${window.durationMinutes}m)",
                        fontFamily = TabularMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${window.lagnaRashi.sanskritName} · D9 #${window.lagnaNavamsha.navamshaInSign} · D60 ${window.representativeLagnaD60.name} · ${com.example.astrology.JyotishaLocalizer.panchakaName(window.panchaka.type, language)}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ScoreBadge(score = window.compositeScore)
            }

            // Side-by-side Tarabala pills (especially key for Business Opening Partnership mode)
            if (window.participantEvals.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    window.participantEvals.forEach { ev ->
                        val shortLabel = when {
                            ev.name.isNotBlank() -> ev.name.trim()
                            ev.role.startsWith("Key Partner 1") -> "Partner 1"
                            ev.role.startsWith("Key Partner 2") -> "Partner 2"
                            else -> ev.role
                        }
                        val isBad = ev.isAshtamaChandra || ev.tarabala.status.name == "INAUSPICIOUS"
                        Surface(
                            color = if (isBad) statusColors.doshaBg else statusColors.auspiciousBg,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                (if (isBad) statusColors.dosha else statusColors.auspicious).copy(alpha = 0.35f)
                            )
                        ) {
                            Text(
                                text = "$shortLabel: ${ev.tarabala.name} (Ch H${ev.chandrabala.houseFromJanma})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isBad) statusColors.dosha else statusColors.auspicious,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Dosha Nullification Shield, 5-Gate, Trimmed-Slice & Tier 2 Penalty chips
            val eval = window.shastricEval
            val hasChips = window.passedAllFiveGates || window.trimmedNotes.isNotEmpty() ||
                (eval != null && (eval.shields.isNotEmpty() || eval.bonusBadges.isNotEmpty() || eval.activePenalties.isNotEmpty() || eval.clearedPenalties.isNotEmpty()))
            if (hasChips) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (window.passedAllFiveGates) {
                        Surface(
                            color = statusColors.auspiciousBg,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, statusColors.auspicious.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "★ 5-Gate",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusColors.auspicious,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    window.trimmedNotes.forEach { note ->
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "✂ $note",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    eval?.shields?.forEach { badgeText ->
                        Surface(
                            color = statusColors.auspiciousBg,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, statusColors.auspicious.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "🛡 ${com.example.astrology.JyotishaLocalizer.translateShield(badgeText, language)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusColors.auspicious,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    eval?.bonusBadges?.forEach { bonus ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "★ $bonus",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    eval?.clearedPenalties?.forEach { pen ->
                        Surface(
                            color = statusColors.auspiciousBg.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = pen,
                                style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    eval?.activePenalties?.forEach { pen ->
                        Surface(
                            color = statusColors.cautionBg,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Tier 2: $pen",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = statusColors.caution,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp)
                    Text(
                        text = "Lagna: ${window.lagnaSpanText()} · Pushkara D9 ${window.lagnaNavamsha.navamshaRashi.sanskritName} · Saumya D60: ${window.lagnaD60Deities.joinToString { "${it.name}#${it.number}" }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "KP Cusp ${window.targetCuspNumber} (${window.targetCuspRashi.shortCode} ${formatDegMin(window.targetCuspDeg % 30.0)}) CSL: ${window.targetCsl.displayName} → H[${window.matchedRequiredHouses.joinToString(",")}]",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Panchaka: sum=${window.panchaka.sum}, rem=${window.panchaka.remainderDisplay} (${window.panchaka.type.englishName})",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (window.panchaka.isShubha) statusColors.auspicious else statusColors.caution
                    )
                    if (window.ashtamaWarnings.isNotEmpty()) {
                        Text(
                            text = "Ashtama Caution: ${window.ashtamaWarnings.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColors.dosha
                        )
                    }
                    Text(
                        text = "D60 Chain: " + listOf(window.d60Chain.planetLayer, window.d60Chain.starLordLayer, window.d60Chain.d9LordLayer)
                            .joinToString(" · ") { "${it.planet.shortCode}:${it.deity.name}(${if (it.deity.isSaumya) "+1" else "-1"})" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (eval != null && (eval.shields.isNotEmpty() || eval.bonusBadges.isNotEmpty() || eval.rawTier2Penalties.isNotEmpty())) {
                        Text(
                            text = "Composite Score: ${window.compositeScore} (D60 ${window.d60Chain.totalScore}, Bonus +${eval.bonusScore}, Active Tier 2 -${eval.activePenalties.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
