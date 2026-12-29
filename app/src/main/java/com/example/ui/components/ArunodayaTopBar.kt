package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astrology.MasaSystem
import com.example.astrology.PatrikaLanguage
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.GeoLocation
import com.example.ui.AppSection

@Composable
fun ArunodayaTopBar(
    activeSection: AppSection,
    currentStep: Int,
    hasSelectedDate: Boolean,
    shortlistCount: Int,
    location: GeoLocation,
    ayanamsha: AyanamshaType,
    masaSystem: MasaSystem,
    patrikaLanguage: PatrikaLanguage,
    hasAstrologerProfile: Boolean = false,
    isPractitionerAuthorized: Boolean = false,
    isCompact: Boolean = false,
    onOpenLocationDialog: () -> Unit,
    onOpenAstrologerDialog: () -> Unit,
    onToggleAyanamsha: () -> Unit,
    onToggleMasaSystem: () -> Unit,
    onLanguageSelected: (PatrikaLanguage) -> Unit,
    onSectionSelected: (AppSection) -> Unit,
    onStepSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showLangMenu by remember { mutableStateOf(false) }
    val logoSize by animateDpAsState(
        targetValue = if (isCompact) 28.dp else 40.dp,
        animationSpec = tween(durationMillis = 200),
        label = "topbar_logo_size"
    )
    val verticalPad by animateDpAsState(
        targetValue = if (isCompact) 6.dp else 10.dp,
        animationSpec = tween(durationMillis = 200),
        label = "topbar_vertical_pad"
    )
    val rowGap by animateDpAsState(
        targetValue = if (isCompact) 4.dp else 8.dp,
        animationSpec = tween(durationMillis = 200),
        label = "topbar_row_gap"
    )
    val titleFontSizeSp by animateFloatAsState(
        targetValue = if (isCompact) 16.5f else 21f,
        animationSpec = tween(durationMillis = 200),
        label = "topbar_title_size"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xFF3E1211),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vedic_hero_banner_1797064170858),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEB340E0D),
                                Color(0xCC340E0D),
                                Color(0x88220D0A)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = verticalPad),
                verticalArrangement = Arrangement.spacedBy(rowGap)
            ) {
                // Brand + Language row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, Color(0xFFE9C06B)),
                            color = Color(0xFF085F35),
                            modifier = Modifier.size(logoSize)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_kalasha_logo),
                                contentDescription = "Arunodaya Darpana logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = titleFontSizeSp.sp,
                                    lineHeight = (titleFontSizeSp + 3f).sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFFFF6EA),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            AnimatedVisibility(
                                visible = !isCompact,
                                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                                exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
                            ) {
                                Text(
                                    text = "Complete Muhurtha Engine · Vedic · KP · D60",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE9C788),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box {
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { showLangMenu = true }
                                    .testTag("language_selector_button"),
                                color = Color(0x3BE9C06B),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Color(0x88E9C06B))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Language,
                                        contentDescription = "Script & Language",
                                        tint = Color(0xFFFFF4E6),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = patrikaLanguage.shortCode,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFFFFF4E6)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showLangMenu,
                                onDismissRequest = { showLangMenu = false }
                            ) {
                                PatrikaLanguage.entries.forEach { lang ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${lang.nativeLabel} (${lang.label})",
                                                fontWeight = if (lang == patrikaLanguage) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        trailingIcon = if (lang == patrikaLanguage) {
                                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        onClick = {
                                            onLanguageSelected(lang)
                                            showLangMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onOpenAstrologerDialog,
                            modifier = Modifier.testTag("astrologer_profile_button")
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Outlined.ManageAccounts,
                                    contentDescription = "Astrologer / Purohit Profile",
                                    tint = if (hasAstrologerProfile) Color(0xFFFFDF9B) else Color(0xFFFFF4E6),
                                    modifier = Modifier.size(22.dp)
                                )
                                if (hasAstrologerProfile) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(Color(0xFF66D19E))
                                    )
                                }
                            }
                        }
                    }
                }

                // Global Settings Bar: Location, Ayanamsha, Masa System (collapses smoothly on scroll)
                AnimatedVisibility(
                    visible = !isCompact,
                    enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TopSettingPill(
                            label = location.name,
                            icon = Icons.Outlined.LocationOn,
                            onClick = onOpenLocationDialog,
                            testTag = "global_location_pill"
                        )
                        TopSettingPill(
                            label = "Ayan: ${if (ayanamsha == AyanamshaType.LAHIRI) "Lahiri" else "KP"}",
                            onClick = onToggleAyanamsha,
                            testTag = "global_ayanamsha_pill"
                        )
                        TopSettingPill(
                            label = "Masa: ${masaSystem.shortLabel}",
                            onClick = onToggleMasaSystem,
                            testTag = "global_masa_pill"
                        )
                    }
                }

                // Primary Section Switcher: Muhurtha | Horoscope | Panchanga | (hidden) Parihara & Prescription
                Row(
                    modifier = if (isPractitionerAuthorized) {
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    } else {
                        Modifier.fillMaxWidth()
                    },
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FourStepPill(
                        label = "Muhurtha",
                        isActive = activeSection == AppSection.MUHURTHA_SUITE,
                        isCompleted = false,
                        isEnabled = true,
                        onClick = { onSectionSelected(AppSection.MUHURTHA_SUITE) },
                        modifier = (if (isPractitionerAuthorized) Modifier.widthIn(min = 96.dp) else Modifier.weight(1f))
                            .testTag("section_tab_muhurtha")
                    )
                    FourStepPill(
                        label = "Horoscope",
                        isActive = activeSection == AppSection.ONE_PAGE_HOROSCOPE,
                        isCompleted = false,
                        isEnabled = true,
                        onClick = { onSectionSelected(AppSection.ONE_PAGE_HOROSCOPE) },
                        modifier = (if (isPractitionerAuthorized) Modifier.widthIn(min = 100.dp) else Modifier.weight(1f))
                            .testTag("section_tab_horoscope")
                    )
                    FourStepPill(
                        label = "Panchanga",
                        isActive = activeSection == AppSection.DAILY_PANCHANGA,
                        isCompleted = false,
                        isEnabled = true,
                        onClick = { onSectionSelected(AppSection.DAILY_PANCHANGA) },
                        modifier = (if (isPractitionerAuthorized) Modifier.widthIn(min = 100.dp) else Modifier.weight(1f))
                            .testTag("section_tab_daily_panchanga")
                    )
                    if (isPractitionerAuthorized) {
                        FourStepPill(
                            label = "Parihara & Rx",
                            isActive = activeSection == AppSection.PARIHARA,
                            isCompleted = false,
                            isEnabled = true,
                            onClick = { onSectionSelected(AppSection.PARIHARA) },
                            modifier = Modifier.widthIn(min = 112.dp).testTag("section_tab_parihara")
                        )
                    }
                }

                // 4-Step Workflow Stepper (visible when Muhurtha Suite is active)
                if (activeSection == AppSection.MUHURTHA_SUITE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FourStepPill(
                            label = "1. Profile",
                            isActive = currentStep == 1,
                            isCompleted = currentStep > 1,
                            isEnabled = true,
                            onClick = { onStepSelected(1) },
                            modifier = Modifier.weight(1f).testTag("step_tab_1")
                        )
                        FourStepPill(
                            label = "2. Dates",
                            isActive = currentStep == 2,
                            isCompleted = currentStep > 2,
                            isEnabled = true,
                            onClick = { onStepSelected(2) },
                            modifier = Modifier.weight(1f).testTag("step_tab_2")
                        )
                        FourStepPill(
                            label = "3. Lagna",
                            isActive = currentStep == 3,
                            isCompleted = currentStep > 3,
                            isEnabled = hasSelectedDate,
                            onClick = { onStepSelected(3) },
                            modifier = Modifier.weight(1f).testTag("step_tab_3")
                        )
                        FourStepPill(
                            label = if (shortlistCount > 0) "4. Patrika ($shortlistCount)" else "4. Patrika",
                            isActive = currentStep == 4,
                            isCompleted = false,
                            isEnabled = true,
                            onClick = { onStepSelected(4) },
                            modifier = Modifier.weight(1.15f).testTag("step_tab_4")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopSettingPill(
    label: String,
    onClick: () -> Unit,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = Color(0x33FFFFFF),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color(0x55E9C06B))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFFE9C788),
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = Color(0xFFFFF4E6),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FourStepPill(
    label: String,
    isActive: Boolean,
    isCompleted: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isActive -> Color(0xFFE9C06B)
        isCompleted -> Color(0x40E9C06B)
        else -> Color(0x28FFFFFF)
    }
    val textColor = when {
        isActive -> Color(0xFF2B1600)
        isEnabled -> Color(0xFFFFF4E6)
        else -> Color(0x75FFF4E6)
    }
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = isEnabled, onClick = onClick),
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isActive) Color(0xFFFFDF9B) else Color(0x38E9C06B))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color(0xFFE9C06B),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(2.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
