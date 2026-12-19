package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.astrology.Nakshatra
import com.example.astrology.Rashi
import com.example.astrology.VivahaScannerService
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VivahaUiState(
    val currentStep: Int = 1, // 1, 2, or 3
    val language: AppLanguage = AppLanguage.EN,
    // Step 1 config & results
    val startDate: CivilDate = CivilDate.today(5.5),
    val endDate: CivilDate = CivilDate.today(5.5).plusDays(60),
    val location: GeoLocation = GeoLocation.BENGALURU,
    val ayanamsha: AyanamshaType = AyanamshaType.LAHIRI,
    val includeSunday: Boolean = false,
    val isScanningDates: Boolean = false,
    val dateScanSummary: VivahaScannerService.DateScanSummary? = null,
    // Step 2 selection & couple compatibility
    val selectedDateResult: VivahaScannerService.AuspiciousDateResult? = null,
    val groomBirthDetails: VivahaScannerService.PartnerBirthDetails = VivahaScannerService.PartnerBirthDetails(),
    val brideBirthDetails: VivahaScannerService.PartnerBirthDetails = VivahaScannerService.PartnerBirthDetails(),
    val groomNakshatra: Nakshatra = Nakshatra.ROHINI,
    val groomRashi: Rashi = Rashi.VRISHABHA,
    val brideNakshatra: Nakshatra = Nakshatra.HASTA,
    val brideRashi: Rashi = Rashi.KANYA,
    val coupleReport: VivahaScannerService.CoupleCompatibilityReport? = null,
    // Step 3 config & results
    val scanStartHour: Int = 5,
    val scanEndHour: Int = 20,
    val minDurationMinutes: Int = 4,
    val isScanningMuhurtha: Boolean = false,
    val muhurthaReport: VivahaScannerService.MuhurthaScanReport? = null,
    val expandedWindowKey: Int? = null
)

class VivahaViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(VivahaUiState())
    val uiState: StateFlow<VivahaUiState> = _uiState.asStateFlow()

    private var dateScanJob: Job? = null
    private var muhurthaScanJob: Job? = null

    init {
        scanDateRange()
    }

    fun setLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
    }

    fun goToStep(step: Int) {
        val state = _uiState.value
        val clamped = step.coerceIn(1, 3)
        if (clamped >= 2 && state.selectedDateResult == null) return
        _uiState.update { it.copy(currentStep = clamped) }
        if (clamped == 3 && state.muhurthaReport == null && !state.isScanningMuhurtha) {
            scanMuhurthaWindows()
        }
    }

    fun goBackStep() {
        val current = _uiState.value.currentStep
        if (current > 1) {
            _uiState.update { it.copy(currentStep = current - 1) }
        }
    }

    // --- Step 1 actions ---

    fun updateStartDate(date: CivilDate) {
        _uiState.update { state ->
            val adjustedEnd = if (state.endDate < date) date.plusDays(30) else state.endDate
            state.copy(startDate = date, endDate = adjustedEnd)
        }
    }

    fun updateEndDate(date: CivilDate) {
        _uiState.update { state ->
            val safeEnd = if (date < state.startDate) state.startDate else date
            state.copy(endDate = safeEnd)
        }
    }

    fun applyQuickDateSpan(days: Int) {
        _uiState.update { state ->
            state.copy(endDate = state.startDate.plusDays(days))
        }
        scanDateRange()
    }

    fun updateLocation(location: GeoLocation) {
        _uiState.update { it.copy(location = location, muhurthaReport = null) }
        scanDateRange()
    }

    fun updateAyanamsha(ayanamsha: AyanamshaType) {
        _uiState.update { it.copy(ayanamsha = ayanamsha, muhurthaReport = null) }
        scanDateRange()
    }

    fun toggleIncludeSunday(include: Boolean) {
        _uiState.update { it.copy(includeSunday = include) }
        scanDateRange()
    }

    fun scanDateRange() {
        dateScanJob?.cancel()
        val s = _uiState.value
        _uiState.update { it.copy(isScanningDates = true) }
        dateScanJob = viewModelScope.launch {
            val summary = withContext(Dispatchers.Default) {
                VivahaScannerService.scanDateRange(
                    startDate = s.startDate,
                    endDate = s.endDate,
                    location = s.location,
                    ayanamsha = s.ayanamsha,
                    includeSunday = s.includeSunday
                )
            }
            _uiState.update { state ->
                state.copy(
                    isScanningDates = false,
                    dateScanSummary = summary
                )
            }
        }
    }

    fun selectDateForStep2(result: VivahaScannerService.AuspiciousDateResult) {
        val state = _uiState.value
        val report = VivahaScannerService.evaluateCoupleCompatibility(
            date = result.date,
            location = state.location,
            ayanamsha = state.ayanamsha,
            transitNakshatra = result.nakshatra,
            transitRashi = result.moonRashi,
            groomNakshatra = state.groomNakshatra,
            groomRashi = state.groomRashi,
            brideNakshatra = state.brideNakshatra,
            brideRashi = state.brideRashi,
            groomBirthDetails = state.groomBirthDetails,
            brideBirthDetails = state.brideBirthDetails
        )
        _uiState.update {
            it.copy(
                selectedDateResult = result,
                groomNakshatra = report.groom.janmaNakshatra,
                groomRashi = report.groom.janmaRashi,
                brideNakshatra = report.bride.janmaNakshatra,
                brideRashi = report.bride.janmaRashi,
                coupleReport = report,
                muhurthaReport = null,
                expandedWindowKey = null,
                currentStep = 2
            )
        }
    }

    // --- Step 2 actions ---

    fun updateGroomBirthDetails(details: VivahaScannerService.PartnerBirthDetails) {
        _uiState.update { it.copy(groomBirthDetails = details) }
        recomputeCoupleCompatibility()
    }

    fun updateBrideBirthDetails(details: VivahaScannerService.PartnerBirthDetails) {
        _uiState.update { it.copy(brideBirthDetails = details) }
        recomputeCoupleCompatibility()
    }

    fun updateGroomNakshatra(nakshatra: Nakshatra) {
        _uiState.update { state ->
            val validRashi = if (state.groomRashi in nakshatra.validRashis) {
                state.groomRashi
            } else {
                nakshatra.validRashis.first()
            }
            state.copy(
                groomBirthDetails = state.groomBirthDetails.copy(birthDate = null),
                groomNakshatra = nakshatra,
                groomRashi = validRashi
            )
        }
        recomputeCoupleCompatibility()
    }

    fun updateGroomRashi(rashi: Rashi) {
        val state = _uiState.value
        if (rashi !in state.groomNakshatra.validRashis) return
        _uiState.update {
            it.copy(
                groomBirthDetails = it.groomBirthDetails.copy(birthDate = null),
                groomRashi = rashi
            )
        }
        recomputeCoupleCompatibility()
    }

    fun updateBrideNakshatra(nakshatra: Nakshatra) {
        _uiState.update { state ->
            val validRashi = if (state.brideRashi in nakshatra.validRashis) {
                state.brideRashi
            } else {
                nakshatra.validRashis.first()
            }
            state.copy(
                brideBirthDetails = state.brideBirthDetails.copy(birthDate = null),
                brideNakshatra = nakshatra,
                brideRashi = validRashi
            )
        }
        recomputeCoupleCompatibility()
    }

    fun updateBrideRashi(rashi: Rashi) {
        val state = _uiState.value
        if (rashi !in state.brideNakshatra.validRashis) return
        _uiState.update {
            it.copy(
                brideBirthDetails = it.brideBirthDetails.copy(birthDate = null),
                brideRashi = rashi
            )
        }
        recomputeCoupleCompatibility()
    }

    private fun recomputeCoupleCompatibility() {
        val state = _uiState.value
        val selected = state.selectedDateResult ?: return
        val report = VivahaScannerService.evaluateCoupleCompatibility(
            date = selected.date,
            location = state.location,
            ayanamsha = state.ayanamsha,
            transitNakshatra = selected.nakshatra,
            transitRashi = selected.moonRashi,
            groomNakshatra = state.groomNakshatra,
            groomRashi = state.groomRashi,
            brideNakshatra = state.brideNakshatra,
            brideRashi = state.brideRashi,
            groomBirthDetails = state.groomBirthDetails,
            brideBirthDetails = state.brideBirthDetails
        )
        _uiState.update {
            it.copy(
                groomNakshatra = report.groom.janmaNakshatra,
                groomRashi = report.groom.janmaRashi,
                brideNakshatra = report.bride.janmaNakshatra,
                brideRashi = report.bride.janmaRashi,
                coupleReport = report
            )
        }
    }

    fun proceedToStep3() {
        if (_uiState.value.selectedDateResult == null) return
        _uiState.update { it.copy(currentStep = 3) }
        scanMuhurthaWindows()
    }

    // --- Step 3 actions ---

    fun updateScanHours(startHour: Int, endHour: Int) {
        val safeStart = startHour.coerceIn(0, 23)
        val safeEnd = endHour.coerceIn(safeStart + 1, 24)
        _uiState.update { it.copy(scanStartHour = safeStart, scanEndHour = safeEnd) }
    }

    fun applyHourPreset(startHour: Int, endHour: Int) {
        updateScanHours(startHour, endHour)
        scanMuhurthaWindows()
    }

    fun updateMinDuration(minutes: Int) {
        _uiState.update { it.copy(minDurationMinutes = minutes.coerceIn(1, 30)) }
        scanMuhurthaWindows()
    }

    fun toggleWindowExpanded(startMinuteOfDay: Int) {
        _uiState.update { state ->
            val next = if (state.expandedWindowKey == startMinuteOfDay) null else startMinuteOfDay
            state.copy(expandedWindowKey = next)
        }
    }

    fun scanMuhurthaWindows() {
        val state = _uiState.value
        val selected = state.selectedDateResult ?: return
        muhurthaScanJob?.cancel()
        _uiState.update { it.copy(isScanningMuhurtha = true, expandedWindowKey = null) }

        muhurthaScanJob = viewModelScope.launch {
            val report = withContext(Dispatchers.Default) {
                VivahaScannerService.scanMuhurthaWindows(
                    date = selected.date,
                    location = state.location,
                    ayanamsha = state.ayanamsha,
                    startHour = state.scanStartHour,
                    endHour = state.scanEndHour,
                    minDurationMinutes = state.minDurationMinutes
                )
            }
            _uiState.update { current ->
                current.copy(
                    isScanningMuhurtha = false,
                    muhurthaReport = report,
                    expandedWindowKey = report.windows.firstOrNull()?.startMinuteOfDay
                )
            }
        }
    }
}
