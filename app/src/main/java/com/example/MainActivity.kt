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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.VivahaViewModel
import com.example.ui.components.VivahaHeroHeader
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLocalization
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.Step1DateScannerScreen
import com.example.ui.screens.Step2CoupleScreen
import com.example.ui.screens.Step3MuhurthaScreen
import com.example.ui.theme.VivahaMuhurthaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            VivahaMuhurthaTheme {
                VivahaMuhurthaApp()
            }
        }
    }
}

@Composable
fun VivahaMuhurthaApp(
    viewModel: VivahaViewModel = viewModel()
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("vivaha_prefs", Context.MODE_PRIVATE) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        val savedCode = prefs.getString("app_language", null)
        if (savedCode != null) {
            viewModel.setLanguage(AppLanguage.fromCode(savedCode))
        }
    }

    val strings = remember(state.language) { AppLocalization.stringsFor(state.language) }

    BackHandler(enabled = state.currentStep > 1) {
        viewModel.goBackStep()
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                VivahaHeroHeader(
                    currentStep = state.currentStep,
                    hasSelectedDate = state.selectedDateResult != null,
                    currentLanguage = state.language,
                    onLanguageSelected = { lang ->
                        prefs.edit().putString("app_language", lang.code).apply()
                        viewModel.setLanguage(lang)
                    },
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
                    targetState = state.currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "step_transition",
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                ) { step ->
                    when (step) {
                        1 -> Step1DateScannerScreen(
                            state = state,
                            onStartDateChange = viewModel::updateStartDate,
                            onEndDateChange = viewModel::updateEndDate,
                            onQuickSpan = viewModel::applyQuickDateSpan,
                            onLocationChange = viewModel::updateLocation,
                            onAyanamshaChange = viewModel::updateAyanamsha,
                            onIncludeSundayChange = viewModel::toggleIncludeSunday,
                            onScanDates = viewModel::scanDateRange,
                            onSelectDate = viewModel::selectDateForStep2
                        )
                        2 -> Step2CoupleScreen(
                            state = state,
                            onGroomNakshatraChange = viewModel::updateGroomNakshatra,
                            onGroomRashiChange = viewModel::updateGroomRashi,
                            onBrideNakshatraChange = viewModel::updateBrideNakshatra,
                            onBrideRashiChange = viewModel::updateBrideRashi,
                            onBackToStep1 = { viewModel.goToStep(1) },
                            onProceedToStep3 = viewModel::proceedToStep3
                        )
                        else -> Step3MuhurthaScreen(
                            state = state,
                            onHourRangeChange = viewModel::updateScanHours,
                            onApplyHourPreset = viewModel::applyHourPreset,
                            onMinDurationChange = viewModel::updateMinDuration,
                            onScanMuhurtha = viewModel::scanMuhurthaWindows,
                            onToggleWindowExpanded = viewModel::toggleWindowExpanded,
                            onBackToStep2 = { viewModel.goToStep(2) },
                            onBackToStep1 = { viewModel.goToStep(1) }
                        )
                    }
                }
            }
        }
    }
}
