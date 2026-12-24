package com.example.ai

import com.example.data.local.TaskEntity
import com.example.model.TaskStatus

enum class MentionMode { NONE, TASKS, APPS }

data class CoachSlashCommand(
    val command: String,
    val title: String,
    val subtitle: String,
    val insertText: String,
    val mentionHint: MentionMode = MentionMode.NONE
)

val COACH_SLASH_COMMANDS: List<CoachSlashCommand> = listOf(
    CoachSlashCommand(
        command = "/task",
        title = "New Task",
        subtitle = "/task Title | sub1, sub2 | 20m",
        insertText = "/task "
    ),
    CoachSlashCommand(
        command = "/sub",
        title = "Add Subtasks",
        subtitle = "/sub @Task item1, item2",
        insertText = "/sub @",
        mentionHint = MentionMode.TASKS
    ),
    CoachSlashCommand(
        command = "/done",
        title = "Complete Task",
        subtitle = "/done @Task",
        insertText = "/done @",
        mentionHint = MentionMode.TASKS
    ),
    CoachSlashCommand(
        command = "/focus",
        title = "Start Focus",
        subtitle = "/focus 25m",
        insertText = "/focus 25m"
    ),
    CoachSlashCommand(
        command = "/block",
        title = "Block / Limit App",
        subtitle = "/block @Facebook 30m",
        insertText = "/block @",
        mentionHint = MentionMode.APPS
    ),
    CoachSlashCommand(
        command = "/spend",
        title = "Add Expense",
        subtitle = "/spend 250 food lunch",
        insertText = "/spend "
    ),
    CoachSlashCommand(
        command = "/income",
        title = "Add Income",
        subtitle = "/income 5000 freelance",
        insertText = "/income "
    ),
    CoachSlashCommand(
        command = "/note",
        title = "Quick Note",
        subtitle = "/note Title | details",
        insertText = "/note "
    ),
    CoachSlashCommand(
        command = "/event",
        title = "Quick Event",
        subtitle = "/event Meeting | tomorrow 10:00",
        insertText = "/event "
    ),
    CoachSlashCommand(
        command = "/summary",
        title = "Weekly AI Summary",
        subtitle = "Expense, Clients & Focus (বাংলা)",
        insertText = "/summary"
    ),
    CoachSlashCommand(
        command = "/review",
        title = "Daily Review",
        subtitle = "Analyze today's progress",
        insertText = "Give me a strict daily review of my tasks, focus minutes, and social usage today."
    )
)

sealed interface ParsedSlashCommand {
    data class CreateTask(
        val title: String,
        val subtasks: List<String>,
        val estimatedMinutes: Int
    ) : ParsedSlashCommand

    data class AddSubtasks(
        val task: TaskEntity,
        val subtasks: List<String>
    ) : ParsedSlashCommand

    data class CompleteTask(
        val task: TaskEntity
    ) : ParsedSlashCommand

    data class StartFocus(
        val minutes: Int
    ) : ParsedSlashCommand

    data class BlockOrLimitApp(
        val appName: String,
        val dailyLimitMinutes: Int?
    ) : ParsedSlashCommand

    data class AddExpense(
        val amount: Double,
        val categoryKey: String,
        val note: String
    ) : ParsedSlashCommand

    data class AddIncome(
        val amount: Double,
        val categoryKey: String,
        val note: String
    ) : ParsedSlashCommand

    data class AddNote(
        val title: String,
        val content: String
    ) : ParsedSlashCommand

    data class AddEvent(
        val title: String,
        val dateMillis: Long,
        val note: String
    ) : ParsedSlashCommand

    data object WeeklySmartSummary : ParsedSlashCommand
}

