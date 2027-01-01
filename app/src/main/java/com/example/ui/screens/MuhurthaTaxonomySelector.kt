package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.astrology.*

/**
 * Canonical 5-category Shastric taxonomy selector mirroring the Web PWA's Step 1:
 * - Slim Quick Access row (4 chips)
 * - 5 scrollable category tabs (Ṣoḍaśa Saṁskāras, Gṛha & Vāstu, Vṛtti & Vyāpāra, Nitya–Naimittika, Upāsanā)
 * - Scannable event cards with inline `ⓘ` rule preview & explicit ruleTier badges
 * - Authentic classical reference sheet for `INFO` rites
 * - `#16 Antyeṣṭi` footnote
 */
@Composable
fun MuhurthaTaxonomySelector(
    selectedProfileId: MuhurthaProfileId,
    onSelectProfile: (MuhurthaProfileId) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeCategory by remember {
        mutableStateOf(
            MuhurthaTaxonomy.eventForProfile(selectedProfileId)?.categoryGroup
                ?: MuhurthaCategoryGroup.SANSKARAS
        )
    }
    var selectedEventId by remember(selectedProfileId) {
        mutableStateOf(MuhurthaTaxonomy.eventForProfile(selectedProfileId)?.id ?: "vivaha")
    }
    var recentEventIds by remember { mutableStateOf(listOf<String>()) }
    var inlineInfoEventId by remember { mutableStateOf<String?>(null) }
    var infoSheetEvent by remember { mutableStateOf<MuhurthaTaxonomyEvent?>(null) }

    val quickEvents = remember(recentEventIds) { MuhurthaTaxonomy.quickAccessEvents(recentEventIds) }
    val categoryEvents = remember(activeCategory) { MuhurthaTaxonomy.eventsInCategory(activeCategory) }

    fun handlePickEvent(ev: MuhurthaTaxonomyEvent) {
        activeCategory = ev.categoryGroup
        selectedEventId = ev.id
        if (ev.ruleTier == MuhurthaRuleTier.INFO) {
            infoSheetEvent = ev
            return
        }
        infoSheetEvent = null
        recentEventIds = (listOf(ev.id) + recentEventIds.filter { it != ev.id }).take(3)
        MuhurthaTaxonomy.closestProfileId(ev)?.let { onSelectProfile(it) }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Slim Quick Access row
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "QUICK ACCESS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickEvents.forEach { ev ->
                        val isSelected = ev.id == selectedEventId
                        FilterChip(
                            selected = isSelected,
                            onClick = { handlePickEvent(ev) },
                            label = {
                                Text(
                                    text = ev.shortLabel,
                                    maxLines = 1,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mw_quick_${ev.id}")
                        )
                    }
                }
            }
        }

        // 5 Canonical Category Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MuhurthaCategoryGroup.entries.forEach { cat ->
                val active = cat == activeCategory
                FilterChip(
                    selected = active,
                    onClick = {
                        activeCategory = cat
                        inlineInfoEventId = null
                        infoSheetEvent = null
                    },
                    label = {
                        Text(
                            text = cat.shortLabel,
                            maxLines = 1,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mw_cat_${cat.id}")
                )
            }
        }

        // Active Category Panel
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeCategory.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = activeCategory.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${categoryEvents.size} rites",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Classical Reference Sheet (when an INFO rite is selected)
                infoSheetEvent?.infoSheet?.let { sheet ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mw_info_sheet"),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${infoSheetEvent?.title} · Reference",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { infoSheetEvent = null },
                                    modifier = Modifier.testTag("mw_close_info_sheet")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Close reference sheet"
                                    )
                                }
                            }
                            Text(
                                text = "Timing: ${sheet.timing}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            sheet.keyRites.forEach { rite ->
                                Text(
                                    text = "• $rite",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = sheet.classicalNote,
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Scannable Event Cards
                categoryEvents.forEach { ev ->
                    val isSelected = ev.id == selectedEventId
                    val isInlineOpen = inlineInfoEventId == ev.id
                    val seqPrefix = if (
                        activeCategory == MuhurthaCategoryGroup.SANSKARAS &&
                        ev.sequenceOrder % 1.0 == 0.0
                    ) "${ev.sequenceOrder.toInt()}. " else ""

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .testTag("mw_event_${ev.id}"),
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            ev.ruleTier == MuhurthaRuleTier.INFO -> MaterialTheme.colorScheme.surfaceContainerLow
                            else -> MaterialTheme.colorScheme.surface
                        },
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { handlePickEvent(ev) }
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "$seqPrefix${ev.title}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ev.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    RuleTierPill(tier = ev.ruleTier)
                                }
                                IconButton(
                                    onClick = {
                                        inlineInfoEventId = if (isInlineOpen) null else ev.id
                                    },
                                    modifier = Modifier.testTag("mw_info_${ev.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = "Classical rules for ${ev.title}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (isInlineOpen) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = ev.ruleNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    ev.safetyNotice?.let { notice ->
                                        Text(
                                            text = "⚕ $notice",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                activeCategory.footnote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleTierPill(tier: MuhurthaRuleTier) {
    val bgColor = when (tier) {
        MuhurthaRuleTier.FULL -> MaterialTheme.colorScheme.secondaryContainer
        MuhurthaRuleTier.STANDARD -> MaterialTheme.colorScheme.surfaceContainerHigh
        MuhurthaRuleTier.INFO -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val fgColor = when (tier) {
        MuhurthaRuleTier.FULL -> MaterialTheme.colorScheme.onSecondaryContainer
        MuhurthaRuleTier.STANDARD -> MaterialTheme.colorScheme.onSurfaceVariant
        MuhurthaRuleTier.INFO -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = tier.badgeLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fgColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
