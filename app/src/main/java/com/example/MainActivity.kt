package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.astrology.AstrologerProfile
import com.example.astrology.MasaSystem
import com.example.astrology.PatrikaLanguage
import com.example.ui.AppSection
import com.example.ui.ArunodayaViewModel
import com.example.ui.components.ArunodayaTopBar
import com.example.ui.components.AstrologerProfileDialog
import com.example.ui.components.LocationConfigDialog
import com.example.parihara.PariharaViewModel
import com.example.ui.screens.DailyPanchangaScreen
import com.example.ui.screens.OnePageHoroscopeScreen
import com.example.ui.screens.PariharaScreen
import com.example.ui.screens.Step1ProfileScreen
import com.example.ui.screens.Step2SuiteDatesScreen
import com.example.ui.screens.Step3SuiteLagnaScreen
import com.example.ui.screens.Step4PatrikaScreen
import com.example.ui.theme.VivahaMuhurthaTheme

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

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
    viewModel: ArunodayaViewModel = viewModel(),
    pariharaViewModel: PariharaViewModel = viewModel()
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("arunodaya_prefs", Context.MODE_PRIVATE) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pariharaState by pariharaViewModel.uiState.collectAsStateWithLifecycle()
    var showLocationDialog by remember { mutableStateOf(false) }
    var showAstrologerDialog by remember { mutableStateOf(false) }
    var isHeaderCompact by remember { mutableStateOf(false) }
    var scrollAccumPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val compactThresholdPx = remember(density) { with(density) { 40.dp.toPx() } }
    val expandThresholdPx = remember(density) { with(density) { 10.dp.toPx() } }

    LaunchedEffect(state.activeSection, state.currentStep) {
        scrollAccumPx = 0f
        isHeaderCompact = false
    }

    val headerScrollConnection = remember(compactThresholdPx, expandThresholdPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Only adjust from vertical scrolling; ignore small jitter with hysteresis
                if (available.y > 0f && consumed.y == 0f) {
                    // Reached the very top of the scroll container
                    scrollAccumPx = 0f
                    isHeaderCompact = false
                } else if (consumed.y != 0f) {
                    scrollAccumPx = (scrollAccumPx - consumed.y).coerceIn(0f, compactThresholdPx * 4f)
                    if (!isHeaderCompact && scrollAccumPx > compactThresholdPx) {
                        isHeaderCompact = true
                    } else if (isHeaderCompact && scrollAccumPx < expandThresholdPx) {
                        isHeaderCompact = false
                    }
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(Unit) {
        prefs.getString("patrika_language", null)?.let { code ->
            viewModel.setPatrikaLanguage(PatrikaLanguage.fromCode(code))
        }
        prefs.getString("masa_system", null)?.let { ms ->
            runCatching { MasaSystem.valueOf(ms) }.getOrNull()?.let { viewModel.updateMasaSystem(it) }
        }
        val savedProfile = AstrologerProfile.load(prefs)
        viewModel.updateAstrologerProfile(savedProfile)
        pariharaViewModel.restoreSessionIfPresent(context)
    }

    LaunchedEffect(pariharaState.isAuthorized, state.activeSection) {
        if (state.activeSection == AppSection.PARIHARA && !pariharaState.isAuthorized) {
            viewModel.selectSection(AppSection.MUHURTHA_SUITE)
        }
    }

    BackHandler(
        enabled = state.activeSection == AppSection.ONE_PAGE_HOROSCOPE ||
            state.activeSection == AppSection.DAILY_PANCHANGA ||
            state.activeSection == AppSection.PARIHARA ||
            state.currentStep > 1
    ) {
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
                hasAstrologerProfile = state.astrologerProfile.hasAnyDetails,
                isPractitionerAuthorized = pariharaState.isAuthorized,
                isCompact = isHeaderCompact,
                onOpenLocationDialog = { showLocationDialog = true },
                onOpenAstrologerDialog = { showAstrologerDialog = true },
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
                .nestedScroll(headerScrollConnection)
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
                if (section == AppSection.PARIHARA && pariharaState.isAuthorized) {
                    PariharaScreen(
                        state = pariharaState,
                        astrologerProfile = state.astrologerProfile,
                        defaultLanguageCode = state.patrikaLanguage.code,
                        activeHoroscopeForm = state.horoscopeForm,
                        ayanamsha = state.ayanamsha,
                        masaSystem = state.masaSystem,
                        language = state.patrikaLanguage,
                        defaultLocation = state.location,
                        viewModel = pariharaViewModel,
                        onOpenAstrologerDialog = { showAstrologerDialog = true }
                    )
                } else if (section == AppSection.DAILY_PANCHANGA) {
                    DailyPanchangaScreen(
                        selectedDate = state.dailyPanchangaDate,
                        location = state.location,
                        ayanamsha = state.ayanamsha,
                        onDateChange = viewModel::updateDailyPanchangaDate,
                        onOpenLocationDialog = { showLocationDialog = true }
                    )
                } else if (section == AppSection.ONE_PAGE_HOROSCOPE) {
                    OnePageHoroscopeScreen(
                        form = state.horoscopeForm,
                        astrologerProfile = state.astrologerProfile,
                        ayanamsha = state.ayanamsha,
                        masaSystem = state.masaSystem,
                        language = state.patrikaLanguage,
                        onUpdateForm = viewModel::updateHoroscopeForm,
                        onOpenAstrologerDialog = { showAstrologerDialog = true },
                        onStageChange = viewModel::setHoroscopeStage
                    )
                } else {
                    when (step) {
                        1 -> Step1ProfileScreen(
                            state = state,
                            onSelectProfile = viewModel::selectProfile,
                            onSelectBusinessMode = viewModel::selectBusinessMode,
                            onUpdateCompanyName = viewModel::updateCompanyName,
                            onResetCompanyAutoNama = viewModel::resetCompanyAutoNama,
                            onUpdateParticipant = viewModel::updateParticipant,
                            onUpdateNakshatra = viewModel::updateParticipantNakshatra,
                            onUpdatePada = viewModel::updateParticipantPada,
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
                            onOpenAstrologerDialog = { showAstrologerDialog = true },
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

    if (showAstrologerDialog) {
        AstrologerProfileDialog(
            current = state.astrologerProfile,
            onDismiss = { showAstrologerDialog = false },
            onSave = { profile ->
                AstrologerProfile.save(prefs, profile)
                viewModel.updateAstrologerProfile(profile)
                showAstrologerDialog = false
            },
            onClear = {
                val empty = AstrologerProfile()
                AstrologerProfile.save(prefs, empty)
                viewModel.updateAstrologerProfile(empty)
                showAstrologerDialog = false
            },
            isPractitionerAuthorized = pariharaState.isAuthorized,
            practitionerEmail = pariharaState.practitionerEmail,
            isPractitionerAuthBusy = pariharaState.isAuthBusy,
            practitionerAuthMessage = pariharaState.authMessage,
            practitionerAuthIsError = pariharaState.authMessageIsError,
            onPractitionerSignIn = {
                val activity = context.findActivity()
                if (activity != null) {
                    pariharaViewModel.signIn(activity)
                }
            },
            onPractitionerSignOut = {
                pariharaViewModel.signOut(context) {
                    if (state.activeSection == AppSection.PARIHARA) {
                        viewModel.selectSection(AppSection.MUHURTHA_SUITE)
                    }
                }
            }
        )
    }
}
