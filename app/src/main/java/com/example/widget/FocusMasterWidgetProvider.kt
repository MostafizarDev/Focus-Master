package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.hub.PersonalHubStore
import com.example.data.local.FocusDatabase
import com.example.model.TaskStatus
import com.example.reminders.ReminderActionReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class FocusMasterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val views = buildRemoteViews(appContext)
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, FocusMasterWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val views = buildRemoteViews(appContext)
                    ids.forEach { id -> manager.updateAppWidget(id, views) }
                }
            }
        }

        private suspend fun buildRemoteViews(context: Context): RemoteViews {
            val now = System.currentTimeMillis()
            val db = runCatching { FocusDatabase.getInstance(context) }.getOrNull()
            val allTasks = runCatching { db?.taskDao()?.getAllTasksOnce().orEmpty() }.getOrDefault(emptyList())
            val nextTask = allTasks
                .filter { it.status != TaskStatus.COMPLETED.name }
                .sortedWith(
                    compareBy<com.example.data.local.TaskEntity> { if (it.isMandatory) 0 else 1 }
                        .thenBy { if (it.deadlineMillis > 0L) it.deadlineMillis else Long.MAX_VALUE }
                )
                .firstOrNull()

            val latestLog = runCatching {
                db?.dailyLogAndScheduleDao()?.getAllDailyLogsOnce()
                    ?.maxByOrNull { it.dateKey }
            }.getOrNull()
            val scoreText = if (latestLog != null) {
                "Score ${latestLog.focusScoreSnapshot}"
            } else {
                val doneCount = allTasks.count { it.status == TaskStatus.COMPLETED.name }
                if (allTasks.isEmpty()) "Ready" else "$doneCount/${allTasks.size} done"
            }

            val events = runCatching { PersonalHubStore(context).state.value.events }.getOrDefault(emptyList())
            val nextEvent = events
                .filter { it.dateMillis >= now - 60_000L }
                .minByOrNull { it.dateMillis }

            val taskText = if (nextTask != null) {
                val prefix = if (nextTask.deadlineMillis in 1L until now) "⚠ " else ""
                "$prefix${nextTask.title} (${nextTask.estimatedMinutes}m)"
            } else {
                "কোনো বাকি টাস্ক নেই"
            }

            val eventText = if (nextEvent != null) {
                val countdown = formatCountdown(nextEvent.dateMillis - now)
                "${nextEvent.title} • $countdown"
            } else {
                "কোনো আসন্ন ইভেন্ট নেই"
            }

            val views = RemoteViews(context.packageName, R.layout.widget_focus_master)
            views.setTextViewText(R.id.widget_score_badge, scoreText)
            views.setTextViewText(R.id.widget_next_task, taskText)
            views.setTextViewText(R.id.widget_next_event, eventText)

            views.setOnClickPendingIntent(
                R.id.widget_root,
                createLaunchIntent(context, requestCode = 7001, openTab = null)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_focus,
                createLaunchIntent(context, requestCode = 7002, openTab = "FOCUS")
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_expense,
                createLaunchIntent(context, requestCode = 7003, openTab = "MONEY_ADD")
            )
            return views
        }

        private fun createLaunchIntent(
            context: Context,
            requestCode: Int,
            openTab: String?
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (!openTab.isNullOrBlank()) {
                    putExtra(ReminderActionReceiver.EXTRA_OPEN_TAB, openTab)
                }
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun formatCountdown(diffMillis: Long): String {
            if (diffMillis <= 0L) return "এখনই"
            val totalMins = TimeUnit.MILLISECONDS.toMinutes(diffMillis)
            val days = totalMins / (24 * 60)
            val hours = (totalMins % (24 * 60)) / 60
            val mins = totalMins % 60
            return when {
                days > 0L -> "${days}d ${hours}h"
                hours > 0L -> "${hours}h ${mins}m"
                else -> "${mins.coerceAtLeast(1)}m"
            }
        }
    }
}