private fun mapFinanceCategoryKeyword(raw: String, isIncome: Boolean): String {
    val norm = raw.trim().lowercase()
    return when {
        norm.isEmpty() -> if (isIncome) "SALARY" else "OTHER"
        norm in listOf("food", "lunch", "dinner", "breakfast", "meal", "khabaar", "khabar", "খাবার", "tea", "coffee", "snack") -> "FOOD"
        norm in listOf("rent", "house", "basha", "basa", "ভাড়া", "বাসা") -> "RENT"
        norm in listOf("grocery", "bazar", "bazaar", "market", "গ্রোসারি", "বাজার") -> "GROCERY"
        norm in listOf("travel", "bus", "uber", "rickshaw", "transport", "vara", "যাতায়াত") -> "TRAVEL"
        norm in listOf("essential", "daily", "needed", "নিত্যপ্রয়োজনীয়") -> "ESSENTIAL"
        norm in listOf("home", "bill", "electric", "gas", "water", "বাসার") -> "HOME"
        norm in listOf("edu", "education", "study", "book", "course", "শিক্ষা") -> "EDUCATION"
        norm in listOf("net", "internet", "wifi", "mobile", "recharge", "phone", "মোবাইল") -> "MOBILE_NET"
        norm in listOf("salary", "beton", "স্যালারি", "বেতন") -> "SALARY"
        norm in listOf("freelance", "client", "fiverr", "upwork", "project", "ফ্রিল্যান্সিং") -> "FREELANCE"
        norm == "other" || norm == "অন্যান্য" -> "OTHER"
        else -> raw.trim().take(32)
    }
}

private fun parseFinanceSlashTail(tail: String, isIncome: Boolean): Triple<Double, String, String>? {
    val clean = tail.trim()
    if (clean.isEmpty()) return null
    val match = Regex("""^(\d+(?:\.\d{1,2})?)\s*(.*)$""").find(clean) ?: return null
    val amount = match.groupValues[1].toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null
    val rest = match.groupValues[2].trim()
    if (rest.isEmpty()) {
        return Triple(amount, if (isIncome) "SALARY" else "OTHER", "")
    }
    val parts = rest.split(Regex("\\s+"), limit = 2)
    val category = mapFinanceCategoryKeyword(parts[0], isIncome)
    val note = parts.getOrNull(1)?.trim().orEmpty()
    return Triple(amount, category, note)
}

