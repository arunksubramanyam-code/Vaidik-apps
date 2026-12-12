package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astrology.VivahaScannerService.MatchStatus
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.TabularMono

@Composable
fun VivahaHeroHeader(
    currentStep: Int,
    hasSelectedDate: Boolean,
    onStepSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xFF3E1211),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vedic_hero_banner_1797064170858),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xE6340E0D),
                                Color(0xB8340E0D),
                                Color(0x66220D0A)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFFFFF6EA)
                    )
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFE9C788),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Interactive 3-Step Workflow Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StepPill(
                        stepNumber = 1,
                        label = stringResource(R.string.step_1_label),
                        isActive = currentStep == 1,
                        isCompleted = currentStep > 1,
                        isEnabled = true,
                        onClick = { onStepSelected(1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("step_tab_1")
                    )
                    StepPill(
                        stepNumber = 2,
                        label = stringResource(R.string.step_2_label),
                        isActive = currentStep == 2,
                        isCompleted = currentStep > 2,
                        isEnabled = hasSelectedDate,
                        onClick = { onStepSelected(2) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("step_tab_2")
                    )
                    StepPill(
                        stepNumber = 3,
                        label = stringResource(R.string.step_3_label),
                        isActive = currentStep == 3,
                        isCompleted = false,
                        isEnabled = hasSelectedDate,
                        onClick = { onStepSelected(3) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("step_tab_3")
                    )
                }
            }
        }
    }
}

@Composable
private fun StepPill(
    stepNumber: Int,
    label: String,
    isActive: Boolean,
    isCompleted: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isActive -> Color(0xFFE9C06B)
        isCompleted -> Color(0x40E9C06B)
        else -> Color(0x28FFFFFF)
    }
    val textColor = when {
        isActive -> Color(0xFF2B1600)
        isEnabled -> Color(0xFFFFF4E6)
        else -> Color(0x80FFF4E6)
    }
    val border = if (isActive) {
        BorderStroke(1.dp, Color(0xFFFFDF9B))
    } else {
        BorderStroke(1.dp, Color(0x38E9C06B))
    }

    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = isEnabled, onClick = onClick),
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(R.string.cd_step_complete),
                    tint = Color(0xFFE9C06B),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MatchStatusBadge(
    status: MatchStatus,
    text: String = status.label,
    modifier: Modifier = Modifier
) {
    val colors = LocalStatusColors.current
    val (fg, bg) = when (status) {
        MatchStatus.AUSPICIOUS -> colors.auspicious to colors.auspiciousBg
        MatchStatus.MODERATE -> colors.caution to colors.cautionBg
        MatchStatus.INAUSPICIOUS -> colors.dosha to colors.doshaBg
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ScoreBadge(
    score: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalStatusColors.current
    val (fg, bg) = when {
        score >= 3 -> colors.auspicious to colors.auspiciousBg
        score >= 0 -> colors.caution to colors.cautionBg
        else -> colors.dosha to colors.doshaBg
    }
    val label = if (score > 0) "+$score" else "$score"
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            fontFamily = TabularMono,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CivilDatePickerDialog(
    title: String,
    initialDate: CivilDate,
    onDismiss: () -> Unit,
    onConfirm: (CivilDate) -> Unit
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = CivilDate.toEpochMillisUtc(initialDate)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        onConfirm(CivilDate.fromEpochMillisUtc(millis))
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("date_picker_confirm")
            ) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp, end = 12.dp)
                )
            }
        )
    }
}

@Composable
fun LocationConfigDialog(
    current: GeoLocation,
    onDismiss: () -> Unit,
    onApply: (GeoLocation) -> Unit
) {
    var name by remember { mutableStateOf(current.name) }
    var latText by remember { mutableStateOf(current.latitude.toString()) }
    var lonText by remember { mutableStateOf(current.longitude.toString()) }
    var tzText by remember { mutableStateOf(current.tzOffsetHours.toString()) }
    var tzLabel by remember { mutableStateOf(current.tzLabel) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.LocationOn,
                contentDescription = stringResource(R.string.cd_location_preset),
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text("Location & Timezone", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick City Presets",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GeoLocation.PRESETS.forEach { preset ->
                        FilterChip(
                            selected = name == preset.name,
                            onClick = {
                                name = preset.name
                                latText = preset.latitude.toString()
                                lonText = preset.longitude.toString()
                                tzText = preset.tzOffsetHours.toString()
                                tzLabel = preset.tzLabel
                                errorText = null
                            },
                            label = { Text(preset.name, maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Place Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it; errorText = null },
                        label = { Text("Lat (+N)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lonText,
                        onValueChange = { lonText = it; errorText = null },
                        label = { Text("Lon (+E)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = tzText,
                        onValueChange = { tzText = it; errorText = null },
                        label = { Text("UTC Offset (hrs)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tzLabel,
                        onValueChange = { tzLabel = it },
                        label = { Text("TZ Code") },
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lon = lonText.toDoubleOrNull()
                    val tz = tzText.toDoubleOrNull()
                    when {
                        lat == null || lat !in -66.0..66.0 ->
                            errorText = "Latitude must be between -66 and +66 for Placidus houses."
                        lon == null || lon !in -180.0..180.0 ->
                            errorText = "Longitude must be between -180 and +180."
                        tz == null || tz !in -12.0..14.0 ->
                            errorText = "UTC offset must be between -12 and +14 hours."
                        else -> {
                            onApply(
                                GeoLocation(
                                    name = name.ifBlank { "Custom Location" },
                                    latitude = lat,
                                    longitude = lon,
                                    tzOffsetHours = tz,
                                    tzLabel = tzLabel.ifBlank { "UTC" }
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("location_apply_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
