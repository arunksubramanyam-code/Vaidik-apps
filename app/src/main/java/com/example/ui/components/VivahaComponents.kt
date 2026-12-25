package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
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
import com.example.data.PlaceSearchRepository
import com.example.data.PlaceSearchResult
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.TabularMono
import kotlinx.coroutines.delay

@Composable
fun VivahaHeroHeader(
    currentStep: Int,
    hasSelectedDate: Boolean,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onStepSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showLangMenu by remember { mutableStateOf(false) }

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
                modifier = Modifier.matchParentSize()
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFFFF6EA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.appSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFE9C788),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showLangMenu = true }
                                .testTag("language_selector_button"),
                            color = Color(0x38E9C06B),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color(0x88E9C06B))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = strings.language,
                                    tint = Color(0xFFFFF4E6),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = currentLanguage.shortCode,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFFFF4E6)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showLangMenu,
                            onDismissRequest = { showLangMenu = false }
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = lang.nativeName,
                                            fontWeight = if (lang == currentLanguage) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (lang == currentLanguage) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        onLanguageSelected(lang)
                                        showLangMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Interactive 3-Step Workflow Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StepPill(
                        label = strings.step1Tab,
                        isActive = currentStep == 1,
                        isCompleted = currentStep > 1,
                        isEnabled = true,
                        onClick = { onStepSelected(1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("step_tab_1")
                    )
                    StepPill(
                        label = strings.step2Tab,
                        isActive = currentStep == 2,
                        isCompleted = currentStep > 2,
                        isEnabled = hasSelectedDate,
                        onClick = { onStepSelected(2) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("step_tab_2")
                    )
                    StepPill(
                        label = strings.step3Tab,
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
    text: String? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val colors = LocalStatusColors.current
    val displayText = text ?: when (status) {
        MatchStatus.AUSPICIOUS -> strings.statusAuspicious
        MatchStatus.MODERATE -> strings.statusModerate
        MatchStatus.INAUSPICIOUS -> strings.statusInauspicious
    }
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
                text = displayText,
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
    val strings = LocalAppStrings.current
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
                Text(strings.apply)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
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
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlaceSearchResult>>(PlaceSearchRepository.filterLocalCities("", 6)) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var showManualFields by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf(current.name) }
    var latText by remember { mutableStateOf(current.latitude.toString()) }
    var lonText by remember { mutableStateOf(current.longitude.toString()) }
    var tzText by remember { mutableStateOf(current.tzOffsetHours.toString()) }
    var tzLabel by remember { mutableStateOf(current.tzLabel) }
    var ianaTz by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(searchQuery) {
        val trimmed = searchQuery.trim()
        val localMatches = PlaceSearchRepository.filterLocalCities(trimmed, 6)
        if (trimmed.length < 2) {
            searchResults = localMatches
            searchError = null
            isSearching = false
            return@LaunchedEffect
        }
        // Show instant local matches immediately while awaiting debounced Nominatim search
        searchResults = localMatches
        delay(400)
        isSearching = true
        searchError = null
        PlaceSearchRepository.searchPlaces(trimmed)
            .onSuccess { remote ->
                searchResults = if (remote.isNotEmpty()) remote else localMatches
                isSearching = false
            }
            .onFailure {
                searchResults = localMatches
                searchError = "Offline — choose a suggested city or enter Lat/Lon manually below."
                isSearching = false
            }
    }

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
            Text(strings.locationTitle, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(strings.searchPlaceLabel) },
                    placeholder = { Text("Any city, town, or village worldwide") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("place_search_input")
                )

                // Selected coordinates summary pill
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val latNum = latText.toDoubleOrNull() ?: current.latitude
                    val lonNum = lonText.toDoubleOrNull() ?: current.longitude
                    val tzNum = tzText.toDoubleOrNull() ?: current.tzOffsetHours
                    val tzDisplay = listOfNotNull(
                        ianaTz.takeIf { it.isNotBlank() },
                        "UTC${if (tzNum >= 0) "+" else ""}$tzNum $tzLabel"
                    ).joinToString(" · ")
                    Text(
                        text = "$name · ${"%.4f".format(latNum)}°, ${"%.4f".format(lonNum)}° ($tzDisplay)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                if (searchError != null) {
                    Text(
                        text = searchError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (searchResults.isNotEmpty()) {
                    Text(
                        text = if (searchQuery.trim().length < 2) "Popular Cities" else "Matching Locations",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            searchResults.take(6).forEachIndexed { idx, result ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            name = result.location.name
                                            latText = result.location.latitude.toString()
                                            lonText = result.location.longitude.toString()
                                            tzText = result.location.tzOffsetHours.toString()
                                            tzLabel = result.location.tzLabel
                                            ianaTz = result.ianaTz
                                            searchQuery = ""
                                            errorText = null
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = result.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = result.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = result.location.tzLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (idx < searchResults.take(6).lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }

                // Expandable offline fallback: Enter Lat/Lon manually
                TextButton(
                    onClick = { showManualFields = !showManualFields },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("toggle_manual_latlon_button")
                ) {
                    Text(
                        text = if (showManualFields) "Hide manual Lat/Lon entry" else "Enter Lat/Lon manually (offline)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (showManualFields) {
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
                Text(strings.apply)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
