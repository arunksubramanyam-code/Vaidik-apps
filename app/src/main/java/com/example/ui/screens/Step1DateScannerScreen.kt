package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import com.example.ui.VivahaUiState
import com.example.ui.components.CivilDatePickerDialog
import com.example.ui.components.LocationConfigDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.TabularMono
import java.util.Locale

@Composable
fun Step1DateScannerScreen(
    state: VivahaUiState,
    onStartDateChange: (CivilDate) -> Unit,
    onEndDateChange: (CivilDate) -> Unit,
    onQuickSpan: (Int) -> Unit,
    onLocationChange: (GeoLocation) -> Unit,
    onAyanamshaChange: (AyanamshaType) -> Unit,
    onIncludeSundayChange: (Boolean) -> Unit,
    onScanDates: () -> Unit,
    onSelectDate: (VivahaScannerService.AuspiciousDateResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showRulesInfo by remember { mutableStateOf(false) }

    if (showStartPicker) {
        CivilDatePickerDialog(
            title = "Select Start Date",
            initialDate = state.startDate,
            onDismiss = { showStartPicker = false },
            onConfirm = {
                onStartDateChange(it)
                showStartPicker = false
            }
        )
    }

    if (showEndPicker) {
        CivilDatePickerDialog(
            title = "Select End Date",
            initialDate = state.endDate,
            onDismiss = { showEndPicker = false },
            onConfirm = {
                onEndDateChange(it)
                showEndPicker = false
            }
        )
    }

    if (showLocationDialog) {
        LocationConfigDialog(
            current = state.location,
            onDismiss = { showLocationDialog = false },
            onApply = {
                onLocationChange(it)
                showLocationDialog = false
            }
        )
    }

    val summary = state.dateScanSummary

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Configuration Card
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
                        Column {
                            Text(
                                text = strings.step1Title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.step1Subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showRulesInfo = !showRulesInfo },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("step1_rules_info_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.cd_info),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    AnimatedVisibility(visible = showRulesInfo) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Step 1 Classical Vivaha Criteria",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "• Vara: Mon, Wed, Thu, Fri (optional Sun)\n" +
                                        "• Tithi: Shukla 2, 3, 5, 7, 10, 11, 12, 13 · Krishna 2, 3, 5, 7, 10\n" +
                                        "• Nakshatra: Rohini, Mrigashira, Magha, U. Phalguni, Hasta, Swati, Anuradha, Mula, U. Ashadha, U. Bhadrapada, Revati\n" +
                                        "• Combustion Excluded: Guru < 11° or Shukra < 10° from Sun",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Date Pickers Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DateSelectorTile(
                            label = strings.startDate,
                            date = state.startDate,
                            onClick = { showStartPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_date_button")
                        )
                        DateSelectorTile(
                            label = strings.endDate,
                            date = state.endDate,
                            onClick = { showEndPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("end_date_button")
                        )
                    }

                    // Quick Date Span Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val currentSpan = state.startDate.daysUntil(state.endDate)
                        listOf(30 to "30d", 60 to "60d", 90 to "90d", 180 to "6m").forEach { (days, label) ->
                            FilterChip(
                                selected = currentSpan == days,
                                onClick = { onQuickSpan(days) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.height(34.dp)
                            )
                        }
                    }

                    // Location selector row
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { showLocationDialog = true }
                            .testTag("location_selector_button"),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = stringResource(R.string.cd_location_preset),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.location.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = state.location.formatCoordinates(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = strings.edit,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Ayanamsha + Optional Sunday Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Ayanamsha segmented buttons
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            AyanamshaType.entries.forEach { type ->
                                val selected = state.ayanamsha == type
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onAyanamshaChange(type) }
                                        .testTag("ayanamsha_${type.name.lowercase()}"),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = type.shortName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Include Sunday Toggle
                        Surface(
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onIncludeSundayChange(!state.includeSunday) }
                                .testTag("include_sunday_toggle"),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "+Sun",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = state.includeSunday,
                                    onCheckedChange = onIncludeSundayChange
                                )
                            }
                        }
                    }

                    // Scan CTA
                    Button(
                        onClick = onScanDates,
                        enabled = !state.isScanningDates,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("scan_dates_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (state.isScanningDates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(strings.scanningDates)
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.scanDatesCta,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }

        // Funnel Summary Strip
        if (summary != null) {
            item {
                ScanSummaryStrip(summary = summary)
            }
        }

        // Results Table Card
        if (summary != null && summary.passingDates.isNotEmpty()) {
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
                            text = strings.colDateVara,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.15f)
                        )
                        Text(
                            text = strings.colTithi,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.05f)
                        )
                        Text(
                            text = strings.colNakshatra,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.15f)
                        )
                        Text(
                            text = strings.colGuruVen,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(0.85f)
                        )
                        Spacer(Modifier.width(20.dp))
                    }
                }
            }

            itemsIndexed(
                items = summary.passingDates,
                key = { _, item -> item.date.formatIso() }
            ) { index, item ->
                val isLast = index == summary.passingDates.lastIndex
                val isSelected = state.selectedDateResult?.date == item.date
                VivahaDateTableRow(
                    item = item,
                    isSelected = isSelected,
                    isLast = isLast,
                    onClick = { onSelectDate(item) }
                )
            }
        } else if (summary != null && !state.isScanningDates) {
            item {
                EmptyDatesCard(
                    summary = summary,
                    onExpandSpan = { onQuickSpan(120) }
                )
            }
        }
    }
}

