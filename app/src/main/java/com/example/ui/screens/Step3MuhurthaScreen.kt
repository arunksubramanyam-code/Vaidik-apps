package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astrology.VivahaScannerService
import com.example.ephemeris.formatDegMin
import com.example.ui.VivahaUiState
import com.example.ui.components.MatchStatusBadge
import com.example.ui.components.ScoreBadge
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.example.pdf.MuhurthaPdfExporter
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.TabularMono
import java.util.Locale

@Composable
fun Step3MuhurthaScreen(
    state: VivahaUiState,
    onHourRangeChange: (Int, Int) -> Unit,
    onApplyHourPreset: (Int, Int) -> Unit,
    onMinDurationChange: (Int) -> Unit,
    onScanMuhurtha: () -> Unit,
    onToggleWindowExpanded: (Int) -> Unit,
    onBackToStep2: () -> Unit,
    onBackToStep1: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val selected = state.selectedDateResult ?: return
    val report = state.muhurthaReport

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${selected.date.formatShort()} · ${state.location.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${state.ayanamsha.displayName} · Placidus Houses · ${selected.nakshatra.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    state.coupleReport?.let { couple ->
                        MatchStatusBadge(status = couple.overallStatus)
                    }
                }
            }
        }

        // Configurable Hour Range & Min Duration Card
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.step3Title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.step3Subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (report != null) {
                            OutlinedButton(
                                onClick = {
                                    MuhurthaPdfExporter.exportAndShareReport(
                                        context = context,
                                        dateResult = selected,
                                        coupleReport = state.coupleReport,
                                        muhurthaReport = report
                                    ).onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            "PDF export failed: ${err.localizedMessage ?: "unknown error"}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .testTag("export_pdf_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PictureAsPdf,
                                    contentDescription = strings.exportPdf,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("PDF", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    // Hour Range Steppers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HourStepperBox(
                            label = "FROM (${state.location.tzLabel})",
                            hour = state.scanStartHour,
                            onDecrement = { onHourRangeChange(state.scanStartHour - 1, state.scanEndHour) },
                            onIncrement = { onHourRangeChange(state.scanStartHour + 1, state.scanEndHour) },
                            canDecrement = state.scanStartHour > 0,
                            canIncrement = state.scanStartHour + 1 < state.scanEndHour,
                            tagPrefix = "start_hour",
                            modifier = Modifier.weight(1f)
                        )
                        HourStepperBox(
                            label = "TO (${state.location.tzLabel})",
                            hour = state.scanEndHour,
                            onDecrement = { onHourRangeChange(state.scanStartHour, state.scanEndHour - 1) },
                            onIncrement = { onHourRangeChange(state.scanStartHour, state.scanEndHour + 1) },
                            canDecrement = state.scanEndHour - 1 > state.scanStartHour,
                            canIncrement = state.scanEndHour < 24,
                            tagPrefix = "end_hour",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Hour Presets & Min Duration
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple("05–12", 5, 12),
                            Triple("05–20", 5, 20),
                            Triple("00–24", 0, 24)
                        ).forEach { (label, sH, eH) ->
                            FilterChip(
                                selected = state.scanStartHour == sH && state.scanEndHour == eH,
                                onClick = { onApplyHourPreset(sH, eH) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.height(34.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "Min:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(4, 8, 12).forEach { mins ->
                            FilterChip(
                                selected = state.minDurationMinutes == mins,
                                onClick = { onMinDurationChange(mins) },
                                label = { Text("${mins}m", style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.height(34.dp)
                            )
                        }
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBackToStep2,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("step3_back_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.coupleLabel)
                        }
                        Button(
                            onClick = onScanMuhurtha,
                            enabled = !state.isScanningMuhurtha,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_muhurtha_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            if (state.isScanningMuhurtha) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(strings.scanningMinutes)
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.scanMuhurthaCta,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Diagnostics Strip
        if (report != null) {
            item {
                DiagnosticsCard(report = report)
            }
        }

        // Passing Windows Table
        if (report != null && report.windows.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.colWindow} (${state.location.tzLabel})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.15f)
                        )
                        Text(
                            text = strings.colLagna,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.35f)
                        )
                        Text(
                            text = strings.col7thCsl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(0.95f)
                        )
                        Text(
                            text = strings.colD60,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(0.55f)
                        )
                    }
                }
            }

            itemsIndexed(
                items = report.windows,
                key = { _, w -> w.startMinuteOfDay }
            ) { idx, window ->
                val isExpanded = state.expandedWindowKey == window.startMinuteOfDay
                val isLast = idx == report.windows.lastIndex
                MuhurthaWindowRow(
                    window = window,
                    coupleReport = state.coupleReport,
                    isExpanded = isExpanded,
                    isLast = isLast,
                    onClick = { onToggleWindowExpanded(window.startMinuteOfDay) }
                )
            }
        } else if (report != null && !state.isScanningMuhurtha) {
            item {
                EmptyMuhurthaCard(
                    report = report,
                    onExpandFullDay = { onApplyHourPreset(0, 24) },
                    onPickAnotherDate = onBackToStep1
                )
            }
        }
    }
}

