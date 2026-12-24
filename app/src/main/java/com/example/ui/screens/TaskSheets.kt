package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.local.FocusSessionEntity
import com.example.data.local.ProofRecordEntity
import com.example.data.local.TaskEntity
import com.example.model.ProofType
import com.example.model.RecurrenceType
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun formatWatchDuration(minutes: Int): String {
    val safe = minutes.coerceIn(5, 480)
    val hrs = safe / 60
    val mins = safe % 60
    return "%02d:%02d".format(hrs, mins)
}

private fun startOfLocalDayMillis(millis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun dayOffsetFromToday(millis: Long): Int {
    val today = startOfLocalDayMillis(System.currentTimeMillis())
    val target = startOfLocalDayMillis(millis)
    return Math.round((target - today).toDouble() / 86_400_000.0).toInt()
}

private fun formatShortDueDate(millis: Long): String {
    return when (dayOffsetFromToday(millis)) {
        0 -> "Today"
        1 -> "Tomorrow"
        -1 -> "Yesterday"
        else -> SimpleDateFormat("dd MMM", Locale.US).format(Date(millis))
    }
}

private fun formatDueTime(millis: Long): String {
    return SimpleDateFormat("hh:mm a", Locale.US).format(Date(millis))
}

private fun defaultTodayDeadlineMillis(): Long {
    val now = Calendar.getInstance()
    val candidate = Calendar.getInstance().apply {
        add(Calendar.HOUR_OF_DAY, 4)
    }
    return if (candidate.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) &&
        candidate.get(Calendar.YEAR) == now.get(Calendar.YEAR)
    ) {
        candidate.timeInMillis
    } else {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}

private fun applyUtcPickerDateToLocal(utcMillis: Long, currentLocalMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val oldLocal = Calendar.getInstance().apply { timeInMillis = currentLocalMillis }
    val newLocal = Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, oldLocal.get(Calendar.HOUR_OF_DAY))
        set(Calendar.MINUTE, oldLocal.get(Calendar.MINUTE))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return newLocal.timeInMillis
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    initial: TaskEntity?,
    onDismiss: () -> Unit,
    onSave: (
        String, String, TaskCategory, TaskPriority, Long, Int, String,
        Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Int, List<String>
    ) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val stateKey = initial?.id ?: -1L
    var title by rememberSaveable(stateKey) { mutableStateOf(initial?.title.orEmpty()) }
    var description by rememberSaveable(stateKey) { mutableStateOf(initial?.description.orEmpty()) }
    var category by rememberSaveable(stateKey) {
        mutableStateOf(TaskCategory.entries.firstOrNull { it.name == initial?.category } ?: TaskCategory.PERSONAL_DEVELOPMENT)
    }
    var priority by rememberSaveable(stateKey) {
        mutableStateOf(TaskPriority.entries.firstOrNull { it.name == initial?.priority } ?: TaskPriority.MEDIUM)
    }
    var deadlineMillis by rememberSaveable(stateKey) {
        mutableLongStateOf(initial?.deadlineMillis ?: defaultTodayDeadlineMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var estimatedMinutes by rememberSaveable(stateKey) { mutableIntStateOf((initial?.estimatedMinutes ?: 30).coerceIn(5, 240)) }
    var isMandatory by rememberSaveable(stateKey) { mutableStateOf(initial?.isMandatory ?: false) }
    var requirePhoto by rememberSaveable(stateKey) { mutableStateOf(initial?.requirePhotoProof ?: false) }
    var requireScreenshot by rememberSaveable(stateKey) { mutableStateOf(initial?.requireScreenshotProof ?: false) }
    var requireWritten by rememberSaveable(stateKey) { mutableStateOf(initial?.requireWrittenReport ?: false) }
    var requireFocus by rememberSaveable(stateKey) { mutableStateOf(initial?.requireFocusSession ?: false) }
    var requireConfirm by rememberSaveable(stateKey) { mutableStateOf(initial?.requireManualConfirm ?: false) }
    var reminderInterval by rememberSaveable(stateKey) { mutableIntStateOf(initial?.reminderIntervalMinutes ?: 30) }
    var showMoreOptions by rememberSaveable(stateKey) { mutableStateOf(false) }
    var draftSubtaskInput by rememberSaveable(stateKey) { mutableStateOf("") }
    var draftSubtasks by remember(stateKey) { mutableStateOf<List<String>>(emptyList()) }

    val activeProofCount = listOf(requireScreenshot, requirePhoto, requireWritten, requireFocus, requireConfirm).count { it }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactIconBadge(
                    icon = Icons.Default.EditNote,
                    accent = palette.tealPrimary,
                    sizeDp = 38,
                    iconSizeDp = 21
                )
                Text(
                    text = if (initial == null) strings.taskEditorCreateTitle else strings.taskEditorEditTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }

            // 1. Task Title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = palette.tealPrimary) },
                label = { Text(strings.taskEditorTitleLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            // 2. Watch-Style Task Duration Card with compact Date & Time pickers on the right
            Surface(
                color = palette.canvas.copy(alpha = 0.72f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, palette.tealPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                val dueDateLabel = formatShortDueDate(deadlineMillis)
                val dueTimeLabel = formatDueTime(deadlineMillis)
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Icon(Icons.Default.WatchLater, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = strings.taskEditorEstMinLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = palette.blueContainer.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, palette.blueSecondary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable { showDatePicker = true }
                                    .testTag("task_date_pick_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = "Pick date",
                                        tint = palette.blueSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = dueDateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.blueSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Surface(
                                color = palette.card,
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, palette.outline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable { showTimePicker = true }
                                    .testTag("task_time_pick_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = "Set time",
                                        tint = palette.tealPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = dueTimeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Watch Dial + Stepper Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val dialFraction = ((estimatedMinutes % 120).let { if (it == 0 && estimatedMinutes > 0) 120 else it } / 120f).coerceIn(0.05f, 1f)
                        Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(palette.outline, 0f, 360f, false, style = stroke)
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(palette.tealPrimary, palette.blueSecondary, palette.tealPrimary)),
                                    startAngle = -90f,
                                    sweepAngle = dialFraction * 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatWatchDuration(estimatedMinutes),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = palette.tealPrimary
                                )
                                Text(
                                    text = "${estimatedMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.card)
                                    .border(1.dp, palette.outline, CircleShape)
                                    .clickable { estimatedMinutes = (estimatedMinutes - 5).coerceAtLeast(5) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease 5 minutes", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                            }
                            Slider(
                                value = estimatedMinutes.coerceIn(5, 240).toFloat(),
                                onValueChange = { estimatedMinutes = ((it / 5f).toInt() * 5).coerceIn(5, 240) },
                                valueRange = 5f..240f,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.card)
                                    .border(1.dp, palette.outline, CircleShape)
                                    .clickable { estimatedMinutes = (estimatedMinutes + 5).coerceAtMost(240) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase 5 minutes", tint = palette.tealPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Evenly distributed duration chips so all 6 fit cleanly without clipping
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15, 30, 45, 60, 90, 120).forEach { presetMin ->
                            val selected = estimatedMinutes == presetMin
                            val label = when (presetMin) {
                                90 -> "1.5h"
                                60, 120 -> "${presetMin / 60}h"
                                else -> "${presetMin}m"
                            }
                            Surface(
                                color = if (selected) palette.blueContainer else palette.card,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.blueSecondary else palette.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { estimatedMinutes = presetMin }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) palette.blueSecondary else palette.textPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Work Priority (Low, Medium, High, Critical)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(18.dp))
                    Text(strings.taskEditorPriorityLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskPriority.entries.forEach { prio ->
                        val prioColor = when (prio) {
                            TaskPriority.LOW -> palette.emeraldSuccess
                            TaskPriority.MEDIUM -> palette.blueSecondary
                            TaskPriority.HIGH -> palette.amberWarning
                            TaskPriority.CRITICAL -> palette.crimsonError
                        }
                        FilterChip(
                            selected = priority == prio,
                            onClick = { priority = prio },
                            leadingIcon = {
                                Icon(Icons.Default.Flag, contentDescription = null, tint = prioColor, modifier = Modifier.size(15.dp))
                            },
                            label = { Text(prio.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = prioColor.copy(alpha = 0.16f),
                                selectedLabelColor = prioColor
                            )
                        )
                    }
                }
            }

            // 4. Mandatory Daily Task Switch
            Surface(
                color = if (isMandatory) palette.crimsonContainer.copy(alpha = 0.35f) else palette.canvas.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isMandatory) palette.crimsonError.copy(alpha = 0.45f) else palette.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val next = !isMandatory
                            isMandatory = next
                            if (next && !requireScreenshot && !requirePhoto && !requireWritten && !requireFocus && !requireConfirm) {
                                requireConfirm = true
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isMandatory) palette.crimsonError else palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(strings.taskEditorMandatoryTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Switch(
                        checked = isMandatory,
                        onCheckedChange = { enabled ->
                            isMandatory = enabled
                            if (enabled && !requireScreenshot && !requirePhoto && !requireWritten && !requireFocus && !requireConfirm) {
                                requireConfirm = true
                            }
                        }
                    )
                }
            }

            // 4b. Subtasks (Optional)
            if (initial == null) {
                Surface(
                    color = palette.canvas.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Checklist, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (draftSubtasks.isEmpty()) "Subtasks (Optional)" else "Subtasks (${draftSubtasks.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        draftSubtasks.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.card)
                                    .border(0.75.dp, palette.outline.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .padding(start = 10.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { draftSubtasks = draftSubtasks.toMutableList().also { it.removeAt(idx) } }
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove subtask", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = draftSubtaskInput,
                                onValueChange = { draftSubtaskInput = it },
                                placeholder = { Text("Add a subtask step...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("draft_subtask_input")
                            )
                            IconButton(
                                onClick = {
                                    val clean = draftSubtaskInput.trim()
                                    if (clean.isNotEmpty() && draftSubtasks.size < 30) {
                                        draftSubtasks = draftSubtasks + clean
                                        draftSubtaskInput = ""
                                    }
                                },
                                modifier = Modifier.testTag("add_draft_subtask_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add subtask", tint = palette.tealPrimary)
                            }
                        }
                    }
                }
            }

            // 5. More Rules & Proof Option (Description/Note, Category, Remind, Proof Requirements)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.canvas.copy(alpha = 0.7f))
                    .border(1.dp, palette.outline, RoundedCornerShape(14.dp))
                    .clickable { showMoreOptions = !showMoreOptions }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = palette.tealPrimary)
                    Text(
                        text = if (activeProofCount > 0) "${strings.taskMoreOptionsLabel} ($activeProofCount)" else strings.taskMoreOptionsLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.tealPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (showMoreOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = palette.textSecondary
                )
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Description / Note
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = palette.textSecondary) },
                        label = { Text(strings.taskEditorDescLabel) },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Category
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Category, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(16.dp))
                            Text(strings.taskEditorCategoryLabel, style = MaterialTheme.typography.titleSmall)
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TaskCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                    }

                    // Remind interval chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = palette.amberWarning, modifier = Modifier.size(16.dp))
                            Text(strings.taskEditorRemindLabel, style = MaterialTheme.typography.titleSmall)
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(15, 30, 60, 120).forEach { mins ->
                                FilterChip(
                                    selected = reminderInterval == mins,
                                    onClick = { reminderInterval = mins },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }
                    }

                    // Proof Requirement toggles
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = palette.emeraldSuccess, modifier = Modifier.size(16.dp))
                            Text(strings.taskEditorProofTitle, style = MaterialTheme.typography.titleSmall)
                        }
                        ProofToggleRow(Icons.Default.Image, strings.proofItemScreenshot, requireScreenshot) { requireScreenshot = it }
                        ProofToggleRow(Icons.Default.CameraAlt, strings.proofItemPhoto, requirePhoto) { requirePhoto = it }
                        ProofToggleRow(Icons.Default.Description, strings.proofItemReport, requireWritten) { requireWritten = it }
                        ProofToggleRow(Icons.Default.WatchLater, strings.proofItemFocusSession, requireFocus) { requireFocus = it }
                        ProofToggleRow(Icons.Default.CheckCircle, strings.proofItemManualConfirm, requireConfirm) { requireConfirm = it }
                    }
                }
            }

            CommandPrimaryButton(
                text = strings.taskEditorSaveBtn,
                icon = Icons.Default.Verified,
                onClick = {
                    val pendingInput = draftSubtaskInput.trim()
                    val finalSubtasks = if (initial == null && pendingInput.isNotEmpty()) {
                        draftSubtasks + pendingInput
                    } else {
                        draftSubtasks
                    }
                    onSave(
                        title,
                        description,
                        category,
                        priority,
                        deadlineMillis,
                        estimatedMinutes,
                        initial?.recurrence ?: RecurrenceType.NONE.name,
                        isMandatory,
                        requirePhoto,
                        requireScreenshot,
                        requireWritten,
                        requireFocus,
                        requireConfirm,
                        reminderInterval,
                        finalSubtasks
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .testTag("save_task_button")
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val localCal = Calendar.getInstance().apply { timeInMillis = deadlineMillis }
        val initialUtcMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(localCal.get(Calendar.YEAR), localCal.get(Calendar.MONTH), localCal.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { pickedUtc ->
                        deadlineMillis = applyUtcPickerDateToLocal(pickedUtc, deadlineMillis)
                    }
                    showDatePicker = false
                }) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val localCal = Calendar.getInstance().apply { timeInMillis = deadlineMillis }
        val timePickerState = rememberTimePickerState(
            initialHour = localCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = localCal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = palette.card,
            title = { Text("Select Due Time", fontWeight = FontWeight.Bold) },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val updated = Calendar.getInstance().apply {
                        timeInMillis = deadlineMillis
                        set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        set(Calendar.MINUTE, timePickerState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    deadlineMillis = updated.timeInMillis
                    showTimePicker = false
                }) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProofToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Icon(icon, contentDescription = null, tint = if (checked) palette.tealPrimary else palette.textSecondary, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ProofSubmissionSheet(
    task: TaskEntity,
    existingProofs: List<ProofRecordEntity> = emptyList(),
    completedSessions: List<FocusSessionEntity> = emptyList(),
    onDismiss: () -> Unit,
    onStartFocusForTask: () -> Unit = {},
    onSubmit: (String, Uri?, Uri?, Boolean, String?) -> Unit,
    onRequestAiAdvisory: suspend (String, String, Uri) -> Result<String>
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var writtenReport by rememberSaveable(task.id) { mutableStateOf("") }
    var photoUriStr by rememberSaveable(task.id) { mutableStateOf<String?>(null) }
    var screenshotUriStr by rememberSaveable(task.id) { mutableStateOf<String?>(null) }
    var pendingCameraUriStr by rememberSaveable(task.id) { mutableStateOf<String?>(null) }
    var confirmed by rememberSaveable(task.id) { mutableStateOf(false) }
    var aiAdvisory by rememberSaveable(task.id) { mutableStateOf<String?>(null) }
    var aiLoading by rememberSaveable(task.id) { mutableStateOf(false) }
    var showSubmitWarning by rememberSaveable(task.id) { mutableStateOf(false) }

    val photoUri = photoUriStr?.let(Uri::parse)
    val screenshotUri = screenshotUriStr?.let(Uri::parse)

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val persisted = copyUriToProofFile(context, uri, "screenshot") ?: uri
                screenshotUriStr = persisted.toString()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUriStr != null) {
            photoUriStr = pendingCameraUriStr
        }
    }

    val savedHasScreenshot = existingProofs.any {
        it.proofTypesSubmitted.contains(ProofType.SCREENSHOT.name) && !it.mediaUriString.isNullOrBlank()
    }
    val savedHasPhoto = existingProofs.any {
        it.proofTypesSubmitted.contains(ProofType.PHOTO.name) && !it.mediaUriString.isNullOrBlank()
    }
    val savedHasReport = existingProofs.any {
        it.proofTypesSubmitted.contains(ProofType.WRITTEN_REPORT.name) && it.writtenReport.trim().length >= 10
    }
    val savedHasConfirm = existingProofs.any { it.manualConfirmed }
    val hasFocusCompleted = completedSessions.isNotEmpty() || existingProofs.any {
        it.proofTypesSubmitted.contains(ProofType.FOCUS_SESSION.name)
    }

    val screenshotReady = !task.requireScreenshotProof || screenshotUri != null || savedHasScreenshot ||
        (!task.requirePhotoProof && photoUri != null)
    val photoReady = !task.requirePhotoProof || photoUri != null || savedHasPhoto ||
        (!task.requireScreenshotProof && screenshotUri != null)
    val reportReady = !task.requireWrittenReport || writtenReport.trim().length >= 10 || savedHasReport
    val focusReady = !task.requireFocusSession || hasFocusCompleted
    val confirmReady = !task.requireManualConfirm || confirmed || savedHasConfirm

    val missingItems = remember(screenshotReady, photoReady, reportReady, focusReady, confirmReady, strings) {
        buildList {
            if (!screenshotReady) add(strings.proofItemScreenshot)
            if (!photoReady) add(strings.proofItemPhoto)
            if (!reportReady) add(strings.proofItemReport)
            if (!focusReady) add(strings.proofItemFocusSession)
            if (!confirmReady) add(strings.proofItemManualConfirm)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = { Text("${strings.proofDialogTitle}: ${task.title}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.canvas.copy(alpha = 0.65f))
                        .border(1.dp, palette.outline, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(strings.proofChecklistTitle, style = MaterialTheme.typography.labelMedium, color = palette.tealPrimary)
                    if (task.requireScreenshotProof) {
                        ProofRequirementRow(strings.proofItemScreenshot, screenshotReady)
                    }
                    if (task.requirePhotoProof) {
                        ProofRequirementRow(strings.proofItemPhoto, photoReady)
                    }
                    if (task.requireWrittenReport) {
                        ProofRequirementRow(strings.proofItemReport, reportReady)
                    }
                    if (task.requireFocusSession) {
                        ProofRequirementRow(strings.proofItemFocusSession, focusReady)
                    }
                    if (task.requireManualConfirm) {
                        ProofRequirementRow(strings.proofItemManualConfirm, confirmReady)
                    }
                }

                if (task.requireFocusSession && !focusReady) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.amberContainer.copy(alpha = 0.45f))
                            .border(1.dp, palette.amberWarning.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = palette.amberWarning, modifier = Modifier.padding(top = 2.dp))
                            Text(
                                text = strings.proofFocusSessionExplain,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                        }
                        CommandTonalButton(
                            text = strings.proofStartFocusNeeded,
                            icon = Icons.Default.PlayArrow,
                            accent = palette.amberWarning,
                            onClick = {
                                onDismiss()
                                onStartFocusForTask()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (task.requireScreenshotProof || !task.requirePhotoProof) {
                    CommandTonalButton(
                        text = if (screenshotUri != null || savedHasScreenshot) strings.proofScreenshotAttached else strings.proofScreenshotBtn,
                        icon = Icons.Default.Image,
                        accent = if (screenshotUri != null || savedHasScreenshot) palette.emeraldSuccess else palette.blueSecondary,
                        onClick = {
                            screenshotPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_screenshot_button")
                    )
                }

                if (task.requirePhotoProof) {
                    CommandTonalButton(
                        text = if (photoUri != null || savedHasPhoto) strings.proofPhotoAttached else strings.proofPhotoBtn,
                        icon = Icons.Default.CameraAlt,
                        accent = if (photoUri != null || savedHasPhoto) palette.emeraldSuccess else palette.blueSecondary,
                        onClick = {
                            val dir = File(context.filesDir, "proofs").apply { mkdirs() }
                            val file = File(dir, "proof_${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            pendingCameraUriStr = uri.toString()
                            cameraLauncher.launch(uri)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("take_photo_proof_button")
                    )
                }

                val previewUri = screenshotUri ?: photoUri
                if (previewUri != null) {
                    AsyncImage(
                        model = previewUri,
                        contentDescription = "Attached proof preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    CommandTonalButton(
                        text = if (aiLoading) "..." else "AI Review (Optional)",
                        accent = palette.amberWarning,
                        enabled = !aiLoading,
                        onClick = {
                            aiLoading = true
                            scope.launch {
                                val res = onRequestAiAdvisory(task.title, writtenReport, previewUri)
                                aiAdvisory = res.fold(
                                    onSuccess = { it },
                                    onFailure = { "Advisory unavailable: ${it.localizedMessage}" }
                                )
                                aiLoading = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (aiAdvisory != null) {
                        Text(
                            text = aiAdvisory!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }

                val reportCharLen = writtenReport.trim().length
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = writtenReport,
                        onValueChange = { writtenReport = it },
                        label = { Text(strings.proofReportLabel) },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("proof_report_input")
                    )
                    if (task.requireWrittenReport && !savedHasReport) {
                        Text(
                            text = strings.proofReportCharCountFormat.format(reportCharLen),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reportCharLen >= 10) palette.emeraldSuccess else palette.amberWarning,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { confirmed = !confirmed },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = confirmed || savedHasConfirm,
                        onCheckedChange = { confirmed = it },
                        modifier = Modifier.testTag("proof_manual_confirm_checkbox")
                    )
                    Text(strings.proofConfirmText, style = MaterialTheme.typography.bodySmall)
                }

                if (showSubmitWarning && missingItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.crimsonContainer)
                            .border(1.dp, palette.crimsonError.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = palette.crimsonError)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(strings.proofMissingBannerPrefix, style = MaterialTheme.typography.labelSmall, color = palette.crimsonError, fontWeight = FontWeight.Bold)
                            missingItems.forEach { item ->
                                Text("• $item", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            CommandPrimaryButton(
                text = strings.proofSubmitBtn,
                onClick = {
                    if (missingItems.isNotEmpty()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showSubmitWarning = true
                    }
                    onSubmit(writtenReport, photoUri, screenshotUri, confirmed || savedHasConfirm, aiAdvisory)
                },
                modifier = Modifier.testTag("submit_proof_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.proofCancelBtn) }
        }
    )
}

@Composable
private fun ProofRequirementRow(label: String, satisfied: Boolean) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (satisfied) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (satisfied) palette.emeraldSuccess else palette.amberWarning,
            modifier = Modifier.height(16.dp)
        )
        Text(
            text = if (satisfied) "$label — ${strings.proofReadyLabel}" else "$label — ${strings.proofRequiredLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = if (satisfied) palette.emeraldSuccess else palette.textSecondary,
            fontWeight = if (satisfied) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

private suspend fun copyUriToProofFile(context: Context, sourceUri: Uri, prefix: String): Uri? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "proofs").apply { mkdirs() }
            val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (dest.exists() && dest.length() > 0L) {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
            } else {
                null
            }
        }.getOrNull()
    }
