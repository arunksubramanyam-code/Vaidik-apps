package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.astrology.JanmaPatrikaData
import com.example.astrology.PatrikaLanguage
import com.example.pdf.JanmaPatrikaPdfRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun JanmaPatrikaPreviewDialog(
    data: JanmaPatrikaData,
    language: PatrikaLanguage = PatrikaLanguage.KN,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var useParchment by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    val previewBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, data, useParchment, language) {
        value = withContext(Dispatchers.Default) {
            JanmaPatrikaPdfRenderer.renderBitmap(
                context = context,
                data = data,
                useParchment = useParchment,
                targetWidthPx = 1080,
                language = language
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 18.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Matchmaking Janma Patrika (A4)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = data.safePdfFileName(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close preview",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                // Background Toggle Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = useParchment,
                        onClick = { useParchment = true },
                        label = { Text("Parchment (#FAF6EE)") },
                        modifier = Modifier.weight(1f).testTag("patrika_bg_parchment")
                    )
                    FilterChip(
                        selected = !useParchment,
                        onClick = { useParchment = false },
                        label = { Text("Plain White (Print)") },
                        modifier = Modifier.weight(1f).testTag("patrika_bg_white")
                    )
                }

                // Scrollable A4 Preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .background(Color(0xFFE5DED2), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp == null) {
                        CircularProgressIndicator()
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shadowElevation = 4.dp,
                                border = BorderStroke(1.dp, Color(0xFFCBBBA4))
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Kannada Janma Patrika A4 Preview",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Download PDF CTA
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = {
                            if (isSaving) return@Button
                            isSaving = true
                            scope.launch {
                                val res = withContext(Dispatchers.Default) {
                                    JanmaPatrikaPdfRenderer.exportAndSavePdf(
                                        context = context,
                                        data = data,
                                        useParchment = useParchment,
                                        shareAfterSave = true,
                                        language = language
                                    )
                                }
                                isSaving = false
                                res.onSuccess { path ->
                                    Toast.makeText(context, "Saved $path", Toast.LENGTH_LONG).show()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        "PDF failed: ${err.localizedMessage ?: "unknown"}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("janma_patrika_download_pdf_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Generating PDF...")
                        } else {
                            Icon(Icons.Outlined.Download, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Download PDF", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
