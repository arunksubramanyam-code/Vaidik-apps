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
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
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
    val practitionerUid: String = "",
    val authMessage: String = "",
    val authMessageIsError: Boolean = false,
    val isLoadingRepo: Boolean = false,
    val repoLoadedOnce: Boolean = false,
    val repoError: String = "",
    val r2BaseUrl: String = "",
    val r2WorkerUrl: String = "",
    val isLoadingR2: Boolean = false,
    val r2LoadedOnce: Boolean = false,
    val r2Error: String = "",
    val r2Items: List<PariharaItem> = emptyList(),
    val repository: List<PariharaItem> = emptyList(),
    val searchQuery: String = "",
    val categoryFilter: String = "ALL",
    val typeFilter: String = "ALL", // "ALL" | "text" | "pdf"
    // Workspace Tab ("builder" or "history")
    val workspaceTab: String = "builder",
    // Case Management Form
    val loadedCase: PariharaCaseHeader? = null,
    val isSavingCase: Boolean = false,
    val prucchakaName: String = "",
    val slugOverride: String = "",
    val dobDisplay: String = "",
    val dobIso: String = "",
    val dobError: String = "",
    val phoneLast4: String = "",
    val visitDateDisplay: String = DateParser.isoToDobDisplay(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())),
    val visitDateError: String = "",
    val caseStatus: CaseStatus = CaseStatus.ACTIVE,
    val amendReason: String = "",
    val parentCaseId: String = "",
    val saveOnPdfExport: Boolean = true,
    val caseHistory: CaseHistoryUiState = CaseHistoryUiState(),
    val waPreviewText: String = "",
    val isWaPreviewOpen: Boolean = false,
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
    val birthDateDisplay: String = "",
    val birthDateError: String = "",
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

    val combinedRepository: List<PariharaItem>
        get() {
            if (r2Items.isEmpty()) return repository
            val seenUrls = repository
                .filter { PariharaHelpers.isPdfRemedy(it) }
                .mapNotNull { PariharaHelpers.getPdfUrl(it, r2BaseUrl).lowercase(Locale.ROOT).takeIf(String::isNotBlank) }
                .toSet()
            return repository + r2Items.filter { item ->
                val url = PariharaHelpers.getPdfUrl(item, r2BaseUrl).lowercase(Locale.ROOT)
                url.isBlank() || url !in seenUrls
            }
        }

    val typeCounts: PariharaHelpers.RemedyTypeCounts
        get() = PariharaHelpers.countRemedyTypes(combinedRepository)

    val filteredRepository: List<PariharaItem>
        get() = PariharaHelpers.filterRepository(combinedRepository, searchQuery, categoryFilter, typeFilter)

    val unresolvedBarePdfCount: Int
        get() = combinedRepository.count {
            PariharaHelpers.isPdfRemedy(it) &&
                !PariharaHelpers.isSafePdfUrl(PariharaHelpers.getPdfUrl(it, r2BaseUrl)) &&
                it.rawPdfKey.isNotBlank()
        }

    val effectiveRawSlug: String
        get() = if (slugOverride.isNotBlank()) {
            CaseId.sanitizePart1Override(slugOverride).ifEmpty { CaseId.FALLBACK_SLUG }
        } else {
            CaseId.buildYajamanaSlug(prichakaName)
        }

    val previewCaseDisplayId: String
        get() {
            val visitParsed = DateParser.parseFlexibleDate(visitDateDisplay, rejectFuture = false)
            val visitIso = if (visitParsed.valid) visitParsed.iso else consultationDate
            val revYm = CaseId.isoToYm(visitIso)
            val lc = loadedCase
            return if (lc != null && lc.id.isNotBlank()) {
                CaseId.formatDisplayId(lc.yajamanaSlug, lc.openYm, lc.currentVersion.coerceAtLeast(1) + 1, revYm)
            } else {
                CaseId.formatDisplayId(effectiveRawSlug, revYm, 1, revYm)
            }
        }

    val exportFilename: String
        get() {
            val lc = loadedCase
            if (lc != null && lc.latestDisplayId.isNotBlank()) {
                return "Parihara_${lc.latestDisplayId}.pdf"
            }
            if (saveOnPdfExport && prichakaName.isNotBlank()) {
                return "Parihara_${previewCaseDisplayId}.pdf"
            }
            return "Parihara_Prescription.pdf"
        }
}

class PariharaViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PariharaUiState())
    val uiState: StateFlow<PariharaUiState> = _uiState.asStateFlow()
    private var caseLastDoc: DocumentSnapshot? = null
    private var casesLoadedOnce: Boolean = false

    fun restoreSessionIfPresent(context: Context) {
        viewModelScope.launch {
            val result = PariharaFirebase.restoreAuthorizedSession(context) ?: return@launch
            when (result) {
                is PractitionerAuthResult.Authorized -> {
                    _uiState.update {
                        it.copy(
                            isAuthorized = true,
                            practitionerEmail = result.email,
                            practitionerUid = result.uid,
                            authMessage = "",
                            authMessageIsError = false
                        )
                    }
                    loadRepository(context)
                }
                is PractitionerAuthResult.Denied -> {
                    casesLoadedOnce = false
                    caseLastDoc = null
                    _uiState.update {
                        it.copy(
                            isAuthorized = false,
                            practitionerEmail = "",
                            practitionerUid = "",
                            repository = emptyList(),
                            loadedCase = null,
                            caseHistory = CaseHistoryUiState(),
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
                            practitionerUid = res.uid,
                            authMessage = "Practitioner access unlocked.",
                            authMessageIsError = false
                        )
                    }
                    loadRepository(activity)
                    onAuthorized()
                }
                is PractitionerAuthResult.Denied -> {
                    casesLoadedOnce = false
                    caseLastDoc = null
                    _uiState.update {
                        it.copy(
                            isAuthorized = false,
                            isAuthBusy = false,
                            practitionerEmail = "",
                            practitionerUid = "",
                            repository = emptyList(),
                            loadedCase = null,
                            caseHistory = CaseHistoryUiState(),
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
        casesLoadedOnce = false
        caseLastDoc = null
        _uiState.update {
            it.copy(
                isAuthorized = false,
                isAuthBusy = false,
                practitionerEmail = "",
                practitionerUid = "",
                repository = emptyList(),
                loadedCase = null,
                caseHistory = CaseHistoryUiState(),
                authMessage = "Signed out.",
                authMessageIsError = false
            )
        }
        onSignedOut()
    }

    private fun readR2BaseUrl(context: Context): String = runCatching {
        context.getSharedPreferences("arunodaya_parihara_prefs", Context.MODE_PRIVATE)
            .getString("r2_base_url", "")
            .orEmpty()
            .trim()
            .trimEnd('/')
    }.getOrDefault("")

    fun updateR2BaseUrl(context: Context, rawUrl: String) {
        val cleaned = rawUrl.trim().trimEnd('/')
        if (cleaned.isNotEmpty() && !PariharaHelpers.isSafePdfUrl(cleaned)) {
            _uiState.update {
                it.copy(
                    statusMessage = "R2 public base URL must be a valid public https:// URL (e.g. https://pub-xxxx.r2.dev).",
                    statusIsError = true
                )
            }
            return
        }
        runCatching {
            context.getSharedPreferences("arunodaya_parihara_prefs", Context.MODE_PRIVATE)
                .edit()
                .apply {
                    if (cleaned.isNotEmpty()) putString("r2_base_url", cleaned) else remove("r2_base_url")
                }
                .apply()
        }
        _uiState.update {
            it.copy(
                r2BaseUrl = cleaned,
                statusMessage = if (cleaned.isNotEmpty()) "Saved R2 base URL: $cleaned" else "Cleared R2 base URL.",
                statusIsError = false
            )
        }
        loadRepository(context)
    }

    private fun readR2WorkerUrl(context: Context): String = runCatching {
        val raw = context.getSharedPreferences("arunodaya_parihara_prefs", Context.MODE_PRIVATE)
            .getString("r2_worker_url", "")
            .orEmpty()
        R2PdfLibraryClient.normalizeWorkerBaseUrl(raw)
    }.getOrDefault("")

    fun updateR2WorkerUrl(context: Context, rawUrl: String) {
        val cleaned = R2PdfLibraryClient.normalizeWorkerBaseUrl(rawUrl)
        if (cleaned.isNotEmpty() && !PariharaHelpers.isSafePdfUrl(cleaned)) {
            _uiState.update {
                it.copy(
                    r2Error = "R2 Worker URL must be a valid public https:// URL (e.g. https://arunodaya-r2-pdf-library.workers.dev)."
                )
            }
            return
        }
        runCatching {
            context.getSharedPreferences("arunodaya_parihara_prefs", Context.MODE_PRIVATE)
                .edit()
                .apply {
                    if (cleaned.isNotEmpty()) putString("r2_worker_url", cleaned) else remove("r2_worker_url")
                }
                .apply()
        }
        _uiState.update { it.copy(r2WorkerUrl = cleaned, r2Error = "") }
        loadR2Library(context)
    }

    fun loadR2Library(context: Context) {
        if (!_uiState.value.isAuthorized) return
        val baseUrl = _uiState.value.r2WorkerUrl.ifBlank { readR2WorkerUrl(context) }
        if (baseUrl.isBlank()) {
            _uiState.update {
                it.copy(r2WorkerUrl = "", r2Items = emptyList(), r2Error = "", r2LoadedOnce = false, isLoadingR2 = false)
            }
            return
        }
        _uiState.update { it.copy(r2WorkerUrl = baseUrl, isLoadingR2 = true, r2Error = "") }
        viewModelScope.launch {
            R2PdfLibraryClient.fetchPdfList(baseUrl)
                .onSuccess { items ->
                    _uiState.update {
                        it.copy(
                            isLoadingR2 = false,
                            r2LoadedOnce = true,
                            r2Items = items,
                            r2Error = ""
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingR2 = false,
                            r2LoadedOnce = true,
                            r2Error = "${err.message ?: "Unable to fetch R2 PDF list."} (Check Worker URL, PARIHARA_PDFS binding, and CORS.)"
                        )
                    }
                }
        }
    }

    fun loadRepository(context: Context) {
        if (!_uiState.value.isAuthorized) return
        val effectiveStoredBase = _uiState.value.r2BaseUrl.ifBlank { readR2BaseUrl(context) }
        val effectiveWorker = _uiState.value.r2WorkerUrl.ifBlank { readR2WorkerUrl(context) }
        _uiState.update {
            it.copy(
                isLoadingRepo = true,
                repoError = "",
                r2BaseUrl = effectiveStoredBase,
                r2WorkerUrl = effectiveWorker
            )
        }
        if (effectiveWorker.isNotBlank() && !_uiState.value.isLoadingR2) {
            loadR2Library(context)
        }
        viewModelScope.launch {
            runCatching { PariharaFirebase.loadRepository(context, effectiveStoredBase) }
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            isLoadingRepo = false,
                            repoLoadedOnce = true,
                            repository = list,
                            repoError = ""
                        )
                    }
                }
                .onFailure { err ->
                    val codePrefix = if (err is FirebaseFirestoreException) "[${err.code.name}] " else ""
                    _uiState.update {
                        it.copy(
                            isLoadingRepo = false,
                            repoLoadedOnce = true,
                            repoError = "$codePrefix${err.message ?: "Unable to load Parihara repository."}"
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
    fun updateTypeFilter(type: String) { _uiState.update { it.copy(typeFilter = type) } }
    fun updatePrichakaName(v: String) { _uiState.update { it.copy(prichakaName = v) } }
    fun updatePrucchakaName(v: String) { _uiState.update { it.copy(prucchakaName = v) } }
    fun updateSlugOverride(v: String) { _uiState.update { it.copy(slugOverride = v) } }

    fun updateDobDisplay(v: String, defaultLocation: GeoLocation? = null) {
        val parsed = DateParser.parseFlexibleDate(v, rejectFuture = true)
        _uiState.update { s ->
            val syncBirth = parsed.valid && s.birthDateDisplay.isBlank()
            s.copy(
                dobDisplay = v,
                dobIso = if (parsed.valid) parsed.iso else "",
                dobError = if (parsed.empty || parsed.valid) "" else parsed.error,
                birthDateIso = if (syncBirth) parsed.iso else s.birthDateIso,
                birthPlace = if (syncBirth && s.birthPlace == null && defaultLocation != null) defaultLocation else s.birthPlace
            )
        }
    }

    fun normalizeDobOnBlur() {
        val s = _uiState.value
        val parsed = DateParser.parseFlexibleDate(s.dobDisplay, rejectFuture = true)
        if (parsed.valid) {
            _uiState.update { it.copy(dobDisplay = parsed.slashDisplay, dobIso = parsed.iso, dobError = "") }
        }
    }

    fun updatePhoneLast4(v: String) { _uiState.update { it.copy(phoneLast4 = CaseId.sanitizePhoneLast4(v)) } }

    fun updateVisitDateDisplay(v: String) {
        val parsed = DateParser.parseFlexibleDate(v, rejectFuture = false)
        _uiState.update {
            it.copy(
                visitDateDisplay = v,
                consultationDate = if (parsed.valid) parsed.iso else it.consultationDate,
                visitDateError = if (parsed.empty || parsed.valid) "" else parsed.error
            )
        }
    }

    fun normalizeVisitDateOnBlur() {
        val parsed = DateParser.parseFlexibleDate(_uiState.value.visitDateDisplay, rejectFuture = false)
        if (parsed.valid) {
            _uiState.update { it.copy(visitDateDisplay = parsed.slashDisplay, consultationDate = parsed.iso, visitDateError = "") }
        }
    }

    fun updateCaseStatus(st: CaseStatus) { _uiState.update { it.copy(caseStatus = st) } }
    fun updateAmendReason(v: String) { _uiState.update { it.copy(amendReason = v) } }
    fun updateSaveOnPdfExport(v: Boolean) { _uiState.update { it.copy(saveOnPdfExport = v) } }
    fun updateNakshatraRashi(v: String) { _uiState.update { it.copy(nakshatraRashi = v) } }
    fun updateConsultationDate(v: String) { _uiState.update { it.copy(consultationDate = v, visitDateDisplay = DateParser.isoToDobDisplay(v), visitDateError = "") } }
    fun updateIncludeAstrologer(v: Boolean) { _uiState.update { it.copy(includeAstrologer = v) } }
    fun updateGeneralNotes(v: String) { _uiState.update { it.copy(generalNotes = v) } }
    fun updateIncludeHoroscope(v: Boolean) { _uiState.update { it.copy(includeHoroscope = v) } }
    fun updateIncludeAshtakavarga(v: Boolean) { _uiState.update { it.copy(includeAshtakavarga = v) } }

    fun setWorkspaceTab(context: Context, tab: String) {
        _uiState.update { it.copy(workspaceTab = tab) }
        if (tab == "history" && !casesLoadedOnce && !_uiState.value.caseHistory.isLoading) {
            loadCaseHistory(context, reset = true)
        }
    }

    fun updateCaseSearchQuery(q: String) {
        _uiState.update { it.copy(caseHistory = it.caseHistory.copy(searchQuery = q)) }
    }

    fun updateCaseStatusFilter(context: Context, filter: String) {
        _uiState.update { it.copy(caseHistory = it.caseHistory.copy(statusFilter = filter)) }
        loadCaseHistory(context, reset = true)
    }

    fun refreshTextItemFromMaster(uid: String) {
        _uiState.update { s ->
            val updated = s.prescribedTextItems.map { item ->
                if (item.uid != uid || item.sourceId.isNullOrBlank()) item
                else {
                    val master = s.repository.firstOrNull { it.id == item.sourceId && it.type == PariharaType.TEXT }
                    if (master == null) item
                    else {
                        val srcScript = master.language.ifBlank { ScriptConverter.detectSourceScript(master.textContent) ?: "en" }
                        item.copy(
                            language = srcScript,
                            sourceScript = srcScript,
                            sourceContent = master.textContent,
                            textContent = master.textContent,
                            customContent = null
                        )
                    }
                }
            }
            s.copy(prescribedTextItems = updated, statusMessage = "Refreshed remedy text from master catalog.", statusIsError = false)
        }
    }

    fun detachToFreshCase() {
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        _uiState.update {
            it.copy(
                loadedCase = null,
                amendReason = "",
                parentCaseId = "",
                slugOverride = "",
                consultationDate = todayIso,
                visitDateDisplay = DateParser.isoToDobDisplay(todayIso),
                visitDateError = "",
                statusMessage = "Detached. Saving will create a fresh V01 case.",
                statusIsError = false
            )
        }
    }

    fun openWhatsAppPreview() {
        val s = _uiState.value
        val displayId = s.loadedCase?.latestDisplayId.orEmpty()
        val items = PariharaCaseRepository.buildRevisionItemsSnapshot(s.prescribedTextItems, s.attachedPdfItems)
        val visitParsed = DateParser.parseFlexibleDate(s.visitDateDisplay, rejectFuture = false)
        val msg = CaseMessageBuilder.buildWhatsAppSummary(
            displayId = displayId,
            yajamanaName = s.prichakaName.trim(),
            visitDateIso = if (visitParsed.valid) visitParsed.iso else s.consultationDate,
            nakshatraRashi = s.nakshatraRashi,
            items = items,
            generalNotes = s.generalNotes
        )
        _uiState.update { it.copy(waPreviewText = msg, isWaPreviewOpen = true) }
    }

    fun dismissWhatsAppPreview() {
        _uiState.update { it.copy(isWaPreviewOpen = false) }
    }

    private suspend fun executeSaveCase(context: Context, deliveredLanguage: String): SavedCaseResult {
        val s = _uiState.value
        val dobParsed = DateParser.parseFlexibleDate(s.dobDisplay, rejectFuture = true)
        require(s.dobDisplay.isBlank() || dobParsed.valid) {
            dobParsed.error.ifBlank { DateParser.INVALID_HINT }
        }
        val visitParsed = DateParser.parseFlexibleDate(s.visitDateDisplay, rejectFuture = false)
        require(s.visitDateDisplay.isBlank() || visitParsed.valid) {
            "Invalid Visit Date — try 25/Dec/2026, 25:dec:26, or 251226."
        }
        val visitIso = if (visitParsed.valid) visitParsed.iso else s.consultationDate
        val dobIso = if (dobParsed.valid) dobParsed.iso else ""
        val saved = PariharaCaseRepository.saveCaseRevision(
            context = context,
            practitionerEmail = s.practitionerEmail,
            practitionerUid = s.practitionerUid,
            loadedCase = s.loadedCase,
            rawSlug = s.effectiveRawSlug,
            yajamanaName = s.prichakaName,
            prucchakaName = s.prucchakaName,
            nakshatraRashi = s.nakshatraRashi,
            dobIso = dobIso,
            phoneLast4 = s.phoneLast4,
            visitDateIso = visitIso,
            status = s.caseStatus,
            amendReason = s.amendReason,
            deliveredLanguage = deliveredLanguage,
            generalNotes = s.generalNotes,
            textItems = s.prescribedTextItems,
            pdfItems = s.attachedPdfItems,
            parentCaseId = s.parentCaseId
        )
        casesLoadedOnce = false
        _uiState.update { cur ->
            cur.copy(
                loadedCase = PariharaCaseHeader(
                    id = saved.caseDocId,
                    baseCaseKey = saved.baseCaseKey,
                    yajamanaSlug = saved.yajamanaSlug,
                    openYm = saved.openYm,
                    latestDisplayId = saved.displayId,
                    currentVersion = saved.currentVersion,
                    yajamanaName = cur.prichakaName.trim(),
                    yajamanaNameLower = cur.prichakaName.trim().lowercase(Locale.ROOT),
                    prucchakaName = cur.prucchakaName.trim(),
                    prucchakaNameLower = cur.prucchakaName.trim().lowercase(Locale.ROOT),
                    nakshatraRashi = cur.nakshatraRashi.trim(),
                    dob = dobIso,
                    phoneLast4 = CaseId.sanitizePhoneLast4(cur.phoneLast4),
                    status = cur.caseStatus,
                    lastVisitDate = visitIso,
                    practitionerEmail = cur.practitionerEmail,
                    practitionerUid = cur.practitionerUid
                ),
                slugOverride = saved.yajamanaSlug,
                amendReason = "",
                parentCaseId = "",
                consultationDate = visitIso,
                visitDateDisplay = DateParser.isoToDobDisplay(visitIso),
                visitDateError = "",
                dobIso = dobIso,
                dobDisplay = if (dobIso.isNotBlank()) DateParser.isoToDobDisplay(dobIso) else "",
                dobError = ""
            )
        }
        return saved
    }

    fun saveCase(context: Context, deliveredLanguage: String) {
        if (!_uiState.value.isAuthorized || _uiState.value.isSavingCase) return
        _uiState.update { it.copy(isSavingCase = true, statusMessage = "Saving case revision…", statusIsError = false) }
        viewModelScope.launch {
            runCatching { executeSaveCase(context, deliveredLanguage) }
                .onSuccess { saved ->
                    _uiState.update {
                        it.copy(
                            isSavingCase = false,
                            statusMessage = if (saved.isAmendment) "Saved amendment ${saved.displayId}." else "Saved new case ${saved.displayId}.",
                            statusIsError = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSavingCase = false,
                            statusMessage = err.message ?: "Failed to save case.",
                            statusIsError = true
                        )
                    }
                }
        }
    }

    fun loadCaseHistory(context: Context, reset: Boolean = true) {
        if (!_uiState.value.isAuthorized) return
        val ch = _uiState.value.caseHistory
        if (!reset && (!ch.hasMore || ch.isLoadingMore)) return
        _uiState.update {
            it.copy(
                caseHistory = it.caseHistory.copy(
                    isLoading = reset,
                    isLoadingMore = !reset,
                    error = if (reset) "" else it.caseHistory.error
                )
            )
        }
        viewModelScope.launch {
            runCatching {
                PariharaCaseRepository.fetchCasesPage(
                    context = context,
                    statusFilter = _uiState.value.caseHistory.statusFilter,
                    lastDoc = if (reset) null else caseLastDoc
                )
            }.onSuccess { page ->
                caseLastDoc = page.lastDoc
                casesLoadedOnce = true
                _uiState.update { s ->
                    val merged = if (reset) page.cases else s.caseHistory.cases + page.cases
                    s.copy(
                        caseHistory = s.caseHistory.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            cases = merged,
                            hasMore = page.hasMore,
                            error = ""
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update { s ->
                    s.copy(
                        caseHistory = s.caseHistory.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            error = err.message ?: "Failed to load Case History."
                        )
                    )
                }
            }
        }
    }

    fun openCaseRevisions(context: Context, header: PariharaCaseHeader) {
        _uiState.update {
            it.copy(
                caseHistory = it.caseHistory.copy(
                    selectedCaseForRevisions = header,
                    revisions = emptyList(),
                    isLoadingRevisions = true,
                    revisionsError = ""
                )
            )
        }
        viewModelScope.launch {
            runCatching { PariharaCaseRepository.fetchRevisions(context, header.id) }
                .onSuccess { list ->
                    _uiState.update { s ->
                        s.copy(caseHistory = s.caseHistory.copy(isLoadingRevisions = false, revisions = list))
                    }
                }
                .onFailure { err ->
                    _uiState.update { s ->
                        s.copy(caseHistory = s.caseHistory.copy(isLoadingRevisions = false, revisionsError = err.message ?: "Failed to load revisions."))
                    }
                }
        }
    }

    fun dismissCaseRevisions() {
        _uiState.update { it.copy(caseHistory = it.caseHistory.copy(selectedCaseForRevisions = null)) }
    }

    fun hydrateBuilderFromRevision(header: PariharaCaseHeader, rev: PariharaCaseRevision, cloneAsNew: Boolean) {
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val textItems = mutableListOf<PrescribedTextItem>()
        val pdfItems = mutableListOf<AttachedPdfItem>()
        for (it in rev.items) {
            if (it.type == "pdf") {
                pdfItems.add(
                    AttachedPdfItem(
                        sourceId = it.remedyId.ifBlank { null },
                        title = it.title,
                        category = it.category,
                        language = it.sourceScript,
                        pdfUrl = it.contentSnapshot
                    )
                )
            } else {
                textItems.add(
                    PrescribedTextItem(
                        sourceId = it.remedyId.ifBlank { null },
                        title = it.title,
                        category = it.category,
                        language = it.sourceScript,
                        textContent = it.contentSnapshot,
                        sourceContent = it.contentSnapshot,
                        sourceScript = it.sourceScript,
                        customContent = null,
                        repetitions = it.customJapa,
                        durationDays = it.durationDays,
                        notes = it.itemNotes
                    )
                )
            }
        }
        _uiState.update { s ->
            s.copy(
                workspaceTab = "builder",
                loadedCase = if (cloneAsNew) null else header,
                parentCaseId = if (cloneAsNew) header.id else "",
                slugOverride = if (cloneAsNew) "" else header.yajamanaSlug,
                prichakaName = header.yajamanaName,
                prucchakaName = header.prucchakaName,
                dobIso = header.dob,
                dobDisplay = if (header.dob.isNotBlank()) DateParser.isoToDobDisplay(header.dob) else "",
                dobError = "",
                birthDateIso = if (header.dob.isNotBlank()) header.dob else s.birthDateIso,
                birthDateDisplay = if (header.dob.isNotBlank()) DateParser.isoToDobDisplay(header.dob) else s.birthDateDisplay,
                birthDateError = "",
                phoneLast4 = header.phoneLast4,
                caseStatus = if (cloneAsNew) CaseStatus.ACTIVE else header.status,
                amendReason = "",
                consultationDate = todayIso,
                visitDateDisplay = DateParser.isoToDobDisplay(todayIso),
                visitDateError = "",
                nakshatraRashi = rev.nakshatraRashi.ifBlank { header.nakshatraRashi },
                generalNotes = rev.notes,
                prescribedTextItems = textItems,
                attachedPdfItems = pdfItems,
                caseHistory = s.caseHistory.copy(selectedCaseForRevisions = null),
                statusMessage = if (cloneAsNew) "Cloned from ${header.latestDisplayId}. Saving creates a new V01 case." else "Loaded ${header.baseCaseKey} (${rev.displayId}) in Amend mode.",
                statusIsError = false
            )
        }
    }

    fun loadCaseForAmend(context: Context, header: PariharaCaseHeader, cloneAsNew: Boolean) {
        viewModelScope.launch {
            runCatching { PariharaCaseRepository.fetchRevisions(context, header.id) }
                .onSuccess { revs ->
                    if (revs.isNotEmpty()) hydrateBuilderFromRevision(header, revs.first(), cloneAsNew)
                    else _uiState.update { it.copy(caseHistory = it.caseHistory.copy(error = "No revisions found for this case.")) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(caseHistory = it.caseHistory.copy(error = err.message ?: "Failed to load case.")) }
                }
        }
    }

    fun changeCaseStatus(context: Context, caseDocId: String, newStatus: CaseStatus) {
        viewModelScope.launch {
            runCatching { PariharaCaseRepository.updateCaseStatus(context, caseDocId, newStatus) }
                .onSuccess {
                    _uiState.update { s ->
                        val updatedList = s.caseHistory.cases.map { if (it.id == caseDocId) it.copy(status = newStatus) else it }
                        val updatedLoaded = s.loadedCase?.let { if (it.id == caseDocId) it.copy(status = newStatus) else it }
                        s.copy(
                            loadedCase = updatedLoaded,
                            caseStatus = if (s.loadedCase?.id == caseDocId) newStatus else s.caseStatus,
                            caseHistory = s.caseHistory.copy(cases = updatedList)
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { s ->
                        s.copy(caseHistory = s.caseHistory.copy(error = err.message ?: "Failed to update status."))
                    }
                }
        }
    }

    fun exportRevisionSnapshotPdf(
        context: Context,
        header: PariharaCaseHeader,
        revision: PariharaCaseRevision,
        astrologerProfile: AstrologerProfile,
        targetLanguage: PatrikaLanguage
    ) {
        if (_uiState.value.isGeneratingPdf) return
        _uiState.update { it.copy(isGeneratingPdf = true, statusMessage = "Re-exporting snapshot ${revision.displayId}…", statusIsError = false) }
        viewModelScope.launch {
            runCatching {
                val textItems = revision.items.filter { it.type != "pdf" }.map {
                    PrescribedTextItem(
                        title = it.title,
                        category = it.category,
                        language = it.sourceScript,
                        sourceContent = it.contentSnapshot,
                        sourceScript = it.sourceScript,
                        customContent = null,
                        repetitions = it.customJapa,
                        durationDays = it.durationDays,
                        notes = it.itemNotes
                    )
                }
                val pdfItems = revision.items.filter { it.type == "pdf" }.map {
                    AttachedPdfItem(
                        title = it.title,
                        category = it.category,
                        language = it.sourceScript,
                        pdfUrl = it.contentSnapshot
                    )
                }
                PariharaPdfExporter.generateUnifiedPdf(
                    context = context,
                    prichakaName = header.yajamanaName,
                    nakshatraRashi = revision.nakshatraRashi.ifBlank { header.nakshatraRashi },
                    consultationDate = revision.visitDate.ifBlank { header.lastVisitDate },
                    astrologerProfile = astrologerProfile,
                    includeAstrologer = _uiState.value.includeAstrologer,
                    textItems = textItems,
                    generalNotes = revision.notes,
                    pdfItems = pdfItems,
                    language = targetLanguage,
                    caseDisplayId = revision.displayId
                )
            }.onSuccess { result ->
                _uiState.update { it.copy(isGeneratingPdf = false, statusMessage = "Re-exported ${result.file.name} (${result.pageCount} pages).", statusIsError = false) }
                PariharaPdfExporter.sharePdf(context, result.file)
            }.onFailure { err ->
                _uiState.update { it.copy(isGeneratingPdf = false, statusMessage = err.message ?: "Re-export failed.", statusIsError = true) }
            }
        }
    }

    fun updateBirthDateDisplay(raw: String, defaultLocation: GeoLocation) {
        val parsed = DateParser.parseFlexibleDate(raw, rejectFuture = true)
        _uiState.update { s ->
            val loc = s.birthPlace ?: defaultLocation
            s.copy(
                birthDateDisplay = raw,
                birthDateIso = if (parsed.valid) parsed.iso else "",
                birthDateError = if (parsed.empty || parsed.valid) "" else parsed.error,
                birthPlace = if (parsed.valid) loc else s.birthPlace
            )
        }
    }

    fun normalizeBirthDateOnBlur(defaultLocation: GeoLocation) {
        val parsed = DateParser.parseFlexibleDate(_uiState.value.birthDateDisplay, rejectFuture = true)
        if (parsed.valid) {
            _uiState.update { s ->
                s.copy(
                    birthDateDisplay = parsed.slashDisplay,
                    birthDateIso = parsed.iso,
                    birthDateError = "",
                    birthPlace = s.birthPlace ?: defaultLocation
                )
            }
        }
    }

    fun updateBirthDateIso(iso: String, defaultLocation: GeoLocation) {
        updateBirthDateDisplay(iso, defaultLocation)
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
                birthDateDisplay = DateParser.isoToDobDisplay(dateIso),
                birthDateError = "",
                dobIso = s.dobIso.ifBlank { dateIso },
                dobDisplay = s.dobDisplay.ifBlank { DateParser.isoToDobDisplay(dateIso) },
                dobError = if (s.dobDisplay.isBlank()) "" else s.dobError,
                birthHour = form.birthHour.coerceIn(0, 23),
                birthMinute = form.birthMinute.coerceIn(0, 59),
                birthPlace = form.birthPlace,
                fatherName = form.fatherName,
                motherName = form.motherName,
                gotra = form.gotra,
                gender = form.gender,
                useParchment = form.useParchment,
                includeHoroscope = true,
                statusMessage = "Loaded birth chart (${DateParser.isoToDobReadable(dateIso)} · %02d:%02d · ${form.birthPlace.name}). One-Page Horoscope enabled."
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
        if (PariharaHelpers.isPdfRemedy(item)) {
            val resolvedUrl = PariharaHelpers.getPdfUrl(item, _uiState.value.r2BaseUrl)
            if (!PariharaHelpers.isSafePdfUrl(resolvedUrl)) {
                val hint = if (item.rawPdfKey.isNotBlank()) {
                    "Set the Cloudflare R2 public base URL above to resolve \"${item.rawPdfKey}\"."
                } else {
                    "Skipped \"${item.title}\" because its link is not a valid public HTTPS URL."
                }
                _uiState.update {
                    it.copy(
                        statusMessage = hint,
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
                        pdfUrl = resolvedUrl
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

        val parsedBirthDate = if (s.birthDateIso.isNotBlank()) parseCivilDate(s.birthDateIso) else null
        val hasValidBirth = parsedBirthDate != null && s.birthPlace != null
        val wantHoroscope = s.includeHoroscope && hasValidBirth
        val wantAshtakavarga = s.includeAshtakavarga && hasValidBirth

        if ((s.includeHoroscope || s.includeAshtakavarga) && !hasValidBirth) {
            _uiState.update {
                it.copy(
                    statusMessage = "Load from Active Horoscope or enter a valid Birth Date and Location first.",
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
            val warnings = mutableListOf<String>()
            runCatching {
                // Decoupled Case Log save: Firestore errors NEVER block PDF download
                var exportedDisplayId = s.loadedCase?.latestDisplayId.orEmpty()
                if (s.saveOnPdfExport && s.prichakaName.isNotBlank() && hasRxContent) {
                    runCatching { executeSaveCase(context, language.code) }
                        .onSuccess { saved -> exportedDisplayId = saved.displayId }
                        .onFailure { saveErr ->
                            warnings.add("Case Log save skipped (${saveErr.message ?: "write failed"})")
                        }
                }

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

                val visitParsed = DateParser.parseFlexibleDate(s.visitDateDisplay, rejectFuture = false)
                PariharaPdfExporter.generateUnifiedPdf(
                    context = context,
                    prichakaName = s.prichakaName,
                    nakshatraRashi = s.nakshatraRashi,
                    consultationDate = if (visitParsed.valid) visitParsed.iso else s.consultationDate,
                    astrologerProfile = astrologerProfile,
                    includeAstrologer = s.includeAstrologer,
                    textItems = s.prescribedTextItems,
                    generalNotes = s.generalNotes,
                    pdfItems = s.attachedPdfItems,
                    patrikaData = patrikaData,
                    includeHoroscope = wantHoroscope,
                    includeAshtakavarga = wantAshtakavarga,
                    useParchment = s.useParchment,
                    language = language,
                    caseDisplayId = exportedDisplayId
                )
            }.onSuccess { result ->
                if (result.failedAttachments.isNotEmpty()) {
                    warnings.add("Could not merge (links added on last page): ${result.failedAttachments.joinToString("; ")}")
                }
                val warnText = if (warnings.isNotEmpty()) " ⚠ ${warnings.joinToString(" · ")}" else ""
                _uiState.update {
                    it.copy(
                        isGeneratingPdf = false,
                        statusMessage = "Created ${result.file.name} (${result.pageCount} pages).$warnText",
                        statusIsError = warnings.isNotEmpty()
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
