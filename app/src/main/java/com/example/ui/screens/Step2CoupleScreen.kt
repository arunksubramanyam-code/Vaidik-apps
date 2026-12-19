package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astrology.Nakshatra
import com.example.astrology.Rashi
import com.example.astrology.VivahaScannerService
import com.example.ui.VivahaUiState
import com.example.ui.components.MatchStatusBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.TabularMono

@Composable
fun Step2CoupleScreen(
    state: VivahaUiState,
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

        // Groom & Bride Birth Star Selectors
        item {
            PartnerBirthCard(
                title = strings.groomDetails,
                nakshatra = state.groomNakshatra,
                rashi = state.groomRashi,
                onNakshatraChange = onGroomNakshatraChange,
                onRashiChange = onGroomRashiChange,
                tagPrefix = "groom"
            )
        }

        item {
            PartnerBirthCard(
                title = strings.brideDetails,
                nakshatra = state.brideNakshatra,
                rashi = state.brideRashi,
                onNakshatraChange = onBrideNakshatraChange,
                onRashiChange = onBrideRashiChange,
                tagPrefix = "bride"
            )
        }

        // Compatibility Results Table
        if (report != null) {
            item {
                CoupleCompatibilityTableCard(report = report)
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
    nakshatra: Nakshatra,
    rashi: Rashi,
    onNakshatraChange: (Nakshatra) -> Unit,
    onRashiChange: (Rashi) -> Unit,
    tagPrefix: String
) {
    var expanded by remember { mutableStateOf(false) }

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
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Janma Nakshatra Dropdown
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = "${nakshatra.number}. ${nakshatra.displayName} (Lord: ${nakshatra.starLord.displayName})",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Janma Nakshatra") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("${tagPrefix}_nakshatra_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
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
                                expanded = false
                            }
                        )
                    }
                }
            }

            // Valid Janma Rashi selector strictly constrained to the selected Nakshatra's valid Rashis
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (nakshatra.validRashis.size == 1) {
                        "Valid Janma Rashi (Fixed for ${nakshatra.displayName})"
                    } else {
                        "Valid Janma Rashi (Select Pada Rashi for ${nakshatra.displayName})"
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
                text = partner.role,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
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
