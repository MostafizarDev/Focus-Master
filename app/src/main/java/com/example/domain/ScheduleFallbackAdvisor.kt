package com.example.domain

import com.example.data.local.ScheduleBlockEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateKeys {
    private val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun today(): String = formatter.format(Date())

    fun yesterday(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return formatter.format(cal.time)
    }

    fun fromMillis(millis: Long): String = formatter.format(Date(millis))

    fun previousDay(dateKey: String): String {
        val parsed = runCatching { formatter.parse(dateKey) }.getOrNull() ?: return yesterday()
        val cal = Calendar.getInstance().apply { time = parsed }
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return formatter.format(cal.time)
    }

    fun lastNDays(days: Int): List<String> {
        val cal = Calendar.getInstance()
        val result = mutableListOf<String>()
        for (i in (days - 1) downTo 0) {
            val copy = cal.clone() as Calendar
            copy.add(Calendar.DAY_OF_YEAR, -i)
            result.add(formatter.format(copy.time))
        }
        return result
    }
}

object ScheduleFallbackAdvisor {
    val freelancingUnavailableAlternatives = listOf(
        "Website Development" to "Build or ship a landing page, full-stack feature, or deployment pipeline.",
        "Portfolio Development" to "Document recent engineering projects, case studies, and GitHub READMEs.",
        "English Practice" to "30m speaking + technical writing & vocabulary drill.",
        "Skill Development" to "Deep-dive Kotlin, Compose, System Design, or backend architecture."
    )

    fun hasScheduleConflict(
        existingBlocks: List<ScheduleBlockEntity>,
        startMinutesOfDay: Int,
        endMinutesOfDay: Int,
        specificDateKey: String = "",
        daysOfWeekMask: Int = 127,
        ignoreBlockId: Long? = null
    ): ScheduleBlockEntity? {
        return existingBlocks.firstOrNull { block ->
            if (ignoreBlockId != null && block.id == ignoreBlockId) return@firstOrNull false
            if (!block.isCommitted) return@firstOrNull false
            val dayOverlaps = when {
                specificDateKey.isNotBlank() && block.specificDateKey.isNotBlank() ->
                    specificDateKey == block.specificDateKey
                specificDateKey.isNotBlank() -> {
                    val bit = dayBitForDateKey(specificDateKey)
                    (block.daysOfWeekMask and bit) != 0
                }
                block.specificDateKey.isNotBlank() -> {
                    val bit = dayBitForDateKey(block.specificDateKey)
                    (daysOfWeekMask and bit) != 0
                }
                else -> (block.daysOfWeekMask and daysOfWeekMask) != 0
            }
            if (!dayOverlaps) return@firstOrNull false
            val blockStart = block.startHour * 60 + block.startMinute
            val blockEnd = block.endHour * 60 + block.endMinute
            startMinutesOfDay < blockEnd && endMinutesOfDay > blockStart
        }
    }

    fun dayBitForCalendarDay(calendarDayOfWeek: Int): Int {
        // Calendar.SUNDAY == 1 .. Calendar.SATURDAY == 7
        val idx = (calendarDayOfWeek - Calendar.SUNDAY).coerceIn(0, 6)
        return 1 shl idx
    }

    fun dayBitForDateKey(dateKey: String): Int {
        val parsed = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) }.getOrNull()
            ?: return 127
        val cal = Calendar.getInstance().apply { time = parsed }
        return dayBitForCalendarDay(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun isBlockScheduledForDate(block: ScheduleBlockEntity, dateKey: String): Boolean {
        if (block.specificDateKey.isNotBlank()) {
            return block.specificDateKey == dateKey
        }
        val mask = if (block.daysOfWeekMask == 0) 127 else block.daysOfWeekMask
        return (mask and dayBitForDateKey(dateKey)) != 0
    }

    fun isBlockScheduledToday(block: ScheduleBlockEntity, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isBlockScheduledForDate(block, DateKeys.fromMillis(nowMillis))
    }

    fun formatScheduleRepeatLabel(block: ScheduleBlockEntity, useBangla: Boolean): String {
        if (block.specificDateKey.isNotBlank()) {
            return block.specificDateKey
        }
        val mask = if (block.daysOfWeekMask == 0) 127 else block.daysOfWeekMask
        if (mask == 127) {
            return if (useBangla) "প্রতিদিন" else "Daily"
        }
        val names = if (useBangla) {
            listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")
        } else {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        }
        val active = names.filterIndexed { index, _ -> (mask and (1 shl index)) != 0 }
        return active.joinToString("•").ifBlank { if (useBangla) "প্রতিদিন" else "Daily" }
    }
}
