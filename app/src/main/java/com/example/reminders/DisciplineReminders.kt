package com.example.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.blocker.AppMonitorService
import com.example.blocker.EnforcementHealthEvaluator
import com.example.coach.GeminiVoiceSynthesizer
import com.example.coach.HeadmasterTtsManager
import com.example.data.local.DisciplineNotificationEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.UserSettingsStore
import com.example.domain.DateKeys
import com.example.domain.RewardIntegrityEngine
import com.example.model.DisciplineMode
import com.example.model.EnforcementHealthState
import com.example.model.TaskStatus
import com.example.model.UiLanguage
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class SmartReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = FocusDatabase.getInstance(applicationContext)
        val settings = UserSettingsStore(applicationContext).settingsFlow.first()
        val now = System.currentTimeMillis()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        if (settings.quietHoursEnabled &&
            RewardIntegrityEngine.isHourInWindow(hour, settings.quietHoursStartHour, settings.quietHoursEndHour)
        ) {
            return Result.success()
        }

        val tasks = db.taskDao().getAllTasksOnce()
        val activeTasks = tasks.filter {
            it.status != TaskStatus.COMPLETED.name && it.status != TaskStatus.PAUSED.name
        }
        val todayKey = DateKeys.today()
        val completedTodayCount = tasks.count {
            it.status == TaskStatus.COMPLETED.name &&
                it.completedAtMillis != null &&
                DateKeys.fromMillis(it.completedAtMillis) == todayKey
        }

        // Update overdue tasks automatically without marking anything completed.
        activeTasks.filter { it.deadlineMillis < now && it.status != TaskStatus.OVERDUE.name }.forEach { task ->
            db.taskDao().updateTask(task.copy(status = TaskStatus.OVERDUE.name, updatedAtMillis = now))
        }

        val overdue = activeTasks.filter { it.deadlineMillis < now }
        val approaching = activeTasks.filter { it.deadlineMillis in now..(now + 60 * 60_000L) }
        val todayLog = db.dailyLogAndScheduleDao().getDailyLog(todayKey)
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lang = settings.uiLanguage

        val alertTitle: String?
        val alertBody: String?
        val alertType: String
        val targetTaskId: Long?

        when {
            overdue.isNotEmpty() -> {
                val top = overdue.first()
                targetTaskId = top.id
                alertType = "OVERDUE"
                alertTitle = when (lang) {
                    UiLanguage.BANGLA -> "${overdue.size}টি কাজ বাকি (সময় শেষ)"
                    UiLanguage.BANGLISH -> "${overdue.size} ta kaj overdue — ekhon shuru koro!"
                    UiLanguage.ENGLISH -> "${overdue.size} Overdue Task(s) — Time Up"
                }
                alertBody = when (lang) {
                    UiLanguage.BANGLA -> "‘${top.title}’ এখনো শেষ হয়নি। আর পাঁচ মিনিট নয়, এখনই ফোকাস শুরু করো।"
                    UiLanguage.BANGLISH -> "‘${top.title}’ ekhono baki ache. Bahana na diye ekhoni Focus start koro."
                    UiLanguage.ENGLISH -> "‘${top.title}’ is past deadline. Drop distractions and start focusing now."
                }
            }
            approaching.isNotEmpty() -> {
                val top = approaching.first()
                targetTaskId = top.id
                alertType = "DEADLINE"
                val minsLeft = ((top.deadlineMillis - now) / 60_000L).coerceAtLeast(1L)
                alertTitle = when (lang) {
                    UiLanguage.BANGLA -> "সময় ঘনিয়ে আসছে: ${top.title}"
                    UiLanguage.BANGLISH -> "Deadline kache: ${top.title}"
                    UiLanguage.ENGLISH -> "Deadline Approaching: ${top.title}"
                }
                alertBody = when (lang) {
                    UiLanguage.BANGLA -> "আর মাত্র $minsLeft মিনিট বাকি। এখনই Focus Mode চালু করো।"
                    UiLanguage.BANGLISH -> "Matro $minsLeft min baki! Ekhoni Focus shuru kore shesh koro."
                    UiLanguage.ENGLISH -> "Only $minsLeft min left. Start Focus Mode right now to finish on time."
                }
            }
            hour in 7..10 && prefs.getString(KEY_MORNING_DATE, "") != todayKey -> {
                targetTaskId = activeTasks.firstOrNull { it.isMandatory }?.id ?: activeTasks.firstOrNull()?.id
                alertType = "MORNING_BRIEFING"
                val mandatoryCount = activeTasks.count { it.isMandatory }
                alertTitle = when (lang) {
                    UiLanguage.BANGLA -> "সুপ্রভাত! আজকের পরিকল্পনা তৈরি"
                    UiLanguage.BANGLISH -> "Shubho Shokal! Ajker focus plan ready"
                    UiLanguage.ENGLISH -> "Good Morning — Today’s Focus Plan"
                }
                alertBody = when (lang) {
                    UiLanguage.BANGLA -> "আজ ${activeTasks.size}টি কাজ বাকি ($mandatoryCount টি জরুরি)। প্রথম কাজ দিয়ে দিনটা দারুণভাবে শুরু করো।"
                    UiLanguage.BANGLISH -> "Ajke ${activeTasks.size} ta kaj pending ($mandatoryCount ta mandatory). Prothom kaj diye din shuru koro!"
                    UiLanguage.ENGLISH -> "You have ${activeTasks.size} pending task(s) today ($mandatoryCount mandatory). Win the morning."
                }
                prefs.edit().putString(KEY_MORNING_DATE, todayKey).apply()
            }
            hour in 21..23 && todayLog == null && prefs.getString(KEY_EVENING_DATE, "") != todayKey -> {
                targetTaskId = null
                alertType = "EVENING_WRAPUP"
                alertTitle = when (lang) {
                    UiLanguage.BANGLA -> "দিনের হিসাব ও রিভিউ"
                    UiLanguage.BANGLISH -> "Ajker progress review er shomoy"
                    UiLanguage.ENGLISH -> "Evening Wrap-Up & Review"
                }
                alertBody = when (lang) {
                    UiLanguage.BANGLA -> "আজ $completedTodayCount টি কাজ শেষ হয়েছে (${activeTasks.size}টি বাকি)। ঘুমানোর আগে Daily Log সম্পন্ন করো।"
                    UiLanguage.BANGLISH -> "Ajke $completedTodayCount ta kaj shesh hoyeche (${activeTasks.size} ta baki). Ghumanor age Daily Log likhe nao."
                    UiLanguage.ENGLISH -> "Completed $completedTodayCount task(s) today (${activeTasks.size} remaining). Log your Daily Review before sleep."
                }
                prefs.edit().putString(KEY_EVENING_DATE, todayKey).apply()
            }
            hour >= 22 && todayLog == null -> {
                targetTaskId = null
                alertType = "DAILY_REVIEW"
                alertTitle = when (lang) {
                    UiLanguage.BANGLA -> "Daily Review এখনো বাকি"
                    UiLanguage.BANGLISH -> "Daily Progress Review baki ache"
                    UiLanguage.ENGLISH -> "Daily Progress Review Pending"
                }
                alertBody = when (lang) {
                    UiLanguage.BANGLA -> "ঘুমানোর আগে ৫ প্রশ্নের Daily Progress Log পূরণ করো।"
                    UiLanguage.BANGLISH -> "Ghumanor age 5-question Daily Log ta complete koro."
                    UiLanguage.ENGLISH -> "Complete your 5-question Daily Progress Log before sleep."
                }
            }
            activeTasks.any { it.isMandatory } && hour in 9..21 -> {
                val next = activeTasks.first { it.isMandatory }
                targetTaskId = next.id
                alertType = "MANDATORY"
                alertTitle = when (lang) {
                    UiLanguage.BANGLA -> "জরুরি কাজ এখনো বাকি"
                    UiLanguage.BANGLISH -> "Mandatory kaj ekhono baki"
                    UiLanguage.ENGLISH -> "Mandatory Task Unfinished"
                }
                alertBody = when (lang) {
                    UiLanguage.BANGLA -> "‘${next.title}’ এখনো সম্পন্ন হয়নি। আগে দায়িত্ব, পরে বিনোদন।"
                    UiLanguage.BANGLISH -> "‘${next.title}’ ekhono shesh hoyni. Age dayitto, tarpor entertainment."
                    UiLanguage.ENGLISH -> "‘${next.title}’ is still pending. Responsibility first, entertainment later."
                }
            }
            else -> {
                alertTitle = null
                alertBody = null
                alertType = "NONE"
                targetTaskId = null
            }
        }

        if (alertTitle != null && alertBody != null) {
            val isSummary = alertType == "MORNING_BRIEFING" || alertType == "EVENING_WRAPUP"
            val dedupeKey = "last_${targetTaskId ?: 0L}_$alertType"
            val lastSent = prefs.getLong(dedupeKey, 0L)
            val cooldownMs = when (alertType) {
                "DEADLINE" -> 25 * 60_000L
                "OVERDUE" -> (settings.repeatReminderIntervalMinutes.coerceAtLeast(15) * 60_000L)
                "MANDATORY" -> 45 * 60_000L
                "DAILY_REVIEW" -> 45 * 60_000L
                else -> 0L
            }
            if (!isSummary && lastSent > 0L && now - lastSent < cooldownMs) {
                return Result.success()
            }
            prefs.edit().putLong(dedupeKey, now).apply()

            db.dailyLogAndScheduleDao().insertNotification(
                DisciplineNotificationEntity(
                    title = alertTitle,
                    message = alertBody,
                    type = alertType,
                    taskId = targetTaskId
                )
            )
            val notifId = notificationIdForTask(targetTaskId, alertType)
            sendReminderNotification(
                context = applicationContext,
                id = notifId,
                title = alertTitle,
                body = alertBody,
                taskId = targetTaskId,
                includeActions = alertType in setOf("OVERDUE", "DEADLINE", "MANDATORY")
            )
            if (settings.disciplineMode != DisciplineMode.NORMAL) {
                val playedNatural = runCatching {
                    GeminiVoiceSynthesizer.sharedInstance().synthesizeAndPlay(
                        rawText = alertBody,
                        settings = settings,
                        context = applicationContext,
                        allowCacheOffline = true
                    )
                }.getOrDefault(false)
                if (!playedNatural) {
                    HeadmasterTtsManager.getInstance(applicationContext).speak(alertBody, settings)
                }
            }
        }

        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "focus_commander_reminders"
        private const val PREFS_NAME = "focus_master_reminder_state"
        private const val KEY_MORNING_DATE = "morning_briefing_date"
        private const val KEY_EVENING_DATE = "evening_wrapup_date"
        private const val BRAND_TEAL_COLOR = 0xFF10B19F.toInt()

        private fun notificationIdForTask(taskId: Long?, alertType: String): Int {
            return when {
                alertType == "MORNING_BRIEFING" -> 5110
                alertType == "EVENING_WRAPUP" -> 5111
                alertType == "DAILY_REVIEW" -> 5112
                taskId != null && taskId > 0L -> (5200 + (taskId % 400)).toInt()
                else -> 5101
            }
        }

        fun cancelTaskNotification(context: Context, taskId: Long) {
            if (taskId <= 0L) return
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.cancel((5200 + (taskId % 400)).toInt())
        }

        fun sendReminderNotification(
            context: Context,
            id: Int,
            title: String,
            body: String,
            taskId: Long? = null,
            includeActions: Boolean = false
        ) {
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
            val nm = context.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.channel_reminder_name),
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = context.getString(R.string.channel_reminder_desc)
                    }
                )
            }
            val openIntent = PendingIntent.getActivity(
                context,
                id,
                Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    if (taskId != null) {
                        putExtra(ReminderActionReceiver.EXTRA_OPEN_TAB, "TASKS")
                        putExtra(ReminderActionReceiver.EXTRA_TASK_ID, taskId)
                    }
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_focus_master)
                .setColor(BRAND_TEAL_COLOR)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(openIntent)

            if (includeActions) {
                val startFocusPi = PendingIntent.getBroadcast(
                    context,
                    id * 10 + 1,
                    Intent(context, ReminderActionReceiver::class.java).apply {
                        action = ReminderActionReceiver.ACTION_START_FOCUS
                        putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, id)
                        if (taskId != null) putExtra(ReminderActionReceiver.EXTRA_TASK_ID, taskId)
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                builder.addAction(0, "Start Focus", startFocusPi)

                if (taskId != null && taskId > 0L) {
                    val markDonePi = PendingIntent.getBroadcast(
                        context,
                        id * 10 + 2,
                        Intent(context, ReminderActionReceiver::class.java).apply {
                            action = ReminderActionReceiver.ACTION_MARK_TASK_DONE
                            putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, id)
                            putExtra(ReminderActionReceiver.EXTRA_TASK_ID, taskId)
                        },
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    builder.addAction(0, "Mark Done", markDonePi)
                }

                val snoozePi = PendingIntent.getBroadcast(
                    context,
                    id * 10 + 3,
                    Intent(context, ReminderActionReceiver::class.java).apply {
                        action = ReminderActionReceiver.ACTION_SNOOZE_10M
                        putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, id)
                        if (taskId != null) putExtra(ReminderActionReceiver.EXTRA_TASK_ID, taskId)
                        putExtra(ReminderActionReceiver.EXTRA_TITLE, title)
                        putExtra(ReminderActionReceiver.EXTRA_BODY, body)
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                builder.addAction(0, "Snooze 10m", snoozePi)
            }

            nm.notify(id, builder.build())
        }
    }
}

class DisciplineWatchdogWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = UserSettingsStore(applicationContext).settingsFlow.first()
        if (!settings.onboardingConfirmed) return Result.success()

        val snapshot = EnforcementHealthEvaluator.captureSnapshot(
            applicationContext,
            AppMonitorService.isRunning.value
        )
        val report = EnforcementHealthEvaluator.evaluate(snapshot, protectionExpected = true)

        if (report.state != EnforcementHealthState.PROTECTION_ACTIVE && !AppMonitorService.isRunning.value) {
            val started = AppMonitorService.start(applicationContext)
            if (started.isFailure) {
                val nm = applicationContext.getSystemService(NotificationManager::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    nm.createNotificationChannel(
                        NotificationChannel(
                            SmartReminderWorker.CHANNEL_ID,
                            applicationContext.getString(R.string.channel_reminder_name),
                            NotificationManager.IMPORTANCE_HIGH
                        )
                    )
                }
                if (NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
                    val intent = PendingIntent.getActivity(
                        applicationContext,
                        5202,
                        Intent(applicationContext, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    val notification = NotificationCompat.Builder(applicationContext, SmartReminderWorker.CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_stat_focus_master)
                        .setColor(0xFF10B19F.toInt())
                        .setContentTitle(report.headline)
                        .setContentText(report.issues.firstOrNull() ?: report.summary)
                        .setAutoCancel(true)
                        .setContentIntent(intent)
                        .build()
                    nm.notify(5202, notification)
                }
            }
        }
        return Result.success()
    }
}

object ReminderScheduler {
    fun scheduleAll(context: Context, intervalMinutes: Int) {
        val repeatMins = intervalMinutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<SmartReminderWorker>(repeatMins, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "focus_commander_smart_reminders",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
