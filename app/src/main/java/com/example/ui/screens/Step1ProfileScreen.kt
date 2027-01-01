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
import com.example.astrology.*
import com.example.astrology.MuhurthaSuiteEngine.ParticipantInput
import com.example.astrology.MuhurthaSuiteEngine.YajamanaReadinessReport
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import com.example.ephemeris.formatDegMin
import com.example.ui.ArunodayaUiState
import com.example.ui.components.CivilDatePickerDialog
import com.example.ui.components.JanmaPatrikaPreviewDialog
import com.example.ui.components.LocationConfigDialog
import com.example.ui.theme.LocalStatusColors

@Composable
fun Step1ProfileScreen(
    state: ArunodayaUiState,
    onSelectProfile: (MuhurthaProfileId) -> Unit,
    onSelectBusinessMode: (BusinessOpeningMode) -> Unit,
    onUpdateCompanyName: (String) -> Unit,
    onResetCompanyAutoNama: () -> Unit,
    onUpdateParticipant: (ParticipantInput) -> Unit,
    onUpdateNakshatra: (String, Nakshatra) -> Unit,
    onUpdatePada: (String, Int) -> Unit,
    onUpdateRashi: (String, Rashi) -> Unit,
    onProceedToStep2: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProfile = state.activeProfile

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Canonical Shastric Muhurtha Taxonomy Selector (5 groups + Quick Access)
        item(key = "muhurtha_taxonomy_selector") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Step 1 · Choose Category & Event",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Browse the Ṣoḍaśa Saṁskāras and canonical categories. All 21 Shastric rules and the Dosha Nullification Shield stay active.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                MuhurthaTaxonomySelector(
                    selectedProfileId = state.selectedProfileId,
                    onSelectProfile = onSelectProfile
                )
            }
        }

        // Direct 10-profile engine cards (kept accessible for quick switching & tests)
        items(MuhurthaProfiles.ALL.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { profile ->
                    ProfileSelectCard(
                        profile = profile,
                        language = state.patrikaLanguage,
                        isSelected = profile.id == state.selectedProfileId,
                        onClick = { onSelectProfile(profile.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_card_${profile.id.name.lowercase()}")
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Active Profile Rule Summary Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${JyotishaLocalizer.profileTitle(activeProfile, state.patrikaLanguage)} · ${activeProfile.participantLabelEn}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = activeProfile.shortSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Business Opening 3-Mode Selector (Proprietor / Partnership / Company)
        if (state.selectedProfileId == MuhurthaProfileId.BUSINESS_OPENING) {
            item(key = "business_mode_selector") {
                BusinessOpeningModeSelector(
                    selectedMode = state.businessMode,
                    language = state.patrikaLanguage,
                    onSelectMode = onSelectBusinessMode
                )
            }
            if (state.businessMode == BusinessOpeningMode.PARTNERSHIP) {
                item(key = "partnership_helper_note") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Partnership guidance",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Enter the two most critical partners—typically the Largest Shareholder and the Primary Executioner / Managing Partner",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Participant Input Cards
        if (state.selectedProfileId == MuhurthaProfileId.BUSINESS_OPENING &&
            state.businessMode == BusinessOpeningMode.COMPANY
        ) {
            val companyParticipant = state.participants.firstOrNull { it.id == "company" }
            if (companyParticipant != null) {
                item(key = "company_nama_card") {
                    CompanyNamaCard(
                        companyName = state.companyName,
                        namaMatch = state.companyNamaMatch,
                        isManualOverride = state.companyManualOverride,
                        participant = companyParticipant,
                        onCompanyNameChange = onUpdateCompanyName,
                        onOverrideNakshatra = { onUpdateNakshatra("company", it) },
                        onOverridePada = { onUpdatePada("company", it) },
                        onOverrideRashi = { onUpdateRashi("company", it) },
                        onResetToAuto = onResetCompanyAutoNama
                    )
                }
            }
        } else {
            items(state.participants, key = { it.id }) { participant ->
                ParticipantInputCard(
                    participant = participant,
                    readiness = state.readinessReports.firstOrNull { it.id == participant.id },
                    ayanamsha = state.ayanamsha,
                    masaSystem = state.masaSystem,
                    language = state.patrikaLanguage,
                    onUpdate = onUpdateParticipant,
                    onSelectNakshatra = { onUpdateNakshatra(participant.id, it) },
                    onSelectPada = { onUpdatePada(participant.id, it) },
                    onSelectRashi = { onUpdateRashi(participant.id, it) }
                )
            }
        }

        // Yajamana Readiness Card
        if (state.readinessReports.isNotEmpty()) {
            item {
                YajamanaReadinessCard(
                    profile = activeProfile,
                    reports = state.readinessReports
                )
            }
        }

        // Proceed CTA
        item {
            Button(
                onClick = onProceedToStep2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("proceed_step2_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = "Continue to Personalized Date Scanner",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun ProfileSelectCard(
    profile: MuhurthaProfile,
    language: PatrikaLanguage,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localizedTitle = com.example.astrology.JyotishaLocalizer.profileTitle(profile, language)
    Surface(
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = localizedTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = profile.participantLabelEn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = "KP ${profile.targetKpCusps.joinToString("/")} (${profile.requiredKpHouses.joinToString(",")}) · Pure H${profile.pureMaleficFreeHouses.joinToString("/")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ParticipantInputCard(
    participant: ParticipantInput,
    readiness: YajamanaReadinessReport?,
    ayanamsha: AyanamshaType,
    masaSystem: MasaSystem,
    language: PatrikaLanguage,
    onUpdate: (ParticipantInput) -> Unit,
    onSelectNakshatra: (Nakshatra) -> Unit,
    onSelectPada: (Int) -> Unit,
    onSelectRashi: (Rashi) -> Unit
) {
    var showNakMenu by remember { mutableStateOf(false) }
    var showPadaMenu by remember { mutableStateOf(false) }
    var showHourMenu by remember { mutableStateOf(false) }
    var showMinMenu by remember { mutableStateOf(false) }
    var showBirthDatePicker by remember { mutableStateOf(false) }
    var showBirthPlaceDialog by remember { mutableStateOf(false) }
    var patrikaPreviewData by remember { mutableStateOf<JanmaPatrikaData?>(null) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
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
                Text(
                    text = "${participant.role} Details",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !participant.useBirthDetails,
                        onClick = { onUpdate(participant.copy(useBirthDetails = false)) },
                        label = { Text("Nakshatra", maxLines = 1) }
                    )
                    FilterChip(
                        selected = participant.useBirthDetails,
                        onClick = { onUpdate(participant.copy(useBirthDetails = true)) },
                        label = { Text("Birth Chart", maxLines = 1) }
                    )
                }
            }

            OutlinedTextField(
                value = participant.name,
                onValueChange = { onUpdate(participant.copy(name = it)) },
                label = { Text("${participant.role} Name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (participant.useBirthDetails) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showBirthDatePicker = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(participant.birthDate?.formatIso() ?: "Birth Date", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showBirthPlaceDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(participant.birthPlace.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Birth Time (1-minute precision):", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedIconButton(
                                onClick = { onUpdate(participant.copy(birthHour = (participant.birthHour + 23) % 24)) }
                            ) { Icon(Icons.Outlined.Remove, contentDescription = "Hour -") }
                            Box {
                                TextButton(
                                    onClick = { showHourMenu = true },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("birth_hour_dropdown_${participant.id}")
                                ) {
                                    Text(
                                        text = "${participant.birthHour.toString().padStart(2, '0')}h ▾",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                DropdownMenu(
                                    expanded = showHourMenu,
                                    onDismissRequest = { showHourMenu = false },
                                    modifier = Modifier.heightIn(max = 280.dp)
                                ) {
                                    (0..23).forEach { hr ->
                                        DropdownMenuItem(
                                            text = { Text(hr.toString().padStart(2, '0')) },
                                            onClick = {
                                                onUpdate(participant.copy(birthHour = hr))
                                                showHourMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedIconButton(
                                onClick = { onUpdate(participant.copy(birthHour = (participant.birthHour + 1) % 24)) }
                            ) { Icon(Icons.Outlined.Add, contentDescription = "Hour +") }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedIconButton(
                                onClick = { onUpdate(participant.copy(birthMinute = (participant.birthMinute + 59) % 60)) }
                            ) { Icon(Icons.Outlined.Remove, contentDescription = "Minute -1") }
                            Box {
                                TextButton(
                                    onClick = { showMinMenu = true },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("birth_minute_dropdown_${participant.id}")
                                ) {
                                    Text(
                                        text = "${participant.birthMinute.toString().padStart(2, '0')}m ▾",
                                        style = MaterialTheme.typography.bodyMedium,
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
                                                onUpdate(participant.copy(birthMinute = mn))
                                                showMinMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedIconButton(
                                onClick = { onUpdate(participant.copy(birthMinute = (participant.birthMinute + 1) % 60)) }
                            ) { Icon(Icons.Outlined.Add, contentDescription = "Minute +1") }
                        }
                    }
                }
                // Optional fields for Matchmaking Janma Patrika (Kannada A4 PDF)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = participant.fatherName,
                        onValueChange = { onUpdate(participant.copy(fatherName = it)) },
                        label = { Text("Father's Name (opt.)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("patrika_father_name_${participant.id}")
                    )
                    OutlinedTextField(
                        value = participant.motherName,
                        onValueChange = { onUpdate(participant.copy(motherName = it)) },
                        label = { Text("Mother's Name (opt.)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("patrika_mother_name_${participant.id}")
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Gender:", style = MaterialTheme.typography.labelLarge)
                    ChildGender.entries.forEach { g ->
                        FilterChip(
                            selected = participant.gender == g,
                            onClick = { onUpdate(participant.copy(gender = g)) },
                            label = { Text(g.label, maxLines = 1) },
                            modifier = Modifier.testTag("patrika_gender_${participant.id}_${g.name.lowercase()}")
                        )
                    }
                }
                readiness?.natalChart?.let { nc ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Auto-calculated: ${nc.janmaNakshatra.displayName} (Pada ${nc.janmaNakshatraPada}) · ${nc.janmaRashi.sanskritName} · Lagna ${nc.janmaLagnaRashi.sanskritName} ${formatDegMin(nc.janmaLagnaDeg % 30.0)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val bDate = participant.birthDate ?: return@OutlinedButton
                        patrikaPreviewData = JanmaPatrikaEngine.generate(
                            name = participant.name.ifBlank { participant.role },
                            fatherName = participant.fatherName,
                            motherName = participant.motherName,
                            gender = participant.gender,
                            birthDate = bDate,
                            birthHour = participant.birthHour,
                            birthMinute = participant.birthMinute,
                            birthPlace = participant.birthPlace,
                            ayanamsha = ayanamsha,
                            masaSystem = masaSystem
                        )
                    },
                    enabled = participant.birthDate != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("preview_janma_patrika_btn_${participant.id}")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (participant.birthDate != null) {
                            "Preview & Download Matchmaking PDF"
                        } else {
                            "Pick Birth Date to Generate Janma Patrika PDF"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                // Direct Janma Nakshatra + Pada (1-4) -> Auto-derived Janma Rashi (108-Pada table)
                val derivedRashi = participant.manualNakshatra.rashiForPada(participant.manualPada)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { showNakMenu = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("nakshatra_dropdown_${participant.id}")
                        ) {
                            Text(
                                text = participant.manualNakshatra.displayName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select Nakshatra")
                        }
                        DropdownMenu(
                            expanded = showNakMenu,
                            onDismissRequest = { showNakMenu = false },
                            modifier = Modifier.heightIn(max = 320.dp)
                        ) {
                            Nakshatra.entries.forEach { nak ->
                                DropdownMenuItem(
                                    text = { Text("${nak.number}. ${nak.displayName} (${nak.validRashis.joinToString("/") { it.sanskritName }})") },
                                    onClick = {
                                        onSelectNakshatra(nak)
                                        showNakMenu = false
                                    }
                                )
                            }
                        }
                    }
                    Box {
                        OutlinedButton(
                            onClick = { showPadaMenu = true },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("pada_dropdown_${participant.id}")
                        ) {
                            Text("Pada ${participant.manualPada}", maxLines = 1)
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select Pada")
                        }
                        DropdownMenu(
                            expanded = showPadaMenu,
                            onDismissRequest = { showPadaMenu = false }
                        ) {
                            (1..4).forEach { pNum ->
                                val r = participant.manualNakshatra.rashiForPada(pNum)
                                DropdownMenuItem(
                                    text = { Text("Pada $pNum → ${r.sanskritName}") },
                                    onClick = {
                                        onSelectPada(pNum)
                                        showPadaMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Derived Janma Rashi:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = derivedRashi.displayLabel(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                OutlinedButton(
                    onClick = { onUpdate(participant.copy(useBirthDetails = true)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("switch_to_birth_chart_${participant.id}")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Enter Birth Chart & Parents for Janma Patrika PDF",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showBirthDatePicker) {
        CivilDatePickerDialog(
            title = "${participant.role} Birth Date",
            initialDate = participant.birthDate ?: CivilDate(1996, 5, 15),
            onDismiss = { showBirthDatePicker = false },
            onConfirm = { picked ->
                onUpdate(participant.copy(birthDate = picked, useBirthDetails = true))
                showBirthDatePicker = false
            }
        )
    }
    if (showBirthPlaceDialog) {
        LocationConfigDialog(
            current = participant.birthPlace,
            onDismiss = { showBirthPlaceDialog = false },
            onApply = { loc ->
                onUpdate(participant.copy(birthPlace = loc, useBirthDetails = true))
                showBirthPlaceDialog = false
            }
        )
    }
    patrikaPreviewData?.let { data ->
        JanmaPatrikaPreviewDialog(
            data = data,
            language = language,
            onDismiss = { patrikaPreviewData = null }
        )
    }
}

@Composable
private fun YajamanaReadinessCard(
    profile: MuhurthaProfile,
    reports: List<YajamanaReadinessReport>
) {
    val statusColors = LocalStatusColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("yajamana_readiness_card"),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = "Yajamana Readiness Card · ${profile.englishTitle}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            reports.forEach { r ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${r.displayLabel}: ${r.janmaNakshatra.displayName} · ${r.janmaRashi.displayLabel()}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        r.activeDasha?.let { d ->
                            Text(
                                text = "Vimshottari Dasha: ${d.summary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColors.auspicious
                            )
                        }
                        Text(
                            text = r.readinessNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (r.upcomingAshtamaChandraDates.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Avoid Ashtama Chandra:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColors.dosha,
                                    fontWeight = FontWeight.Bold
                                )
                                r.upcomingAshtamaChandraDates.take(5).forEach { d ->
                                    Surface(
                                        color = statusColors.doshaBg,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = d.formatShort(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColors.dosha,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
}

@Composable
private fun BusinessOpeningModeSelector(
    selectedMode: BusinessOpeningMode,
    language: PatrikaLanguage,
    onSelectMode: (BusinessOpeningMode) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().testTag("business_mode_selector_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Business Structure Mode",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BusinessOpeningMode.entries.forEach { mode ->
                    val isSelected = mode == selectedMode
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectMode(mode) },
                        label = {
                            Text(
                                text = mode.localizedLabel(language),
                                maxLines = 1,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("business_mode_${mode.id.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanyNamaCard(
    companyName: String,
    namaMatch: AvakahadaChakra.NamaMatch?,
    isManualOverride: Boolean,
    participant: ParticipantInput,
    onCompanyNameChange: (String) -> Unit,
    onOverrideNakshatra: (Nakshatra) -> Unit,
    onOverridePada: (Int) -> Unit,
    onOverrideRashi: (Rashi) -> Unit,
    onResetToAuto: () -> Unit
) {
    var showNakMenu by remember { mutableStateOf(false) }
    var showPadaMenu by remember { mutableStateOf(false) }
    val statusColors = LocalStatusColors.current

    ElevatedCard(
        modifier = Modifier.fillMaxWidth().testTag("company_nama_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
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
                Text(
                    text = "Company / Brand Name (Avakahada Chakra)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = companyName,
                onValueChange = onCompanyNameChange,
                label = { Text("Company / Entity / Brand Name") },
                placeholder = { Text("e.g., Sri Lakshmi Traders, Kaveri Tech") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("company_name_input")
            )

            if (namaMatch != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (isManualOverride) statusColors.cautionBg else statusColors.auspiciousBg,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        1.dp,
                        (if (isManualOverride) statusColors.caution else statusColors.auspicious).copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Detected syllable: \"${namaMatch.matchedSyllable}\"",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isManualOverride) statusColors.caution else statusColors.auspicious
                            )
                            Text(
                                text = if (isManualOverride) "Manual Override" else "Auto Nama",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isManualOverride) statusColors.caution else statusColors.auspicious
                            )
                        }
                        Text(
                            text = if (isManualOverride) {
                                "Auto-detected: ${namaMatch.nakshatra.displayName} P${namaMatch.pada} (${namaMatch.rashi.sanskritName}) · Using override below"
                            } else {
                                "Nama Nakshatra: ${namaMatch.nakshatra.displayName} · Pada ${namaMatch.pada} · Rashi: ${namaMatch.rashi.displayLabel()}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (namaMatch.isAmbiguous && namaMatch.ambiguityNote.isNotBlank()) {
                            Text(
                                text = "⚠ ${namaMatch.ambiguityNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColors.caution
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Type a company or brand name to auto-derive its Nama Nakshatra, Pada & Rashi using the 108-syllable Avakahada Chakra.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Manual override Nakshatra + Pada (1-4) -> Auto-derived Rashi
            val derivedCompanyRashi = participant.manualNakshatra.rashiForPada(participant.manualPada)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { showNakMenu = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("company_nakshatra_override_btn")
                    ) {
                        Text(
                            text = participant.manualNakshatra.displayName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select Nama Nakshatra")
                    }
                    DropdownMenu(
                        expanded = showNakMenu,
                        onDismissRequest = { showNakMenu = false },
                        modifier = Modifier.heightIn(max = 320.dp)
                    ) {
                        Nakshatra.entries.forEach { nak ->
                            DropdownMenuItem(
                                text = { Text("${nak.number}. ${nak.displayName} (${nak.validRashis.joinToString("/") { it.sanskritName }})") },
                                onClick = {
                                    onOverrideNakshatra(nak)
                                    showNakMenu = false
                                }
                            )
                        }
                    }
                }
                Box {
                    OutlinedButton(
                        onClick = { showPadaMenu = true },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("company_pada_override_btn")
                    ) {
                        Text("Pada ${participant.manualPada}", maxLines = 1)
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select Pada")
                    }
                    DropdownMenu(
                        expanded = showPadaMenu,
                        onDismissRequest = { showPadaMenu = false }
                    ) {
                        (1..4).forEach { pNum ->
                            val r = participant.manualNakshatra.rashiForPada(pNum)
                            DropdownMenuItem(
                                text = { Text("Pada $pNum → ${r.sanskritName}") },
                                onClick = {
                                    onOverridePada(pNum)
                                    showPadaMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Derived Rashi: ${derivedCompanyRashi.displayLabel()}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (isManualOverride && namaMatch != null) {
                    OutlinedButton(
                        onClick = onResetToAuto,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("company_reset_auto_btn")
                    ) {
                        Text("Reset to Auto")
                    }
                }
            }
        }
    }
}

