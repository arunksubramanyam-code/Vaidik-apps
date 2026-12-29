package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astrology.DailyPanchangaEngine
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation

@Composable
fun DailyPanchangaScreen(
    selectedDate: CivilDate,
    location: GeoLocation,
    ayanamsha: AyanamshaType,
    onDateChange: (CivilDate) -> Unit,
    onOpenLocationDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val result = remember(selectedDate, location, ayanamsha) {
        DailyPanchangaEngine.generate(selectedDate, location, ayanamsha)
    }

    var editableText by remember(result.whatsappText) {
        mutableStateOf(result.whatsappText)
    }
    val isEdited = editableText != result.whatsappText

    fun openDatePicker() {
        DatePickerDialog(
            context,
            { _, year, month0, dayOfMonth ->
                onDateChange(CivilDate(year, month0 + 1, dayOfMonth))
            },
            selectedDate.year,
            selectedDate.month - 1,
            selectedDate.day
        ).show()
    }

    fun copyForWhatsApp() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Daily Panchanga", editableText))
        Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
    }

    fun shareOnWhatsApp() {
        val url = "https://wa.me/?text=${Uri.encode(editableText)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "WhatsApp not available — text copied instead.", Toast.LENGTH_SHORT).show()
            copyForWhatsApp()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Date/Location controls
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ದೈನಂದಿನ ಪಂಚಾಂಗ",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Daily Panchanga · Sooryodaya Dinamana/8",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenLocationDialog,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dp_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = "Change Location",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = location.name,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                // Date Picker Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onDateChange(selectedDate.plusDays(-1)) },
                        modifier = Modifier.testTag("dp_prev_day_button")
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous day")
                    }
                    OutlinedButton(
                        onClick = { openDatePicker() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dp_date_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${selectedDate.formatShort()} (${selectedDate.weekdayShort()})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    IconButton(
                        onClick = { onDateChange(selectedDate.plusDays(1)) },
                        modifier = Modifier.testTag("dp_next_day_button")
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next day")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ಸೂ-ಉ (${result.sunriseLabel}) · ಸೂ-ಅ (${result.sunsetLabel})",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = { onDateChange(CivilDate.today(location.tzOffsetHours)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dp_today_button")
                    ) {
                        Text("Today")
                    }
                }

                // Exact Dinamana/8 Kala Summary Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KalaTile(
                        title = "ರಾಹುಕಾಲ (${result.rahu.segmentNumber}/8)",
                        value = "${result.rahu.startLabel} - ${result.rahu.endLabel}",
                        modifier = Modifier.weight(1f)
                    )
                    KalaTile(
                        title = "ಯಮಗಂಡ (${result.yamaganda.segmentNumber}/8)",
                        value = "${result.yamaganda.startLabel} - ${result.yamaganda.endLabel}",
                        modifier = Modifier.weight(1f)
                    )
                    KalaTile(
                        title = "ಗುಳಿಕ (${result.gulika.segmentNumber}/8)",
                        value = "${result.gulika.startLabel} - ${result.gulika.endLabel}",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Era summary chip row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EraTile(
                        label = "ಶಕವರ್ಷ (ಗತ/ವರ್ತಮಾನ)",
                        value = "${result.gataShali} / ${result.vartamanaShali}",
                        modifier = Modifier.weight(1f)
                    )
                    EraTile(
                        label = "ಕಲಿಯುಗ (ಗತ/ವರ್ತಮಾನ)",
                        value = "${result.gataKali} / ${result.vartamanaKali}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Editable WhatsApp-Ready Panchanga Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WhatsApp-Ready Panchanga",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "All _italic_ markers and symbols are preserved. Tap to edit before sharing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isEdited) {
                        TextButton(
                            onClick = { editableText = result.whatsappText },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dp_reset_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset")
                        }
                    }
                }

                OutlinedTextField(
                    value = editableText,
                    onValueChange = { editableText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 340.dp)
                        .testTag("dp_output_textfield"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF1E120F),
                        unfocusedContainerColor = Color(0xFF1E120F),
                        focusedTextColor = Color(0xFFFFF8EC),
                        unfocusedTextColor = Color(0xFFFFF8EC),
                        focusedBorderColor = Color(0x99F59E0B),
                        unfocusedBorderColor = Color(0x4DF59E0B),
                        cursorColor = Color(0xFFFCD34D)
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFFFF8EC),
                        fontSize = 14.sp,
                        lineHeight = 23.sp
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { copyForWhatsApp() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dp_copy_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy for WhatsApp", maxLines = 1)
                    }
                    Button(
                        onClick = { shareOnWhatsApp() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1B7A43),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dp_share_whatsapp_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share on WhatsApp", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun KalaTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF1E120F),
        border = BorderStroke(1.dp, Color(0x4DF59E0B))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFFCD34D),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFFFFF8EC),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EraTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
