package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.astrology.AstrologerProfile
import com.example.astrology.AvakahadaChakra
import com.example.astrology.BusinessOpeningContext
import com.example.astrology.BusinessOpeningMode
import com.example.astrology.ChildGender
import com.example.astrology.MasaSystem
import com.example.astrology.MuhurthaProfile
import com.example.astrology.MuhurthaProfileId
import com.example.astrology.MuhurthaProfiles
import com.example.astrology.MuhurthaSuiteEngine
import com.example.astrology.MuhurthaSuiteEngine.DateSortOption
import com.example.astrology.MuhurthaSuiteEngine.ParticipantInput
import com.example.astrology.MuhurthaSuiteEngine.PatrikaMetadata
import com.example.astrology.MuhurthaSuiteEngine.SuiteDateResult
import com.example.astrology.MuhurthaSuiteEngine.SuiteDateScanSummary
import com.example.astrology.MuhurthaSuiteEngine.SuiteMuhurthaScanReport
import com.example.astrology.MuhurthaSuiteEngine.SuiteMuhurthaWindow
import com.example.astrology.MuhurthaSuiteEngine.YajamanaReadinessReport
import com.example.astrology.Nakshatra
import com.example.astrology.PatrikaLanguage
import com.example.astrology.Rashi
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppSection {
    MUHURTHA_SUITE,
    ONE_PAGE_HOROSCOPE,
    DAILY_PANCHANGA,
    PARIHARA
}

data class OnePageHoroscopeFormState(
    val stage: Int = 1, // 1 = Details Form, 2 = Preview, 3 = Download Complete
    val name: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val gotra: String = "",
    val gender: ChildGender = ChildGender.UNSPECIFIED,
    val birthDate: CivilDate = CivilDate.today(5.5),
    val birthHour: Int = 6,
    val birthMinute: Int = 30,
    val birthPlace: GeoLocation = GeoLocation.BENGALURU,
    val useParchment: Boolean = true,
    val lastSavedPath: String? = null,
    val includeAstrologerInPdf: Boolean = false
)

data class ArunodayaUiState(
    val activeSection: AppSection = AppSection.MUHURTHA_SUITE,
    val currentStep: Int = 1, // 1..4
    val selectedProfileId: MuhurthaProfileId = MuhurthaProfileId.VIVAHA,
    val location: GeoLocation = GeoLocation.BENGALURU,
    val ayanamsha: AyanamshaType = AyanamshaType.LAHIRI,
    val masaSystem: MasaSystem = MasaSystem.AMANTA,
    val patrikaLanguage: PatrikaLanguage = PatrikaLanguage.EN,
    // Shared Astrologer / Purohit default profile (persisted under arunodaya_astrologer_profile)
    val astrologerProfile: AstrologerProfile = AstrologerProfile(),
    // One Page Horoscope dedicated tab state
    val horoscopeForm: OnePageHoroscopeFormState = OnePageHoroscopeFormState(),
    // Daily Panchanga dedicated tab state
    val dailyPanchangaDate: CivilDate = CivilDate.today(5.5),
    // Step 1: Participants & Readiness
    val businessMode: BusinessOpeningMode = BusinessOpeningMode.PROPRIETOR,
    val companyName: String = "",
    val companyDetectedSyllable: String = "",
    val companyManualOverride: Boolean = false,
    val companyNamaMatch: AvakahadaChakra.NamaMatch? = null,
    val participants: List<ParticipantInput> = MuhurthaSuiteEngine.defaultParticipantsFor(MuhurthaProfiles.VIVAHA),
    val readinessReports: List<YajamanaReadinessReport> = emptyList(),
    // Step 2: Personalized Date Range Scanner
    val startDate: CivilDate = CivilDate.today(5.5),
    val endDate: CivilDate = CivilDate.today(5.5).plusDays(60),
    val includeSunday: Boolean = false,
    val excludeBadChandrabala: Boolean = false,
    val sortOption: DateSortOption = DateSortOption.DATE_ASC,
    val isScanningDates: Boolean = false,
    val dateScanSummary: SuiteDateScanSummary? = null,
    val selectedDateResult: SuiteDateResult? = null,
    // Step 3: Exact Lagna & Panchaka Rahita Scanner
    val strictPanchakaRahita: Boolean = true,
    val scanStartHour: Int = 5,
    val scanEndHour: Int = 21,
    val minDurationMinutes: Int = 4,
    val useCustomScanBounds: Boolean = false,
    val isScanningLagna: Boolean = false,
    val muhurthaReport: SuiteMuhurthaScanReport? = null,
    val expandedWindowKey: String? = null,
    // Step 4: Multi-Select Shortlist & Swastishree Patrika
    val shortlist: List<SuiteMuhurthaWindow> = emptyList(),
    val patrikaMetadata: PatrikaMetadata = PatrikaMetadata(venueCity = GeoLocation.BENGALURU.name)
) {
    val activeProfile: MuhurthaProfile get() = MuhurthaProfiles.byId(selectedProfileId)

    val sortedPassingDates: List<SuiteDateResult>
        get() = dateScanSummary?.let { MuhurthaSuiteEngine.sortDates(it.passingDates, sortOption) }.orEmpty()

    val shortlistedKeys: Set<String>
        get() = shortlist.mapTo(mutableSetOf()) { it.shortlistKey }
}

class ArunodayaViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ArunodayaUiState())
    val uiState: StateFlow<ArunodayaUiState> = _uiState.asStateFlow()

    private var readinessJob: Job? = null
    private var dateScanJob: Job? = null
    private var lagnaScanJob: Job? = null

    init {
        recomputeReadiness()
    }

    // --- Global Settings ---

    fun updateLocation(location: GeoLocation) {
        _uiState.update {
            it.copy(
                location = location,
                muhurthaReport = null,
                patrikaMetadata = it.patrikaMetadata.copy(
                    venueCity = if (it.patrikaMetadata.venueCity == it.location.name || it.patrikaMetadata.venueCity.isBlank()) {
                        location.name
                    } else it.patrikaMetadata.venueCity
                )
            )
        }
        recomputeReadiness()
        if (_uiState.value.currentStep == 2) scanDates()
        if (_uiState.value.currentStep == 3 && _uiState.value.selectedDateResult != null) scanLagnaWindows()
    }

    fun toggleAyanamsha() {
        val next = if (_uiState.value.ayanamsha == AyanamshaType.LAHIRI) AyanamshaType.KP else AyanamshaType.LAHIRI
        updateAyanamsha(next)
    }

    fun updateAyanamsha(ayanamsha: AyanamshaType) {
        _uiState.update { it.copy(ayanamsha = ayanamsha, muhurthaReport = null) }
        recomputeReadiness()
        if (_uiState.value.currentStep == 2) scanDates()
        if (_uiState.value.currentStep == 3 && _uiState.value.selectedDateResult != null) scanLagnaWindows()
    }

    fun toggleMasaSystem() {
        val next = if (_uiState.value.masaSystem == MasaSystem.AMANTA) MasaSystem.PURNIMANTA else MasaSystem.AMANTA
        updateMasaSystem(next)
    }

    fun updateMasaSystem(masaSystem: MasaSystem) {
        _uiState.update { it.copy(masaSystem = masaSystem) }
        if (_uiState.value.dateScanSummary != null) scanDates()
        if (_uiState.value.muhurthaReport != null) scanLagnaWindows()
    }

    fun setPatrikaLanguage(language: PatrikaLanguage) {
        _uiState.update { it.copy(patrikaLanguage = language) }
    }

    fun updateAstrologerProfile(profile: AstrologerProfile) {
        val clean = profile.normalized()
        val hasProfile = clean.hasAnyDetails
        _uiState.update {
            it.copy(
                astrologerProfile = clean,
                horoscopeForm = it.horoscopeForm.copy(includeAstrologerInPdf = hasProfile),
                patrikaMetadata = it.patrikaMetadata.copy(
                    astrologerSignature = clean.formattedSignature(),
                    includeAstrologerInPdf = hasProfile
                )
            )
        }
    }

    // --- Navigation ---

    fun selectSection(section: AppSection) {
        _uiState.update { it.copy(activeSection = section) }
    }

    fun updateHoroscopeForm(form: OnePageHoroscopeFormState) {
        _uiState.update { it.copy(horoscopeForm = form) }
    }

    fun updateDailyPanchangaDate(date: CivilDate) {
        _uiState.update { it.copy(dailyPanchangaDate = date) }
    }

    fun setHoroscopeStage(stage: Int) {
        val clamped = stage.coerceIn(1, 3)
        _uiState.update { it.copy(horoscopeForm = it.horoscopeForm.copy(stage = clamped)) }
    }

    fun goToStep(step: Int) {
        val clamped = step.coerceIn(1, 4)
        val state = _uiState.value
        if (clamped == 3 && state.selectedDateResult == null) return
        _uiState.update { it.copy(activeSection = AppSection.MUHURTHA_SUITE, currentStep = clamped) }
        if (clamped == 2 && state.dateScanSummary == null && !state.isScanningDates) {
            scanDates()
        } else if (clamped == 3 && state.muhurthaReport == null && !state.isScanningLagna && state.selectedDateResult != null) {
            scanLagnaWindows()
        }
    }

    fun goBackStep() {
        val s = _uiState.value
        if (s.activeSection == AppSection.PARIHARA || s.activeSection == AppSection.DAILY_PANCHANGA) {
            selectSection(AppSection.MUHURTHA_SUITE)
            return
        }
        if (s.activeSection == AppSection.ONE_PAGE_HOROSCOPE) {
            if (s.horoscopeForm.stage > 1) {
                setHoroscopeStage(s.horoscopeForm.stage - 1)
            } else {
                selectSection(AppSection.MUHURTHA_SUITE)
            }
            return
        }
        val curr = s.currentStep
        if (curr > 1) {
            _uiState.update { it.copy(currentStep = curr - 1) }
        }
    }

    // --- Step 1: Profile & Yajamana Evaluation ---

    fun selectProfile(profileId: MuhurthaProfileId) {
        if (profileId == _uiState.value.selectedProfileId) return
        val profile = MuhurthaProfiles.byId(profileId)
        val defaults = MuhurthaSuiteEngine.defaultParticipantsFor(profile, _uiState.value.businessMode)
        _uiState.update {
            it.copy(
                selectedProfileId = profileId,
                participants = defaults,
                dateScanSummary = null,
                selectedDateResult = null,
                muhurthaReport = null,
                expandedWindowKey = null
            )
        }
        if (profileId == MuhurthaProfileId.BUSINESS_OPENING &&
            _uiState.value.businessMode == BusinessOpeningMode.COMPANY &&
            _uiState.value.companyName.isNotBlank()
        ) {
            updateCompanyName(_uiState.value.companyName)
            return
        }
        recomputeReadiness()
    }

    fun selectBusinessMode(mode: BusinessOpeningMode) {
        val state = _uiState.value
        if (mode == state.businessMode && state.selectedProfileId == MuhurthaProfileId.BUSINESS_OPENING) return
        val profile = MuhurthaProfiles.BUSINESS_OPENING
        val defaults = MuhurthaSuiteEngine.defaultParticipantsFor(profile, mode)
        _uiState.update {
            it.copy(
                selectedProfileId = MuhurthaProfileId.BUSINESS_OPENING,
                businessMode = mode,
                participants = defaults,
                dateScanSummary = null,
                selectedDateResult = null,
                muhurthaReport = null,
                expandedWindowKey = null
            )
        }
        if (mode == BusinessOpeningMode.COMPANY && state.companyName.isNotBlank()) {
            updateCompanyName(state.companyName)
            return
        }
        recomputeReadiness()
    }

    fun updateCompanyName(name: String) {
        val match = AvakahadaChakra.deriveFromName(name)
        _uiState.update { state ->
            val clearOverride = name.isBlank()
            val manual = if (clearOverride) false else state.companyManualOverride
            val updatedParticipants = state.participants.map { p ->
                if (p.id == "company") {
                    if (!manual && match != null) {
                        p.copy(
                            name = name,
                            useBirthDetails = false,
                            manualNakshatra = match.nakshatra,
                            manualPada = match.pada.coerceIn(1, 4),
                            manualRashi = match.nakshatra.rashiForPada(match.pada)
                        )
                    } else {
                        p.copy(name = name)
                    }
                } else p
            }
            state.copy(
                companyName = name,
                companyDetectedSyllable = match?.matchedSyllable.orEmpty(),
                companyNamaMatch = match,
                companyManualOverride = manual,
                participants = updatedParticipants,
                dateScanSummary = null,
                muhurthaReport = null
            )
        }
        recomputeReadiness()
    }

    fun resetCompanyAutoNama() {
        val match = AvakahadaChakra.deriveFromName(_uiState.value.companyName)
        _uiState.update { state ->
            val updatedParticipants = state.participants.map { p ->
                if (p.id == "company" && match != null) {
                    p.copy(
                        useBirthDetails = false,
                        manualNakshatra = match.nakshatra,
                        manualPada = match.pada.coerceIn(1, 4),
                        manualRashi = match.nakshatra.rashiForPada(match.pada)
                    )
                } else p
            }
            state.copy(
                companyManualOverride = false,
                companyDetectedSyllable = match?.matchedSyllable.orEmpty(),
                companyNamaMatch = match,
                participants = updatedParticipants,
                dateScanSummary = null,
                muhurthaReport = null
            )
        }
        recomputeReadiness()
    }

    fun updateParticipant(updated: ParticipantInput) {
        _uiState.update { state ->
            state.copy(
                participants = state.participants.map { if (it.id == updated.id) updated else it },
                dateScanSummary = null,
                muhurthaReport = null
            )
        }
        recomputeReadiness()
    }

    fun updateParticipantNakshatra(id: String, nakshatra: Nakshatra) {
        _uiState.update { state ->
            val isCompanyOverride = id == "company" && state.selectedProfileId == MuhurthaProfileId.BUSINESS_OPENING
            val derivedRashi = nakshatra.rashiForPada(1)
            state.copy(
                companyManualOverride = if (isCompanyOverride) true else state.companyManualOverride,
                participants = state.participants.map { p ->
                    if (p.id == id) {
                        p.copy(
                            useBirthDetails = false,
                            manualNakshatra = nakshatra,
                            manualPada = 1,
                            manualRashi = derivedRashi
                        )
                    } else p
                },
                dateScanSummary = null,
                muhurthaReport = null
            )
        }
        recomputeReadiness()
    }

    fun updateParticipantPada(id: String, pada: Int) {
        val safePada = pada.coerceIn(1, 4)
        _uiState.update { state ->
            val isCompanyOverride = id == "company" && state.selectedProfileId == MuhurthaProfileId.BUSINESS_OPENING
            state.copy(
                companyManualOverride = if (isCompanyOverride) true else state.companyManualOverride,
                participants = state.participants.map { p ->
                    if (p.id == id) {
                        val derivedRashi = p.manualNakshatra.rashiForPada(safePada)
                        p.copy(
                            useBirthDetails = false,
                            manualPada = safePada,
                            manualRashi = derivedRashi
                        )
                    } else p
                },
                dateScanSummary = null,
                muhurthaReport = null
            )
        }
        recomputeReadiness()
    }

    fun updateParticipantRashi(id: String, rashi: Rashi) {
        _uiState.update { state ->
            val isCompanyOverride = id == "company" && state.selectedProfileId == MuhurthaProfileId.BUSINESS_OPENING
            state.copy(
                companyManualOverride = if (isCompanyOverride) true else state.companyManualOverride,
                participants = state.participants.map { p ->
                    if (p.id == id && rashi in p.manualNakshatra.validRashis) {
                        val matchingPada = (1..4).firstOrNull { p.manualNakshatra.rashiForPada(it) == rashi } ?: p.manualPada
                        p.copy(
                            useBirthDetails = false,
                            manualPada = matchingPada,
                            manualRashi = p.manualNakshatra.rashiForPada(matchingPada)
                        )
                    } else p
                },
                dateScanSummary = null,
                muhurthaReport = null
            )
        }
        recomputeReadiness()
    }

    private fun recomputeReadiness() {
        readinessJob?.cancel()
        val s = _uiState.value
        readinessJob = viewModelScope.launch {
            val reports = withContext(Dispatchers.Default) {
                MuhurthaSuiteEngine.evaluateYajamanaReadiness(
                    participants = s.participants,
                    referenceDate = s.startDate,
                    location = s.location,
                    ayanamsha = s.ayanamsha
                )
            }
            _uiState.update { it.copy(readinessReports = reports) }
        }
    }

    fun proceedToStep2() {
        _uiState.update { it.copy(currentStep = 2) }
        scanDates()
    }

    // --- Step 2: Personalized Date Range Scanner ---

    fun updateStartDate(date: CivilDate) {
        _uiState.update { state ->
            val adjustedEnd = if (state.endDate < date) date.plusDays(45) else state.endDate
            state.copy(startDate = date, endDate = adjustedEnd)
        }
        recomputeReadiness()
    }

    fun updateEndDate(date: CivilDate) {
        _uiState.update { state ->
            state.copy(endDate = if (date < state.startDate) state.startDate else date)
        }
    }

    fun applyQuickDateSpan(days: Int) {
        _uiState.update { it.copy(endDate = it.startDate.plusDays(days)) }
        scanDates()
    }

    fun toggleIncludeSunday(include: Boolean) {
        _uiState.update { it.copy(includeSunday = include) }
        scanDates()
    }

    fun toggleExcludeBadChandrabala(exclude: Boolean) {
        _uiState.update { it.copy(excludeBadChandrabala = exclude) }
        scanDates()
    }

    fun updateSortOption(option: DateSortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun scanDates() {
        dateScanJob?.cancel()
        val s = _uiState.value
        _uiState.update { it.copy(isScanningDates = true) }
        dateScanJob = viewModelScope.launch {
            val readiness = withContext(Dispatchers.Default) {
                MuhurthaSuiteEngine.evaluateYajamanaReadiness(
                    participants = s.participants,
                    referenceDate = s.startDate,
                    location = s.location,
                    ayanamsha = s.ayanamsha
                )
            }
            val summary = withContext(Dispatchers.Default) {
                MuhurthaSuiteEngine.scanPersonalizedDates(
                    profile = s.activeProfile,
                    participants = readiness,
                    startDate = s.startDate,
                    endDate = s.endDate,
                    location = s.location,
                    ayanamsha = s.ayanamsha,
                    masaSystem = s.masaSystem,
                    includeSunday = s.includeSunday,
                    excludeBadChandrabala = s.excludeBadChandrabala
                )
            }
            _uiState.update {
                it.copy(
                    readinessReports = readiness,
                    isScanningDates = false,
                    dateScanSummary = summary
                )
            }
        }
    }

    fun selectDateForStep3(dateResult: SuiteDateResult) {
        _uiState.update {
            it.copy(
                selectedDateResult = dateResult,
                muhurthaReport = null,
                expandedWindowKey = null,
                useCustomScanBounds = false,
                currentStep = 3
            )
        }
        scanLagnaWindows()
    }

    // --- Step 3: Exact Lagna & Panchaka Rahita Scanner ---

    fun updateScanHours(startHour: Int, endHour: Int) {
        val safeStart = startHour.coerceIn(0, 23)
        val safeEnd = endHour.coerceIn(safeStart + 1, 24)
        _uiState.update { it.copy(scanStartHour = safeStart, scanEndHour = safeEnd, useCustomScanBounds = true) }
    }

    fun applyHourPreset(startHour: Int, endHour: Int) {
        updateScanHours(startHour, endHour)
        scanLagnaWindows()
    }

    fun updateMinDuration(minutes: Int) {
        _uiState.update { it.copy(minDurationMinutes = minutes.coerceIn(1, 30)) }
        scanLagnaWindows()
    }

    fun setStrictPanchakaRahita(strict: Boolean) {
        _uiState.update { it.copy(strictPanchakaRahita = strict) }
        scanLagnaWindows()
    }

    fun toggleWindowExpanded(shortlistKey: String) {
        _uiState.update { state ->
            state.copy(expandedWindowKey = if (state.expandedWindowKey == shortlistKey) null else shortlistKey)
        }
    }

    fun scanLagnaWindows() {
        val state = _uiState.value
        val selected = state.selectedDateResult ?: return
        lagnaScanJob?.cancel()
        _uiState.update { it.copy(isScanningLagna = true, expandedWindowKey = null) }
        lagnaScanJob = viewModelScope.launch {
            val bizCtx = if (state.selectedProfileId == MuhurthaProfileId.BUSINESS_OPENING) {
                BusinessOpeningContext(
                    mode = state.businessMode,
                    companyName = state.companyName.trim(),
                    detectedSyllable = state.companyDetectedSyllable,
                    isManualOverride = state.companyManualOverride
                )
            } else null
            val report = withContext(Dispatchers.Default) {
                MuhurthaSuiteEngine.scanExactMuhurthaWindows(
                    profile = state.activeProfile,
                    dateResult = selected,
                    participants = state.readinessReports,
                    location = state.location,
                    ayanamsha = state.ayanamsha,
                    masaSystem = state.masaSystem,
                    strictPanchakaRahita = state.strictPanchakaRahita,
                    startHour = state.scanStartHour,
                    endHour = state.scanEndHour,
                    minDurationMinutes = state.minDurationMinutes,
                    useDaytimeBounds = !state.useCustomScanBounds,
                    businessContext = bizCtx
                )
            }
            _uiState.update {
                it.copy(
                    isScanningLagna = false,
                    muhurthaReport = report,
                    expandedWindowKey = report.windows.firstOrNull()?.shortlistKey
                )
            }
        }
    }

    fun toggleShortlist(window: SuiteMuhurthaWindow) {
        _uiState.update { state ->
            val exists = state.shortlist.any { it.shortlistKey == window.shortlistKey }
            val updated = if (exists) {
                state.shortlist.filterNot { it.shortlistKey == window.shortlistKey }
            } else {
                state.shortlist + window
            }
            state.copy(shortlist = updated)
        }
    }

    // --- Step 4: Patrika Review & Metadata ---

    fun removeShortlistItem(shortlistKey: String) {
        _uiState.update { state ->
            state.copy(shortlist = state.shortlist.filterNot { it.shortlistKey == shortlistKey })
        }
    }

    fun moveShortlistItem(index: Int, delta: Int) {
        _uiState.update { state ->
            val list = state.shortlist.toMutableList()
            val target = index + delta
            if (index !in list.indices || target !in list.indices) return@update state
            val item = list.removeAt(index)
            list.add(target, item)
            state.copy(shortlist = list)
        }
    }

    fun updatePatrikaMetadata(metadata: PatrikaMetadata) {
        _uiState.update { it.copy(patrikaMetadata = metadata) }
    }
}
