package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.local.FocusDatabase
import com.example.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles inline notification action buttons: Start Focus, Mark Done, and Snooze 10m.
 */
class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val nm = context.getSystemService(NotificationManager::class.java)

        when (action) {
            ACTION_START_FOCUS -> {
                if (notifId > 0) nm?.cancel(notifId)
                val open = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_OPEN_TAB, "FOCUS")
                    if (taskId > 0L) putExtra(EXTRA_TASK_ID, taskId)
                }
                context.startActivity(open)
            }
            ACTION_MARK_TASK_DONE -> {
                if (taskId <= 0L) return
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = FocusDatabase.getInstance(context)
                        val task = db.taskDao().getTaskById(taskId)
                        if (task == null) {
                            if (notifId > 0) nm?.cancel(notifId)
                            return@launch
                        }
                        val needsStrictProof = task.requirePhotoProof || task.requireScreenshotProof ||
                            task.requireWrittenReport || task.requireFocusSession
                        if (needsStrictProof) {
                            if (notifId > 0) nm?.cancel(notifId)
                            val open = Intent(context, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                putExtra(EXTRA_OPEN_TAB, "TASKS")
                                putExtra(EXTRA_TASK_ID, taskId)
                            }
                            context.startActivity(open)
                        } else {
                            db.taskDao().updateTask(
                                task.copy(
                                    status = TaskStatus.COMPLETED.name,
                                    completedAtMillis = System.currentTimeMillis(),
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                            )
                            SmartReminderWorker.cancelTaskNotification(context, taskId)
                            if (notifId > 0) nm?.cancel(notifId)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_SNOOZE_10M -> {
                if (notifId > 0) nm?.cancel(notifId)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Focus Master Reminder"
                val body = intent.getStringExtra(EXTRA_BODY) ?: "10 minutes are up — time to start your task!"
                scheduleSnoozeAlarm(
                    context = context,
                    requestCode = 7400 + ((if (notifId > 0) notifId else 1) % 300),
                    targetIntent = Intent(context, ReminderActionReceiver::class.java).apply {
                        this.action = ACTION_FIRE_SNOOZED_REMINDER
                        putExtra(EXTRA_NOTIFICATION_ID, if (notifId > 0) notifId else 5101)
                        putExtra(EXTRA_TASK_ID, taskId)
                        putExtra(EXTRA_TITLE, title)
                        putExtra(EXTRA_BODY, body)
                    }
                )
            }
            ACTION_FIRE_SNOOZED_REMINDER -> {
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Focus Master Reminder"
                val body = intent.getStringExtra(EXTRA_BODY) ?: "Time is up — get back to focus now."
                SmartReminderWorker.sendReminderNotification(
                    context = context,
                    id = if (notifId > 0) notifId else 5101,
                    title = title,
                    body = body,
                    taskId = taskId.takeIf { it > 0L },
                    includeActions = true
                )
            }
            ACTION_SNOOZE_ROUTINE_10M -> {
                if (notifId > 0) nm?.cancel(notifId)
                val blockId = intent.getLongExtra(RoutineAlarmReceiver.EXTRA_BLOCK_ID, -1L)
                if (blockId <= 0L) return
                val replay = Intent(context, RoutineAlarmReceiver::class.java).apply {
                    putExtra(RoutineAlarmReceiver.EXTRA_BLOCK_ID, blockId)
                    putExtra(RoutineAlarmReceiver.EXTRA_TITLE, intent.getStringExtra(RoutineAlarmReceiver.EXTRA_TITLE))
                    putExtra(RoutineAlarmReceiver.EXTRA_DESC, intent.getStringExtra(RoutineAlarmReceiver.EXTRA_DESC))
                    putExtra(RoutineAlarmReceiver.EXTRA_HOUR, intent.getIntExtra(RoutineAlarmReceiver.EXTRA_HOUR, 8))
                    putExtra(RoutineAlarmReceiver.EXTRA_MINUTE, intent.getIntExtra(RoutineAlarmReceiver.EXTRA_MINUTE, 0))
                    putExtra(RoutineAlarmReceiver.EXTRA_ALARM_ENABLED, intent.getBooleanExtra(RoutineAlarmReceiver.EXTRA_ALARM_ENABLED, true))
                    putExtra(RoutineAlarmReceiver.EXTRA_VOICE_ENABLED, intent.getBooleanExtra(RoutineAlarmReceiver.EXTRA_VOICE_ENABLED, true))
                }
                scheduleSnoozeAlarm(
                    context = context,
                    requestCode = 7700 + (blockId % 200).toInt(),
                    targetIntent = replay
                )
            }
        }
    }

    private fun scheduleSnoozeAlarm(context: Context, requestCode: Int, targetIntent: Intent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            targetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + 10L * 60_000L
        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    companion object {
        const val ACTION_START_FOCUS = "com.example.reminders.ACTION_START_FOCUS"
        const val ACTION_MARK_TASK_DONE = "com.example.reminders.ACTION_MARK_TASK_DONE"
        const val ACTION_SNOOZE_10M = "com.example.reminders.ACTION_SNOOZE_10M"
        const val ACTION_FIRE_SNOOZED_REMINDER = "com.example.reminders.ACTION_FIRE_SNOOZED_REMINDER"
        const val ACTION_SNOOZE_ROUTINE_10M = "com.example.reminders.ACTION_SNOOZE_ROUTINE_10M"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}
