package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astrology.MuhurthaProfiles
import com.example.astrology.MuhurthaSuiteEngine.PatrikaMetadata
import com.example.astrology.PatrikaLanguage
import com.example.pdf.ArunodayaPatrikaPdfExporter
import com.example.ui.ArunodayaUiState
import com.example.ui.components.AstrologerProfileSummaryCard
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.TabularMono

@Composable
fun Step4PatrikaScreen(
    state: ArunodayaUiState,
    onLanguageSelected: (PatrikaLanguage) -> Unit,
    onMetadataChange: (PatrikaMetadata) -> Unit,
    onOpenAstrologerDialog: () -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onGoToDates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val statusColors = LocalStatusColors.current
    val scriptFont = when (state.patrikaLanguage) {
        PatrikaLanguage.EN -> FontFamily(Font(R.font.noto_serif))
        PatrikaLanguage.KN -> FontFamily(Font(R.font.noto_serif_kannada))
        PatrikaLanguage.HI -> FontFamily(Font(R.font.noto_sans_devanagari))
        PatrikaLanguage.TE -> FontFamily(Font(R.font.noto_serif_telugu))
        PatrikaLanguage.TA -> FontFamily(Font(R.font.noto_serif_tamil))
        PatrikaLanguage.SA -> FontFamily(Font(R.font.noto_serif_devanagari))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Language Script Switcher
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Step 4 · Swastishree Muhurtha Patrika",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Review shortlisted options, select the output script, add family metadata, and generate a print-ready Unicode PDF with Arunodaya Darpana branding.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PatrikaLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.patrikaLanguage == lang,
                                onClick = { onLanguageSelected(lang) },
                                label = { Text(lang.nativeLabel, maxLines = 1) },
                                modifier = Modifier.testTag("patrika_lang_${lang.code}")
                            )
                        }
                    }
                }
            }
        }

        // Optional Family / Studio Metadata
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Patrika Metadata (Optional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.patrikaMetadata.yajamanaName,
                            onValueChange = { onMetadataChange(state.patrikaMetadata.copy(yajamanaName = it)) },
                            label = { Text("Yajamana Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.patrikaMetadata.gotra,
                            onValueChange = { onMetadataChange(state.patrikaMetadata.copy(gotra = it)) },
                            label = { Text("Gotra") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedTextField(
                        value = state.patrikaMetadata.venueCity,
                        onValueChange = { onMetadataChange(state.patrikaMetadata.copy(venueCity = it)) },
                        label = { Text("Venue / City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AstrologerProfileSummaryCard(
                        profile = state.astrologerProfile,
                        includeInPdf = state.patrikaMetadata.includeAstrologerInPdf,
                        onToggleInclude = { checked ->
                            onMetadataChange(
                                state.patrikaMetadata.copy(
                                    includeAstrologerInPdf = checked,
                                    astrologerSignature = state.astrologerProfile.formattedSignature()
                                )
                            )
                        },
                        onEditProfile = onOpenAstrologerDialog,
                        toggleTestTag = "patrika_include_astro_toggle",
                        editTestTag = "patrika_edit_astro_profile_link"
                    )
                }
            }
        }

        // Shortlist Empty State or Reorderable Preview Cards
        if (state.shortlist.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Checklist,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("No Muhurthas Shortlisted Yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Scan Lagna windows in Step 3 and check \"Add to Shortlist\" on one or more preferred dates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onGoToDates) {
                            Text("Go to Date Scanner")
                        }
                    }
                }
            }
        } else {
            itemsIndexed(state.shortlist, key = { _, w -> w.shortlistKey }) { idx, window ->
                val profile = MuhurthaProfiles.byId(window.profileId)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Option ${idx + 1} · ${profile.englishTitle}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${window.date.formatShort()} · ${window.timeRangeText()} ${window.location.tzLabel} (${window.durationMinutes}m)",
                                    fontFamily = TabularMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onMoveItem(idx, -1) },
                                    enabled = idx > 0
                                ) { Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up") }
                                IconButton(
                                    onClick = { onMoveItem(idx, 1) },
                                    enabled = idx < state.shortlist.lastIndex
                                ) { Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down") }
                                IconButton(onClick = { onRemoveItem(window.shortlistKey) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                                }
                            }
                        }

                        // Live Swastishree Sankalpa Preview in Noto Serif / Kannada / Devanagari
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = window.sankalpa(state.patrikaLanguage),
                                fontFamily = scriptFont,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        Text(
                            text = "Pushkara D9 #${window.lagnaNavamsha.navamshaInSign} · D60 ${window.representativeLagnaD60.name} · KP Cusp ${window.targetCuspNumber} CSL: ${window.targetCsl.displayName} · Panchaka: ${window.panchaka.type.englishName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColors.auspicious
                        )
                    }
                }
            }

            // Generate & Download PDF Button
            item {
                Button(
                    onClick = {
                        ArunodayaPatrikaPdfExporter.exportAndSharePatrika(
                            context = context,
                            shortlist = state.shortlist,
                            metadata = state.patrikaMetadata,
                            language = state.patrikaLanguage
                        ).onFailure { err ->
                            Toast.makeText(
                                context,
                                "PDF generation failed: ${err.localizedMessage ?: "unknown error"}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("download_patrika_pdf_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Download Muhurtha Patrika (PDF)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
