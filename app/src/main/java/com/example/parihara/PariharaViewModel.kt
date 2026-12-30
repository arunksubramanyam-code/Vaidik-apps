package com.example.parihara

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.astrology.AstrologerProfile
import com.example.astrology.ChildGender
import com.example.astrology.JanmaPatrikaEngine
import com.example.astrology.MasaSystem
import com.example.astrology.PatrikaLanguage
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import com.example.ui.OnePageHoroscopeFormState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CsvImportUiState(
    val isPreviewOpen: Boolean = false,
    val fileName: String = "",
    val isParsing: Boolean = false,
    val error: String = "",
    val parseErrors: List<String> = emptyList(),
    val preview: CsvPreviewData? = null,
    val categoryMap: Map<String, String> = emptyMap(),
    val mergeExisting: Boolean = true,
    val showAllRows: Boolean = false,
    val isImporting: Boolean = false,
    val progressText: String = "",
    val toastMessage: String = ""
)

data class PariharaUiState(
    val isAuthorized: Boolean = false,
    val isAuthBusy: Boolean = false,
    val practitionerEmail: String = "",
    val authMessage: String = "",
    val authMessageIsError: Boolean = false,
    val isLoadingRepo: Boolean = false,
    val repoError: String = "",
    val repository: List<PariharaItem> = emptyList(),
    val searchQuery: String = "",
    val categoryFilter: String = "ALL",
    // Prescription Builder
    val prichakaName: String = "",
    val nakshatraRashi: String = "",
    val consultationDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val includeAstrologer: Boolean = true,
    val generalNotes: String = "",
    val prescribedTextItems: List<PrescribedTextItem> = emptyList(),
    val attachedPdfItems: List<AttachedPdfItem> = emptyList(),
    // Optional Birth Chart Link for One-Page Horoscope & Ashtakavarga
    val birthDateIso: String = "",
    val birthHour: Int = 6,
    val birthMinute: Int = 30,
    val birthPlace: GeoLocation? = null,
    val fatherName: String = "",
    val motherName: String = "",
    val gotra: String = "",
    val gender: ChildGender = ChildGender.UNSPECIFIED,
    val useParchment: Boolean = true,
    val includeHoroscope: Boolean = false,
    val includeAshtakavarga: Boolean = false,
    // Manage Drawer / Dialog
    val isSavingEntry: Boolean = false,
    val manageError: String = "",
    val manageSuccess: String = "",
    // Export
    val isGeneratingPdf: Boolean = false,
    val statusMessage: String = "",
    val statusIsError: Boolean = false,
    // Bulk CSV Import
    val csvImport: CsvImportUiState = CsvImportUiState()
) {
    val hasBirthDetails: Boolean
        get() = birthDateIso.isNotBlank() && birthPlace != null

    val filteredRepository: List<PariharaItem>
        get() = PariharaHelpers.filterRepository(repository, searchQuery, categoryFilter)

    val exportFilename: String
        get() = PariharaHelpers.sanitizeFilename(prichakaName)
}

class PariharaViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PariharaUiState())
    val uiState: StateFlow<PariharaUiState> = _uiState.asStateFlow()

    fun restoreSessionIfPresent(context: Context) {
        viewModelScope.launch {
            val result = PariharaFirebase.restoreAuthorizedSession(context) ?: return@launch
            when (result) {
                is PractitionerAuthResult.Authorized -> {
                    _uiState.update {
                        it.copy(
                            isAuthorized = true,
                            practitionerEmail = result.email,
                            authMessage = "",
                            authMessageIsError = false
                        )
                    }
                    loadRepository(context)
                }
                is PractitionerAuthResult.Denied -> {
                    _uiState.update {
                        it.copy(
                            isAuthorized = false,
                            practitionerEmail = "",
                            repository = emptyList(),
                            authMessage = result.message,
                            authMessageIsError = true
                        )
                    }
                }
                else -> Unit
            }
        }
    }

    fun signIn(activity: Activity, onAuthorized: () -> Unit = {}) {
        if (_uiState.value.isAuthBusy) return
        _uiState.update {
            it.copy(
                isAuthBusy = true,
                authMessage = "Signing in with Google...",
                authMessageIsError = false
            )
        }
        viewModelScope.launch {
            when (val res = PariharaFirebase.signInPractitioner(activity)) {
                is PractitionerAuthResult.Authorized -> {
                    _uiState.update {
                        it.copy(
                            isAuthorized = true,
                            isAuthBusy = false,
                            practitionerEmail = res.email,
                            authMessage = "Practitioner access unlocked.",
                            authMessageIsError = false
                        )
                    }
                    loadRepository(activity)
                    onAuthorized()
                }
                is PractitionerAuthResult.Denied -> {
                    _uiState.update {
                        it.copy(
                            isAuthorized = false,
                            isAuthBusy = false,
                            practitionerEmail = "",
                            repository = emptyList(),
                            authMessage = res.message,
                            authMessageIsError = true
                        )
                    }
                }
                PractitionerAuthResult.Cancelled -> {
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            authMessage = "Sign-in cancelled.",
                            authMessageIsError = false
                        )
                    }
                }
                is PractitionerAuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthorized = false,
                            isAuthBusy = false,
                            authMessage = res.message,
                            authMessageIsError = true
                        )
                    }
                }
            }
        }
    }

    fun signOut(context: Context, onSignedOut: () -> Unit = {}) {
        PariharaFirebase.signOut(context)
        _uiState.update {
            it.copy(
                isAuthorized = false,
                isAuthBusy = false,
                practitionerEmail = "",
                repository = emptyList(),
                authMessage = "Signed out.",
                authMessageIsError = false
            )
        }
        onSignedOut()
    }

    fun loadRepository(context: Context) {
        if (!_uiState.value.isAuthorized) return
        _uiState.update { it.copy(isLoadingRepo = true, repoError = "") }
        viewModelScope.launch {
            runCatching { PariharaFirebase.loadRepository(context) }
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoadingRepo = false, repository = list, repoError = "") }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingRepo = false,
                            repoError = err.message ?: "Unable to load Parihara repository."
                        )
                    }
                }
        }
    }

    fun clearManageFeedback() {
        _uiState.update { it.copy(manageError = "", manageSuccess = "") }
    }

    fun saveRepositoryEntry(context: Context, item: PariharaItem, onSuccess: () -> Unit = {}) {
        val email = _uiState.value.practitionerEmail
        if (!_uiState.value.isAuthorized || email.isBlank() || _uiState.value.isSavingEntry) return
        _uiState.update { it.copy(isSavingEntry = true, manageError = "", manageSuccess = "") }
        viewModelScope.launch {
            runCatching { PariharaFirebase.saveEntry(context, item, email) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSavingEntry = false,
                            manageSuccess = if (item.id.isBlank()) "Parihara added to repository." else "Parihara updated."
                        )
                    }
                    loadRepository(context)
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSavingEntry = false,
                            manageError = err.message ?: "Failed to save Parihara."
                        )
                    }
                }
        }
    }

    fun deleteRepositoryEntry(context: Context, docId: String) {
        if (!_uiState.value.isAuthorized || docId.isBlank()) return
        _uiState.update { it.copy(manageError = "", manageSuccess = "") }
        viewModelScope.launch {
            runCatching { PariharaFirebase.deleteEntry(context, docId) }
                .onSuccess {
                    _uiState.update { it.copy(manageSuccess = "Parihara deleted.") }
                    loadRepository(context)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(manageError = err.message ?: "Failed to delete Parihara.") }
                }
        }
    }

    // --- Bulk CSV Import ---

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: (uri.lastPathSegment ?: "remedies.csv")
    }

    fun openCsvFromUri(context: Context, uri: Uri) {
        if (!_uiState.value.isAuthorized) return
        val fileName = resolveDisplayName(context, uri)
        val knownCategories = PariharaConstants.allCategories(_uiState.value.repository)
        _uiState.update {
            it.copy(
                csvImport = CsvImportUiState(
                    isPreviewOpen = true,
                    fileName = fileName,
                    isParsing = true
                )
            )
        }
        viewModelScope.launch {
            try {
                val rawText = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalStateException("Could not open the selected CSV file.")
                }
                val parsed = withContext(Dispatchers.Default) { PariharaCsv.parseCsv(rawText) }
                val missingCols = listOf("title", "content").filter { it !in parsed.fields }
                if (missingCols.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            csvImport = it.csvImport.copy(
                                isParsing = false,
                                parseErrors = parsed.parseErrors,
                                error = "Missing required column(s): ${missingCols.joinToString(", ")}. Expected: id,title,category,language,type,tags,content"
                            )
                        )
                    }
                    return@launch
                }
                if (parsed.rows.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            csvImport = it.csvImport.copy(
                                isParsing = false,
                                parseErrors = parsed.parseErrors,
                                error = "No remedy rows found in this CSV file."
                            )
                        )
                    }
                    return@launch
                }
                val preview = withContext(Dispatchers.Default) {
                    PariharaCsv.validateAndBuildPreview(parsed.rows, knownCategories)
                }
                val defaultMap = preview.unmappedCategories.associateWith { PariharaCsv.KEEP_CATEGORY_TOKEN }
                _uiState.update {
                    it.copy(
                        csvImport = it.csvImport.copy(
                            isParsing = false,
                            parseErrors = parsed.parseErrors,
                            preview = preview,
                            categoryMap = defaultMap,
                            error = ""
                        )
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        csvImport = it.csvImport.copy(
                            isParsing = false,
                            error = t.message ?: "Unable to read CSV file."
                        )
                    )
                }
            }
        }
    }

    fun updateCsvCategoryMapping(rawCategory: String, choice: String) {
        _uiState.update { s ->
            s.copy(
                csvImport = s.csvImport.copy(
                    categoryMap = s.csvImport.categoryMap + (rawCategory to choice)
                )
            )
        }
    }

    fun updateCsvMergeExisting(enabled: Boolean) {
        _uiState.update { it.copy(csvImport = it.csvImport.copy(mergeExisting = enabled)) }
    }

    fun toggleCsvShowAllRows() {
        _uiState.update { it.copy(csvImport = it.csvImport.copy(showAllRows = !it.csvImport.showAllRows)) }
    }

    fun dismissCsvPreview() {
        if (_uiState.value.csvImport.isImporting) return
        _uiState.update { it.copy(csvImport = it.csvImport.copy(isPreviewOpen = false)) }
    }

    fun clearCsvToast() {
        _uiState.update { it.copy(csvImport = it.csvImport.copy(toastMessage = "")) }
    }

    fun commitCsvImport(context: Context) {
        val s = _uiState.value
        val csv = s.csvImport
        val preview = csv.preview ?: return
        if (!s.isAuthorized || s.practitionerEmail.isBlank() || csv.isImporting) return

        val existingIds = s.repository.map { it.id }.toSet()
        val targets = mutableListOf<Pair<CsvPreviewRow, Boolean>>()
        var skippedCount = 0
        for (row in preview.rows) {
            if (!row.isValid) {
                skippedCount += 1
                continue
            }
            val isExisting = row.id.isNotEmpty() && row.id in existingIds
            if (isExisting && !csv.mergeExisting) {
                skippedCount += 1
                continue
            }
            targets.add(row to isExisting)
        }
        if (targets.isEmpty()) {
            _uiState.update {
                it.copy(csvImport = it.csvImport.copy(error = "No valid remedies are ready to import."))
            }
            return
        }

        val totalBatches = (targets.size + PariharaCsv.BATCH_LIMIT - 1) / PariharaCsv.BATCH_LIMIT
        _uiState.update {
            it.copy(
                csvImport = it.csvImport.copy(
                    isImporting = true,
                    error = "",
                    progressText = "Preparing ${targets.size} remedies ($totalBatches batch${if (totalBatches > 1) "es" else ""})…"
                )
            )
        }

        viewModelScope.launch {
            val result = PariharaFirebase.batchImportEntries(
                context = context,
                targets = targets,
                categoryMap = csv.categoryMap,
                mergeExisting = csv.mergeExisting,
                practitionerEmail = s.practitionerEmail,
                onProgress = { batchIdx, total, done ->
                    _uiState.update {
                        it.copy(
                            csvImport = it.csvImport.copy(
                                progressText = "Importing batch $batchIdx of $total ($done/${targets.size})…"
                            )
                        )
                    }
                }
            )

            loadRepository(context)
            if (result.failedBatches > 0) {
                _uiState.update {
                    it.copy(
                        csvImport = it.csvImport.copy(
                            isImporting = false,
                            progressText = "",
                            error = "Imported/Updated ${result.importedCount} remedies, but ${result.failedBatches} batch(es) failed: ${result.lastError}",
                            toastMessage = "Imported/Updated ${result.importedCount}, Skipped $skippedCount (${result.failedBatches} batch error)"
                        )
                    )
                }
            } else {
                val summary = "Imported/Updated ${result.importedCount}, Skipped $skippedCount"
                _uiState.update {
                    it.copy(
                        manageSuccess = summary,
                        csvImport = CsvImportUiState(toastMessage = summary)
                    )
                }
            }
        }
    }

    // --- Prescription Builder ---

    fun updateSearchQuery(q: String) { _uiState.update { it.copy(searchQuery = q) } }
    fun updateCategoryFilter(cat: String) { _uiState.update { it.copy(categoryFilter = cat) } }
    fun updatePrichakaName(v: String) { _uiState.update { it.copy(prichakaName = v) } }
    fun updateNakshatraRashi(v: String) { _uiState.update { it.copy(nakshatraRashi = v) } }
    fun updateConsultationDate(v: String) { _uiState.update { it.copy(consultationDate = v) } }
    fun updateIncludeAstrologer(v: Boolean) { _uiState.update { it.copy(includeAstrologer = v) } }
    fun updateGeneralNotes(v: String) { _uiState.update { it.copy(generalNotes = v) } }
    fun updateIncludeHoroscope(v: Boolean) { _uiState.update { it.copy(includeHoroscope = v) } }
    fun updateIncludeAshtakavarga(v: Boolean) { _uiState.update { it.copy(includeAshtakavarga = v) } }

    fun updateBirthDateIso(iso: String, defaultLocation: GeoLocation) {
        _uiState.update { s ->
            val loc = s.birthPlace ?: defaultLocation
            val autoHp = iso.isNotBlank()
            s.copy(
                birthDateIso = iso,
                birthPlace = if (iso.isNotBlank()) loc else s.birthPlace,
                includeHoroscope = if (autoHp) true else s.includeHoroscope
            )
        }
    }

    fun updateBirthTime(hour: Int, minute: Int) {
        _uiState.update { it.copy(birthHour = hour.coerceIn(0, 23), birthMinute = minute.coerceIn(0, 59)) }
    }

    fun updateBirthPlace(location: GeoLocation) {
        _uiState.update { s ->
            s.copy(
                birthPlace = location,
                includeHoroscope = if (s.birthDateIso.isNotBlank()) true else s.includeHoroscope
            )
        }
    }

    fun loadFromActiveHoroscope(
        form: OnePageHoroscopeFormState,
        ayanamsha: AyanamshaType,
        masaSystem: MasaSystem,
        language: PatrikaLanguage
    ) {
        val dateIso = String.format(Locale.US, "%04d-%02d-%02d", form.birthDate.year, form.birthDate.month, form.birthDate.day)
        val nakSummary = runCatching {
            val d = JanmaPatrikaEngine.generate(
                name = form.name,
                fatherName = form.fatherName,
                motherName = form.motherName,
                gender = form.gender,
                birthDate = form.birthDate,
                birthHour = form.birthHour,
                birthMinute = form.birthMinute,
                birthPlace = form.birthPlace,
                ayanamsha = ayanamsha,
                masaSystem = masaSystem,
                gotra = form.gotra
            )
            "${d.janmaNakshatraKn} (P${d.janmaPada}) / ${d.janmaRashiKn}"
        }.getOrDefault("")

        _uiState.update { s ->
            s.copy(
                prichakaName = if (form.name.isNotBlank()) form.name.trim() else s.prichakaName,
                nakshatraRashi = if (nakSummary.isNotBlank()) nakSummary else s.nakshatraRashi,
                birthDateIso = dateIso,
                birthHour = form.birthHour.coerceIn(0, 23),
                birthMinute = form.birthMinute.coerceIn(0, 59),
                birthPlace = form.birthPlace,
                fatherName = form.fatherName,
                motherName = form.motherName,
                gotra = form.gotra,
                gender = form.gender,
                useParchment = form.useParchment,
                includeHoroscope = true,
                statusMessage = "Loaded birth chart (${dateIso} · %02d:%02d · ${form.birthPlace.name}). One-Page Horoscope enabled."
                    .format(Locale.US, form.birthHour, form.birthMinute),
                statusIsError = false
            )
        }
    }

    private fun parseCivilDate(iso: String): CivilDate? {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 1900..2150 || m !in 1..12 || d !in 1..31) return null
        return runCatching { CivilDate(y, m, d) }.getOrNull()
    }

    fun insertItem(item: PariharaItem) {
        if (item.type == PariharaType.PDF) {
            if (!PariharaHelpers.isSafePdfUrl(item.pdfUrl)) {
                _uiState.update {
                    it.copy(
                        statusMessage = "Skipped \"${item.title}\" because its link is not a valid public HTTPS URL.",
                        statusIsError = true
                    )
                }
                return
            }
            val already = _uiState.value.attachedPdfItems.any { it.sourceId == item.id && item.id.isNotBlank() }
            if (already) {
                _uiState.update { it.copy(statusMessage = "\"${item.title}\" is already attached.", statusIsError = false) }
                return
            }
            _uiState.update {
                it.copy(
                    attachedPdfItems = it.attachedPdfItems + AttachedPdfItem(
                        sourceId = item.id,
                        title = item.title,
                        category = item.category,
                        language = item.language,
                        pdfUrl = item.pdfUrl
                    ),
                    statusMessage = "Attached PDF: ${item.title}",
                    statusIsError = false
                )
            }
        } else {
            val srcScript = item.language.ifBlank { ScriptConverter.detectSourceScript(item.textContent) ?: "en" }
            _uiState.update {
                it.copy(
                    prescribedTextItems = it.prescribedTextItems + PrescribedTextItem(
                        sourceId = item.id,
                        title = item.title,
                        category = item.category,
                        language = item.language,
                        textContent = item.textContent,
                        sourceContent = item.textContent,
                        sourceScript = srcScript,
                        customContent = null
                    ),
                    statusMessage = "Inserted text remedy: ${item.title}",
                    statusIsError = false
                )
            }
        }
    }

    fun addCustomTextItem(defaultLanguage: String) {
        _uiState.update {
            it.copy(
                prescribedTextItems = it.prescribedTextItems + PrescribedTextItem(
                    title = "Custom Parihara",
                    category = "General",
                    language = defaultLanguage,
                    sourceScript = defaultLanguage,
                    sourceContent = "",
                    customContent = ""
                )
            )
        }
    }

    fun updateTextItem(updated: PrescribedTextItem) {
        _uiState.update { s ->
            s.copy(prescribedTextItems = s.prescribedTextItems.map { if (it.uid == updated.uid) updated else it })
        }
    }

    fun resetTextItemToAppLanguage(uid: String) {
        _uiState.update { s ->
            s.copy(
                prescribedTextItems = s.prescribedTextItems.map {
                    if (it.uid == uid) it.copy(customContent = null, textContent = it.rawSourceContent) else it
                }
            )
        }
    }

    fun removeTextItem(uid: String) {
        _uiState.update { s -> s.copy(prescribedTextItems = s.prescribedTextItems.filterNot { it.uid == uid }) }
    }

    fun moveTextItem(index: Int, delta: Int) {
        _uiState.update { s ->
            val list = s.prescribedTextItems.toMutableList()
            val target = index + delta
            if (index !in list.indices || target !in list.indices) s
            else {
                val tmp = list[index]; list[index] = list[target]; list[target] = tmp
                s.copy(prescribedTextItems = list)
            }
        }
    }

    fun removePdfItem(uid: String) {
        _uiState.update { s -> s.copy(attachedPdfItems = s.attachedPdfItems.filterNot { it.uid == uid }) }
    }

    fun movePdfItem(index: Int, delta: Int) {
        _uiState.update { s ->
            val list = s.attachedPdfItems.toMutableList()
            val target = index + delta
            if (index !in list.indices || target !in list.indices) s
            else {
                val tmp = list[index]; list[index] = list[target]; list[target] = tmp
                s.copy(attachedPdfItems = list)
            }
        }
    }

    fun generateAndSharePdf(
        context: Context,
        astrologerProfile: AstrologerProfile,
        ayanamsha: AyanamshaType = AyanamshaType.LAHIRI,
        masaSystem: MasaSystem = MasaSystem.AMANTA,
        language: PatrikaLanguage = PatrikaLanguage.EN
    ) {
        val s = _uiState.value
        if (!s.isAuthorized || s.isGeneratingPdf) return

        val wantHoroscope = s.includeHoroscope
        val wantAshtakavarga = s.includeAshtakavarga
        val parsedBirthDate = if (s.birthDateIso.isNotBlank()) parseCivilDate(s.birthDateIso) else null
        val hasValidBirth = parsedBirthDate != null && s.birthPlace != null

        if ((wantHoroscope || wantAshtakavarga) && !hasValidBirth) {
            _uiState.update {
                it.copy(
                    statusMessage = "Load from Active Horoscope or enter a valid Birth Date (YYYY-MM-DD) and Location first.",
                    statusIsError = true
                )
            }
            return
        }

        val hasRxContent = s.prescribedTextItems.isNotEmpty() || s.attachedPdfItems.isNotEmpty() || s.generalNotes.isNotBlank()
        if (!wantHoroscope && !wantAshtakavarga && !hasRxContent) {
            _uiState.update {
                it.copy(
                    statusMessage = "Insert at least one Text remedy, attach a Parihara PDF, or enable Horoscope / Ashtakavarga first.",
                    statusIsError = true
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isGeneratingPdf = true,
                statusMessage = "Generating unified A4 prescription PDF...",
                statusIsError = false
            )
        }
        viewModelScope.launch {
            runCatching {
                val patrikaData = if ((wantHoroscope || wantAshtakavarga) && parsedBirthDate != null && s.birthPlace != null) {
                    val includeAstro = s.includeAstrologer && astrologerProfile.hasAnyDetails
                    JanmaPatrikaEngine.generate(
                        name = s.prichakaName.ifBlank { "Prichaka" },
                        fatherName = s.fatherName,
                        motherName = s.motherName,
                        gender = s.gender,
                        birthDate = parsedBirthDate,
                        birthHour = s.birthHour,
                        birthMinute = s.birthMinute,
                        birthPlace = s.birthPlace,
                        ayanamsha = ayanamsha,
                        masaSystem = masaSystem,
                        gotra = s.gotra,
                        astrologerName = if (includeAstro) astrologerProfile.name else "",
                        astrologerTitle = if (includeAstro) astrologerProfile.title else "",
                        astrologerContact = if (includeAstro) astrologerProfile.displayContactLine() else ""
                    )
                } else null

                PariharaPdfExporter.generateUnifiedPdf(
                    context = context,
                    prichakaName = s.prichakaName,
                    nakshatraRashi = s.nakshatraRashi,
                    consultationDate = s.consultationDate,
                    astrologerProfile = astrologerProfile,
                    includeAstrologer = s.includeAstrologer,
                    textItems = s.prescribedTextItems,
                    generalNotes = s.generalNotes,
                    pdfItems = s.attachedPdfItems,
                    patrikaData = patrikaData,
                    includeHoroscope = wantHoroscope,
                    includeAshtakavarga = wantAshtakavarga,
                    useParchment = s.useParchment,
                    language = language
                )
            }.onSuccess { result ->
                val warning = if (result.failedAttachments.isNotEmpty()) {
                    " Could not merge: ${result.failedAttachments.joinToString("; ")}."
                } else ""
                _uiState.update {
                    it.copy(
                        isGeneratingPdf = false,
                        statusMessage = "Created ${result.file.name} (${result.pageCount} pages).$warning",
                        statusIsError = result.failedAttachments.isNotEmpty()
                    )
                }
                PariharaPdfExporter.sharePdf(context, result.file)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isGeneratingPdf = false,
                        statusMessage = err.message ?: "PDF generation failed.",
                        statusIsError = true
                    )
                }
            }
        }
    }
}
