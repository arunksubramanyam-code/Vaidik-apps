package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astrology.MuhurthaSuiteEngine.DateSortOption
import com.example.astrology.MuhurthaSuiteEngine.SuiteDateResult
import com.example.ephemeris.CivilDate
import com.example.ui.ArunodayaUiState
import com.example.ui.components.CivilDatePickerDialog
import com.example.ui.components.MatchStatusBadge
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.TabularMono

@Composable
fun Step2SuiteDatesScreen(
    state: ArunodayaUiState,
    onStartDateChange: (CivilDate) -> Unit,
    onEndDateChange: (CivilDate) -> Unit,
    onQuickSpan: (Int) -> Unit,
    onToggleSunday: (Boolean) -> Unit,
    onToggleExcludeBadChandra: (Boolean) -> Unit,
    onSortChange: (DateSortOption) -> Unit,
    onScanDates: () -> Unit,
    onSelectDate: (SuiteDateResult) -> Unit,
    onBackToStep1: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    val summary = state.dateScanSummary
    val dates = state.sortedPassingDates
    val statusColors = LocalStatusColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Controls Card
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Step 2 · Personalized Date Scanner",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${state.activeProfile.englishTitle} · ${state.masaSystem.shortLabel} Masa · Tarabala & Chandrabala",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pickStart = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("From: ${state.startDate.formatShort()}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { pickEnd = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("To: ${state.endDate.formatShort()}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(30 to "+30d", 60 to "+60d", 90 to "+90d", 180 to "+180d").forEach { (days, label) ->
                            FilterChip(
                                selected = false,
                                onClick = { onQuickSpan(days) },
                                label = { Text(label) }
                            )
                        }
                        if (state.activeProfile.optionalSunday) {
                            FilterChip(
                                selected = state.includeSunday,
                                onClick = { onToggleSunday(!state.includeSunday) },
                                label = { Text("Sunday (if clean)") }
                            )
                        }
                        FilterChip(
                            selected = state.excludeBadChandrabala,
                            onClick = { onToggleExcludeBadChandra(!state.excludeBadChandrabala) },
                            label = { Text("Hide Chandra 6/8/12") }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBackToStep1,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Profile")
                        }
                        Button(
                            onClick = onScanDates,
                            enabled = !state.isScanningDates,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("scan_dates_button")
                        ) {
                            if (state.isScanningDates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Scanning...")
                            } else {
                                Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan Dates")
                            }
                        }
                    }
                }
            }
        }

        // Diagnostics Summary Strip
        if (summary != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MiniStat("Scanned", "${summary.totalDaysScanned}", MaterialTheme.colorScheme.onSurface)
                        MiniStat("Passed", "${summary.passingDates.size}", statusColors.auspicious)
                        MiniStat("Vara", "${summary.excludedByVara}", MaterialTheme.colorScheme.onSurfaceVariant)
                        MiniStat("Shoonya", "${summary.excludedByShoonyaMasa}", statusColors.dosha)
                        MiniStat("Combust", "${summary.excludedByCombustion}", statusColors.caution)
                        MiniStat("Dosha", "${summary.excludedByMahadosha}", statusColors.dosha)
                        MiniStat("Vishti", "${summary.excludedByVishti}", statusColors.dosha)
                        if (summary.excludedByTaraOrAshtama > 0 || state.activeProfile.enforceFavorableTaraAndNoAshtama) {
                            MiniStat("Tara/8th", "${summary.excludedByTaraOrAshtama}", statusColors.caution)
                        }
                    }
                }
            }

            // Sort Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sort:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    DateSortOption.entries.forEach { opt ->
                        FilterChip(
                            selected = state.sortOption == opt,
                            onClick = { onSortChange(opt) },
                            label = { Text(opt.label) }
                        )
                    }
                }
            }
        }

        // Passing Dates Cards / Table Rows
        if (dates.isNotEmpty()) {
            items(dates, key = { it.date.formatIso() }) { result ->
                SuiteDateRowCard(result = result, onClick = { onSelectDate(result) })
            }
        } else if (summary != null && !state.isScanningDates) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No Dates Matched Current Filters", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Try expanding the date range (+90d/+180d) or toggling Hide Chandra 6/8/12 off to inspect dates with cautions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (pickStart) {
        CivilDatePickerDialog(
            title = "Start Date",
            initialDate = state.startDate,
            onDismiss = { pickStart = false },
            onConfirm = {
                onStartDateChange(it)
                pickStart = false
            }
        )
    }
    if (pickEnd) {
        CivilDatePickerDialog(
            title = "End Date",
            initialDate = state.endDate,
            onDismiss = { pickEnd = false },
            onConfirm = {
                onEndDateChange(it)
                pickEnd = false
            }
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = TabularMono, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = valueColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SuiteDateRowCard(
    result: SuiteDateResult,
    onClick: () -> Unit
) {
    val statusColors = LocalStatusColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("suite_date_row_${result.date.formatIso()}"),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            1.dp,
            if (result.hasAshtamaChandra) statusColors.dosha.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${result.date.formatShort()} · ${result.date.varaSanskrit()}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${result.fullPanchanga.masaEn} (${result.fullPanchanga.ayanaEn}) · Sunrise ${result.sunriseLocalText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                MatchStatusBadge(status = result.overallStatus)
            }

            Text(
                text = "Tithi: ${result.tithi.fullLabel()}  ·  Nak: ${result.nakshatra.displayName} P${result.nakshatraPada} (${result.moonRashi.sanskritName})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Yoga: ${result.fullPanchanga.yoga.en}  ·  Karana: ${result.fullPanchanga.karana.en}" +
                    if (result.fullPanchanga.karana.isVishtiBhadra) " ⚠ Bhadra" else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (result.fullPanchanga.karana.isVishtiBhadra) statusColors.dosha else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (result.profileNote.isNotBlank()) {
                Text(
                    text = result.profileNote,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (result.isSundayOptional) statusColors.caution else MaterialTheme.colorScheme.primary
                )
            }

            // Per-participant Tarabala & Chandrabala pills
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                result.participantEvals.forEach { ev ->
                    val bad = ev.isAshtamaChandra || ev.tarabala.status.name == "INAUSPICIOUS"
                    Surface(
                        color = if (bad) statusColors.doshaBg else statusColors.auspiciousBg,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${ev.displayLabel}: Tara #${ev.tarabala.index} ${ev.tarabala.name} · Ch H${ev.chandrabala.houseFromJanma}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (bad) statusColors.dosha else statusColors.auspicious,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
