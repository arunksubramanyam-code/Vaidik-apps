package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.astrology.AstrologerProfile
import com.example.astrology.MasaSystem
import com.example.astrology.PatrikaLanguage
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.GeoLocation
import com.example.parihara.*
import com.example.ui.OnePageHoroscopeFormState
import com.example.ui.components.AstrologerProfileSummaryCard
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PariharaScreen(
    state: PariharaUiState,
    astrologerProfile: AstrologerProfile,
    defaultLanguageCode: String,
    activeHoroscopeForm: OnePageHoroscopeFormState,
    ayanamsha: AyanamshaType,
    masaSystem: MasaSystem,
    language: PatrikaLanguage,
    defaultLocation: GeoLocation,
    viewModel: PariharaViewModel,
    onOpenAstrologerDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showManageDialog by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var showHourMenu by remember { mutableStateOf(false) }
    var showMinMenu by remember { mutableStateOf(false) }
    val allCategories = remember(state.repository, state.r2Items) { PariharaConstants.allCategories(state.combinedRepository) }

    LaunchedEffect(state.csvImport.toastMessage) {
        val msg = state.csvImport.toastMessage
        if (msg.isNotBlank()) {
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
            viewModel.clearCsvToast()
        }
    }

    val isHistoryTab = state.workspaceTab == "history"
    var caseStatusMenuOpen by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Persistent Workspace Header + Builder / Case History toggle
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Parihara & Prescription",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Authorized practitioner · ${state.practitionerEmail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            viewModel.clearManageFeedback()
                            showManageDialog = true
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_open_manage_button")
                    ) {
                        Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Manage")
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isHistoryTab,
                        onClick = { viewModel.setWorkspaceTab(context, "builder") },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_tab_builder")
                    ) { Text("Builder") }
                    SegmentedButton(
                        selected = isHistoryTab,
                        onClick = { viewModel.setWorkspaceTab(context, "history") },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_tab_history")
                    ) { Text("Case History") }
                }
            }
        }

        if (isHistoryTab) {
            PariharaCaseHistorySection(
                state = state,
                astrologerProfile = astrologerProfile,
                viewModel = viewModel,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

        // Prichaka Prescription Details
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val loadedCase = state.loadedCase
                    val isAmend = loadedCase != null && loadedCase.id.isNotBlank()
                    Text(
                        text = "Case & Yajamana Details",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (isAmend && loadedCase != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Editing ${loadedCase.baseCaseKey}",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Saving creates immutable snapshot ${state.previewCaseDisplayId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                OutlinedButton(
                                    onClick = viewModel::detachToFreshCase,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_detach_case_button")
                                ) {
                                    Text("Detach / Start Fresh Case")
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = state.prichakaName,
                        onValueChange = viewModel::updatePrichakaName,
                        label = { Text("Yajamana Name *") },
                        placeholder = { Text("English, Kannada, Telugu, or Devanagari") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("parihara_prichaka_name_input")
                    )
                    OutlinedTextField(
                        value = state.prucchakaName,
                        onValueChange = viewModel::updatePrucchakaName,
                        label = { Text("Prucchaka Name (optional)") },
                        placeholder = { Text("Leave blank if same as Yajamana") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("parihara_prucchaka_name_input")
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.inverseSurface
                    ) {
                        Text(
                            text = "ID Preview: ${state.previewCaseDisplayId}",
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp).testTag("parihara_case_id_preview")
                        )
                    }
                    if (!isAmend) {
                        OutlinedTextField(
                            value = state.slugOverride,
                            onValueChange = viewModel::updateSlugOverride,
                            label = { Text("Part 1 ID Override (optional, max 12 chars)") },
                            placeholder = { Text(CaseId.buildYajamanaSlug(state.prichakaName)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("parihara_slug_override_input")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        var visitFocused by remember { mutableStateOf(false) }
                        var dobFocused by remember { mutableStateOf(false) }
                        OutlinedTextField(
                            value = state.visitDateDisplay,
                            onValueChange = viewModel::updateVisitDateDisplay,
                            label = { Text("Visit Date") },
                            placeholder = { Text("25/Dec/2026") },
                            singleLine = true,
                            isError = state.visitDateError.isNotBlank(),
                            supportingText = {
                                val parsedVisit = DateParser.parseFlexibleDate(state.visitDateDisplay, rejectFuture = false)
                                when {
                                    state.visitDateError.isNotBlank() -> Text(state.visitDateError, color = MaterialTheme.colorScheme.error)
                                    parsedVisit.valid -> Text("Parsed: ${parsedVisit.display}", color = Color(0xFF166534))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { fs ->
                                    if (visitFocused && !fs.isFocused) viewModel.normalizeVisitDateOnBlur()
                                    visitFocused = fs.isFocused
                                }
                                .testTag("parihara_date_input")
                        )
                        OutlinedTextField(
                            value = state.dobDisplay,
                            onValueChange = { viewModel.updateDobDisplay(it, defaultLocation) },
                            label = { Text("Date of Birth") },
                            placeholder = { Text("25/Dec/1980") },
                            singleLine = true,
                            isError = state.dobError.isNotBlank(),
                            supportingText = {
                                when {
                                    state.dobError.isNotBlank() -> Text(state.dobError, color = MaterialTheme.colorScheme.error)
                                    state.dobIso.isNotBlank() -> Text("Parsed: ${DateParser.isoToDobReadable(state.dobIso)}", color = Color(0xFF166534))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { fs ->
                                    if (dobFocused && !fs.isFocused) viewModel.normalizeDobOnBlur()
                                    dobFocused = fs.isFocused
                                }
                                .testTag("parihara_dob_input")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = state.phoneLast4,
                            onValueChange = viewModel::updatePhoneLast4,
                            label = { Text("Phone Last 4") },
                            placeholder = { Text("e.g. 4821") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("parihara_phone4_input")
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { caseStatusMenuOpen = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("parihara_case_status_button")
                            ) {
                                Text(state.caseStatus.label, maxLines = 1)
                                Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Case status")
                            }
                            DropdownMenu(expanded = caseStatusMenuOpen, onDismissRequest = { caseStatusMenuOpen = false }) {
                                CaseStatus.entries.forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text(st.label) },
                                        onClick = {
                                            viewModel.updateCaseStatus(st)
                                            caseStatusMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = state.nakshatraRashi,
                        onValueChange = viewModel::updateNakshatraRashi,
                        label = { Text("Janma Nakshatra / Rashi (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("parihara_nakshatra_input")
                    )
                    if (isAmend) {
                        OutlinedTextField(
                            value = state.amendReason,
                            onValueChange = viewModel::updateAmendReason,
                            label = { Text("Amendment Reason") },
                            placeholder = { Text("e.g. Follow-up after 48 days japa") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("parihara_amend_reason_input")
                        )
                    }
                    AstrologerProfileSummaryCard(
                        profile = astrologerProfile,
                        includeInPdf = state.includeAstrologer,
                        onToggleInclude = viewModel::updateIncludeAstrologer,
                        onEditProfile = onOpenAstrologerDialog,
                        toggleTestTag = "parihara_include_astrologer_toggle",
                        editTestTag = "parihara_edit_astrologer_button"
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    // Optional Birth Chart Link (for One-Page Horoscope & Ashtakavarga)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Optional Birth Chart Link (Horoscope & Ashtakavarga)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = {
                                    viewModel.loadFromActiveHoroscope(
                                        form = activeHoroscopeForm,
                                        ayanamsha = ayanamsha,
                                        masaSystem = masaSystem,
                                        language = language
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("parihara_load_horoscope_button")
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Load from Active Horoscope")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                var birthFocused by remember { mutableStateOf(false) }
                                OutlinedTextField(
                                    value = state.birthDateDisplay.ifEmpty { if (state.birthDateIso.isNotBlank()) DateParser.isoToDobDisplay(state.birthDateIso) else "" },
                                    onValueChange = { viewModel.updateBirthDateDisplay(it, defaultLocation) },
                                    label = { Text("Birth Date") },
                                    placeholder = { Text("25dec80") },
                                    singleLine = true,
                                    isError = state.birthDateError.isNotBlank(),
                                    supportingText = {
                                        when {
                                            state.birthDateError.isNotBlank() -> Text(state.birthDateError, color = MaterialTheme.colorScheme.error)
                                            state.birthDateIso.isNotBlank() -> Text("Parsed: ${DateParser.isoToDobReadable(state.birthDateIso)}", color = Color(0xFF166534))
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .onFocusChanged { fs ->
                                            if (birthFocused && !fs.isFocused) viewModel.normalizeBirthDateOnBlur(defaultLocation)
                                            birthFocused = fs.isFocused
                                        }
                                        .testTag("parihara_birth_date_input")
                                )
                                Box(modifier = Modifier.weight(0.75f)) {
                                    OutlinedButton(
                                        onClick = { showHourMenu = true },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("parihara_birth_hour_button")
                                    ) {
                                        Text("%02d hr".format(Locale.US, state.birthHour), maxLines = 1)
                                    }
                                    DropdownMenu(
                                        expanded = showHourMenu,
                                        onDismissRequest = { showHourMenu = false },
                                        modifier = Modifier.heightIn(max = 260.dp)
                                    ) {
                                        (0..23).forEach { h ->
                                            DropdownMenuItem(
                                                text = { Text("%02d".format(Locale.US, h)) },
                                                onClick = {
                                                    viewModel.updateBirthTime(h, state.birthMinute)
                                                    showHourMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                                Box(modifier = Modifier.weight(0.75f)) {
                                    OutlinedButton(
                                        onClick = { showMinMenu = true },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("parihara_birth_minute_button")
                                    ) {
                                        Text("%02d min".format(Locale.US, state.birthMinute), maxLines = 1)
                                    }
                                    DropdownMenu(
                                        expanded = showMinMenu,
                                        onDismissRequest = { showMinMenu = false },
                                        modifier = Modifier.heightIn(max = 260.dp)
                                    ) {
                                        (0..59).forEach { m ->
                                            DropdownMenuItem(
                                                text = { Text("%02d".format(Locale.US, m)) },
                                                onClick = {
                                                    viewModel.updateBirthTime(state.birthHour, m)
                                                    showMinMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { showLocationPicker = true },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("parihara_birth_location_button")
                                ) {
                                    Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = state.birthPlace?.name ?: "Select Birth Location (default: ${defaultLocation.name})",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                DropdownMenu(
                                    expanded = showLocationPicker,
                                    onDismissRequest = { showLocationPicker = false },
                                    modifier = Modifier.heightIn(max = 280.dp)
                                ) {
                                    GeoLocation.PRESETS.forEach { loc ->
                                        DropdownMenuItem(
                                            text = { Text("${loc.name} (${"%.2f".format(Locale.US, loc.latitude)}, ${"%.2f".format(Locale.US, loc.longitude)})") },
                                            onClick = {
                                                viewModel.updateBirthPlace(loc)
                                                showLocationPicker = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Instant Search & Insert
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Search & Insert Remedies",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${state.filteredRepository.size} of ${state.combinedRepository.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(4.dp))
                            TextButton(
                                onClick = { viewModel.loadRepository(context) },
                                enabled = !state.isLoadingRepo && !state.isLoadingR2,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_builder_refresh_button")
                            ) {
                                Text(if (state.isLoadingRepo || state.isLoadingR2) "Loading…" else "Refresh")
                            }
                        }
                    }
                    // Compact Type Filter Pills with live counts (All | Text | PDF)
                    val counts = state.typeCounts
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ALL" to "All (${counts.all})",
                            "text" to "Text (${counts.text})",
                            "pdf" to "PDF (${counts.pdf})"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = state.typeFilter == key,
                                onClick = { viewModel.updateTypeFilter(key) },
                                label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_type_filter_${key.lowercase(Locale.ROOT)}")
                            )
                        }
                    }
                    // Dedicated Cloudflare R2 PDF Library Strip (keeps PDFs separate from Firestore text remedies)
                    var r2PanelOpen by remember { mutableStateOf(false) }
                    val showR2Panel = r2PanelOpen || state.r2Error.isNotBlank() ||
                        (state.typeFilter.equals("pdf", ignoreCase = true) && state.r2WorkerUrl.isBlank())
                    val r2StatusLabel = when {
                        state.isLoadingR2 -> "Syncing R2 PDFs…"
                        state.r2WorkerUrl.isNotBlank() -> "R2 Library: ${state.r2Items.size} live PDF(s)"
                        else -> "R2 Library: Not connected"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = r2StatusLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (state.r2WorkerUrl.isNotBlank()) {
                                        TextButton(
                                            onClick = { viewModel.loadR2Library(context) },
                                            enabled = !state.isLoadingR2,
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_r2_sync_button")
                                        ) { Text(if (state.isLoadingR2) "Syncing…" else "Sync R2") }
                                    }
                                    TextButton(
                                        onClick = { r2PanelOpen = !r2PanelOpen },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_r2_toggle_button")
                                    ) {
                                        Text(
                                            when {
                                                showR2Panel -> "Hide"
                                                state.r2WorkerUrl.isNotBlank() -> "Settings"
                                                else -> "Connect R2"
                                            }
                                        )
                                    }
                                }
                            }
                            if (state.r2Error.isNotBlank()) {
                                Text(
                                    text = "R2 PDF Library error: ${state.r2Error}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (showR2Panel) {
                                var workerInput by remember(state.r2WorkerUrl) { mutableStateOf(state.r2WorkerUrl) }
                                Text(
                                    text = "Paste your read-only Cloudflare Worker URL (cloudflare/r2-pdf-worker/worker.js) to auto-list PDFs straight from R2.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = workerInput,
                                        onValueChange = { workerInput = it },
                                        placeholder = { Text("https://arunodaya-r2-pdf-library.workers.dev") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("parihara_r2_worker_url_input")
                                    )
                                    Button(
                                        onClick = {
                                            viewModel.updateR2WorkerUrl(context, workerInput)
                                            if (workerInput.isNotBlank()) r2PanelOpen = false
                                        },
                                        enabled = !state.isLoadingR2,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_r2_worker_url_save")
                                    ) { Text("Sync") }
                                }
                            }
                        }
                    }

                    if (state.unresolvedBarePdfCount > 0) {
                        var r2Input by remember(state.r2BaseUrl) { mutableStateOf(state.r2BaseUrl) }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${state.unresolvedBarePdfCount} PDF document(s) store a relative R2 key. Enter your Cloudflare R2 public URL to resolve them:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = r2Input,
                                        onValueChange = { r2Input = it },
                                        placeholder = { Text("https://pub-xxxx.r2.dev") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("parihara_r2_base_url_input")
                                    )
                                    Button(
                                        onClick = { viewModel.updateR2BaseUrl(context, r2Input) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_r2_base_url_apply")
                                    ) { Text("Apply") }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        placeholder = { Text("Search title, category, or tags...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("parihara_search_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (listOf("ALL") + allCategories).forEach { cat ->
                            FilterChip(
                                selected = state.categoryFilter == cat,
                                onClick = { viewModel.updateCategoryFilter(cat) },
                                label = { Text(if (cat == "ALL") "All" else cat) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    if (state.isLoadingRepo) {
                        Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (state.repoError.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Could not load documents from Firestore (${PariharaConstants.COLLECTION_REPOSITORY}): ${state.repoError}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                OutlinedButton(
                                    onClick = { viewModel.loadRepository(context) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_builder_retry_button")
                                ) { Text("Retry") }
                            }
                        }
                    } else if (state.filteredRepository.isEmpty()) {
                        val emptyMsg = if (state.typeFilter.equals("pdf", ignoreCase = true) && state.repoLoadedOnce && state.typeCounts.pdf == 0) {
                            "0 PDF entries loaded yet (${state.repository.size} doc(s) in ${PariharaConstants.COLLECTION_REPOSITORY}). Connect your R2 PDF Library above to auto-load PDFs directly from Cloudflare R2."
                        } else {
                            "No matching remedies found. Try another search or tap \"Add / Manage Parihara\"."
                        }
                        Text(
                            text = emptyMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Filtered search results
        if ((!state.isLoadingRepo || state.filteredRepository.isNotEmpty()) && state.filteredRepository.isNotEmpty()) {
            items(state.filteredRepository, key = { "repo_${it.id}" }) { item ->
                val itemIsPdf = PariharaHelpers.isPdfRemedy(item)
                val isFromR2 = item.source == "r2"
                val resolvedPdfUrl = if (itemIsPdf) PariharaHelpers.getPdfUrl(item, state.r2BaseUrl) else ""
                val hasSafeUrl = itemIsPdf && PariharaHelpers.isSafePdfUrl(resolvedPdfUrl)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (itemIsPdf) 1.5.dp else 1.dp,
                        if (itemIsPdf) Color(0xFF991B1B) else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (itemIsPdf) Color(0xFF991B1B) else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (itemIsPdf) "PDF" else "TEXT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (itemIsPdf) Color(0xFFFFF8EC) else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (isFromR2) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "R2",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (itemIsPdf && !hasSafeUrl) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "Needs R2 URL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${item.category} · ${PariharaConstants.languageShortLabel(item.language)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            item.tags.take(4).forEach { tag ->
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        if (itemIsPdf && !hasSafeUrl && item.rawPdfKey.isNotBlank()) {
                            Text(
                                text = "R2 key: ${item.rawPdfKey}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!itemIsPdf && item.textContent.isNotBlank()) {
                            val convertedSnippet = remember(item.textContent, item.language, language.code) {
                                ScriptConverter.convertPariharaText(item.textContent, item.language, language.code)
                            }
                            Text(
                                text = convertedSnippet.take(140) + if (convertedSnippet.length > 140) "…" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasSafeUrl) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(resolvedPdfUrl)))
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Open PDF") }
                                Spacer(Modifier.width(8.dp))
                            }
                            Button(
                                onClick = { viewModel.insertItem(item) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(if (itemIsPdf) "Add" else "Insert") }
                        }
                    }
                }
            }
        }

        // Prescribed Text Remedies header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Prescribed Text Remedies (${state.prescribedTextItems.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { viewModel.addCustomTextItem(defaultLanguageCode) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_add_custom_button")
                ) { Text("+ Custom") }
            }
        }

        if (state.prescribedTextItems.isEmpty()) {
            item {
                Text(
                    text = "Tap Insert on any Text remedy above to customize counts, days, or notes here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            itemsIndexed(state.prescribedTextItems, key = { _, it -> it.uid }) { idx, rxItem ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = rxItem.title,
                                onValueChange = { viewModel.updateTextItem(rxItem.copy(title = it)) },
                                label = { Text("Remedy Title") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.moveTextItem(idx, -1) },
                                enabled = idx > 0
                            ) { Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up") }
                            IconButton(
                                onClick = { viewModel.moveTextItem(idx, 1) },
                                enabled = idx < state.prescribedTextItems.lastIndex
                            ) { Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down") }
                            IconButton(onClick = { viewModel.removeTextItem(rxItem.uid) }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove remedy", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = rxItem.repetitions,
                                onValueChange = { viewModel.updateTextItem(rxItem.copy(repetitions = it)) },
                                label = { Text("Repetitions") },
                                placeholder = { Text("e.g. 108 times") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = rxItem.durationDays,
                                onValueChange = { viewModel.updateTextItem(rxItem.copy(durationDays = it)) },
                                label = { Text("Duration / Days") },
                                placeholder = { Text("e.g. 48 days") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val displayedText = rxItem.resolvedText(language.code)
                        val isCustomEdit = rxItem.customContent != null
                        val convBadge = rxItem.conversionBadge(language.code)
                        val canReset = rxItem.rawSourceContent.isNotBlank()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (convBadge.isNotBlank()) {
                                    Text(
                                        text = convBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else if (isCustomEdit && canReset) {
                                    Text(
                                        text = "Custom edit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val masterMatch = rxItem.sourceId?.let { sid ->
                                state.repository.firstOrNull { it.id == sid && it.type == PariharaType.TEXT }
                            }
                            val showRefreshMaster = masterMatch != null && (
                                state.loadedCase != null || masterMatch.textContent != rxItem.rawSourceContent
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (showRefreshMaster) {
                                    TextButton(
                                        onClick = { viewModel.refreshTextItemFromMaster(rxItem.uid) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("parihara_refresh_master_${idx}")
                                    ) {
                                        Text("Refresh master", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                if (isCustomEdit && canReset) {
                                    TextButton(
                                        onClick = { viewModel.resetTextItemToAppLanguage(rxItem.uid) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("parihara_reset_lang_${idx}")
                                    ) {
                                        Text("Reset to app language", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = displayedText,
                            onValueChange = {
                                viewModel.updateTextItem(rxItem.copy(customContent = it, textContent = it))
                            },
                            label = { Text("Remedy Instructions") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("parihara_rx_text_${idx}")
                        )
                        OutlinedTextField(
                            value = rxItem.notes,
                            onValueChange = { viewModel.updateTextItem(rxItem.copy(notes = it)) },
                            label = { Text("Custom Note (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // General Guidance
        item {
            OutlinedTextField(
                value = state.generalNotes,
                onValueChange = viewModel::updateGeneralNotes,
                label = { Text("General Guidance / Closing Note (optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Attached PDFs section
        item {
            Text(
                text = "Attached Parihara PDFs (${state.attachedPdfItems.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (state.attachedPdfItems.isEmpty()) {
            item {
                Text(
                    text = "Tap Insert on any PDF remedy above to merge its pages into the unified A4 export.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            itemsIndexed(state.attachedPdfItems, key = { _, it -> it.uid }) { idx, pdf ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${idx + 1}. ${pdf.title}", fontWeight = FontWeight.Bold)
                            Text(
                                "${pdf.category} · ${PariharaConstants.languageShortLabel(pdf.language)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.movePdfItem(idx, -1) },
                                enabled = idx > 0
                            ) { Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move PDF up") }
                            IconButton(
                                onClick = { viewModel.movePdfItem(idx, 1) },
                                enabled = idx < state.attachedPdfItems.lastIndex
                            ) { Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move PDF down") }
                            IconButton(
                                onClick = {
                                    if (PariharaHelpers.isSafePdfUrl(pdf.pdfUrl)) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pdf.pdfUrl)))
                                        }
                                    }
                                }
                            ) { Icon(Icons.Outlined.OpenInNew, contentDescription = "Preview ${pdf.title}") }
                            IconButton(onClick = { viewModel.removePdfItem(pdf.uid) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove ${pdf.title}", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Export Bar
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Inclusion toggles right above Generate Prescription PDF
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = state.includeHoroscope && state.hasBirthDetails,
                                    onCheckedChange = viewModel::updateIncludeHoroscope,
                                    enabled = state.hasBirthDetails,
                                    modifier = Modifier.testTag("parihara_include_horoscope_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Include Single-Page Horoscope", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (state.hasBirthDetails) {
                                            "Ready: ${DateParser.isoToDobReadable(state.birthDateIso)} · %02d:%02d · ${state.birthPlace?.name.orEmpty()}".format(Locale.US, state.birthHour, state.birthMinute)
                                        } else {
                                            "Enter Birth Date, Time, and Place above (or load active horoscope) to enable."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = state.includeAshtakavarga && state.hasBirthDetails,
                                    onCheckedChange = viewModel::updateIncludeAshtakavarga,
                                    enabled = state.hasBirthDetails,
                                    modifier = Modifier.testTag("parihara_include_ashtakavarga_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Include Ashtakavarga (SAV & BAV)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (state.hasBirthDetails) {
                                            "A4 page highlighting high (≥ 30) & low (< 25) houses + 7-planet BAV table."
                                        } else {
                                            "Enter Birth Date, Time, and Place above (or load active horoscope) to enable."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = state.saveOnPdfExport,
                                    onCheckedChange = viewModel::updateSaveOnPdfExport,
                                    modifier = Modifier.testTag("parihara_save_case_on_pdf_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Save to Case Log on PDF export", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Saves an immutable revision snapshot when Yajamana Name is entered.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val orderParts = buildList {
                                add("Prescribed Parihara")
                                if (state.includeHoroscope && state.hasBirthDetails) add("Horoscope")
                                if (state.includeAshtakavarga && state.hasBirthDetails) add("Ashtakavarga")
                                if (state.attachedPdfItems.isNotEmpty()) {
                                    add("Attached PDF${if (state.attachedPdfItems.size > 1) "s" else ""} (${state.attachedPdfItems.size})")
                                }
                            }.mapIndexed { idx, label -> "${idx + 1}. $label" }
                            Text(
                                text = "PDF Order: ${orderParts.joinToString(" → ")}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 12.dp, bottom = 4.dp).testTag("parihara_pdf_order_label")
                            )
                        }
                    }

                    if (state.statusMessage.isNotBlank()) {
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.statusIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Exports as ${state.exportFilename}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::openWhatsAppPreview,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("parihara_whatsapp_preview_button")
                        ) {
                            Text("WhatsApp", maxLines = 1)
                        }
                        Button(
                            onClick = { viewModel.saveCase(context, language.code) },
                            enabled = !state.isSavingCase,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("parihara_save_case_button")
                        ) {
                            Text(
                                if (state.isSavingCase) "Saving…" else if (state.loadedCase != null) "Save Amend" else "Save Case",
                                maxLines = 1
                            )
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.generateAndSharePdf(
                                context = context,
                                astrologerProfile = astrologerProfile,
                                ayanamsha = ayanamsha,
                                masaSystem = masaSystem,
                                language = language
                            )
                        },
                        enabled = !state.isGeneratingPdf,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("parihara_generate_pdf_button")
                    ) {
                        if (state.isGeneratingPdf) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Generating PDF…")
                        } else {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Prescription PDF")
                        }
                    }
                }
            }
        }
            }
        }
    }

    if (showManageDialog) {
        PariharaManageDialog(
            state = state,
            onDismiss = { showManageDialog = false },
            onSave = { entry, onSaved -> viewModel.saveRepositoryEntry(context, entry, onSaved) },
            onDelete = { id -> viewModel.deleteRepositoryEntry(context, id) },
            onRefresh = { viewModel.loadRepository(context) },
            onClearFeedback = viewModel::clearManageFeedback,
            onImportCsvUri = { uri -> viewModel.openCsvFromUri(context, uri) }
        )
    }

    if (state.csvImport.isPreviewOpen) {
        PariharaCsvPreviewDialog(
            csv = state.csvImport,
            repository = state.repository,
            onDismiss = viewModel::dismissCsvPreview,
            onCategoryMapChange = viewModel::updateCsvCategoryMapping,
            onMergeToggle = viewModel::updateCsvMergeExisting,
            onToggleShowAll = viewModel::toggleCsvShowAllRows,
            onCommitImport = { viewModel.commitCsvImport(context) }
        )
    }

    if (state.isWaPreviewOpen) {
        CaseWhatsAppPreviewDialog(
            messageText = state.waPreviewText,
            onDismiss = viewModel::dismissWhatsAppPreview
        )
    }
}
