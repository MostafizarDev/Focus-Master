package com.example.sync

import com.example.data.local.ScheduleBlockEntity
import com.example.model.AppThemeStyle
import com.example.model.DisciplineMode
import com.example.model.RecurrenceType
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.model.UiLanguage
import com.example.viewmodel.MainViewModel
import org.json.JSONObject

object LinkedPcCommandHandler {
    fun execute(vm: MainViewModel, command: JSONObject) {
        val type = command.optString("type").uppercase()
        val state = vm.uiState.value

        when (type) {
            "TASK_CREATE" -> {
                val title = command.optString("title").trim()
                if (title.isBlank()) return
                val desc = command.optString("description").trim()
                val category = runCatching { TaskCategory.valueOf(command.optString("category")) }
                    .getOrDefault(TaskCategory.OFFICE_WORK)
                val priority = runCatching { TaskPriority.valueOf(command.optString("priority")) }
                    .getOrDefault(TaskPriority.MEDIUM)
                val rec = runCatching { RecurrenceType.valueOf(command.optString("recurrence")) }
                    .getOrDefault(RecurrenceType.NONE).name
                val est = command.optInt("estimatedMinutes", 30).coerceIn(5, 480)
                val mandatory = command.optBoolean("mandatory", false)
                val deadline = command.optLong("deadlineMillis", System.currentTimeMillis() + 86_400_000L)
                vm.saveTask(
                    existingId = null,
                    title = title,
                    description = desc,
                    category = category,
                    priority = priority,
                    deadlineMillis = deadline,
                    estimatedMinutes = est,
                    recurrenceName = rec,
                    isMandatory = mandatory,
                    requirePhoto = command.optBoolean("requirePhotoProof", false),
                    requireScreenshot = command.optBoolean("requireScreenshotProof", false),
                    requireWritten = command.optBoolean("requireWrittenReport", false),
                    requireFocusSession = command.optBoolean("requireFocusSession", false),
                    requireManualConfirm = command.optBoolean("requireManualConfirm", true),
                    reminderIntervalMinutes = command.optInt("reminderIntervalMinutes", 30).coerceIn(10, 240)
                )
            }

            "TASK_UPDATE" -> {
                val id = command.optLong("id", -1L)
                val existing = state.tasks.find { it.id == id } ?: return
                val title = command.optString("title", existing.title).trim().ifBlank { existing.title }
                val desc = command.optString("description", existing.description).trim()
                val category = runCatching { TaskCategory.valueOf(command.optString("category", existing.category)) }
                    .getOrDefault(runCatching { TaskCategory.valueOf(existing.category) }.getOrDefault(TaskCategory.OTHER))
                val priority = runCatching { TaskPriority.valueOf(command.optString("priority", existing.priority)) }
                    .getOrDefault(runCatching { TaskPriority.valueOf(existing.priority) }.getOrDefault(TaskPriority.MEDIUM))
                val rec = command.optString("recurrence", existing.recurrence)
                val est = command.optInt("estimatedMinutes", existing.estimatedMinutes).coerceIn(5, 480)
                val mandatory = if (command.has("mandatory")) command.optBoolean("mandatory") else existing.isMandatory
                val deadline = if (command.has("deadlineMillis")) command.optLong("deadlineMillis") else existing.deadlineMillis
                vm.saveTask(
                    existingId = existing.id,
                    title = title,
                    description = desc,
                    category = category,
                    priority = priority,
                    deadlineMillis = deadline,
                    estimatedMinutes = est,
                    recurrenceName = rec,
                    isMandatory = mandatory,
                    requirePhoto = existing.requirePhotoProof,
                    requireScreenshot = existing.requireScreenshotProof,
                    requireWritten = existing.requireWrittenReport,
                    requireFocusSession = existing.requireFocusSession,
                    requireManualConfirm = existing.requireManualConfirm,
                    reminderIntervalMinutes = existing.reminderIntervalMinutes
                )
            }

            "TASK_TOGGLE_STATUS" -> {
                val id = command.optLong("id", -1L)
                val task = state.tasks.find { it.id == id } ?: return
                val desired = command.optString("status")
                val target = if (desired.isNotBlank()) {
                    runCatching { TaskStatus.valueOf(desired) }.getOrDefault(TaskStatus.PENDING)
                } else {
                    if (task.status == TaskStatus.COMPLETED.name) TaskStatus.PENDING else TaskStatus.COMPLETED
                }
                if (target == TaskStatus.COMPLETED) {
                    // From linked PC full-access mode, allow direct mark-done seamlessly
                    vm.updateTaskStatusDirect(task, TaskStatus.COMPLETED)
                } else {
                    vm.updateTaskStatus(task, target)
                }
            }

            "TASK_DELETE" -> {
                val id = command.optLong("id", -1L)
                if (id > 0L) vm.deleteTask(id)
            }

            "SUBTASK_ADD" -> {
                val taskId = command.optLong("taskId", -1L)
                val title = command.optString("title").trim()
                if (taskId > 0L && title.isNotBlank()) {
                    vm.addSubtask(taskId, title)
                }
            }

            "SUBTASK_TOGGLE" -> {
                val subId = command.optLong("id", -1L)
                val sub = state.subtasksByTask.values.flatten().find { it.id == subId } ?: return
                vm.toggleSubtask(sub)
            }

            "SUBTASK_DELETE" -> {
                val subId = command.optLong("id", -1L)
                if (subId > 0L) vm.deleteSubtask(subId)
            }

            "ROUTINE_CREATE", "ROUTINE_UPDATE" -> {
                val id = if (type == "ROUTINE_UPDATE") command.optLong("id", 0L) else 0L
                val existing = if (id > 0L) state.scheduleBlocks.find { it.id == id } else null
                val title = command.optString("title", existing?.title ?: "").trim()
                if (title.isBlank()) return
                val block = ScheduleBlockEntity(
                    id = existing?.id ?: 0L,
                    startHour = command.optInt("startHour", existing?.startHour ?: 9).coerceIn(0, 23),
                    startMinute = command.optInt("startMinute", existing?.startMinute ?: 0).coerceIn(0, 59),
                    endHour = command.optInt("endHour", existing?.endHour ?: 10).coerceIn(0, 23),
                    endMinute = command.optInt("endMinute", existing?.endMinute ?: 0).coerceIn(0, 59),
                    title = title.take(120),
                    description = command.optString("description", existing?.description ?: "").take(250),
                    blockType = command.optString("blockType", existing?.blockType ?: "WORK"),
                    isCommitted = true,
                    sortOrder = existing?.sortOrder ?: state.scheduleBlocks.size,
                    alarmEnabled = command.optBoolean("alarmEnabled", existing?.alarmEnabled ?: true),
                    completedDateKey = existing?.completedDateKey ?: "",
                    specificDateKey = command.optString("specificDateKey", existing?.specificDateKey ?: ""),
                    daysOfWeekMask = command.optInt("daysOfWeekMask", existing?.daysOfWeekMask ?: 127).coerceIn(1, 127),
                    voiceEnabled = command.optBoolean("voiceEnabled", existing?.voiceEnabled ?: true)
                )
                vm.saveScheduleBlock(block, allowOverwriteConflict = true)
            }

            "ROUTINE_TOGGLE_DONE" -> {
                val id = command.optLong("id", -1L)
                val block = state.scheduleBlocks.find { it.id == id } ?: return
                vm.toggleRoutineBlockCompletedToday(block)
            }

            "ROUTINE_TOGGLE_FLAGS" -> {
                val id = command.optLong("id", -1L)
                val block = state.scheduleBlocks.find { it.id == id } ?: return
                vm.updateRoutineBlockFlags(
                    block = block,
                    alarmEnabled = if (command.has("alarmEnabled")) command.optBoolean("alarmEnabled") else block.alarmEnabled,
                    voiceEnabled = if (command.has("voiceEnabled")) command.optBoolean("voiceEnabled") else block.voiceEnabled
                )
            }

            "ROUTINE_DELETE" -> {
                val id = command.optLong("id", -1L)
                if (id > 0L) vm.deleteScheduleBlock(id)
            }

            "BLOCKED_TOGGLE" -> {
                val pkg = command.optString("packageName").trim()
                val label = command.optString("appLabel", pkg).trim()
                val existing = state.blockedApps.find { it.packageName == pkg }
                val currentlyBlocked = existing?.isBlocked ?: !command.optBoolean("isBlocked", true)
                if (pkg.isNotBlank()) {
                    vm.toggleBlockedApp(pkg, label, currentlyBlocked)
                }
            }

            "BLOCKED_SET_LIMIT" -> {
                val pkg = command.optString("packageName").trim()
                val label = command.optString("appLabel", pkg).trim()
                val limit = command.optInt("dailyLimitMinutes", 15).coerceIn(0, 480)
                if (pkg.isNotBlank()) {
                    vm.setAppDailyLimit(pkg, label, limit)
                }
            }

            "BLOCKED_GLOBAL_LIMIT" -> {
                val limit = command.optInt("limitMinutes", 0).coerceIn(0, 480)
                vm.setGlobalDailySocialLimit(limit)
            }

            "FOCUS_START" -> {
                val taskId = command.optLong("taskId", -1L).takeIf { it > 0L }
                val task = taskId?.let { id -> state.tasks.find { it.id == id } }
                val mins = command.optInt("minutes", 25).coerceIn(1, 180)
                val brk = command.optInt("breakMinutes", 5).coerceIn(1, 30)
                vm.startFocusSession(task, mins, brk)
            }

            "FOCUS_PAUSE" -> vm.pauseFocus()
            "FOCUS_RESUME" -> vm.resumeFocus()
            "FOCUS_END" -> vm.endFocus()
            "FOCUS_SKIP_BREAK" -> vm.skipBreak()

            "LOG_SAVE" -> {
                vm.saveDailyLog(
                    completedToday = command.optString("completedToday"),
                    failedToComplete = command.optString("failedToComplete"),
                    socialMinutes = command.optInt("socialMediaWastedMinutes", state.todaySocialMinutes),
                    focusedMinutes = command.optInt("focusedWorkMinutes", state.todayFocusMinutes),
                    improveTomorrow = command.optString("improveTomorrow")
                )
            }

            "SETTINGS_UPDATE" -> {
                vm.updateSettings { cur ->
                    var next = cur
                    if (command.has("appThemeStyle")) {
                        runCatching { AppThemeStyle.valueOf(command.optString("appThemeStyle")) }
                            .onSuccess { next = next.copy(appThemeStyle = it) }
                    }
                    if (command.has("uiLanguage")) {
                        runCatching { UiLanguage.valueOf(command.optString("uiLanguage")) }
                            .onSuccess { next = next.copy(uiLanguage = it) }
                    }
                    if (command.has("disciplineMode")) {
                        runCatching { DisciplineMode.valueOf(command.optString("disciplineMode")) }
                            .onSuccess { next = next.copy(disciplineMode = it) }
                    }
                    if (command.has("dailyFocusGoalMinutes")) {
                        next = next.copy(dailyFocusGoalMinutes = command.optInt("dailyFocusGoalMinutes", cur.dailyFocusGoalMinutes).coerceIn(15, 720))
                    }
                    if (command.has("dailySocialLimitMinutes")) {
                        next = next.copy(dailySocialLimitMinutes = command.optInt("dailySocialLimitMinutes", cur.dailySocialLimitMinutes).coerceIn(0, 480))
                    }
                    if (command.has("blockingScheduleEnabled")) {
                        next = next.copy(blockingScheduleEnabled = command.optBoolean("blockingScheduleEnabled"))
                    }
                    if (command.has("blockingStartHour")) {
                        next = next.copy(blockingStartHour = command.optInt("blockingStartHour", cur.blockingStartHour).coerceIn(0, 23))
                    }
                    if (command.has("blockingEndHour")) {
                        next = next.copy(blockingEndHour = command.optInt("blockingEndHour", cur.blockingEndHour).coerceIn(0, 23))
                    }
                    if (command.has("quietHoursEnabled")) {
                        next = next.copy(quietHoursEnabled = command.optBoolean("quietHoursEnabled"))
                    }
                    if (command.has("quietHoursStartHour")) {
                        next = next.copy(quietHoursStartHour = command.optInt("quietHoursStartHour", cur.quietHoursStartHour).coerceIn(0, 23))
                    }
                    if (command.has("quietHoursEndHour")) {
                        next = next.copy(quietHoursEndHour = command.optInt("quietHoursEndHour", cur.quietHoursEndHour).coerceIn(0, 23))
                    }
                    if (command.has("ttsEnabled")) {
                        next = next.copy(ttsEnabled = command.optBoolean("ttsEnabled"))
                    }
                    if (command.has("autoStartGuardOnFocus")) {
                        next = next.copy(autoStartGuardOnFocus = command.optBoolean("autoStartGuardOnFocus"))
                    }
                    if (command.has("keepScreenOnDuringFocus")) {
                        next = next.copy(keepScreenOnDuringFocus = command.optBoolean("keepScreenOnDuringFocus"))
                    }
                    if (command.has("allowEssentialCommunicationApps")) {
                        next = next.copy(allowEssentialCommunicationApps = command.optBoolean("allowEssentialCommunicationApps"))
                    }
                    next
                }
            }

            "SYNC_NOW" -> {
                vm.forcePushLinkedPcSnapshot()
            }
        }
    }
}
