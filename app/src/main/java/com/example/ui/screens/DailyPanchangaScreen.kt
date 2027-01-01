package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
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
import com.example.astrology.panchanga.JanmashtamiTradition
import com.example.astrology.panchanga.PanchangaCalendarEngine
import com.example.astrology.panchanga.PanchangaEngineId
import com.example.astrology.panchanga.PanchangaMonthSystem
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation

private const val PREF_NAME = "arunodaya_panchanga_prefs"
private const val PREF_ENGINE = "engine_id"
private const val PREF_MONTH_SYSTEM = "month_system"
private const val PREF_JANMA_TRADITION = "janmashtami_tradition"
private const val PREF_VIEW_MODE = "view_mode"

@OptIn(ExperimentalLayoutApi::class)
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
    val prefs = remember(context) { context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE) }
    val scrollState = rememberScrollState()

    var engineId by remember { mutableStateOf(PanchangaEngineId.fromKey(prefs.getString(PREF_ENGINE, "drig"))) }
    var monthSystem by remember { mutableStateOf(PanchangaMonthSystem.fromKey(prefs.getString(PREF_MONTH_SYSTEM, "amanta"))) }
    var janmaTradition by remember { mutableStateOf(JanmashtamiTradition.fromKey(prefs.getString(PREF_JANMA_TRADITION, "smarta"))) }
    var viewMode by remember { mutableStateOf(if (prefs.getString(PREF_VIEW_MODE, "daily") == "calendar") "calendar" else "daily") }
    var calYear by remember { mutableStateOf(selectedDate.year) }
    var calMonth by remember { mutableStateOf(selectedDate.month) }
    var calSelectedIso by remember { mutableStateOf(selectedDate.formatIso()) }
    var showBackToCalendar by remember { mutableStateOf(false) }
    var showAllBanners by remember(selectedDate) { mutableStateOf(false) }
    var showAnadhyayanaDialog by remember { mutableStateOf(false) }

    val todayIso = remember(location.tzOffsetHours) { CivilDate.today(location.tzOffsetHours).formatIso() }

    // Two-pass lazy evaluation: only run full daily Panchanga when Daily view is active
    val result = remember(viewMode, selectedDate, location, ayanamsha, engineId, monthSystem, janmaTradition) {
        if (viewMode == "daily") {
            DailyPanchangaEngine.generate(selectedDate, location, ayanamsha, engineId, monthSystem, janmaTradition)
        } else null
    }
    val calendarGrid = remember(viewMode, calYear, calMonth, location, ayanamsha, engineId, monthSystem, janmaTradition) {
        if (viewMode == "calendar") {
            PanchangaCalendarEngine.getMonthGrid(calYear, calMonth, location, ayanamsha, engineId, monthSystem, janmaTradition)
        } else null
    }

    var editableText by remember(result?.whatsappText) {
        mutableStateOf(result?.whatsappText.orEmpty())
    }
    val isEdited = result != null && editableText != result.whatsappText
    val activeModeBadge = if (monthSystem == PanchangaMonthSystem.SAURAMANA) {
        "${engineId.displayName} · ${monthSystem.displayName}"
    } else engineId.displayName

    fun openDatePicker() {
        DatePickerDialog(
            context,
            { _, year, month0, dayOfMonth -> onDateChange(CivilDate(year, month0 + 1, dayOfMonth)) },
            selectedDate.year, selectedDate.month - 1, selectedDate.day
        ).show()
    }

    fun copyForWhatsApp() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Daily Panchanga", editableText))
        Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
    }

    fun shareOnWhatsApp() {
        val url = "https://wa.me/?text=${Uri.encode(editableText)}"
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.onFailure {
            Toast.makeText(context, "WhatsApp not available — text copied instead.", Toast.LENGTH_SHORT).show()
            copyForWhatsApp()
        }
    }

    if (showAnadhyayanaDialog && result?.banners?.anadhyayana != null) {
        val ana = result.banners.anadhyayana
        AlertDialog(
            onDismissRequest = { showAnadhyayanaDialog = false },
            title = { Text(ana.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ana.ruleNote)
                    Text("Triggering Tithi(s): ${ana.triggerTithis.joinToString(", ")}", fontWeight = FontWeight.SemiBold)
                    if (ana.tags.isNotEmpty()) {
                        Text("Tags: ${ana.tags.joinToString(", ")}", color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAnadhyayanaDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Close")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Slim Back to Calendar breadcrumb when opened from wall-calendar preview
        if (viewMode == "daily" && showBackToCalendar) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF4D1514),
                border = BorderStroke(1.dp, Color(0xFFC79A3B))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            viewMode = "calendar"
                            showBackToCalendar = false
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("dp_back_to_calendar_btn")
                    ) {
                        Text("← Back to Calendar", color = Color(0xFFFCD34D), fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "$calYear-${calMonth.toString().padStart(2, '0')}",
                        color = Color(0xFFFDE68A),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // Header & Controls Card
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
                            text = if (viewMode == "calendar") "Kāladarśaka — Wall Calendar" else "Daily Panchanga · Sooryodaya Dinamana/8",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenLocationDialog,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("dp_location_button")
                    ) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = "Change Location", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(location.name, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Segmented Daily | Calendar View Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = viewMode == "daily",
                        onClick = {
                            viewMode = "daily"
                            showBackToCalendar = false
                            prefs.edit().putString(PREF_VIEW_MODE, "daily").apply()
                        },
                        label = { Text("Daily", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("dp_view_daily_chip")
                    )
                    FilterChip(
                        selected = viewMode == "calendar",
                        onClick = {
                            viewMode = "calendar"
                            showBackToCalendar = false
                            prefs.edit().putString(PREF_VIEW_MODE, "calendar").apply()
                        },
                        label = { Text("Calendar", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("dp_view_calendar_chip")
                    )
                }

                // Date Picker Row (Daily mode only) + Active Engine Mode Stamp
                if (viewMode == "daily") {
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
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dp_date_picker_button")
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("${selectedDate.formatShort()} (${selectedDate.weekdayShort()})", style = MaterialTheme.typography.labelLarge)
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
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF4D1514),
                            border = BorderStroke(1.dp, Color(0xFFC79A3B)),
                            modifier = Modifier.testTag("dp_active_mode_badge")
                        ) {
                            Text(
                                text = activeModeBadge,
                                color = Color(0xFFFCD34D),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        TextButton(
                            onClick = { onDateChange(CivilDate.today(location.tzOffsetHours)) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("dp_today_button")
                        ) {
                            Text("Today")
                        }
                    }
                }

                // 3-Mode Calculation Engine Toggle
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PanchangaEngineId.entries.forEach { id ->
                        val selected = engineId == id
                        val label = if (id == PanchangaEngineId.VAKYA) "${id.displayName} (Pending)" else id.displayName
                        FilterChip(
                            selected = selected,
                            onClick = {
                                engineId = id
                                prefs.edit().putString(PREF_ENGINE, id.key).apply()
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("dp_engine_${id.key}_chip")
                        )
                    }
                }

                // Secondary Month System & Janmashtami Tradition Toggle
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PanchangaMonthSystem.entries.forEach { ms ->
                        FilterChip(
                            selected = monthSystem == ms,
                            onClick = {
                                monthSystem = ms
                                prefs.edit().putString(PREF_MONTH_SYSTEM, ms.key).apply()
                            },
                            label = { Text(ms.displayName, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("dp_month_${ms.key}_chip")
                        )
                    }
                    JanmashtamiTradition.entries.forEach { tr ->
                        AssistChip(
                            onClick = {
                                janmaTradition = tr
                                prefs.edit().putString(PREF_JANMA_TRADITION, tr.key).apply()
                            },
                            label = {
                                Text(
                                    if (janmaTradition == tr) "✓ ${tr.displayName}" else tr.displayName,
                                    maxLines = 1,
                                    fontWeight = if (janmaTradition == tr) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("dp_janma_${tr.key}_chip")
                        )
                    }
                }

                // Sunrise / Sunset / Moonrise / Moonset (Daily mode only)
                if (viewMode == "daily" && result != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KalaTile(title = "ಸೂ-ಉ / ಸೂ-ಅ", value = "${result.sunriseLabel} / ${result.sunsetLabel}", modifier = Modifier.weight(1f))
                        KalaTile(
                            title = "Moonrise (Local)",
                            value = result.moonriseLabel,
                            subtitle = result.moonriseTithi ?: result.nextMoonriseLabel?.let { "Next: $it" } ?: "Local sighting time",
                            modifier = Modifier.weight(1f)
                        )
                        KalaTile(
                            title = "Moonset (Local)",
                            value = result.moonsetLabel,
                            subtitle = "Local sighting time",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (result.engineVerified) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KalaTile(title = "ರಾಹುಕಾಲ (${result.rahu.segmentNumber}/8)", value = "${result.rahu.startLabel} - ${result.rahu.endLabel}", modifier = Modifier.weight(1f))
                            KalaTile(title = "ಯಮಗಂಡ (${result.yamaganda.segmentNumber}/8)", value = "${result.yamaganda.startLabel} - ${result.yamaganda.endLabel}", modifier = Modifier.weight(1f))
                            KalaTile(title = "ಗುಳಿಕ (${result.gulika.segmentNumber}/8)", value = "${result.gulika.startLabel} - ${result.gulika.endLabel}", modifier = Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EraTile(label = "ಶಕವರ್ಷ (ಗತ/ವರ್ತಮಾನ)", value = "${result.gataShali} / ${result.vartamanaShali}", modifier = Modifier.weight(1f))
                            EraTile(label = "ಕಲಿಯುಗ (ಗತ/ವರ್ತಮಾನ)", value = "${result.gataKali} / ${result.vartamanaKali}", modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Calendar Mode: Two-Pass Printed Wall Calendar
        if (viewMode == "calendar" && calendarGrid != null) {
            val monthPrefix = "$calYear-${calMonth.toString().padStart(2, '0')}-"
            val effectiveSel = when {
                calSelectedIso.startsWith(monthPrefix) -> calSelectedIso
                todayIso.startsWith(monthPrefix) -> todayIso
                else -> "${monthPrefix}01"
            }
            PanchangaCalendarView(
                grid = calendarGrid,
                todayIso = todayIso,
                selectedIso = effectiveSel,
                onSelectDate = { calSelectedIso = it },
                onPrevMonth = {
                    if (calMonth == 1) { calMonth = 12; calYear -= 1 } else calMonth -= 1
                },
                onNextMonth = {
                    if (calMonth == 12) { calMonth = 1; calYear += 1 } else calMonth += 1
                },
                onOpenFullPanchanga = { date ->
                    onDateChange(date)
                    showBackToCalendar = true
                    viewMode = "daily"
                }
            )
            return@Column
        }

        if (result == null) return@Column

        // Vākya Pending Table Notice OR 3-Tier Festival & Anadhyayana Banners
        if (!result.engineVerified) {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("dp_vakya_pending_card"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF2A1612),
                border = BorderStroke(1.dp, Color(0xFFE9C06B))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Vākya Pañcāṅga — Pending Verified Table", color = Color(0xFFFCD34D), fontWeight = FontWeight.Bold)
                    Text(
                        result.engineNotice ?: "Vākya 248-row Candravākya table pending verified import",
                        color = Color(0xFFFFF8EC),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else if (!result.banners.isEmpty) {
            val banners = result.banners
            banners.tier1.forEach { hero ->
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("dp_tier1_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF4D1514),
                    border = BorderStroke(1.5.dp, Color(0xFFC79A3B))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (hero.category == "vrata") "MAJOR VRATA" else "MAJOR FESTIVAL",
                            color = Color(0xFFE9C06B),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(hero.title, color = Color(0xFFFFF8EC), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        if (hero.subtitle.isNotBlank()) {
                            Text(hero.subtitle, color = Color(0xFFFDE68A), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (banners.tier2.isNotEmpty()) {
                val visible = if (showAllBanners) banners.tier2 else banners.tier2.take(3)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visible.forEach { pill ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF2D1712),
                            border = BorderStroke(1.dp, Color(0xFFC79A3B))
                        ) {
                            Text(
                                text = if (pill.subtitle.isNotBlank()) "${pill.title} · ${pill.subtitle}" else pill.title,
                                color = Color(0xFFFFF8EC),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    if (banners.tier2.size > 3) {
                        TextButton(
                            onClick = { showAllBanners = !showAllBanners },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (showAllBanners) "Show less" else "+${banners.tier2.size - 3} more")
                        }
                    }
                }
            }

            banners.anadhyayana?.let { ana ->
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("dp_anadhyayana_strip"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ana.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(ana.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = { showAnadhyayanaDialog = true },
                            modifier = Modifier.testTag("dp_anadhyayana_info_button")
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = "Anadhyayana details")
                        }
                    }
                }
            }
        }

        // Editable WhatsApp-Ready Panchanga Card
        if (result.engineVerified) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WhatsApp-Ready Panchanga", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text("Mode: $activeModeBadge · Tap to edit before sharing.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isEdited) {
                            TextButton(
                                onClick = { editableText = result.whatsappText },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("dp_reset_button")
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
                        modifier = Modifier.fillMaxWidth().heightIn(min = 320.dp).testTag("dp_output_textfield"),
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

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { copyForWhatsApp() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dp_copy_button")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy", maxLines = 1)
                        }
                        Button(
                            onClick = { shareOnWhatsApp() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7A43), contentColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dp_share_whatsapp_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share", maxLines = 1)
                        }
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
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF1E120F),
        border = BorderStroke(1.dp, Color(0x4DF59E0B))
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = Color(0xFFFCD34D), maxLines = 1)
            Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFFFFF8EC), maxLines = 2)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color(0xFFE9C06B), maxLines = 1)
            }
        }
    }
}

@Composable
private fun EraTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

