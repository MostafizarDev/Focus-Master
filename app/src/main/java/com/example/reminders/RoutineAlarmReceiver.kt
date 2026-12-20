package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.coach.GeminiVoiceSynthesizer
import com.example.coach.HeadmasterTtsManager
import com.example.coach.OfflineHeadmasterBank
import com.example.data.local.DisciplineNotificationEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.UserSettingsStore
import com.example.domain.ScheduleFallbackAdvisor
import com.example.model.UiLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class RoutineAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val blockId = intent.getLongExtra(EXTRA_BLOCK_ID, -1L)
        if (blockId <= 0L) return

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Scheduled Routine"
        val description = intent.getStringExtra(EXTRA_DESC) ?: "Stay disciplined and begin your block."
        val startHour = intent.getIntExtra(EXTRA_HOUR, 8)
        val startMinute = intent.getIntExtra(EXTRA_MINUTE, 0)
        val alarmEnabled = intent.getBooleanExtra(EXTRA_ALARM_ENABLED, true)
        val voiceEnabled = intent.getBooleanExtra(EXTRA_VOICE_ENABLED, true)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = FocusDatabase.getInstance(context)
                val settings = UserSettingsStore(context).settingsFlow.first()
                val googleName = runCatching {
                    com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.displayName
                }.getOrNull()
                val userName = OfflineHeadmasterBank.resolveUserFirstName(
                    preferredName = settings.preferredUserName,
                    googleDisplayName = googleName
                )
                val speech = OfflineHeadmasterBank.routineAlarmCallout(
                    title = title,
                    description = description,
                    hour = startHour,
                    minute = startMinute,
                    language = settings.ttsLanguage,
                    userName = userName
                )

                val timeStr = "%02d:%02d".format(startHour, startMinute)
                val localizedTitle = when (settings.uiLanguage) {
                    UiLanguage.BANGLA -> "রুটিন ($timeStr): $title"
                    UiLanguage.BANGLISH -> "Routine ($timeStr): $title"
                    UiLanguage.ENGLISH -> "Routine ($timeStr): $title"
                }
                db.dailyLogAndScheduleDao().insertNotification(
                    DisciplineNotificationEntity(
                        title = localizedTitle,
                        message = speech,
                        type = "ROUTINE_ALARM"
                    )
                )

                val notifId = (6000 + (blockId % 500)).toInt()
                postRoutineAlarmNotification(
                    context = context,
                    notificationId = notifId,
                    title = "$timeStr — $title",
                    body = speech,
                    withAlarmSound = alarmEnabled,
                    blockId = blockId,
                    rawTitle = title,
                    rawDesc = description,
                    startHour = startHour,
                    startMinute = startMinute,
                    voiceEnabled = voiceEnabled
                )

                if (alarmEnabled) {
                    playBriefAlarmChimeAndBuzz(context)
                }

                if (voiceEnabled) {
                    val naturalPlayed = runCatching {
                        GeminiVoiceSynthesizer.sharedInstance().synthesizeAndPlay(
                            rawText = speech,
                            settings = settings,
                            context = context,
                            allowCacheOffline = true
                        )
                    }.getOrDefault(false)
                    if (!naturalPlayed) {
                        HeadmasterTtsManager.getInstance(context)
                            .speak(speech, settings.copy(ttsEnabled = true), forceBypassCooldown = true)
                    }
                }

                // Reschedule all enabled blocks for the next matching day/date
                val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                RoutineAlarmScheduler.rescheduleAll(context, blocks)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun playBriefAlarmChimeAndBuzz(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 350, 200, 350), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(500L)
            }
        }
        val ringtone = runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
        }.getOrNull()
        if (ringtone != null) {
            delay(3_200L)
            runCatching { if (ringtone.isPlaying) ringtone.stop() }
        }
    }

    private fun postRoutineAlarmNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        withAlarmSound: Boolean,
        blockId: Long,
        rawTitle: String,
        rawDesc: String,
        startHour: Int,
        startMinute: Int,
        voiceEnabled: Boolean
    ) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val nm = context.getSystemService(NotificationManager::class.java)
        val channelId = if (withAlarmSound) CHANNEL_ID else CHANNEL_SILENT_ID
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                if (withAlarmSound) "Daily Routine Alarms" else "Daily Routine Voice Prompts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled routine alarms and voice reminders."
                enableVibration(withAlarmSound)
                if (!withAlarmSound) {
                    setSound(null, null)
                }
            }
            nm.createNotificationChannel(channel)
        }
        val openIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val startFocusPi = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 1,
            Intent(context, ReminderActionReceiver::class.java).apply {
                action = ReminderActionReceiver.ACTION_START_FOCUS
                putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val snoozePi = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 2,
            Intent(context, ReminderActionReceiver::class.java).apply {
                action = ReminderActionReceiver.ACTION_SNOOZE_ROUTINE_10M
                putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(EXTRA_BLOCK_ID, blockId)
                putExtra(EXTRA_TITLE, rawTitle)
                putExtra(EXTRA_DESC, rawDesc)
                putExtra(EXTRA_HOUR, startHour)
                putExtra(EXTRA_MINUTE, startMinute)
                putExtra(EXTRA_ALARM_ENABLED, withAlarmSound)
                putExtra(EXTRA_VOICE_ENABLED, voiceEnabled)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val alarmSound = if (withAlarmSound) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        } else null

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_focus_master)
            .setColor(0xFF10B19F.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .addAction(0, "Start Focus", startFocusPi)
            .addAction(0, "Snooze 10m", snoozePi)

        if (alarmSound != null) {
            builder.setSound(alarmSound)
        } else {
            builder.setSilent(true)
        }
        nm.notify(notificationId, builder.build())
    }

    companion object {
        const val CHANNEL_ID = "focus_master_routine_alarms"
        const val CHANNEL_SILENT_ID = "focus_master_routine_voice"
        const val EXTRA_BLOCK_ID = "extra_block_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_DESC = "extra_desc"
        const val EXTRA_HOUR = "extra_hour"
        const val EXTRA_MINUTE = "extra_minute"
        const val EXTRA_ALARM_ENABLED = "extra_alarm_enabled"
        const val EXTRA_VOICE_ENABLED = "extra_voice_enabled"
    }
}

