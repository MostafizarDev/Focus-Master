package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.hub.EventItem
import com.example.data.local.UserSettingsStore
import com.example.model.UiLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EventAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L)
        if (eventId <= 0L) return
        val title = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "Upcoming Event"
        val note = intent.getStringExtra(EXTRA_NOTE).orEmpty()
        val eventMillis = intent.getLongExtra(EXTRA_EVENT_MILLIS, 0L)
        val stage = intent.getIntExtra(EXTRA_STAGE, STAGE_EXACT)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = UserSettingsStore(context).settingsFlow.first()
                val isBn = settings.uiLanguage == UiLanguage.BANGLA
                val timeStr = if (eventMillis > 0L) {
                    SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(eventMillis))
                } else ""

                val notifTitle = when (stage) {
                    STAGE_1_DAY -> if (isBn) "আগামীকাল ইভেন্ট: $title" else "Tomorrow: $title"
                    STAGE_1_HOUR -> if (isBn) "১ ঘণ্টা পর: $title" else "In 1 hour: $title"
                    else -> if (isBn) "ইভেন্টের সময় হয়েছে: $title" else "Event now: $title"
                }
                val baseBody = when (stage) {
                    STAGE_1_DAY -> if (isBn) "সময়: $timeStr — প্রস্তুতি নিয়ে রাখুন।" else "Scheduled for $timeStr."
                    STAGE_1_HOUR -> if (isBn) "আর মাত্র ১ ঘণ্টা বাকি ($timeStr)।" else "Starts in 1 hour ($timeStr)."
                    else -> if (isBn) "এখনই শুরু হচ্ছে ($timeStr)।" else "Starting now ($timeStr)."
                }
                val body = if (note.isNotBlank()) "$baseBody\n$note" else baseBody

                val notifId = (8200 + ((eventId.hashCode() and 0x7FFFFFFF) % 400) * 3 + stage)
                postNotification(context, notifId, notifTitle, body)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postNotification(context: Context, id: Int, title: String, body: String) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Event Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders 1 day before, 1 hour before, and at the exact time of saved events."
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
        val openIntent = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(ReminderActionReceiver.EXTRA_OPEN_TAB, "EVENTS")
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_focus_master)
            .setColor(0xFF10B19F.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        nm.notify(id, notification)
    }

    companion object {
        const val CHANNEL_ID = "focus_master_event_reminders"
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_TITLE = "extra_event_title"
        const val EXTRA_NOTE = "extra_event_note"
        const val EXTRA_EVENT_MILLIS = "extra_event_millis"
        const val EXTRA_STAGE = "extra_event_stage"
        const val STAGE_1_DAY = 0
        const val STAGE_1_HOUR = 1
        const val STAGE_EXACT = 2
    }
}

object EventAlarmScheduler {
    private const val PREFS_NAME = "focus_master_event_alarms"
    private const val KEY_TRACKED_CODES = "tracked_request_codes"
    private const val DAY_MS = 86_400_000L
    private const val HOUR_MS = 3_600_000L

    private fun requestCodeFor(eventId: Long, stage: Int): Int {
        val bucket = (eventId.hashCode() and 0x7FFFFFFF) % 50_000
        return 40_000 + bucket * 4 + stage
    }

    fun rescheduleAll(context: Context, events: List<EventItem>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldCodes = prefs.getStringSet(KEY_TRACKED_CODES, emptySet()).orEmpty()
        oldCodes.forEach { codeStr ->
            val code = codeStr.toIntOrNull() ?: return@forEach
            val cancelPi = PendingIntent.getBroadcast(
                context,
                code,
                Intent(context, EventAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (cancelPi != null) {
                alarmManager.cancel(cancelPi)
                cancelPi.cancel()
            }
        }

        val now = System.currentTimeMillis()
        val nextCodes = mutableSetOf<String>()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

        val stages = listOf(
            EventAlarmReceiver.STAGE_1_DAY to DAY_MS,
            EventAlarmReceiver.STAGE_1_HOUR to HOUR_MS,
            EventAlarmReceiver.STAGE_EXACT to 0L
        )

        events.forEach { event ->
            if (event.id <= 0L || event.title.isBlank()) return@forEach
            stages.forEach { (stage, offsetMs) ->
                val triggerAt = event.dateMillis - offsetMs
                if (triggerAt <= now + 5_000L) return@forEach

                val reqCode = requestCodeFor(event.id, stage)
                val intent = Intent(context, EventAlarmReceiver::class.java).apply {
                    putExtra(EventAlarmReceiver.EXTRA_EVENT_ID, event.id)
                    putExtra(EventAlarmReceiver.EXTRA_TITLE, event.title)
                    putExtra(EventAlarmReceiver.EXTRA_NOTE, event.note)
                    putExtra(EventAlarmReceiver.EXTRA_EVENT_MILLIS, event.dateMillis)
                    putExtra(EventAlarmReceiver.EXTRA_STAGE, stage)
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    reqCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                runCatching {
                    if (canExact) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAt,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAt,
                            pendingIntent
                        )
                    }
                    nextCodes.add(reqCode.toString())
                }
            }
        }
        prefs.edit().putStringSet(KEY_TRACKED_CODES, nextCodes).apply()
    }

    fun cancelEventAlarms(context: Context, eventId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val tracked = prefs.getStringSet(KEY_TRACKED_CODES, emptySet()).orEmpty().toMutableSet()
        listOf(
            EventAlarmReceiver.STAGE_1_DAY,
            EventAlarmReceiver.STAGE_1_HOUR,
            EventAlarmReceiver.STAGE_EXACT
        ).forEach { stage ->
            val reqCode = requestCodeFor(eventId, stage)
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                Intent(context, EventAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
            tracked.remove(reqCode.toString())
        }
        prefs.edit().putStringSet(KEY_TRACKED_CODES, tracked).apply()
    }
}
