package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.astrology.MasaSystem
import com.example.astrology.PatrikaLanguage
import com.example.ui.AppSection
import com.example.ui.ArunodayaViewModel
import com.example.ui.components.ArunodayaTopBar
import com.example.ui.components.LocationConfigDialog
import com.example.ui.screens.OnePageHoroscopeScreen
import com.example.ui.screens.Step1ProfileScreen
import com.example.ui.screens.Step2SuiteDatesScreen
import com.example.ui.screens.Step3SuiteLagnaScreen
import com.example.ui.screens.Step4PatrikaScreen
import com.example.ui.theme.VivahaMuhurthaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            VivahaMuhurthaTheme {
                ArunodayaStudioApp()
            }
        }
    }
}

@Composable
fun ArunodayaStudioApp(
    viewModel: ArunodayaViewModel = viewModel()
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("arunodaya_prefs", Context.MODE_PRIVATE) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showLocationDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        prefs.getString("patrika_language", null)?.let { code ->
            viewModel.setPatrikaLanguage(PatrikaLanguage.fromCode(code))
        }
        prefs.getString("masa_system", null)?.let { ms ->
            runCatching { MasaSystem.valueOf(ms) }.getOrNull()?.let { viewModel.updateMasaSystem(it) }
        }
        val savedAstroName = prefs.getString("astrologer_name", "") ?: ""
        val savedAstroContact = prefs.getString("astrologer_contact", "") ?: ""
        if (savedAstroName.isNotEmpty() || savedAstroContact.isNotEmpty()) {
            viewModel.updateHoroscopeForm(
                state.horoscopeForm.copy(
                    astrologerName = savedAstroName,
                    astrologerContact = savedAstroContact
                )
            )
        }
    }

    BackHandler(enabled = state.activeSection == AppSection.ONE_PAGE_HOROSCOPE || state.currentStep > 1) {
        viewModel.goBackStep()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            .union(WindowInsets.ime),
        topBar = {
            ArunodayaTopBar(
                activeSection = state.activeSection,
                currentStep = state.currentStep,
                hasSelectedDate = state.selectedDateResult != null,
                shortlistCount = state.shortlist.size,
                location = state.location,
                ayanamsha = state.ayanamsha,
                masaSystem = state.masaSystem,
                patrikaLanguage = state.patrikaLanguage,
                onOpenLocationDialog = { showLocationDialog = true },
                onToggleAyanamsha = viewModel::toggleAyanamsha,
                onToggleMasaSystem = {
                    val next = if (state.masaSystem == MasaSystem.AMANTA) MasaSystem.PURNIMANTA else MasaSystem.AMANTA
                    prefs.edit().putString("masa_system", next.name).apply()
                    viewModel.updateMasaSystem(next)
                },
                onLanguageSelected = { lang ->
                    prefs.edit().putString("patrika_language", lang.code).apply()
                    viewModel.setPatrikaLanguage(lang)
                },
                onSectionSelected = viewModel::selectSection,
                onStepSelected = viewModel::goToStep
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = state.activeSection to state.currentStep,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "arunodaya_step_transition",
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
            ) { (section, step) ->
                if (section == AppSection.ONE_PAGE_HOROSCOPE) {
                    OnePageHoroscopeScreen(
                        form = state.horoscopeForm,
                        ayanamsha = state.ayanamsha,
                        masaSystem = state.masaSystem,
                        language = state.patrikaLanguage,
                        onUpdateForm = { updated ->
                            if (updated.astrologerName != state.horoscopeForm.astrologerName ||
                                updated.astrologerContact != state.horoscopeForm.astrologerContact
                            ) {
                                prefs.edit()
                                    .putString("astrologer_name", updated.astrologerName)
                                    .putString("astrologer_contact", updated.astrologerContact)
                                    .apply()
                            }
                            viewModel.updateHoroscopeForm(updated)
                        },
                        onStageChange = viewModel::setHoroscopeStage
                    )
                } else {
                    when (step) {
                        1 -> Step1ProfileScreen(
                            state = state,
                            onSelectProfile = viewModel::selectProfile,
                            onUpdateParticipant = viewModel::updateParticipant,
                            onUpdateNakshatra = viewModel::updateParticipantNakshatra,
                            onUpdateRashi = viewModel::updateParticipantRashi,
                            onProceedToStep2 = viewModel::proceedToStep2
                        )
                        2 -> Step2SuiteDatesScreen(
                            state = state,
                            onStartDateChange = viewModel::updateStartDate,
                            onEndDateChange = viewModel::updateEndDate,
                            onQuickSpan = viewModel::applyQuickDateSpan,
                            onToggleSunday = viewModel::toggleIncludeSunday,
                            onToggleExcludeBadChandra = viewModel::toggleExcludeBadChandrabala,
                            onSortChange = viewModel::updateSortOption,
                            onScanDates = viewModel::scanDates,
                            onSelectDate = viewModel::selectDateForStep3,
                            onBackToStep1 = { viewModel.goToStep(1) }
                        )
                        3 -> Step3SuiteLagnaScreen(
                            state = state,
                            onHourRangeChange = viewModel::updateScanHours,
                            onApplyHourPreset = viewModel::applyHourPreset,
                            onMinDurationChange = viewModel::updateMinDuration,
                            onToggleStrictPanchaka = viewModel::setStrictPanchakaRahita,
                            onScanLagna = viewModel::scanLagnaWindows,
                            onToggleExpanded = viewModel::toggleWindowExpanded,
                            onToggleShortlist = viewModel::toggleShortlist,
                            onBackToStep2 = { viewModel.goToStep(2) },
                            onProceedToPatrika = { viewModel.goToStep(4) }
                        )
                        else -> Step4PatrikaScreen(
                            state = state,
                            onLanguageSelected = { lang ->
                                prefs.edit().putString("patrika_language", lang.code).apply()
                                viewModel.setPatrikaLanguage(lang)
                            },
                            onMetadataChange = viewModel::updatePatrikaMetadata,
                            onMoveItem = viewModel::moveShortlistItem,
                            onRemoveItem = viewModel::removeShortlistItem,
                            onGoToDates = { viewModel.goToStep(2) }
                        )
                    }
                }
            }
        }
    }

    if (showLocationDialog) {
        LocationConfigDialog(
            current = state.location,
            onDismiss = { showLocationDialog = false },
            onApply = { loc ->
                viewModel.updateLocation(loc)
                showLocationDialog = false
            }
        )
    }
}