object RoutineAlarmScheduler {

    fun rescheduleAll(context: Context, blocks: List<ScheduleBlockEntity>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        blocks.forEach { block ->
            val intent = Intent(context, RoutineAlarmReceiver::class.java).apply {
                putExtra(RoutineAlarmReceiver.EXTRA_BLOCK_ID, block.id)
                putExtra(RoutineAlarmReceiver.EXTRA_TITLE, block.title)
                putExtra(RoutineAlarmReceiver.EXTRA_DESC, block.description)
                putExtra(RoutineAlarmReceiver.EXTRA_HOUR, block.startHour)
                putExtra(RoutineAlarmReceiver.EXTRA_MINUTE, block.startMinute)
                putExtra(RoutineAlarmReceiver.EXTRA_ALARM_ENABLED, block.alarmEnabled)
                putExtra(RoutineAlarmReceiver.EXTRA_VOICE_ENABLED, block.voiceEnabled)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                (9000 + (block.id % 1000)).toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)

            if ((block.alarmEnabled || block.voiceEnabled) && block.id > 0L) {
                val triggerAt = nextTriggerMillisForBlock(block) ?: return@forEach
                runCatching {
                    val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                        alarmManager.canScheduleExactAlarms()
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
                }
            }
        }
    }

    fun cancelBlockAlarm(context: Context, blockId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, RoutineAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (9000 + (blockId % 1000)).toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
    }

    fun nextTriggerMillisForBlock(
        block: ScheduleBlockEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val hour = block.startHour.coerceIn(0, 23)
        val minute = block.startMinute.coerceIn(0, 59)

        if (block.specificDateKey.isNotBlank()) {
            val parsedDate = runCatching {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(block.specificDateKey)
            }.getOrNull() ?: return null
            val cal = Calendar.getInstance().apply {
                time = parsedDate
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis.takeIf { it > nowMillis + 5_000L }
        }

        val mask = if (block.daysOfWeekMask == 0) 127 else block.daysOfWeekMask
        for (dayOffset in 0..7) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val bit = ScheduleFallbackAdvisor.dayBitForCalendarDay(cal.get(Calendar.DAY_OF_WEEK))
            if ((mask and bit) != 0 && cal.timeInMillis > nowMillis + 5_000L) {
                return cal.timeInMillis
            }
        }
        return null
    }

    fun nextTriggerMillis(hour: Int, minute: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 5_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
