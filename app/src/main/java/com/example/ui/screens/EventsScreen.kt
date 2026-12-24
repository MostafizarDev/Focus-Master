package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.hub.EventItem
import com.example.export.ExportPreviewPayload
import com.example.export.PersonalHubExportHelper
import com.example.model.UiLanguage
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.HubExportPreviewSheet
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalFocusPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun EventsScreen(
    events: List<EventItem>,
    uiLanguage: UiLanguage,
    onBack: () -> Unit,
    onSaveEvent: (Long?, String, Long, String, String) -> Unit,
    onDeleteEvent: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalFocusPalette.current
    val isBn = uiLanguage == UiLanguage.BANGLA
    var showSheet by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<EventItem?>(null) }
    var exportPayload by remember { mutableStateOf<ExportPreviewPayload?>(null) }
    val dateFmt = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.US) }
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = if (isBn) "গুরুত্বপূর্ণ ইভেন্ট" else "Events",
            subtitle = if (isBn) "তারিখ, সময় ও কাউন্টডাউন" else "Upcoming dates & schedule",
            leadingIcon = Icons.Default.Event,
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val bmp = PersonalHubExportHelper.renderEventsScheduleBitmap(events, isBn)
                            val txt = PersonalHubExportHelper.buildEventsText(events)
                            exportPayload = ExportPreviewPayload(
                                sheetTitle = if (isBn) "ইভেন্ট শিডিউল প্রিভিউ" else "Events Schedule Preview",
                                fileBaseName = "events_schedule",
                                bitmap = bmp,
                                textContent = txt,
                                textFileExt = "txt",
                                textMimeType = "text/plain",
                                textActionLabel = "TXT"
                            )
                        },
                        modifier = Modifier.testTag("events_export_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = if (isBn) "এক্সপোর্ট / ইমেজ সেভ" else "Preview & Export",
                            tint = palette.tealPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            editingEvent = null
                            showSheet = true
                        },
                        modifier = Modifier.testTag("events_add_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = if (isBn) "নতুন ইভেন্ট" else "Add event",
                            tint = palette.tealPrimary
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (events.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Event,
                        title = if (isBn) "কোনো ইভেন্ট নেই" else "No events scheduled",
                        subtitle = if (isBn) "যেকোনো গুরুত্বপূর্ণ তারিখ ও সময় সেভ করে রাখুন — কতদিন বাকি তা সঙ্গে সঙ্গে দেখাবে।" else "Save any important date and time with an automatic countdown.",
                        accent = palette.amberWarning,
                        actionLabel = if (isBn) "নতুন ইভেন্ট যোগ করুন" else "Add Event",
                        onAction = {
                            editingEvent = null
                            showSheet = true
                        }
                    )
                }
            } else {
                items(events, key = { it.id }) { event ->
                    val diffDays = remember(event.dateMillis) { daysFromToday(event.dateMillis) }
                    val countdownText = when {
                        diffDays == 0 -> if (isBn) "আজ" else "Today"
                        diffDays == 1 -> if (isBn) "আগামীকাল" else "Tomorrow"
                        diffDays > 1 -> if (isBn) "$diffDays দিন বাকি" else "In $diffDays days"
                        else -> if (isBn) "${-diffDays} দিন আগে" else "${-diffDays}d ago"
                    }
                    val accent = when {
                        diffDays < 0 -> palette.textMuted
                        diffDays == 0 -> palette.crimsonError
                        diffDays == 1 -> palette.amberWarning
                        diffDays <= 7 -> palette.blueSecondary
                        else -> palette.tealPrimary
                    }

                    val dayNum = remember(event.dateMillis) {
                        SimpleDateFormat("dd", Locale.US).format(Date(event.dateMillis))
                    }
                    val monthShort = remember(event.dateMillis) {
                        SimpleDateFormat("MMM", Locale.US).format(Date(event.dateMillis)).uppercase(Locale.US)
                    }

                    CommandGlassCard(
                        borderColor = accent.copy(alpha = if (diffDays < 0) 0.18f else 0.36f),
                        contentPadding = PaddingValues(13.dp),
                        onClick = {
                            editingEvent = event
                            showSheet = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Crisp calendar date badge
                            Box(
                                modifier = Modifier
                                    .size(width = 50.dp, height = 54.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(accent.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = monthShort,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = dayNum,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accent
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (diffDays < 0) palette.textSecondary else palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = dateFmt.format(Date(event.dateMillis)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPill(text = countdownText, accent = accent)
                                    StatusPill(
                                        text = timeFmt.format(Date(event.dateMillis)),
                                        accent = palette.tealPrimary,
                                        icon = Icons.Default.Schedule
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(
                                    onClick = {
                                        editingEvent = event
                                        showSheet = true
                                    },
                                    modifier = Modifier.testTag("event_edit_${event.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = if (isBn) "এডিট" else "Edit event",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteEvent(event.id) },
                                    modifier = Modifier.testTag("event_delete_${event.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = if (isBn) "মুছে ফেলুন" else "Delete event",
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (event.note.isNotBlank()) {
                            Text(
                                text = event.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                CommandPrimaryButton(
                    text = if (isBn) "নতুন ইভেন্ট যোগ করুন" else "Add Event",
                    icon = Icons.Default.Add,
                    onClick = {
                        editingEvent = null
                        showSheet = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("events_bottom_add_btn")
                )
            }
        }
    }

    if (showSheet) {
        EventEditorSheet(
            existing = editingEvent,
            isBn = isBn,
            onDismiss = { showSheet = false },
            onSave = { title, dateMillis, note ->
                onSaveEvent(editingEvent?.id, title, dateMillis, "", note)
                showSheet = false
            }
        )
    }

    exportPayload?.let { payload ->
        HubExportPreviewSheet(
            payload = payload,
            isBn = isBn,
            onDismiss = { exportPayload = null }
        )
    }
}

private fun daysFromToday(dateMillis: Long): Int {
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val target = Calendar.getInstance().apply {
        timeInMillis = dateMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return Math.round((target.timeInMillis - today.timeInMillis).toDouble() / 86_400_000.0).toInt()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventEditorSheet(
    existing: EventItem?,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Long, String) -> Unit
) {
    val palette = LocalFocusPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialCal = remember(existing?.id) {
        Calendar.getInstance().apply {
            if (existing != null) {
                timeInMillis = existing.dateMillis
            } else {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 10)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
    }

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var selectedDateMillis by remember { mutableLongStateOf(initialCal.timeInMillis) }
    var selectedHour by remember { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf(initialCal.get(Calendar.MINUTE)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.US) }
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }
    val previewCal = remember(selectedDateMillis, selectedHour, selectedMinute) {
        Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            set(Calendar.HOUR_OF_DAY, selectedHour)
            set(Calendar.MINUTE, selectedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existing != null) (if (isBn) "ইভেন্ট আপডেট" else "Edit Event")
                else (if (isBn) "নতুন ইভেন্ট" else "New Event"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                label = { Text(if (isBn) "ইভেন্টের নাম" else "Event title") },
                placeholder = { Text(if (isBn) "যেমন: ক্লায়েন্ট কল বা বিল জমা" else "e.g., Client presentation") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input")
            )

            // Date & Time side-by-side picker buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardElevated.copy(alpha = if (palette.isDark) 0.5f else 0.7f),
                    border = BorderStroke(1.dp, palette.tealPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("event_pick_date_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = palette.tealPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = if (isBn) "তারিখ" else "Date",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Text(
                                text = dateFmt.format(Date(previewCal.timeInMillis)),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardElevated.copy(alpha = if (palette.isDark) 0.5f else 0.7f),
                    border = BorderStroke(1.dp, palette.blueSecondary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("event_pick_time_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = palette.blueSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = if (isBn) "সময়" else "Time",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Text(
                                text = timeFmt.format(Date(previewCal.timeInMillis)),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                shape = RoundedCornerShape(14.dp),
                label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Note (optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
                CommandPrimaryButton(
                    text = if (isBn) "সেভ করুন" else "Save Event",
                    enabled = title.isNotBlank(),
                    accentStart = palette.tealPrimary,
                    accentEnd = palette.blueSecondary,
                    onClick = {
                        if (title.isNotBlank()) {
                            onSave(title.trim(), previewCal.timeInMillis, note.trim())
                        }
                    },
                    modifier = Modifier
                        .weight(1.8f)
                        .testTag("event_save_btn")
                )
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
                            val localCal = Calendar.getInstance().apply {
                                set(utcCal.get(Calendar.YEAR), utcCal.get(Calendar.MONTH), utcCal.get(Calendar.DAY_OF_MONTH), selectedHour, selectedMinute, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            selectedDateMillis = localCal.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(if (isBn) "ঠিক আছে" else "OK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(if (isBn) "বাতিল" else "Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = palette.card,
            titleContentColor = palette.textPrimary,
            title = {
                Text(
                    text = if (isBn) "সময় নির্বাচন করুন" else "Select Time",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedHour = timeState.hour
                        selectedMinute = timeState.minute
                        showTimePicker = false
                    },
                    modifier = Modifier.testTag("event_time_ok_btn")
                ) {
                    Text(if (isBn) "ঠিক আছে" else "Set Time", fontWeight = FontWeight.Bold, color = palette.tealPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel", color = Color.Unspecified)
                }
            }
        )
    }
}
