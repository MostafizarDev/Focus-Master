package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.model.UiLanguage
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.CompactSearchField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class TaskDateGroup(
    val dayStartMillis: Long,
    val label: String,
    val tasks: List<TaskEntity>,
    val doneCount: Int,
    val totalMinutes: Int
)

private fun startOfDayMillis(timeMillis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = timeMillis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun formatTaskDateLabel(dayStartMillis: Long, todayStartMillis: Long, lang: UiLanguage): String {
    val dayMs = 86_400_000L
    val diffDays = Math.round((dayStartMillis - todayStartMillis).toDouble() / dayMs).toInt()
    return when (diffDays) {
        0 -> when (lang) {
            UiLanguage.BANGLA -> "আজ"
            UiLanguage.BANGLISH -> "Ajke (Today)"
            UiLanguage.ENGLISH -> "Today"
        }
        -1 -> when (lang) {
            UiLanguage.BANGLA -> "গতকাল"
            UiLanguage.BANGLISH -> "Gotokal (Yesterday)"
            UiLanguage.ENGLISH -> "Yesterday"
        }
        1 -> when (lang) {
            UiLanguage.BANGLA -> "আগামীকাল"
            UiLanguage.BANGLISH -> "Agamikal (Tomorrow)"
            UiLanguage.ENGLISH -> "Tomorrow"
        }
        else -> SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(dayStartMillis))
    }
}

private fun taskCategoryIcon(categoryName: String, isDone: Boolean): ImageVector {
    if (isDone) return Icons.Default.CheckCircle
    return when (categoryName) {
        TaskCategory.OFFICE_WORK.name -> Icons.Default.Work
        TaskCategory.FREELANCING.name -> Icons.Default.LaptopMac
        TaskCategory.ENGLISH_LEARNING.name -> Icons.Default.MenuBook
        TaskCategory.WEBSITE_DEVELOPMENT.name -> Icons.Default.LaptopMac
        TaskCategory.SKILL_DEVELOPMENT.name -> Icons.Default.AutoAwesome
        TaskCategory.PERSONAL_DEVELOPMENT.name -> Icons.Default.TaskAlt
        TaskCategory.FAMILY.name -> Icons.Default.Home
        TaskCategory.HEALTH.name -> Icons.Default.FitnessCenter
        else -> Icons.Default.TaskAlt
    }
}

