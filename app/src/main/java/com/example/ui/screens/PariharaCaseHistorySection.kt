package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.astrology.AstrologerProfile
import com.example.astrology.PatrikaLanguage
import com.example.parihara.*

@Composable
fun PariharaCaseHistorySection(
    state: PariharaUiState,
    astrologerProfile: AstrologerProfile,
    viewModel: PariharaViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ch = state.caseHistory
    val filteredCases = remember(ch.cases, ch.searchQuery) { ch.filteredCases }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Case History",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = { viewModel.loadCaseHistory(context, reset = true) },
                            enabled = !ch.isLoading,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("case_history_refresh_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh cases", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (ch.isLoading) "Loading…" else "Refresh")
                        }
                    }

                    OutlinedTextField(
                        value = ch.searchQuery,
                        onValueChange = viewModel::updateCaseSearchQuery,
                        label = { Text("Search Case ID, name, YYYYMM, or phone last 4") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("case_history_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = ch.statusFilter == "ALL",
                            onClick = { viewModel.updateCaseStatusFilter(context, "ALL") },
                            label = { Text("All") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("case_filter_all")
                        )
                        CaseStatus.entries.forEach { st ->
                            FilterChip(
                                selected = ch.statusFilter == st.wireValue,
                                onClick = { viewModel.updateCaseStatusFilter(context, st.wireValue) },
                                label = { Text(st.label) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("case_filter_${st.wireValue}")
                            )
                        }
                    }

                    if (ch.error.isNotBlank()) {
                        Text(
                            text = ch.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        if (ch.isLoading && ch.cases.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (filteredCases.isEmpty()) {
            item {
                Text(
                    text = "No matching cases found. Save a prescription from the Builder tab to start your Case Log.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            items(filteredCases, key = { it.id }) { header ->
                CaseHistoryCard(
                    header = header,
                    onViewRevisions = { viewModel.openCaseRevisions(context, header) },
                    onLoadAndAmend = { viewModel.loadCaseForAmend(context, header, cloneAsNew = false) },
                    onCloneAsNew = { viewModel.loadCaseForAmend(context, header, cloneAsNew = true) },
                    onStatusChange = { newStatus -> viewModel.changeCaseStatus(context, header.id, newStatus) }
                )
            }
        }

        if (ch.hasMore) {
            item {
                OutlinedButton(
                    onClick = { viewModel.loadCaseHistory(context, reset = false) },
                    enabled = !ch.isLoadingMore,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("case_history_load_more_button")
                ) {
                    Text(if (ch.isLoadingMore) "Loading…" else "Load more cases")
                }
            }
        }
    }

    val revCase = ch.selectedCaseForRevisions
    if (revCase != null) {
        CaseRevisionsDialog(
            header = revCase,
            revisions = ch.revisions,
            isLoading = ch.isLoadingRevisions,
            error = ch.revisionsError,
            isExporting = state.isGeneratingPdf,
            onDismiss = viewModel::dismissCaseRevisions,
            onLoadRevision = { rev -> viewModel.hydrateBuilderFromRevision(revCase, rev, cloneAsNew = false) },
            onReexportPdf = { rev, lang ->
                viewModel.exportRevisionSnapshotPdf(
                    context = context,
                    header = revCase,
                    revision = rev,
                    astrologerProfile = astrologerProfile,
                    targetLanguage = lang
                )
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaseHistoryCard(
    header: PariharaCaseHeader,
    onViewRevisions: () -> Unit,
    onLoadAndAmend: () -> Unit,
    onCloneAsNew: () -> Unit,
    onStatusChange: (CaseStatus) -> Unit
) {
    var statusMenuExpanded by remember { mutableStateOf(false) }
    val initial = header.practitionerEmail.firstOrNull()?.uppercaseChar()?.toString() ?: "P"

    Card(
        modifier = Modifier.fillMaxWidth().testTag("case_card_${header.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.inverseSurface
                        ) {
                            Text(
                                text = header.latestDisplayId.ifBlank { header.baseCaseKey },
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = header.status.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = header.yajamanaName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (header.prucchakaName.isNotBlank() && !header.prucchakaName.equals(header.yajamanaName, ignoreCase = true)) {
                        Text(
                            text = "Prucchaka: ${header.prucchakaName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Visit: ${CaseId.isoToDdMmYyyy(header.lastVisitDate)} · ${header.remedyCount} remed${if (header.remedyCount == 1) "y" else "ies"} · V%02d".format(java.util.Locale.US, header.currentVersion),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (header.summaryTitles.isNotEmpty()) {
                        Text(
                            text = header.summaryTitles.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onViewRevisions,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("case_revisions_btn_${header.id}")
                ) {
                    Text("History")
                }
                Button(
                    onClick = onLoadAndAmend,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("case_amend_btn_${header.id}")
                ) {
                    Text("Load & Amend")
                }
                OutlinedButton(
                    onClick = onCloneAsNew,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("case_clone_btn_${header.id}")
                ) {
                    Text("Clone")
                }
                Box {
                    OutlinedButton(
                        onClick = { statusMenuExpanded = true },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("case_status_btn_${header.id}")
                    ) {
                        Text(header.status.label)
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Change status")
                    }
                    DropdownMenu(
                        expanded = statusMenuExpanded,
                        onDismissRequest = { statusMenuExpanded = false }
                    ) {
                        CaseStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.label) },
                                onClick = {
                                    statusMenuExpanded = false
                                    onStatusChange(st)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaseRevisionsDialog(
    header: PariharaCaseHeader,
    revisions: List<PariharaCaseRevision>,
    isLoading: Boolean,
    error: String,
    isExporting: Boolean,
    onDismiss: () -> Unit,
    onLoadRevision: (PariharaCaseRevision) -> Unit,
    onReexportPdf: (PariharaCaseRevision, PatrikaLanguage) -> Unit
) {
    var selectedLang by remember(revisions) {
        val defCode = revisions.firstOrNull()?.deliveredLanguage ?: "en"
        mutableStateOf(PatrikaLanguage.entries.firstOrNull { it.code.equals(defCode, ignoreCase = true) } ?: PatrikaLanguage.EN)
    }
    var langMenuOpen by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 680.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(header.yajamanaName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${header.baseCaseKey} · Immutable Snapshots", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("case_rev_close_button")) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close revisions")
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { langMenuOpen = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("case_rev_lang_button")
                    ) {
                        Text("Re-export PDF Language: ${selectedLang.nativeLabel}")
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = langMenuOpen, onDismissRequest = { langMenuOpen = false }) {
                        PatrikaLanguage.entries.forEach { lang ->
                            DropdownMenuItem(
                                text = { Text(lang.nativeLabel) },
                                onClick = {
                                    selectedLang = lang
                                    langMenuOpen = false
                                }
                            )
                        }
                    }
                }

                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isLoading) {
                        Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (revisions.isEmpty()) {
                        Text("No revision snapshots found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        revisions.forEach { rev ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = rev.displayId,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${CaseId.isoToDdMmYyyy(rev.visitDate)} · ${PariharaConstants.languageShortLabel(rev.deliveredLanguage)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${rev.amendReason.ifBlank { "Saved revision" }} · ${rev.createdByEmail}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    rev.items.forEach { item ->
                                        Text(
                                            text = "• ${item.title}${if (item.customJapa.isNotBlank()) " (${item.customJapa})" else ""} [${if (item.type == "pdf") "PDF" else ScriptConverter.scriptShortLabel(item.sourceScript)}]",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onReexportPdf(rev, selectedLang) },
                                            enabled = !isExporting,
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("Re-export PDF")
                                        }
                                        OutlinedButton(
                                            onClick = { onLoadRevision(rev) },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("Load & Amend")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CaseWhatsAppPreviewDialog(
    messageText: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("WhatsApp Share Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close WhatsApp preview")
                    }
                }
                OutlinedTextField(
                    value = messageText,
                    onValueChange = {},
                    readOnly = true,
                    minLines = 7,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth().testTag("case_wa_preview_text")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Parihara Case Summary", messageText))
                            Toast.makeText(context, "Copied WhatsApp summary", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("case_wa_copy_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            val url = "https://wa.me/?text=" + Uri.encode(messageText)
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("case_wa_open_button")
                    ) {
                        Text("WhatsApp")
                    }
                }
            }
        }
    }
}
