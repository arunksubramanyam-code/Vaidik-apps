package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.parihara.PariharaConstants
import com.example.parihara.PariharaCsv
import com.example.parihara.PariharaHelpers
import com.example.parihara.PariharaItem
import com.example.parihara.PariharaType
import com.example.parihara.PariharaUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PariharaManageDialog(
    state: PariharaUiState,
    onDismiss: () -> Unit,
    onSave: (PariharaItem, onSaved: () -> Unit) -> Unit,
    onDelete: (String) -> Unit,
    onRefresh: () -> Unit,
    onClearFeedback: () -> Unit,
    onImportCsvUri: (Uri) -> Unit = {}
) {
    val context = LocalContext.current
    val allCategories = remember(state.repository) { PariharaConstants.allCategories(state.repository) }
    var editingId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PariharaConstants.CATEGORIES.first()) }
    var language by remember { mutableStateOf("en") }
    var type by remember { mutableStateOf(PariharaType.TEXT) }
    var tagsInput by remember { mutableStateOf("") }
    var textContent by remember { mutableStateOf("") }
    var pdfUrl by remember { mutableStateOf("") }
    var categoryExpanded by remember { mutableStateOf(false) }
    var langExpanded by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PariharaItem?>(null) }
    var manageMode by remember { mutableStateOf("single") } // "single" | "bulk"
    var templateNotice by remember { mutableStateOf("") }

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            templateNotice = ""
            onImportCsvUri(uri)
        }
    }

    val templateSaverLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(PariharaCsv.generateTemplateCsv().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                templateNotice = "Template saved: parihara_import_template.csv"
            }.onFailure { err ->
                templateNotice = "Could not save template: ${err.message}"
            }
        }
    }

    fun resetForm() {
        editingId = ""
        title = ""
        category = PariharaConstants.CATEGORIES.first()
        language = "en"
        type = PariharaType.TEXT
        tagsInput = ""
        textContent = ""
        pdfUrl = ""
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .widthIn(max = 680.dp)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingId.isBlank()) "Add / Manage Parihara" else "Edit Parihara",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("parihara_manage_close_button")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                // Mode Toggle: Single Entry vs Bulk Upload (CSV)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parihara_manage_mode_toggle")
                ) {
                    SegmentedButton(
                        selected = manageMode == "single",
                        onClick = { manageMode = "single" },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("parihara_tab_single")
                    ) {
                        Text("Single Entry", maxLines = 1)
                    }
                    SegmentedButton(
                        selected = manageMode == "bulk",
                        onClick = { manageMode = "bulk" },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("parihara_tab_bulk")
                    ) {
                        Text("Bulk Upload (CSV)", maxLines = 1)
                    }
                }

                if (manageMode == "single") {
                // Form Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it; onClearFeedback() },
                            label = { Text("Title") },
                            placeholder = { Text("e.g. Navagraha Shanti Japa") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("parihara_form_title_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = categoryExpanded,
                                onExpandedChange = { categoryExpanded = it },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = category,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Category") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(categoryExpanded) },
                                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = categoryExpanded,
                                    onDismissRequest = { categoryExpanded = false }
                                ) {
                                    allCategories.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat) },
                                            onClick = { category = cat; categoryExpanded = false }
                                        )
                                    }
                                }
                            }

                            ExposedDropdownMenuBox(
                                expanded = langExpanded,
                                onExpandedChange = { langExpanded = it },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = PariharaConstants.languageShortLabel(language),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Language") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(langExpanded) },
                                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = langExpanded,
                                    onDismissRequest = { langExpanded = false }
                                ) {
                                    PariharaConstants.LANGUAGES.forEach { (code, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = { language = code; langExpanded = false }
                                        )
                                    }
                                }
                            }
                        }

                        // Type selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = type == PariharaType.TEXT,
                                onClick = { type = PariharaType.TEXT },
                                label = { Text("Text Remedy") },
                                leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = type == PariharaType.PDF,
                                onClick = { type = PariharaType.PDF },
                                label = { Text("PDF Link (R2)") },
                                leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }

                        OutlinedTextField(
                            value = tagsInput,
                            onValueChange = { tagsInput = it },
                            label = { Text("Searchable Tags (comma-separated)") },
                            placeholder = { Text("e.g. shani, sade sati, saturday") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("parihara_form_tags_input")
                        )

                        if (type == PariharaType.TEXT) {
                            OutlinedTextField(
                                value = textContent,
                                onValueChange = { textContent = it },
                                label = { Text("Remedy Text Content") },
                                placeholder = { Text("Mantra, japa count, procedure, or guidance...") },
                                minLines = 3,
                                maxLines = 8,
                                modifier = Modifier.fillMaxWidth().testTag("parihara_form_text_input")
                            )
                        } else {
                            OutlinedTextField(
                                value = pdfUrl,
                                onValueChange = { pdfUrl = it },
                                label = { Text("HTTPS PDF URL (Cloudflare R2)") },
                                placeholder = { Text("https://pub-xxxx.r2.dev/parihara/shani.pdf") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("parihara_form_pdf_url_input")
                            )
                        }

                        if (state.manageError.isNotBlank()) {
                            Text(
                                text = state.manageError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (state.manageSuccess.isNotBlank()) {
                            Text(
                                text = state.manageSuccess,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { resetForm(); onClearFeedback() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (editingId.isBlank()) "Clear Form" else "Cancel Edit")
                            }
                            Button(
                                onClick = {
                                    val entry = PariharaItem(
                                        id = editingId,
                                        title = title.trim(),
                                        category = category,
                                        tags = PariharaHelpers.parseTags(tagsInput),
                                        language = language,
                                        type = type,
                                        textContent = textContent.trim(),
                                        pdfUrl = pdfUrl.trim()
                                    )
                                    onSave(entry) { resetForm() }
                                },
                                enabled = !state.isSavingEntry,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_form_save_button")
                            ) {
                                Text(
                                    if (state.isSavingEntry) "Saving..."
                                    else if (editingId.isBlank()) "Add Parihara" else "Update Parihara"
                                )
                            }
                        }
                    }
                }

                } else {
                // Bulk Upload (CSV) Panel
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E120F),
                    border = BorderStroke(1.dp, Color(0x88F59E0B)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parihara_csv_strip")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.UploadFile,
                                contentDescription = null,
                                tint = Color(0xFFFCD34D),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Bulk Upload Remedies (CSV)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFCD34D)
                            )
                        }
                        Text(
                            text = "Upload a UTF-8 CSV file with columns: id, title, category, language, type, tags, content. You will preview, map categories, and check scripts before importing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xE0FFF8EC)
                        )
                        if (state.manageSuccess.isNotBlank()) {
                            Text(
                                text = state.manageSuccess,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF6EE7B7)
                            )
                        }
                        if (state.manageError.isNotBlank()) {
                            Text(
                                text = state.manageError,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFCA5A5)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    csvPickerLauncher.launch(
                                        arrayOf(
                                            "text/csv",
                                            "text/comma-separated-values",
                                            "application/csv",
                                            "text/plain",
                                            "*/*"
                                        )
                                    )
                                },
                                border = BorderStroke(1.dp, Color(0x88F59E0B)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0x28F59E0B),
                                    contentColor = Color(0xFFFEF3C7)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("parihara_import_csv_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Import CSV", fontWeight = FontWeight.Bold)
                            }

                            TextButton(
                                onClick = {
                                    templateSaverLauncher.launch("parihara_import_template.csv")
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("parihara_download_template_button")
                            ) {
                                Text(
                                    text = "Download Template",
                                    color = Color(0xFFFCD34D),
                                    textDecoration = TextDecoration.Underline,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        if (templateNotice.isNotBlank()) {
                            Text(
                                text = templateNotice,
                                color = Color(0xFFFDE68A),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                }

                // Saved entries list
                val savedCounts = remember(state.repository) { PariharaHelpers.countRemedyTypes(state.repository) }
                var savedTypeFilter by remember { mutableStateOf("ALL") }
                val savedFiltered = remember(state.repository, savedTypeFilter) {
                    PariharaHelpers.filterRepository(state.repository, "", "ALL", savedTypeFilter)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saved Remedies (${savedCounts.all} · ${savedCounts.text} Text, ${savedCounts.pdf} PDF)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onRefresh,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Refresh")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to "All (${savedCounts.all})",
                        "text" to "Text (${savedCounts.text})",
                        "pdf" to "PDF (${savedCounts.pdf})"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = savedTypeFilter == key,
                            onClick = { savedTypeFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (state.isLoadingRepo) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (state.repoError.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Failed to load repository: ${state.repoError}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            OutlinedButton(
                                onClick = onRefresh,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("parihara_manage_retry_button")
                            ) { Text("Retry") }
                        }
                    }
                } else if (savedFiltered.isEmpty()) {
                    Text(
                        text = if (savedTypeFilter.equals("pdf", ignoreCase = true) && state.repoLoadedOnce && savedCounts.pdf == 0) {
                            "0 PDF entries found (${savedCounts.all} total document(s) loaded)."
                        } else {
                            "No matching Parihara entries for this filter."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    savedFiltered.forEach { item ->
                        val itemIsPdf = PariharaHelpers.isPdfRemedy(item)
                        val resolvedPdfUrl = if (itemIsPdf) PariharaHelpers.getPdfUrl(item, state.r2BaseUrl) else ""
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                if (itemIsPdf) 1.5.dp else 1.dp,
                                if (itemIsPdf) Color(0xFF991B1B) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = if (itemIsPdf) Color(0xFF991B1B) else MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = if (itemIsPdf) "PDF" else "TEXT",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (itemIsPdf) Color(0xFFFFF8EC) else MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${item.category} · ${PariharaConstants.languageShortLabel(item.language)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row {
                                    if (itemIsPdf && PariharaHelpers.isSafePdfUrl(resolvedPdfUrl)) {
                                        IconButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(
                                                        android.content.Intent(
                                                            android.content.Intent.ACTION_VIEW,
                                                            android.net.Uri.parse(resolvedPdfUrl)
                                                        )
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Outlined.OpenInNew, contentDescription = "Open PDF ${item.title}")
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            manageMode = "single"
                                            editingId = item.id
                                            title = item.title
                                            category = item.category.trim().ifEmpty { "General" }
                                            language = item.language
                                            type = if (itemIsPdf) PariharaType.PDF else PariharaType.TEXT
                                            tagsInput = item.tags.joinToString(", ")
                                            textContent = item.textContent
                                            pdfUrl = resolvedPdfUrl
                                            onClearFeedback()
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit ${item.title}")
                                    }
                                    IconButton(onClick = { pendingDelete = item }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete ${item.title}",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Parihara?") },
            text = { Text("Remove \"${target.title}\" from the Parihara Repository?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target.id)
                        if (editingId == target.id) resetForm()
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }
}