@Composable
private fun DateSelectorTile(
    label: String,
    date: CivilDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = date.formatShort(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = TabularMono
            )
        }
    }
}

@Composable
private fun ScanSummaryStrip(summary: VivahaScannerService.DateScanSummary) {
    val statusColors = LocalStatusColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricCell("SCANNED", "${summary.totalDaysScanned}d", MaterialTheme.colorScheme.onSurface)
            MetricCell("PASSED", "${summary.passingDates.size}", statusColors.auspicious)
            MetricCell("VARA", "-${summary.excludedByVara}", MaterialTheme.colorScheme.onSurfaceVariant)
            MetricCell("COMBUST", "-${summary.excludedByCombustion}", statusColors.caution)
            MetricCell("TITHI/NAK", "-${summary.excludedByTithiOrNakshatra}", MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = TabularMono,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun VivahaDateTableRow(
    item: VivahaScannerService.AuspiciousDateResult,
    isSelected: Boolean,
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
            .testTag("date_row_${item.date.formatIso()}"),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = shape
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 62.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Col 1: Date & Vara
                Column(modifier = Modifier.weight(1.15f)) {
                    Text(
                        text = item.date.formatDayMonth(),
                        fontFamily = TabularMono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${item.date.weekdayShort()} · ☀ ${item.sunriseLocalText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isSundayOptional) statusColors.caution
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                // Col 2: Tithi
                Column(modifier = Modifier.weight(1.05f)) {
                    Text(
                        text = "${item.tithi.paksha.shortCode}-${item.tithi.pakshaNumber}",
                        fontFamily = TabularMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = item.tithi.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Col 3: Nakshatra & Rashi
                Column(modifier = Modifier.weight(1.15f)) {
                    Text(
                        text = item.nakshatra.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.moonRashi.shortCode} · P${item.nakshatraPada}" +
                            if (!item.activeAtSunrise) " (${item.representativeTimeText})" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Col 4: Guru & Shukra Elongation
                Column(modifier = Modifier.weight(0.85f)) {
                    Text(
                        text = String.format(Locale.US, "Ju %.0f°", item.guruSunSeparationDeg),
                        fontFamily = TabularMono,
                        fontSize = 11.sp,
                        color = statusColors.auspicious
                    )
                    Text(
                        text = String.format(Locale.US, "Ve %.0f°", item.shukraSunSeparationDeg),
                        fontFamily = TabularMono,
                        fontSize = 11.sp,
                        color = statusColors.auspicious
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Select date",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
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
private fun EmptyDatesCard(
    summary: VivahaScannerService.DateScanSummary,
    onExpandSpan: () -> Unit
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
                imageVector = Icons.Outlined.EventBusy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "No Vivaha Dates in This Span",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val reason = if (summary.excludedByCombustion > summary.totalDaysScanned / 3) {
                "Guru (<11°) or Shukra (<10°) combustion (Moudhya) excluded ${summary.excludedByCombustion} days in this window."
            } else {
                "No date combined a qualifying Vara, Vivaha Tithi, and Vivaha Nakshatra without combustion."
            }
            Text(
                text = reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onExpandSpan) {
                Text("Expand Range to 120 Days")
            }
        }
    }
}