private fun parseQuickEventDateTime(rawDateSpec: String): Long {
    val now = java.util.Calendar.getInstance()
    val clean = rawDateSpec.trim().lowercase()

    // Extract optional HH:mm or h:mm am/pm
    val timeMatch = Regex("""(\d{1,2}):(\d{2})\s*(am|pm)?""").find(clean)
    var hour = 9
    var minute = 0
    if (timeMatch != null) {
        hour = (timeMatch.groupValues[1].toIntOrNull() ?: 9).coerceIn(0, 23)
        minute = (timeMatch.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
        val ampm = timeMatch.groupValues[3]
        if (ampm == "pm" && hour in 1..11) hour += 12
        if (ampm == "am" && hour == 12) hour = 0
    }

    val isoDate = Regex("""(\d{4})-(\d{2})-(\d{2})""").find(clean)
    if (isoDate != null) {
        return java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.YEAR, isoDate.groupValues[1].toInt())
            set(java.util.Calendar.MONTH, (isoDate.groupValues[2].toInt() - 1).coerceIn(0, 11))
            set(java.util.Calendar.DAY_OF_MONTH, isoDate.groupValues[3].toInt().coerceIn(1, 31))
            set(java.util.Calendar.HOUR_OF_DAY, hour)
            set(java.util.Calendar.MINUTE, minute)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val daysAheadMatch = Regex("""(?:\+|in\s+)(\d{1,3})\s*d(?:ay|ays)?""").find(clean)
    val dayOffset = when {
        clean.contains("today") || clean.contains("aj") || clean.contains("আজ") -> 0
        clean.contains("tomorrow") || clean.contains("kal") || clean.contains("আগামীকাল") -> 1
        daysAheadMatch != null -> daysAheadMatch.groupValues[1].toIntOrNull() ?: 1
        else -> 1
    }

    return java.util.Calendar.getInstance().apply {
        timeInMillis = now.timeInMillis
        add(java.util.Calendar.DAY_OF_YEAR, dayOffset)
        set(java.util.Calendar.HOUR_OF_DAY, hour)
        set(java.util.Calendar.MINUTE, minute)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
        if (dayOffset == 0 && timeInMillis <= now.timeInMillis + 60_000L && timeMatch == null) {
            add(java.util.Calendar.HOUR_OF_DAY, 1)
        }
    }.timeInMillis
}

private fun matchMentionedTask(rawAfterAt: String, tasks: List<TaskEntity>): Pair<TaskEntity, String>? {
    val active = tasks.filter { it.status != TaskStatus.COMPLETED.name }
    val allOrdered = (active + tasks.filter { it.status == TaskStatus.COMPLETED.name })
        .sortedByDescending { it.title.length }
    val trimmed = rawAfterAt.trim()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase()
    for (task in allOrdered) {
        val tLower = task.title.trim().lowercase()
        if (tLower.isNotEmpty() && lower.startsWith(tLower)) {
            val remainder = trimmed.substring(task.title.trim().length)
                .trimStart(' ', ':', '-', ',', '|')
                .trim()
            return task to remainder
        }
    }
    // Partial prefix/word fallback for first token(s)
    val firstChunk = trimmed.substringBefore(',').substringBefore('|').trim()
    if (firstChunk.length >= 2) {
        val partial = active.firstOrNull { it.title.contains(firstChunk, ignoreCase = true) }
        if (partial != null) {
            val remainder = trimmed.substringAfter(firstChunk, "")
                .trimStart(' ', ':', '-', ',', '|')
                .trim()
            return partial to remainder
        }
    }
    return null
}

private fun parseMinutesToken(raw: String): Int? {
    val m = Regex("""(\d{1,3})\s*(?:min|mins|minute|minutes|munit|munite|m|মিনিট)?""", RegexOption.IGNORE_CASE)
        .find(raw.trim())
    val num = m?.groupValues?.getOrNull(1)?.toIntOrNull() ?: return null
    return if (Regex("""\b(?:hr|hrs|hour|hours|ghonta|ঘণ্টা|ঘন্টা)\b""", RegexOption.IGNORE_CASE).containsMatchIn(raw)) {
        (num * 60).coerceIn(5, 480)
    } else {
        num.coerceIn(5, 480)
    }
}

fun parseDirectSlashCommand(rawPrompt: String, tasks: List<TaskEntity>): ParsedSlashCommand? {
    val prompt = rawPrompt.trim()
    if (!prompt.startsWith("/")) return null
    val lower = prompt.lowercase()

    // 0. /summary (Weekly AI Smart Summary)
    if (lower == "/summary" || lower == "/weekly" || lower.startsWith("/summary ")) {
        return ParsedSlashCommand.WeeklySmartSummary
    }

    // 1. /task Title | sub1, sub2 | 20m
    if (lower.startsWith("/task ") && '|' in prompt) {
        val body = prompt.substringAfter(" ").trim()
        val parts = body.split('|').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isNotEmpty()) {
            val title = parts[0]
            var mins = 30
            val subs = mutableListOf<String>()
            parts.drop(1).forEach { seg ->
                val isPureDuration = Regex("""^\d+(?:\.\d+)?\s*(?:m|min|mins|minute|minutes|munite|munit|h|hr|hrs|hour|hours|ghonta)$""", RegexOption.IGNORE_CASE)
                    .matches(seg)
                if (isPureDuration) {
                    mins = parseMinutesToken(seg) ?: mins
                } else {
                    seg.split(',', ';', '+')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .forEach { subs.add(it) }
                }
            }
            if (title.isNotBlank()) {
                return ParsedSlashCommand.CreateTask(
                    title = title,
                    subtasks = subs.distinctBy { it.lowercase() },
                    estimatedMinutes = mins
                )
            }
        }
    }

    // 2. /sub @Task item1, item2
    if (lower.startsWith("/sub ")) {
        val body = prompt.substringAfter(" ").trim().removePrefix("@").trim()
        val matched = matchMentionedTask(body, tasks)
        if (matched != null && matched.second.isNotBlank()) {
            val items = matched.second
                .split(',', ';', '+', '\n')
                .map { it.trim().trimEnd('.', '।') }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
            if (items.isNotEmpty()) {
                return ParsedSlashCommand.AddSubtasks(matched.first, items)
            }
        }
    }

    // 3. /done @Task
    if (lower.startsWith("/done ")) {
        val body = prompt.substringAfter(" ").trim().removePrefix("@").trim()
        val matched = matchMentionedTask(body, tasks)
        if (matched != null) {
            return ParsedSlashCommand.CompleteTask(matched.first)
        }
    }

    // 4. /focus 25m
    if (lower.startsWith("/focus")) {
        val tail = prompt.removePrefix("/focus").trim()
        val mins = if (tail.isEmpty()) 25 else parseMinutesToken(tail)
        if (mins != null) {
            return ParsedSlashCommand.StartFocus(mins.coerceIn(5, 180))
        }
    }

    // 5. /block @AppName [30m]
    if (lower.startsWith("/block ")) {
        val body = prompt.substringAfter(" ").trim().removePrefix("@").trim()
        val durMatch = Regex("""\b(\d{1,3})\s*(?:m|min|mins|minute|minutes|munite|h|hr|hrs|hour|hours)\b""", RegexOption.IGNORE_CASE)
            .find(body)
        if (durMatch != null) {
            val appName = body.substring(0, durMatch.range.first).trim()
            val mins = parseMinutesToken(durMatch.value)
            if (appName.isNotBlank() && mins != null) {
                return ParsedSlashCommand.BlockOrLimitApp(appName, mins)
            }
        } else if (body.isNotBlank()) {
            return ParsedSlashCommand.BlockOrLimitApp(body, null)
        }
    }

    // 6. /spend 250 food [optional note]
    if (lower.startsWith("/spend ") || lower.startsWith("/expense ")) {
        val tail = prompt.substringAfter(" ").trim()
        parseFinanceSlashTail(tail, isIncome = false)?.let { (amt, cat, note) ->
            return ParsedSlashCommand.AddExpense(amt, cat, note)
        }
    }

    // 7. /income 5000 freelance [optional note]
    if (lower.startsWith("/income ") || lower.startsWith("/earn ")) {
        val tail = prompt.substringAfter(" ").trim()
        parseFinanceSlashTail(tail, isIncome = true)?.let { (amt, cat, note) ->
            return ParsedSlashCommand.AddIncome(amt, cat, note)
        }
    }

    // 8. /note Title | Optional content  OR  /note Quick single line
    if (lower.startsWith("/note ")) {
        val body = prompt.substringAfter(" ").trim()
        if (body.isNotEmpty()) {
            return if ('|' in body) {
                val title = body.substringBefore('|').trim()
                val content = body.substringAfter('|').trim()
                if (title.isNotBlank()) ParsedSlashCommand.AddNote(title.take(120), content) else null
            } else {
                val title = body.lineSequence().first().trim().take(80)
                val content = if ('\n' in body) body.substringAfter('\n').trim() else ""
                ParsedSlashCommand.AddNote(title, content)
            }
        }
    }

    // 9. /event Title | tomorrow 10:00 | optional note
    if (lower.startsWith("/event ")) {
        val body = prompt.substringAfter(" ").trim()
        if (body.isNotEmpty()) {
            val parts = body.split('|').map { it.trim() }.filter { it.isNotEmpty() }
            val title = parts.firstOrNull()?.take(120) ?: return null
            val whenSpec = parts.getOrNull(1).orEmpty()
            val note = parts.getOrNull(2).orEmpty()
            val dateMillis = parseQuickEventDateTime(whenSpec)
            return ParsedSlashCommand.AddEvent(title, dateMillis, note)
        }
    }

    return null
}

fun extractSlashQuery(input: String): String? {
    val trimmedStart = input.trimStart()
    if (!trimmedStart.startsWith("/")) return null
    // Show slash menu only while typing the first token (before any space)
    if (trimmedStart.contains(' ')) return null
    return trimmedStart.lowercase()
}

fun extractAtMentionQuery(input: String): Pair<Int, String>? {
    val atIdx = input.lastIndexOf('@')
    if (atIdx < 0) return null
    val query = input.substring(atIdx + 1)
    if (query.length > 32) return null
    // Don't reopen mention picker if user already moved far past with comma/pipe
    if (',' in query || '|' in query) return null
    return atIdx to query
}
