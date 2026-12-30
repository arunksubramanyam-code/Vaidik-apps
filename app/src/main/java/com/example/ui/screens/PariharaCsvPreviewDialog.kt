package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.parihara.CsvImportUiState
import com.example.parihara.PariharaConstants
import com.example.parihara.PariharaCsv
import com.example.parihara.PariharaItem

// High-contrast dark surface palette aligned with the app's obsidian/gold aesthetic
private val CsvBg = Color(0xFF1E120F)
private val CsvSurface = Color(0xFF160D0A)
private val CsvHeaderBg = Color(0xFF2A1914)
private val CsvBorder = Color(0x66F59E0B)
private val CsvText = Color(0xFFFFF8EC)
private val CsvMuted = Color(0xCCFDE68A)
private val CsvGold = Color(0xFFFCD34D)
private val CsvValid = Color(0xFF6EE7B7)
private val CsvValidBg = Color(0x2210B981)
private val CsvError = Color(0xFFFCA5A5)
private val CsvErrorBg = Color(0x33EF4444)
private val CsvWarnBg = Color(0x22F59E0B)
private val CsvCommitBg = Color(0xFFB45309)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PariharaCsvPreviewDialog(
    csv: CsvImportUiState,
    repository: List<PariharaItem>,
    onDismiss: () -> Unit,
    onCategoryMapChange: (rawCategory: String, choice: String) -> Unit,
    onMergeToggle: (Boolean) -> Unit,
    onToggleShowAll: () -> Unit,
    onCommitImport: () -> Unit
) {
    val allCategories = remember(repository) { PariharaConstants.allCategories(repository) }
    val existingIds = remember(repository) { repository.map { it.id }.toSet() }

    val (commitCount, skippedCount, existingMatches) = remember(csv.preview, csv.mergeExisting, existingIds) {
        val preview = csv.preview
        if (preview == null) {
            Triple(0, 0, 0)
        } else {
            var toWrite = 0
            var skipped = 0
            var matches = 0
            for (row in preview.rows) {
                if (!row.isValid) {
                    skipped += 1
                    continue
                }
                val isExisting = row.id.isNotEmpty() && row.id in existingIds
                if (isExisting) matches += 1
                if (isExisting && !csv.mergeExisting) {
                    skipped += 1
                    continue
                }
                toWrite += 1
            }
            Triple(toWrite, skipped, matches)
        }
    }

    Dialog(
        onDismissRequest = { if (!csv.isImporting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp)
                .widthIn(max = 860.dp)
                .heightIn(max = 780.dp)
                .testTag("parihara_csv_preview_dialog"),
            shape = RoundedCornerShape(16.dp),
            color = CsvBg,
            border = BorderStroke(1.dp, CsvBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CSV Import Preview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CsvGold
                        )
                        Text(
                            text = csv.fileName + if (csv.preview != null) " · $skippedCount will be skipped" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = CsvText.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !csv.isImporting,
                        modifier = Modifier.testTag("parihara_csv_preview_close")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close CSV preview",
                            tint = CsvText
                        )
                    }
                }

                HorizontalDivider(color = CsvBorder.copy(alpha = 0.45f))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (csv.isParsing) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CsvSurface, RoundedCornerShape(10.dp))
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = CsvGold
                            )
                            Text(
                                text = "Parsing ${csv.fileName}…",
                                color = CsvText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        if (csv.error.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CsvErrorBg,
                                border = BorderStroke(1.dp, CsvError.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = csv.error,
                                    color = CsvError,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (csv.parseErrors.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CsvWarnBg,
                                border = BorderStroke(1.dp, CsvGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "CSV notes: " + csv.parseErrors.joinToString(" · "),
                                    color = CsvGold,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        val preview = csv.preview
                        if (preview != null) {
                            // Summary Pills
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CsvSummaryPill("Total Parsed: ${preview.summary.total}", CsvText, CsvSurface, CsvBorder)
                                CsvSummaryPill("Valid: ${preview.summary.valid}", CsvValid, CsvValidBg, CsvValid.copy(alpha = 0.5f))
                                CsvSummaryPill("Errors/Skipped: ${preview.summary.errors}", CsvError, CsvErrorBg, CsvError.copy(alpha = 0.5f))
                                CsvSummaryPill("Warnings: ${preview.summary.warnings}", CsvGold, CsvWarnBg, CsvGold.copy(alpha = 0.5f))
                            }

                            // Category Mapping
                            if (preview.unmappedCategories.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CsvSurface,
                                    border = BorderStroke(1.dp, CsvBorder.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Map New Categories",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CsvGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        preview.unmappedCategories.forEach { rawCat ->
                                            var expanded by remember(rawCat) { mutableStateOf(false) }
                                            val choice = csv.categoryMap[rawCat] ?: PariharaCsv.KEEP_CATEGORY_TOKEN
                                            val choiceLabel = if (choice == PariharaCsv.KEEP_CATEGORY_TOKEN) {
                                                "Keep as new ($rawCat)"
                                            } else {
                                                "Remap to $choice"
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(CsvBg, RoundedCornerShape(8.dp))
                                                    .padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = rawCat,
                                                    color = CsvText,
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                ExposedDropdownMenuBox(
                                                    expanded = expanded,
                                                    onExpandedChange = { if (!csv.isImporting) expanded = it }
                                                ) {
                                                    OutlinedTextField(
                                                        value = choiceLabel,
                                                        onValueChange = {},
                                                        readOnly = true,
                                                        singleLine = true,
                                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedTextColor = CsvText,
                                                            unfocusedTextColor = CsvText,
                                                            focusedBorderColor = CsvGold,
                                                            unfocusedBorderColor = CsvBorder,
                                                            focusedContainerColor = CsvSurface,
                                                            unfocusedContainerColor = CsvSurface
                                                        ),
                                                        modifier = Modifier
                                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                            .fillMaxWidth()
                                                    )
                                                    ExposedDropdownMenu(
                                                        expanded = expanded,
                                                        onDismissRequest = { expanded = false },
                                                        modifier = Modifier.background(CsvBg)
                                                    ) {
                                                        DropdownMenuItem(
                                                            text = { Text("Keep as new category ($rawCat)", color = CsvText) },
                                                            onClick = {
                                                                onCategoryMapChange(rawCat, PariharaCsv.KEEP_CATEGORY_TOKEN)
                                                                expanded = false
                                                            }
                                                        )
                                                        allCategories.forEach { existingCat ->
                                                            DropdownMenuItem(
                                                                text = { Text("Remap to $existingCat", color = CsvText) },
                                                                onClick = {
                                                                    onCategoryMapChange(rawCat, existingCat)
                                                                    expanded = false
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Merge Toggle
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CsvSurface,
                                border = BorderStroke(1.dp, CsvBorder.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = csv.mergeExisting,
                                        onCheckedChange = onMergeToggle,
                                        enabled = !csv.isImporting,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = Color(0xFFF59E0B),
                                            uncheckedColor = CsvMuted,
                                            checkmarkColor = CsvSurface
                                        ),
                                        modifier = Modifier.testTag("parihara_csv_merge_checkbox")
                                    )
                                    Text(
                                        text = "Update existing remedies if ID matches (merge)" +
                                            if (existingMatches > 0) " — $existingMatches match${if (existingMatches > 1) "es" else ""}" else "",
                                        color = CsvText,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Scrollable Preview Table
                            val visibleRows = if (csv.showAllRows) preview.rows else preview.rows.take(10)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CsvSurface,
                                border = BorderStroke(1.dp, CsvBorder.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    // Header row
                                    Row(
                                        modifier = Modifier
                                            .background(CsvHeaderBg)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text("#", color = CsvGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(28.dp))
                                        Text("ID", color = CsvGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(120.dp))
                                        Text("Title & Status", color = CsvGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(210.dp))
                                        Text("Category", color = CsvGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(108.dp))
                                        Text("Lang", color = CsvGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                                        Text("Type", color = CsvGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                                        Text("Content", color = CsvGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(200.dp))
                                    }
                                    HorizontalDivider(color = CsvBorder.copy(alpha = 0.4f))

                                    visibleRows.forEach { row ->
                                        val finalCat = PariharaCsv.resolveFinalCategory(row, csv.categoryMap)
                                        val rowBg = when {
                                            !row.isValid -> CsvErrorBg
                                            row.warnings.isNotEmpty() -> CsvWarnBg
                                            else -> Color.Transparent
                                        }
                                        Row(
                                            modifier = Modifier
                                                .background(rowBg)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(row.rowNumber.toString(), color = CsvText, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(28.dp))
                                            Text(row.id.ifBlank { "—" }, color = CsvText, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(120.dp))
                                            Column(modifier = Modifier.width(210.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(row.title.ifBlank { "—" }, color = CsvText, style = MaterialTheme.typography.labelSmall)
                                                row.errors.forEach { err ->
                                                    Text("✕ Row ${row.rowNumber}: $err", color = CsvError, style = MaterialTheme.typography.labelSmall)
                                                }
                                                row.warnings.forEach { warn ->
                                                    Text("⚠ $warn", color = CsvGold, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            Text(finalCat, color = CsvText, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(108.dp))
                                            Text(row.language, color = CsvText, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                                            Text(row.type.wireValue, color = CsvText, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                                            Text(
                                                text = row.snippet.ifBlank { "—" },
                                                color = CsvText.copy(alpha = 0.8f),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.width(200.dp)
                                            )
                                        }
                                        HorizontalDivider(color = CsvText.copy(alpha = 0.08f))
                                    }
                                }
                            }

                            if (preview.rows.size > 10) {
                                TextButton(
                                    onClick = onToggleShowAll,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = if (csv.showAllRows) "Show first 10 rows" else "Show all ${preview.rows.size} rows",
                                        color = CsvGold
                                    )
                                }
                            }

                            if (csv.progressText.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CsvWarnBg,
                                    border = BorderStroke(1.dp, CsvGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = csv.progressText,
                                        color = CsvGold,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = CsvBorder.copy(alpha = 0.45f))

                // Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !csv.isImporting,
                        border = BorderStroke(1.dp, CsvBorder),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", color = CsvMuted)
                    }
                    Button(
                        onClick = onCommitImport,
                        enabled = csv.preview != null && commitCount > 0 && !csv.isParsing && !csv.isImporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CsvCommitBg,
                            contentColor = CsvText,
                            disabledContainerColor = CsvCommitBg.copy(alpha = 0.4f),
                            disabledContentColor = CsvText.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("parihara_csv_commit_button")
                    ) {
                        if (csv.isImporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = CsvText
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(csv.progressText.ifBlank { "Importing…" }, maxLines = 1)
                        } else {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import $commitCount Valid Remed${if (commitCount == 1) "y" else "ies"}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CsvSummaryPill(
    label: String,
    textColor: Color,
    bgColor: Color,
    borderColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