@Composable
private fun HourStepperBox(
    label: String,
    hour: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean,
    canIncrement: Boolean,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("${tagPrefix}_dec")
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease hour")
                }
                Text(
                    text = String.format(Locale.US, "%02d:00", hour),
                    fontFamily = TabularMono,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("${tagPrefix}_inc")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase hour")
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsCard(report: VivahaScannerService.MuhurthaScanReport) {
    val d = report.diagnostics
    val statusColors = LocalStatusColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Placidus Audit (${d.totalMinutesScanned} min scanned)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${report.windows.size} window(s) ≥${report.minDurationMinutes}m",
                    fontFamily = TabularMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (report.windows.isNotEmpty()) statusColors.auspicious else statusColors.caution
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DiagBadge("Pushkara+D60", d.passedPushkaraAndD60)
                DiagBadge("7CSL 2/7/11", d.passedSeventhCsl)
                DiagBadge("D60 Chain≥0", d.passedD60Chain)
                DiagBadge("Clean H7/H8", d.passedCleanHouses78)
            }
        }
    }
}

@Composable
private fun DiagBadge(label: String, count: Int) {
    val statusColors = LocalStatusColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "${count}m",
            fontFamily = TabularMono,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (count > 0) statusColors.auspicious else statusColors.dosha
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MuhurthaWindowRow(
    window: VivahaScannerService.MuhurthaWindow,
    coupleReport: VivahaScannerService.CoupleCompatibilityReport?,
    isExpanded: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val statusColors = LocalStatusColors.current
    val shape = if (isLast) {
        RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
    } else {
        RoundedCornerShape(0.dp)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("muhurtha_window_${window.startMinuteOfDay}"),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = shape
    ) {
        Column {
            // Primary compact table row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 66.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Col 1: Time Window & Duration
                Column(modifier = Modifier.weight(1.15f)) {
                    Text(
                        text = window.timeRangeText(),
                        fontFamily = TabularMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${window.durationMinutes} min · H7/H8 ✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColors.auspicious
                    )
                }

                // Col 2: Lagna, Pushkara D9, Saumya D60
                Column(modifier = Modifier.weight(1.35f)) {
                    Text(
                        text = "${window.lagnaRashi.sanskritName} · D9 ${window.lagnaNavamsha.navamshaRashi.shortCode} (#${window.lagnaNavamsha.navamshaInSign})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "D60: ${window.representativeLagnaD60.name} (#${window.representativeLagnaD60.number})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Col 3: 7th CSL & Houses
                Column(modifier = Modifier.weight(0.95f)) {
                    Text(
                        text = window.seventhCsl.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "H: ${window.seventhCslSignification.vivahaMatches.joinToString(",")}",
                        fontFamily = TabularMono,
                        fontSize = 11.sp,
                        color = statusColors.auspicious
                    )
                }

                // Col 4: D60 Chain Score
                Box(
                    modifier = Modifier.weight(0.55f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    ScoreBadge(score = window.d60Chain.totalScore)
                }
            }

            // Expandable Astrological Audit Details
            AnimatedVisibility(visible = isExpanded) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Lagna Pushkara & BPHS D60
                        AuditDetailLine(
                            title = "Lagna · Pushkara Navamsha · BPHS D60",
                            value = "${window.lagnaSpanText()} · Pushkara Navamsha #${window.lagnaNavamsha.navamshaInSign} (${window.lagnaNavamsha.navamshaRashi.displayLabel()}) · Saumya D60: " +
                                window.lagnaD60Deities.joinToString(", ") { "${it.name} (#${it.number})" }
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        // 2. KP 7th Cusp Sub-Lord Significations
                        AuditDetailLine(
                            title = "KP 7th Cusp (${window.seventhCuspRashi.shortCode} ${formatDegMin(window.seventhCuspDeg % 30.0)})",
                            value = "7th CSL: ${window.seventhCsl.displayName} (Star Lord: ${window.seventhCslSignification.starLord.displayName}) · " +
                                "All Signified Houses: [${window.seventhCslSignification.allSignifiedHouses.joinToString(", ")}] · " +
                                "Vivaha Matches: [${window.seventhCslSignification.vivahaMatches.joinToString(", ")}]"
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        // 3. 3-Layer BPHS D60 Chain Breakdown
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "7th CSL 3-Layer BPHS D60 Chain (Score: ${if (window.d60Chain.totalScore > 0) "+" else ""}${window.d60Chain.totalScore})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val layers = listOf(
                                window.d60Chain.planetLayer,
                                window.d60Chain.starLordLayer,
                                window.d60Chain.d9LordLayer
                            )
                            layers.forEach { layer ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${layer.role}: ${layer.planet.displayName} (${formatDegMin(layer.longitude % 30.0)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${layer.deity.name} #${layer.deity.number} (${if (layer.deity.isSaumya) "+1 Saumya" else "-1 Krura"})",
                                        fontFamily = TabularMono,
                                        fontSize = 11.sp,
                                        color = if (layer.deity.isSaumya) statusColors.auspicious else statusColors.dosha
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        // 4. Placidus H7 & H8 Purity
                        val h7Text = if (window.house7Planets.isEmpty()) "Empty" else window.house7Planets.joinToString { it.displayName }
                        val h8Text = if (window.house8Planets.isEmpty()) "Empty" else window.house8Planets.joinToString { it.displayName }
                        AuditDetailLine(
                            title = "Placidus 7th & 8th House Purity (No Su/Ma/Sa/Ra/Ke)",
                            value = "House 7: $h7Text · House 8: $h8Text · Verified Free of Natural Malefics"
                        )

                        // 5. Couple Ashtama Lagna Check
                        if (coupleReport != null) {
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            val conflicts = VivahaScannerService.checkWindowAshtamaLagnaConflicts(
                                muhurthaLagnaRashi = window.lagnaRashi,
                                coupleReport = coupleReport
                            )
                            AuditDetailLine(
                                title = "Couple Ashtama Lagna Check (${window.lagnaRashi.sanskritName})",
                                value = if (conflicts.isEmpty()) {
                                    "Clean — not in 8th house from ${coupleReport.groom.displayLabel} or ${coupleReport.bride.displayLabel}'s Janma Lagna/Rashi."
                                } else {
                                    "Caution — coincides with ${conflicts.joinToString(", ")}"
                                }
                            )
                        }
                    }
                }
            }

            if (!isLast) {
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun AuditDetailLine(title: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EmptyMuhurthaCard(
    report: VivahaScannerService.MuhurthaScanReport,
    onExpandFullDay: () -> Unit,
    onPickAnotherDate: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.HourglassEmpty,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "No ≥${report.minDurationMinutes}-Min Windows Found",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val d = report.diagnostics
            val hint = when {
                d.passedCleanHouses78 == 0 ->
                    "Placidus 7th or 8th house held a natural malefic across the entire selected hour span."
                d.passedSeventhCsl == 0 ->
                    "No 7th Cusp Sub-Lord signified houses 2, 7, or 11 during this hour range."
                d.passedD60Chain == 0 ->
                    "No 7th CSL achieved a non-negative 3-layer BPHS D60 Chain score in this window."
                d.passedAllFour in 1 until report.minDurationMinutes ->
                    "${d.passedAllFour} isolated minute(s) passed all 4 checks, shorter than the ${report.minDurationMinutes}-min minimum."
                else ->
                    "Try scanning the full 24-hour range (00:00–24:00) or selecting another Vivaha date from Step 1."
            }
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (report.startHour > 0 || report.endHour < 24) {
                    OutlinedButton(onClick = onExpandFullDay) {
                        Text("Scan 00:00–24:00")
                    }
                }
                Button(onClick = onPickAnotherDate) {
                    Text("Pick Another Date")
                }
            }
        }
    }
}
