package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.*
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
import com.example.astrology.Nakshatra
import com.example.astrology.Rashi
import com.example.astrology.VivahaScannerService
import com.example.ephemeris.CivilDate
import com.example.ephemeris.formatDegMin
import com.example.ui.VivahaUiState
import com.example.ui.components.CivilDatePickerDialog
import com.example.ui.components.LocationConfigDialog
import com.example.ui.components.MatchStatusBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.TabularMono

@Composable
fun Step2CoupleScreen(
    state: VivahaUiState,
    onGroomBirthDetailsChange: (VivahaScannerService.PartnerBirthDetails) -> Unit,
    onBrideBirthDetailsChange: (VivahaScannerService.PartnerBirthDetails) -> Unit,
    onGroomNakshatraChange: (Nakshatra) -> Unit,
    onGroomRashiChange: (Rashi) -> Unit,
    onBrideNakshatraChange: (Nakshatra) -> Unit,
    onBrideRashiChange: (Rashi) -> Unit,
    onBackToStep1: () -> Unit,
    onProceedToStep3: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val selected = state.selectedDateResult ?: return
    val report = state.coupleReport

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Selected Date Transit Card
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
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${selected.date.formatShort()} · ${selected.date.varaSanskrit()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Transit Moon: ${selected.nakshatra.displayName} (P${selected.nakshatraPada}) · ${selected.moonRashi.displayLabel()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Tithi: ${selected.tithi.fullLabel()} · Sunrise ${selected.sunriseLocalText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    TextButton(
                        onClick = onBackToStep1,
                        modifier = Modifier.testTag("change_date_button")
                    ) {
                        Text(strings.change)
                    }
                }
            }
        }

        // Groom Birth Details & Star Selector
        item {
            PartnerBirthCard(
                title = strings.groomDetails,
                birthDetails = state.groomBirthDetails,
                natalChart = report?.groom?.natalChart,
                nakshatra = state.groomNakshatra,
                rashi = state.groomRashi,
                onBirthDetailsChange = onGroomBirthDetailsChange,
                onNakshatraChange = onGroomNakshatraChange,
                onRashiChange = onGroomRashiChange,
                tagPrefix = "groom"
            )
        }

        // Bride Birth Details & Star Selector
        item {
            PartnerBirthCard(
                title = strings.brideDetails,
                birthDetails = state.brideBirthDetails,
                natalChart = report?.bride?.natalChart,
                nakshatra = state.brideNakshatra,
                rashi = state.brideRashi,
                onBirthDetailsChange = onBrideBirthDetailsChange,
                onNakshatraChange = onBrideNakshatraChange,
                onRashiChange = onBrideRashiChange,
                tagPrefix = "bride"
            )
        }

        // Compatibility & Ashtama Shuddhi Report
        if (report != null) {
            item {
                CoupleCompatibilityTableCard(report = report)
            }
            item {
                AshtamaShuddhiCard(report = report)
            }
        }

        // Navigation Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToStep1,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("step2_back_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.back)
                }
                Button(
                    onClick = onProceedToStep3,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("proceed_step3_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = strings.proceedStep3Cta,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartnerBirthCard(
    title: String,
    birthDetails: VivahaScannerService.PartnerBirthDetails,
    natalChart: VivahaScannerService.NatalChartSummary?,
    nakshatra: Nakshatra,
    rashi: Rashi,
    onBirthDetailsChange: (VivahaScannerService.PartnerBirthDetails) -> Unit,
    onNakshatraChange: (Nakshatra) -> Unit,
    onRashiChange: (Rashi) -> Unit,
    tagPrefix: String
) {
    val strings = LocalAppStrings.current
    var expandedNak by remember { mutableStateOf(false) }
    var showBirthDatePicker by remember { mutableStateOf(false) }
    var showBirthTimeDialog by remember { mutableStateOf(false) }
    var showBirthPlaceDialog by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (birthDetails.birthDate != null) {
                    TextButton(
                        onClick = { onBirthDetailsChange(birthDetails.copy(birthDate = null)) },
                        modifier = Modifier.testTag("${tagPrefix}_clear_birth_date")
                    ) {
                        Text(strings.clearBirthDate, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Full Name
            OutlinedTextField(
                value = birthDetails.name,
                onValueChange = { onBirthDetailsChange(birthDetails.copy(name = it)) },
                label = { Text(strings.fullNameLabel) },
                leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_name_input")
            )

            // Birth Date & Birth Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 56.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showBirthDatePicker = true }
                        .testTag("${tagPrefix}_birth_date_button"),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = strings.birthDateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = birthDetails.birthDate?.formatIso() ?: strings.selectDateHint,
                                fontFamily = TabularMono,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (birthDetails.birthDate != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showBirthTimeDialog = true }
                        .testTag("${tagPrefix}_birth_time_button"),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = strings.birthTimeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = birthDetails.formattedBirthTime(),
                                fontFamily = TabularMono,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Birth Place (reuses live worldwide place search dialog)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { showBirthPlaceDialog = true }
                    .testTag("${tagPrefix}_birth_place_button"),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.birthPlaceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${birthDetails.birthPlace.name} · ${birthDetails.birthPlace.formatCoordinates()}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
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

            // Auto-computed Natal Chart Strip
            if (natalChart != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${strings.janmaLagnaLabel}: ${natalChart.janmaLagnaRashi.displayLabel()} ${formatDegMin(natalChart.janmaLagnaDeg % 30.0)}",
                            fontFamily = TabularMono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Moon: ${natalChart.janmaNakshatra.displayName} (P${natalChart.janmaNakshatraPada}) · ${natalChart.janmaRashi.sanskritName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            } else {
                Text(
                    text = strings.manualOverrideHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // Janma Nakshatra Dropdown (auto-synced from birth chart or manually selectable)
            ExposedDropdownMenuBox(
                expanded = expandedNak,
                onExpandedChange = { expandedNak = it }
            ) {
                OutlinedTextField(
                    value = "${nakshatra.number}. ${nakshatra.displayName} (Lord: ${nakshatra.starLord.displayName})",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.janmaNakshatra) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedNak) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("${tagPrefix}_nakshatra_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = expandedNak,
                    onDismissRequest = { expandedNak = false }
                ) {
                    Nakshatra.entries.forEach { nak ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${nak.number}. ${nak.displayName}  (${nak.validRashis.joinToString("/") { it.sanskritName }})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            onClick = {
                                onNakshatraChange(nak)
                                expandedNak = false
                            }
                        )
                    }
                }
            }

            // Valid Janma Rashi selector strictly constrained to the selected Nakshatra's valid Rashis
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (nakshatra.validRashis.size == 1) {
                        "${strings.validJanmaRashi} (${nakshatra.displayName})"
                    } else {
                        "${strings.validJanmaRashi} (${nakshatra.displayName})"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    nakshatra.validRashis.forEach { validRashi ->
                        FilterChip(
                            selected = rashi == validRashi,
                            onClick = { onRashiChange(validRashi) },
                            label = {
                                Text(
                                    text = validRashi.displayLabel(),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("${tagPrefix}_rashi_${validRashi.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }

    if (showBirthDatePicker) {
        CivilDatePickerDialog(
            title = "${title} — ${strings.birthDateLabel}",
            initialDate = birthDetails.birthDate ?: CivilDate(1996, 5, 15),
            onDismiss = { showBirthDatePicker = false },
            onConfirm = { picked ->
                onBirthDetailsChange(birthDetails.copy(birthDate = picked))
                showBirthDatePicker = false
            }
        )
    }

    if (showBirthTimeDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = birthDetails.birthHour,
            initialMinute = birthDetails.birthMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showBirthTimeDialog = false },
            title = { Text("${title} — ${strings.birthTimeLabel}") },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onBirthDetailsChange(
                            birthDetails.copy(
                                birthHour = timePickerState.hour,
                                birthMinute = timePickerState.minute
                            )
                        )
                        showBirthTimeDialog = false
                    },
                    modifier = Modifier.testTag("${tagPrefix}_birth_time_confirm")
                ) {
                    Text(strings.apply)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBirthTimeDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showBirthPlaceDialog) {
        LocationConfigDialog(
            current = birthDetails.birthPlace,
            onDismiss = { showBirthPlaceDialog = false },
            onApply = { loc ->
                onBirthDetailsChange(birthDetails.copy(birthPlace = loc))
                showBirthPlaceDialog = false
            }
        )
    }
}

@Composable
private fun AshtamaShuddhiCard(
    report: VivahaScannerService.CoupleCompatibilityReport
) {
    val strings = LocalAppStrings.current
    val statusColors = LocalStatusColors.current

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.ashtamaShuddhiTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)

            listOf(report.groom, report.bride).forEachIndexed { idx, partner ->
                val ashtama = partner.ashtamaShuddhi
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${partner.displayLabel} (${partner.role})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MatchStatusBadge(status = ashtama.status)
                    }
                    if (ashtama.janmaLagnaRashi != null && ashtama.eighthFromLagnaRashi != null) {
                        val lagnaMalefics = if (ashtama.maleficsInEighthFromLagna.isEmpty()) {
                            "Clear"
                        } else {
                            ashtama.maleficsInEighthFromLagna.joinToString { it.displayName }
                        }
                        Text(
                            text = "${strings.janmaLagnaLabel}: ${ashtama.janmaLagnaRashi.sanskritName} → 8th (${ashtama.eighthFromLagnaRashi.sanskritName}): $lagnaMalefics",
                            fontFamily = TabularMono,
                            fontSize = 11.5.sp,
                            color = if (ashtama.maleficsInEighthFromLagna.isEmpty()) statusColors.auspicious else statusColors.dosha
                        )
                    }
                    val rashiMalefics = if (ashtama.maleficsInEighthFromRashi.isEmpty()) {
                        "Clear"
                    } else {
                        ashtama.maleficsInEighthFromRashi.joinToString { it.displayName }
                    }
                    Text(
                        text = "Rashi: ${partner.janmaRashi.sanskritName} → 8th (${ashtama.eighthFromRashi.sanskritName}): $rashiMalefics",
                        fontFamily = TabularMono,
                        fontSize = 11.5.sp,
                        color = if (!ashtama.moonInEighthFromRashi && ashtama.maleficsInEighthFromRashi.isEmpty()) statusColors.auspicious else statusColors.caution
                    )
                    Text(
                        text = ashtama.summaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (idx == 0) {
                    HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun CoupleCompatibilityTableCard(
    report: VivahaScannerService.CoupleCompatibilityReport
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = LocalAppStrings.current.step2Title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                MatchStatusBadge(status = report.overallStatus)
            }

            // Table Header
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PARTNER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.95f)
                    )
                    Text(
                        text = "TARABALA (1–9)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.2f)
                    )
                    Text(
                        text = "CHANDRABALA (1–12)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }

            PartnerResultRow(report.groom)
            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)
            PartnerResultRow(report.bride)

            // Reference Footer
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Auspicious Taras: 2 Sampat, 4 Kshema, 6 Sadhaka, 8 Mitra, 9 Parama Mitra · Auspicious Chandra: Houses 1, 3, 6, 7, 10, 11 (Avoid 8th Chandrashtama).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun PartnerResultRow(partner: VivahaScannerService.PartnerCompatibility) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Partner column
        Column(
            modifier = Modifier.weight(0.95f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = partner.displayLabel,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = partner.janmaNakshatra.displayName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = partner.janmaRashi.sanskritName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Tarabala column
        Column(
            modifier = Modifier.weight(1.2f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${partner.tarabala.index} · ${partner.tarabala.name}",
                fontFamily = TabularMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            MatchStatusBadge(status = partner.tarabala.status)
            Text(
                text = partner.tarabala.meaning,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Chandrabala column
        Column(
            modifier = Modifier.weight(1.2f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "House ${partner.chandrabala.houseFromJanma} / 12",
                fontFamily = TabularMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            MatchStatusBadge(status = partner.chandrabala.status)
            Text(
                text = partner.chandrabala.description,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