@Composable
fun TasksScreen(
    state: MainUiState,
    pendingProofTask: TaskEntity?,
    onDismissProofSheet: () -> Unit,
    onSaveTask: (
        existingId: Long?,
        title: String,
        description: String,
        category: TaskCategory,
        priority: TaskPriority,
        deadlineMillis: Long,
        estimatedMinutes: Int,
        recurrence: String,
        isMandatory: Boolean,
        requirePhoto: Boolean,
        requireScreenshot: Boolean,
        requireWritten: Boolean,
        requireFocusSession: Boolean,
        requireManualConfirm: Boolean,
        reminderIntervalMinutes: Int,
        initialSubtasks: List<String>
    ) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onUpdateStatus: (TaskEntity, TaskStatus) -> Unit,
    onAddSubtask: (Long, String) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (Long) -> Unit,
    onSubmitProof: (TaskEntity, String, Uri?, Uri?, Boolean, String?) -> Unit,
    onRequestAiAdvisory: suspend (String, String, Uri) -> Result<String>,
    onStartFocusForTask: (TaskEntity) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val lang = state.settings.uiLanguage
    var searchQuery by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var expandedTaskId by remember { mutableStateOf<Long?>(null) }
    var taskPendingDelete by remember { mutableStateOf<TaskEntity?>(null) }
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Pending, 2=Done

    var collapsedDays by remember { mutableStateOf(setOf<Long>()) }

    val pendingCount = state.tasks.count { it.status != TaskStatus.COMPLETED.name }
    val doneCount = state.tasks.count { it.status == TaskStatus.COMPLETED.name }
    val displayedTasks = remember(state.tasks, filterTab, searchQuery) {
        state.tasks.filter { task ->
            val tabOk = when (filterTab) {
                1 -> task.status != TaskStatus.COMPLETED.name
                2 -> task.status == TaskStatus.COMPLETED.name
                else -> true
            }
            val searchOk = searchQuery.isBlank() ||
                task.title.contains(searchQuery, ignoreCase = true) ||
                task.description.contains(searchQuery, ignoreCase = true)
            tabOk && searchOk
        }
    }
    val dateGroups = remember(displayedTasks, lang) {
        val todayStart = startOfDayMillis(System.currentTimeMillis())
        displayedTasks
            .groupBy { task ->
                val anchorMillis = if (task.status == TaskStatus.COMPLETED.name) {
                    task.completedAtMillis ?: task.updatedAtMillis
                } else {
                    task.deadlineMillis
                }
                startOfDayMillis(anchorMillis)
            }
            .entries
            .sortedByDescending { it.key }
            .map { (dayStart, dayTasks) ->
                val sorted = dayTasks.sortedWith(
                    compareBy<TaskEntity> { it.status == TaskStatus.COMPLETED.name }
                        .thenByDescending { if (it.status == TaskStatus.COMPLETED.name) it.completedAtMillis ?: it.updatedAtMillis else -it.deadlineMillis }
                )
                TaskDateGroup(
                    dayStartMillis = dayStart,
                    label = formatTaskDateLabel(dayStart, todayStart, lang),
                    tasks = sorted,
                    doneCount = sorted.count { it.status == TaskStatus.COMPLETED.name },
                    totalMinutes = sorted.sumOf { it.estimatedMinutes }
                )
            }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.myTasksTitle,
            leadingIcon = Icons.Default.Checklist,
            titleBlockBox = true,
            bottomContent = {
                CompactSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = strings.searchTasksHint,
                    testTag = "tasks_search_input",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterTab == 0,
                        onClick = { filterTab = 0 },
                        label = { Text("${strings.allFilterLabel} (${state.tasks.size})") }
                    )
                    FilterChip(
                        selected = filterTab == 1,
                        onClick = { filterTab = 1 },
                        label = { Text("${strings.pendingLabel} ($pendingCount)") }
                    )
                    FilterChip(
                        selected = filterTab == 2,
                        onClick = { filterTab = 2 },
                        label = { Text("${strings.doneLabel} ($doneCount)") }
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (displayedTasks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.TaskAlt,
                        title = strings.noTasksLabel,
                        subtitle = when (lang) {
                            UiLanguage.BANGLA -> "নতুন কাজ যোগ করুন অথবা এআই কোচকে বলুন আপনার আজকের টাস্ক সাজিয়ে দিতে।"
                            UiLanguage.BANGLISH -> "Notun Task add korun ba AI Coach-ke বলুন আপনার আজকের কাজ সাজিয়ে দিতে।"
                            UiLanguage.ENGLISH -> "Tap below to add a task, or ask your AI Coach to break a goal into timed steps."
                        },
                        accent = palette.tealPrimary,
                        actionLabel = strings.newTaskBtn,
                        onAction = {
                            editingTask = null
                            showCreateEditor = true
                        }
                    )
                }
            } else {
                dateGroups.forEach { group ->
                    val isCollapsed = group.dayStartMillis in collapsedDays
                    val total = group.tasks.size
                    val allDone = total > 0 && group.doneCount == total
                    val progress = if (total > 0) group.doneCount.toFloat() / total.toFloat() else 0f
                    val badgeAccent = if (allDone) palette.emeraldSuccess else palette.tealPrimary
                    item(key = "date_header_${group.dayStartMillis}") {
                        Surface(
                            color = palette.surface.copy(alpha = if (palette.isDark) 0.72f else 0.9f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    collapsedDays = if (isCollapsed) {
                                        collapsedDays - group.dayStartMillis
                                    } else {
                                        collapsedDays + group.dayStartMillis
                                    }
                                }
                                .testTag("task_date_header_${group.dayStartMillis}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (isCollapsed) Icons.Default.ChevronRight else Icons.Default.ExpandMore,
                                            contentDescription = if (isCollapsed) "Expand date group" else "Collapse date group",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = null,
                                            tint = badgeAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = group.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val doneWord = if (lang == UiLanguage.BANGLA) "শেষ" else "done"
                                    val summaryText = if (group.totalMinutes > 0) {
                                        "${group.doneCount}/$total $doneWord • ${group.totalMinutes}m"
                                    } else {
                                        "${group.doneCount}/$total $doneWord"
                                    }
                                    Surface(
                                        color = badgeAccent.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = summaryText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = badgeAccent,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = badgeAccent,
                                    trackColor = palette.outline.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                    if (!isCollapsed) {
                        items(group.tasks, key = { it.id }) { task ->
                            Box(modifier = Modifier.animateItem()) {
                                SwipeableTaskCard(
                                    task = task,
                                    subtasks = state.subtasksByTask[task.id].orEmpty(),
                                    expanded = expandedTaskId == task.id,
                                    onToggleExpand = {
                                        expandedTaskId = if (expandedTaskId == task.id) null else task.id
                                    },
                                    onEdit = {
                                        editingTask = task
                                        showCreateEditor = true
                                    },
                                    onDelete = { taskPendingDelete = task },
                                    onStatusChange = { status -> onUpdateStatus(task, status) },
                                    onStartFocus = { onStartFocusForTask(task) },
                                    onAddSubtask = { title -> onAddSubtask(task.id, title) },
                                    onToggleSubtask = onToggleSubtask,
                                    onDeleteSubtask = onDeleteSubtask
                                )
                            }
                        }
                    }
                }
            }
        }
        PinnedBottomActionDock {
            CommandPrimaryButton(
                text = strings.newTaskBtn,
                icon = Icons.Default.Add,
                onClick = {
                    editingTask = null
                    showCreateEditor = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_task_fab")
            )
        }
    }

    if (showCreateEditor) {
        TaskEditorSheet(
            initial = editingTask,
            onDismiss = { showCreateEditor = false },
            onSave = { title, desc, cat, prio, deadline, estMin, rec, mand, photo, shot, written, focusReq, confirmReq, remMin, initialSubtasks ->
                onSaveTask(
                    editingTask?.id,
                    title, desc, cat, prio, deadline, estMin, rec, mand,
                    photo, shot, written, focusReq, confirmReq, remMin, initialSubtasks
                )
                showCreateEditor = false
            }
        )
    }

    val pendingDel = taskPendingDelete
    if (pendingDel != null) {
        AlertDialog(
            onDismissRequest = { taskPendingDelete = null },
            containerColor = palette.card,
            title = { Text("Delete task?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${pendingDel.title}\" and its subtasks? You can undo right after deleting.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTask(pendingDel.id)
                        taskPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_task_btn")
                ) {
                    Text("Delete", color = palette.crimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { taskPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (pendingProofTask != null) {
        val existingProofs = remember(state.proofRecords, pendingProofTask.id) {
            state.proofRecords.filter { it.taskId == pendingProofTask.id }
        }
        val completedSessions = remember(state.sessions, pendingProofTask.id, pendingProofTask.title, pendingProofTask.createdAtMillis) {
            state.sessions.filter {
                it.completed && !it.interrupted &&
                    (it.taskId == pendingProofTask.id || it.taskTitle.equals(pendingProofTask.title, ignoreCase = true)) &&
                    it.startedAtMillis >= pendingProofTask.createdAtMillis - 60_000L
            }
        }
        ProofSubmissionSheet(
            task = pendingProofTask,
            existingProofs = existingProofs,
            completedSessions = completedSessions,
            onDismiss = onDismissProofSheet,
            onStartFocusForTask = { onStartFocusForTask(pendingProofTask) },
            onSubmit = { report, photo, shot, confirmed, aiNote ->
                onSubmitProof(pendingProofTask, report, photo, shot, confirmed, aiNote)
            },
            onRequestAiAdvisory = onRequestAiAdvisory
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskCard(
    task: TaskEntity,
    subtasks: List<SubtaskEntity>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (TaskStatus) -> Unit,
    onStartFocus: () -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (Long) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val isCompleted = task.status == TaskStatus.COMPLETED.name

    if (isCompleted) {
        TaskCardItem(
            task = task,
            subtasks = subtasks,
            expanded = expanded,
            onToggleExpand = onToggleExpand,
            onEdit = onEdit,
            onDelete = onDelete,
            onStatusChange = onStatusChange,
            onStartFocus = onStartFocus,
            onAddSubtask = onAddSubtask,
            onToggleSubtask = onToggleSubtask,
            onDeleteSubtask = onDeleteSubtask
        )
        return
    }

    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStartFocus()
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStatusChange(TaskStatus.COMPLETED)
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false
        }
    )

    SwipeToDismissBox(
        state = swipeState,
        backgroundContent = {
            val dir = swipeState.dismissDirection
            val bgColor = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> palette.tealPrimary.copy(alpha = 0.22f)
                SwipeToDismissBoxValue.EndToStart -> palette.emeraldSuccess.copy(alpha = 0.22f)
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val align = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(15.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = align
            ) {
                if (dir == SwipeToDismissBoxValue.StartToEnd) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = strings.swipeFocusLabel, tint = palette.tealPrimary)
                        Text(strings.swipeFocusLabel, style = MaterialTheme.typography.titleSmall, color = palette.tealPrimary, fontWeight = FontWeight.Bold)
                    }
                } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.swipeVerifyLabel, style = MaterialTheme.typography.titleSmall, color = palette.emeraldSuccess, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.Verified, contentDescription = strings.swipeVerifyLabel, tint = palette.emeraldSuccess)
                    }
                }
            }
        }
    ) {
        TaskCardItem(
            task = task,
            subtasks = subtasks,
            expanded = expanded,
            onToggleExpand = onToggleExpand,
            onEdit = onEdit,
            onDelete = onDelete,
            onStatusChange = onStatusChange,
            onStartFocus = onStartFocus,
            onAddSubtask = onAddSubtask,
            onToggleSubtask = onToggleSubtask,
            onDeleteSubtask = onDeleteSubtask
        )
    }
}

@Composable
private fun TaskCardItem(
    task: TaskEntity,
    subtasks: List<SubtaskEntity>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (TaskStatus) -> Unit,
    onStartFocus: () -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (Long) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val status = TaskStatus.entries.firstOrNull { it.name == task.status } ?: TaskStatus.PENDING
    val isDone = status == TaskStatus.COMPLETED
    val priority = TaskPriority.entries.firstOrNull { it.name == task.priority } ?: TaskPriority.MEDIUM
    val accentColor = when {
        isDone -> palette.emeraldSuccess
        priority == TaskPriority.CRITICAL -> palette.crimsonError
        priority == TaskPriority.HIGH -> palette.amberWarning
        status == TaskStatus.IN_PROGRESS -> palette.tealPrimary
        else -> palette.blueSecondary
    }
    val deadlineStr = remember(task.deadlineMillis) {
        SimpleDateFormat("hh:mm a", Locale.US).format(Date(task.deadlineMillis))
    }
    var newSubtaskTitle by remember { mutableStateOf("") }
    val needsProofPrompt = task.isMandatory || task.requireScreenshotProof || task.requirePhotoProof ||
        task.requireWrittenReport || task.requireFocusSession || task.requireManualConfirm

    CommandGlassCard(
        borderColor = if (task.isMandatory && !isDone) palette.crimsonError.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.24f),
        cornerRadius = 13.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
        contentSpacing = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_card_${task.id}")
    ) {
        // Compact Top Row: Small Icon + Title + Meta line + Edit/Delete
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onToggleExpand),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactIconBadge(
                    icon = taskCategoryIcon(task.category, isDone),
                    accent = accentColor,
                    sizeDp = 32,
                    iconSizeDp = 17
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (isDone) palette.textSecondary else palette.textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(11.dp)
                        )
                        val subSuffix = if (subtasks.isNotEmpty()) {
                            " • ${subtasks.count { it.isDone }}/${subtasks.size}"
                        } else {
                            ""
                        }
                        Text(
                            text = "${task.estimatedMinutes}m • $deadlineStr$subSuffix",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (task.isMandatory && !isDone) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = strings.mandatoryBadge,
                                tint = palette.crimsonError,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onEdit,
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Transparent,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit task",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Surface(
                    onClick = onDelete,
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Transparent,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete task",
                            tint = palette.crimsonError.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Slim Inline Action Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isDone) {
                Surface(
                    onClick = onStartFocus,
                    shape = RoundedCornerShape(9.dp),
                    color = palette.tealPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .height(31.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.size(3.dp))
                        Text(
                            text = strings.focusBtn,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = { onStatusChange(TaskStatus.COMPLETED) },
                    shape = RoundedCornerShape(9.dp),
                    color = palette.emeraldSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, palette.emeraldSuccess.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(31.dp)
                        .testTag("complete_task_btn_${task.id}")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (needsProofPrompt) Icons.Default.Verified else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = palette.emeraldSuccess,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (needsProofPrompt) strings.verifyBtn else strings.taskQuickDoneBtn,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.emeraldSuccess,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Surface(
                    onClick = { onStatusChange(TaskStatus.PENDING) },
                    shape = RoundedCornerShape(9.dp),
                    color = palette.blueSecondary.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, palette.blueSecondary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(31.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.reopenTask,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.blueSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
            Surface(
                onClick = onToggleExpand,
                shape = RoundedCornerShape(9.dp),
                color = palette.cardElevated.copy(alpha = 0.55f),
                modifier = Modifier.size(31.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Expand subtasks",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TaskStatus.IN_PROGRESS, TaskStatus.PAUSED, TaskStatus.PENDING).forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { onStatusChange(st) },
                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Subtasks (${subtasks.count { it.isDone }}/${subtasks.size})", style = MaterialTheme.typography.titleSmall)
                subtasks.forEach { sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = sub.isDone, onCheckedChange = { onToggleSubtask(sub) })
                        Text(sub.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { onDeleteSubtask(sub.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete subtask", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newSubtaskTitle,
                        onValueChange = { newSubtaskTitle = it },
                        label = { Text("Subtask") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        onAddSubtask(newSubtaskTitle)
                        newSubtaskTitle = ""
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Add subtask")
                    }
                }
            }
        }
    }
}
