package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.astrology.AstrologerProfile
import com.example.astrology.ChildGender
import com.example.astrology.JanmaPatrikaData
import com.example.astrology.JanmaPatrikaEngine
import com.example.astrology.PitruDoshaResult
import com.example.astrology.PitruDoshaSeverity
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import com.example.pdf.JanmaPatrikaPdfRenderer
import com.example.ui.OnePageHoroscopeFormState
import com.example.ui.components.AstrologerProfileSummaryCard
import com.example.ui.components.CivilDatePickerDialog
import com.example.ui.components.LocationConfigDialog
import com.example.ui.theme.LocalStatusColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OnePageHoroscopeScreen(
    form: OnePageHoroscopeFormState,
    astrologerProfile: AstrologerProfile,
    ayanamsha: AyanamshaType,
    masaSystem: com.example.astrology.MasaSystem,
    language: com.example.astrology.PatrikaLanguage = com.example.astrology.PatrikaLanguage.KN,
    onUpdateForm: (OnePageHoroscopeFormState) -> Unit,
    onOpenAstrologerDialog: () -> Unit,
    onStageChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDatePicker by remember { mutableStateOf(false) }
    var showPlaceDialog by remember { mutableStateOf(false) }
    var isSavingPdf by remember { mutableStateOf(false) }

    // Generate the Patrika whenever the user is in Preview (2) or Download (3)
    val patrikaData by produceState<JanmaPatrikaData?>(
        initialValue = null,
        form.stage,
        form.name,
        form.fatherName,
        form.motherName,
        form.gotra,
        form.gender,
        form.birthDate,
        form.birthHour,
        form.birthMinute,
        form.birthPlace,
        astrologerProfile,
        form.includeAstrologerInPdf,
        ayanamsha,
        masaSystem
    ) {
        if (form.stage >= 2) {
            val includeAstro = form.includeAstrologerInPdf && astrologerProfile.hasAnyDetails
            value = withContext(Dispatchers.Default) {
                JanmaPatrikaEngine.generate(
                    name = form.name.ifBlank { "Native" },
                    fatherName = form.fatherName,
                    motherName = form.motherName,
                    gender = form.gender,
                    birthDate = form.birthDate,
                    birthHour = form.birthHour,
                    birthMinute = form.birthMinute,
                    birthPlace = form.birthPlace,
                    ayanamsha = ayanamsha,
                    masaSystem = masaSystem,
                    gotra = form.gotra,
                    astrologerName = if (includeAstro) astrologerProfile.name else "",
                    astrologerTitle = if (includeAstro) astrologerProfile.title else "",
                    astrologerContact = if (includeAstro) astrologerProfile.displayContactLine() else ""
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section Title + 3-Step Flow Indicator
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "One Page Horoscope",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Traditional Kannada single-page A4 Janma Patrika — enter details, preview, and download PDF.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Guided 3-stage bar: 1. Details -> 2. Preview -> 3. Download
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HoroscopeStageChip(
                number = 1,
                label = "Details",
                active = form.stage == 1,
                done = form.stage > 1,
                enabled = true,
                onClick = { onStageChange(1) },
                modifier = Modifier.weight(1f).testTag("horoscope_stage_1")
            )
            HoroscopeStageChip(
                number = 2,
                label = "Preview",
                active = form.stage == 2,
                done = form.stage > 2,
                enabled = true,
                onClick = { onStageChange(2) },
                modifier = Modifier.weight(1f).testTag("horoscope_stage_2")
            )
            HoroscopeStageChip(
                number = 3,
                label = "Download",
                active = form.stage == 3,
                done = false,
                enabled = patrikaData != null || form.lastSavedPath != null,
                onClick = { onStageChange(3) },
                modifier = Modifier.weight(1f).testTag("horoscope_stage_3")
            )
        }

        AnimatedContent(
            targetState = form.stage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "horoscope_stage_anim"
        ) { stage ->
            when (stage) {
                1 -> HoroscopeDetailsFormStage(
                    form = form,
                    astrologerProfile = astrologerProfile,
                    onUpdateForm = onUpdateForm,
                    onOpenAstrologerDialog = onOpenAstrologerDialog,
                    onPickDate = { showDatePicker = true },
                    onPickPlace = { showPlaceDialog = true },
                    onPreviewClick = { onStageChange(2) }
                )

                2 -> HoroscopePreviewStage(
                    data = patrikaData,
                    astrologerProfile = astrologerProfile,
                    includeAstrologerInPdf = form.includeAstrologerInPdf,
                    useParchment = form.useParchment,
                    language = language,
                    isSaving = isSavingPdf,
                    onToggleParchment = { onUpdateForm(form.copy(useParchment = it)) },
                    onToggleIncludeAstrologer = { onUpdateForm(form.copy(includeAstrologerInPdf = it)) },
                    onEditAstrologerProfile = onOpenAstrologerDialog,
                    onEditClick = { onStageChange(1) },
                    onDownloadClick = {
                        val d = patrikaData ?: return@HoroscopePreviewStage
                        if (isSavingPdf) return@HoroscopePreviewStage
                        isSavingPdf = true
                        scope.launch {
                            val res = withContext(Dispatchers.Default) {
                                JanmaPatrikaPdfRenderer.exportAndSavePdf(
                                    context = context,
                                    data = d,
                                    useParchment = form.useParchment,
                                    shareAfterSave = true,
                                    language = language
                                )
                            }
                            isSavingPdf = false
                            res.onSuccess { path ->
                                onUpdateForm(form.copy(lastSavedPath = path, stage = 3))
                                Toast.makeText(context, "Saved $path", Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    "PDF failed: ${err.localizedMessage ?: "unknown error"}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )

                else -> HoroscopeDownloadStage(
                    data = patrikaData,
                    savedPath = form.lastSavedPath,
                    useParchment = form.useParchment,
                    isSaving = isSavingPdf,
                    onDownloadAgain = {
                        val d = patrikaData ?: return@HoroscopeDownloadStage
                        if (isSavingPdf) return@HoroscopeDownloadStage
                        isSavingPdf = true
                        scope.launch {
                            val res = withContext(Dispatchers.Default) {
                                JanmaPatrikaPdfRenderer.exportAndSavePdf(
                                    context = context,
                                    data = d,
                                    useParchment = form.useParchment,
                                    shareAfterSave = true,
                                    language = language
                                )
                            }
                            isSavingPdf = false
                            res.onSuccess { path ->
                                onUpdateForm(form.copy(lastSavedPath = path))
                                Toast.makeText(context, "Saved $path", Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    "PDF failed: ${err.localizedMessage ?: "unknown error"}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    onBackToPreview = { onStageChange(2) },
                    onEditDetails = { onStageChange(1) },
                    onResetForm = {
                        onUpdateForm(
                            OnePageHoroscopeFormState(
                                birthDate = CivilDate.today(5.5),
                                birthPlace = form.birthPlace,
                                includeAstrologerInPdf = astrologerProfile.hasAnyDetails
                            )
                        )
                    }
                )
            }
        }
    }

    if (showDatePicker) {
        CivilDatePickerDialog(
            title = "Select Birth Date",
            initialDate = form.birthDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                onUpdateForm(form.copy(birthDate = picked))
                showDatePicker = false
            }
        )
    }
    if (showPlaceDialog) {
        LocationConfigDialog(
            current = form.birthPlace,
            onDismiss = { showPlaceDialog = false },
            onApply = { loc ->
                onUpdateForm(form.copy(birthPlace = loc))
                showPlaceDialog = false
            }
        )
    }
}

@Composable
private fun HoroscopeStageChip(
    number: Int,
    label: String,
    active: Boolean,
    done: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        active -> MaterialTheme.colorScheme.primary
        done -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val fg = when {
        active -> MaterialTheme.colorScheme.onPrimary
        done -> MaterialTheme.colorScheme.onSecondaryContainer
        enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (done) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = "$number. $label",
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HoroscopeDetailsFormStage(
    form: OnePageHoroscopeFormState,
    astrologerProfile: AstrologerProfile,
    onUpdateForm: (OnePageHoroscopeFormState) -> Unit,
    onOpenAstrologerDialog: () -> Unit,
    onPickDate: () -> Unit,
    onPickPlace: () -> Unit,
    onPreviewClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "1. Enter Birth & Family Details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = form.name,
                onValueChange = { onUpdateForm(form.copy(name = it)) },
                label = { Text("Child / Native Full Name") },
                placeholder = { Text("e.g. Aarav Rao") },
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("horoscope_name_input")
            )

            // Gender chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Gender:", style = MaterialTheme.typography.labelLarge)
                ChildGender.entries.forEach { g ->
                    FilterChip(
                        selected = form.gender == g,
                        onClick = { onUpdateForm(form.copy(gender = g)) },
                        label = { Text(g.label, maxLines = 1) },
                        modifier = Modifier.testTag("horoscope_gender_${g.name.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = form.fatherName,
                    onValueChange = { onUpdateForm(form.copy(fatherName = it)) },
                    label = { Text("Father's Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("horoscope_father_input")
                )
                OutlinedTextField(
                    value = form.motherName,
                    onValueChange = { onUpdateForm(form.copy(motherName = it)) },
                    label = { Text("Mother's Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("horoscope_mother_input")
                )
            }

            OutlinedTextField(
                value = form.gotra,
                onValueChange = { onUpdateForm(form.copy(gotra = it)) },
                label = { Text("Gotra (optional)") },
                placeholder = { Text("e.g. Bharadwaja, Vishwamitra") },
                leadingIcon = { Icon(Icons.Outlined.FamilyRestroom, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("horoscope_gotra_input")
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Birth Date, Time & Place",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickDate,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("horoscope_date_button")
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(form.birthDate.formatShort(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onPickPlace,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("horoscope_place_button")
                ) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(form.birthPlace.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Text(
                text = form.birthPlace.formatCoordinates(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Birth Time Pickers (1-minute precision, 48dp touch targets)
            var showHrMenu by remember { mutableStateOf(false) }
            var showMinMenu by remember { mutableStateOf(false) }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Birth Time (1-minute precision)", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateForm(form.copy(birthHour = (form.birthHour + 23) % 24)) }
                            ) { Icon(Icons.Outlined.Remove, contentDescription = "Hour -") }
                            Box {
                                TextButton(
                                    onClick = { showHrMenu = true },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("horoscope_hour_dropdown")
                                ) {
                                    Text(
                                        text = "${form.birthHour.toString().padStart(2, '0')}h ▾",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                DropdownMenu(
                                    expanded = showHrMenu,
                                    onDismissRequest = { showHrMenu = false },
                                    modifier = Modifier.heightIn(max = 280.dp)
                                ) {
                                    (0..23).forEach { hr ->
                                        DropdownMenuItem(
                                            text = { Text(hr.toString().padStart(2, '0')) },
                                            onClick = {
                                                onUpdateForm(form.copy(birthHour = hr))
                                                showHrMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onUpdateForm(form.copy(birthHour = (form.birthHour + 1) % 24)) }
                            ) { Icon(Icons.Outlined.Add, contentDescription = "Hour +") }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateForm(form.copy(birthMinute = (form.birthMinute + 59) % 60)) }
                            ) { Icon(Icons.Outlined.Remove, contentDescription = "Minute -1") }
                            Box {
                                TextButton(
                                    onClick = { showMinMenu = true },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("horoscope_minute_dropdown")
                                ) {
                                    Text(
                                        text = "${form.birthMinute.toString().padStart(2, '0')}m ▾",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMinMenu,
                                    onDismissRequest = { showMinMenu = false },
                                    modifier = Modifier.heightIn(max = 300.dp)
                                ) {
                                    (0..59).forEach { mn ->
                                        DropdownMenuItem(
                                            text = { Text(mn.toString().padStart(2, '0')) },
                                            onClick = {
                                                onUpdateForm(form.copy(birthMinute = mn))
                                                showMinMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onUpdateForm(form.copy(birthMinute = (form.birthMinute + 1) % 60)) }
                            ) { Icon(Icons.Outlined.Add, contentDescription = "Minute +1") }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            AstrologerProfileSummaryCard(
                profile = astrologerProfile,
                includeInPdf = form.includeAstrologerInPdf,
                onToggleInclude = { onUpdateForm(form.copy(includeAstrologerInPdf = it)) },
                onEditProfile = onOpenAstrologerDialog,
                toggleTestTag = "horoscope_include_astro_toggle",
                editTestTag = "horoscope_edit_astro_profile_link"
            )

            Button(
                onClick = onPreviewClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("horoscope_preview_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Preview Horoscope", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun HoroscopePreviewStage(
    data: JanmaPatrikaData?,
    astrologerProfile: AstrologerProfile,
    includeAstrologerInPdf: Boolean,
    useParchment: Boolean,
    language: com.example.astrology.PatrikaLanguage,
    isSaving: Boolean,
    onToggleParchment: (Boolean) -> Unit,
    onToggleIncludeAstrologer: (Boolean) -> Unit,
    onEditAstrologerProfile: () -> Unit,
    onEditClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    val context = LocalContext.current
    val previewBitmap by produceState<Bitmap?>(initialValue = null, data, useParchment, language) {
        if (data != null) {
            value = withContext(Dispatchers.Default) {
                JanmaPatrikaPdfRenderer.renderBitmap(
                    context = context,
                    data = data,
                    useParchment = useParchment,
                    targetWidthPx = 1080,
                    language = language
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // UI-only Pitru Dosha Practitioner Alert (strictly excluded from all PDF exports)
        val pd = data?.pitruDosha
        if (pd != null && pd.detected) {
            PitruDoshaAlertBanner(result = pd)
        }

        // Background Theme Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = useParchment,
                onClick = { onToggleParchment(true) },
                label = { Text("Parchment", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f).testTag("horoscope_bg_parchment")
            )
            FilterChip(
                selected = !useParchment,
                onClick = { onToggleParchment(false) },
                label = { Text("Plain White", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f).testTag("horoscope_bg_white")
            )
        }

        AstrologerProfileSummaryCard(
            profile = astrologerProfile,
            includeInPdf = includeAstrologerInPdf,
            onToggleInclude = onToggleIncludeAstrologer,
            onEditProfile = onEditAstrologerProfile,
            toggleTestTag = "horoscope_preview_include_astro_toggle",
            editTestTag = "horoscope_preview_edit_astro_profile_link"
        )

        // Inline A4 Sheet Preview
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFE5DED2),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFFCBBBA4))
        ) {
            val bmp = previewBitmap
            if (bmp == null) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Surface(
                    modifier = Modifier.padding(10.dp),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, Color(0xFFCBBBA4))
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Kannada One Page Horoscope A4 Preview",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Actions: Edit Details | Download PDF
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onEditClick,
                modifier = Modifier.height(50.dp).testTag("horoscope_back_to_edit_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit Details")
            }
            Button(
                onClick = onDownloadClick,
                enabled = data != null && !isSaving,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("horoscope_download_pdf_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Generating PDF...")
                } else {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Download PDF", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PitruDoshaAlertBanner(
    result: PitruDoshaResult,
    modifier: Modifier = Modifier
) {
    var expanded by remember(result) { mutableStateOf(false) }
    val isStrong = result.severity == PitruDoshaSeverity.STRONG
    val containerColor = if (isStrong) Color(0xFF241111) else Color(0xFF1E120F)
    val borderColor = if (isStrong) Color(0x8CDC2626) else Color(0x6BF59E0B)
    val badgeBg = if (isStrong) Color(0x40B91C1C) else Color(0x2EF59E0B)
    val badgeBorder = if (isStrong) Color(0x7ADC2626) else Color(0x61F59E0B)
    val accentColor = if (isStrong) Color(0xFFFCA5A5) else Color(0xFFFCD34D)
    val hasMultiple = result.reasons.size > 1

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pitru_dosha_alert_banner"),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeBg,
                        border = BorderStroke(1.dp, badgeBorder)
                    ) {
                        Text(
                            text = "Pitru Dosha Detected — ${result.severity.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "UI only",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xA6FFF8EC),
                        maxLines = 1
                    )
                }

                if (hasMultiple) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pitru_dosha_toggle_button")
                    ) {
                        Text(
                            text = if (expanded) "Hide" else "Details (${result.reasons.size})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    }
                }
            }

            Text(
                text = result.summary,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFFF8EC)
            )

            AnimatedVisibility(visible = hasMultiple && expanded) {
                Column(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    result.reasons.forEach { reason ->
                        Text(
                            text = "• $reason",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xEBFFF8EC)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HoroscopeDownloadStage(
    data: JanmaPatrikaData?,
    savedPath: String?,
    useParchment: Boolean,
    isSaving: Boolean,
    onDownloadAgain: () -> Unit,
    onBackToPreview: () -> Unit,
    onEditDetails: () -> Unit,
    onResetForm: () -> Unit
) {
    val statusColors = LocalStatusColors.current
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = "PDF Ready",
                tint = statusColors.auspicious,
                modifier = Modifier.size(52.dp)
            )
            Text(
                text = "Horoscope PDF Saved!",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = savedPath ?: data?.safePdfFileName() ?: "Janma_Patrika.pdf",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Background: ${if (useParchment) "Parchment (#FAF6EE)" else "Plain White (Print-Friendly)"} · Single-page A4 Portrait",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onDownloadAgain,
                enabled = data != null && !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("horoscope_share_again_button")
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isSaving) "Preparing PDF..." else "Download / Share PDF Again")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToPreview,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Back to Preview")
                }
                OutlinedButton(
                    onClick = onEditDetails,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Edit Details")
                }
            }
            TextButton(onClick = onResetForm) {
                Text("Create Another Horoscope")
            }
        }
    }
}
