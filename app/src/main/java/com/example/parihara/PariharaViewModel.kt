package com.example.parihara

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.astrology.AstrologerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    // Manage Drawer / Dialog
    val isSavingEntry: Boolean = false,
    val manageError: String = "",
    val manageSuccess: String = "",
    // Export
    val isGeneratingPdf: Boolean = false,
    val statusMessage: String = "",
    val statusIsError: Boolean = false
) {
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

    // --- Prescription Builder ---

    fun updateSearchQuery(q: String) { _uiState.update { it.copy(searchQuery = q) } }
    fun updateCategoryFilter(cat: String) { _uiState.update { it.copy(categoryFilter = cat) } }
    fun updatePrichakaName(v: String) { _uiState.update { it.copy(prichakaName = v) } }
    fun updateNakshatraRashi(v: String) { _uiState.update { it.copy(nakshatraRashi = v) } }
    fun updateConsultationDate(v: String) { _uiState.update { it.copy(consultationDate = v) } }
    fun updateIncludeAstrologer(v: Boolean) { _uiState.update { it.copy(includeAstrologer = v) } }
    fun updateGeneralNotes(v: String) { _uiState.update { it.copy(generalNotes = v) } }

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
            _uiState.update {
                it.copy(
                    prescribedTextItems = it.prescribedTextItems + PrescribedTextItem(
                        sourceId = item.id,
                        title = item.title,
                        category = item.category,
                        language = item.language,
                        textContent = item.textContent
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
                    language = defaultLanguage
                )
            )
        }
    }

    fun updateTextItem(updated: PrescribedTextItem) {
        _uiState.update { s ->
            s.copy(prescribedTextItems = s.prescribedTextItems.map { if (it.uid == updated.uid) updated else it })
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

    fun generateAndSharePdf(context: Context, astrologerProfile: AstrologerProfile) {
        val s = _uiState.value
        if (!s.isAuthorized || s.isGeneratingPdf) return
        if (s.prescribedTextItems.isEmpty() && s.attachedPdfItems.isEmpty()) {
            _uiState.update {
                it.copy(
                    statusMessage = "Insert at least one Text remedy or attach a Parihara PDF first.",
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
                PariharaPdfExporter.generateUnifiedPdf(
                    context = context,
                    prichakaName = s.prichakaName,
                    nakshatraRashi = s.nakshatraRashi,
                    consultationDate = s.consultationDate,
                    astrologerProfile = astrologerProfile,
                    includeAstrologer = s.includeAstrologer,
                    textItems = s.prescribedTextItems,
                    generalNotes = s.generalNotes,
                    pdfItems = s.attachedPdfItems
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
