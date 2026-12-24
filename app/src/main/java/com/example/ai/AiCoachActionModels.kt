package com.example.ai

import com.example.model.AppThemeStyle
import com.example.model.CoachLanguage
import com.example.model.DisciplineMode
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.UiLanguage
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

enum class CoachActionType {
    CREATE_TASK,
    UPDATE_TASK,
    COMPLETE_TASK,
    DELETE_TASK,
    ADD_ROUTINE_BLOCK,
    DELETE_ROUTINE_BLOCK,
    TOGGLE_ROUTINE_DONE,
    START_FOCUS,
    PAUSE_FOCUS,
    RESUME_FOCUS,
    END_FOCUS,
    SKIP_BREAK,
    START_SHIELD,
    STOP_SHIELD,
    BLOCK_APP,
    UNBLOCK_APP,
    BLOCK_ALL_SOCIAL,
    CLEAR_ALL_BLOCKS,
    SET_DISCIPLINE_MODE,
    SET_DAILY_SOCIAL_LIMIT,
    SET_APP_DAILY_LIMIT,
    ENABLE_IRONCLAD_LOCK,
    SET_THEME,
    SET_UI_LANGUAGE,
    SET_COACH_LANGUAGE,
    SET_VOICE_SETTINGS,
    SET_DAILY_FOCUS_GOAL,
    SAVE_DAILY_LOG,
    NAVIGATE,
    OPEN_APP,
    PLAY_YOUTUBE,
    SEND_MESSAGE,
    WEB_SEARCH,
    SET_ALARM,
    ADD_CALENDAR_EVENT,
    DIAL_CALL,
    OPEN_MAPS;

    val isExternalAssistantAction: Boolean
        get() = this == OPEN_APP ||
            this == PLAY_YOUTUBE ||
            this == SEND_MESSAGE ||
            this == WEB_SEARCH ||
            this == SET_ALARM ||
            this == ADD_CALENDAR_EVENT ||
            this == DIAL_CALL ||
            this == OPEN_MAPS
}

enum class AppScreenTarget {
    HOME,
    TASKS,
    FOCUS,
    SHIELD,
    COACH,
    ROUTINE,
    ANALYTICS,
    DAILY_LOG,
    SETTINGS
}

data class CoachActionCommand(
    val type: CoachActionType,
    val taskId: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val category: String? = null,
    val priority: String? = null,
    val estimatedMinutes: Int? = null,
    val deadlineMinutesFromNow: Int? = null,
    val deadlineHoursFromNow: Int? = null,
    val deadlineHourOfDay: Int? = null,
    val deadlineMinuteOfDay: Int? = null,
    val isMandatory: Boolean? = null,
    val requirePhoto: Boolean? = null,
    val requireScreenshot: Boolean? = null,
    val requireWritten: Boolean? = null,
    val requireFocusSession: Boolean? = null,
    val requireManualConfirm: Boolean? = null,
    val subtasks: List<String> = emptyList(),
    val routineId: Long? = null,
    val startHour: Int? = null,
    val startMinute: Int? = null,
    val endHour: Int? = null,
    val endMinute: Int? = null,
    val blockType: String? = null,
    val specificDateKey: String? = null,
    val daysOfWeekMask: Int? = null,
    val alarmEnabled: Boolean? = null,
    val voiceEnabled: Boolean? = null,
    val focusMinutes: Int? = null,
    val breakMinutes: Int? = null,
    val appNameOrPackage: String? = null,
    val disciplineMode: String? = null,
    val themeStyle: String? = null,
    val uiLanguage: String? = null,
    val coachLanguage: String? = null,
    val ttsEnabled: Boolean? = null,
    val autoSpeakReplies: Boolean? = null,
    val quietHoursEnabled: Boolean? = null,
    val ttsSpeechRate: Float? = null,
    val dailyFocusGoalMinutes: Int? = null,
    val dailyLimitMinutes: Int? = null,
    val lockHours: Int? = null,
    val lockUntilMidnight: Boolean? = null,
    val completedTodayText: String? = null,
    val failedToCompleteText: String? = null,
    val improveTomorrowText: String? = null,
    val targetScreen: String? = null,
    val query: String? = null,
    val channel: String? = null,
    val recipient: String? = null,
    val subject: String? = null,
    val messageBody: String? = null,
    val alarmHour: Int? = null,
    val alarmMinute: Int? = null,
    val alarmLabel: String? = null,
    val phoneNumber: String? = null,
    val locationQuery: String? = null,
    val eventTitle: String? = null,
    val eventDurationMinutes: Int? = null
)

data class CoachControlResponse(
    val reply: String,
    val actions: List<CoachActionCommand> = emptyList()
)

data class ExecutedCoachAction(
    val type: CoachActionType,
    val summary: String,
    val targetScreen: AppScreenTarget? = null
)

object CoachControlParser {
    private val moshi = Moshi.Builder().build()
    private val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)

    private val countNounRegex = Regex(
        """(?:^|[\s,:;(])([2-9]|10)\s*(?:ta|ti|টা|টি)?\s*(style|styles|design|designs|pattern|patterns|step|steps|item|items|part|parts|task|tasks|module|modules|স্টাইল|ডিজাইন|প্যাটার্ন|ধাপ)(?=$|[\s.,!?;:।)])""",
        RegexOption.IGNORE_CASE
    )
    private val minuteLimitRegex = Regex(
        """(?:^|[\s,:;(])(\d{1,3})\s*(?:min|mins|minute|minutes|munit|munite|মিনিট|মিনিটে|মিনিটের)(?=$|[\s.,!?;:।)])""",
        RegexOption.IGNORE_CASE
    )
    private val hourLimitRegex = Regex(
        """(?:^|[\s,:;(])(\d+(?:\.\d+)?)\s*(?:hr|hrs|hour|hours|ghonta|ghontay|ঘণ্টা|ঘন্টা|ঘণ্টায়|ঘন্টায়)(?=$|[\s.,!?;:।)])""",
        RegexOption.IGNORE_CASE
    )
    private val wordNumberMap = mapOf(
        "two" to 2, "dui" to 2, "duita" to 2, "দুই" to 2, "দুইটা" to 2, "দুটি" to 2,
        "three" to 3, "tin" to 3, "tinta" to 3, "তিন" to 3, "তিনটা" to 3, "তিনটি" to 3,
        "four" to 4, "char" to 4, "charta" to 4, "চার" to 4, "চারটা" to 4, "চারটি" to 4,
        "five" to 5, "pach" to 5, "pachta" to 5, "পাঁচ" to 5, "পাঁচটা" to 5, "পাঁচটি" to 5,
        "six" to 6, "choy" to 6, "choyta" to 6, "ছয়" to 6, "ছয়টা" to 6
    )
    private val wordCountNounRegex = Regex(
        """(?:^|[\s,:;(])(two|three|four|five|six|dui|duita|tin|tinta|char|charta|pach|pachta|choy|choyta|দুই|দুইটা|দুটি|তিন|তিনটা|তিনটি|চার|চারটা|চারটি|পাঁচ|পাঁচটা|পাঁচটি|ছয়|ছয়টা)\s*(?:ta|ti|টা|টি)?\s*(style|styles|design|designs|pattern|patterns|step|steps|item|items|part|parts|task|tasks|module|modules|স্টাইল|ডিজাইন|প্যাটার্ন|ধাপ)(?=$|[\s.,!?;:।)])""",
        RegexOption.IGNORE_CASE
    )

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '০'..'৯' -> sb.append(('0'.code + (ch.code - '০'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parse(rawJson: String): CoachControlResponse {
        val obj = mapAdapter.fromJson(rawJson.trim()).orEmpty()
        val reply = obj.str("reply").orEmpty()
        val actionsRaw = obj["actions"] as? List<*> ?: emptyList<Any?>()
        val parsedActions = buildList {
            for (entry in actionsRaw) {
                val item = entry as? Map<*, *> ?: continue
                val typeStr = item.str("type")?.uppercase() ?: continue
                val actionType = CoachActionType.entries.firstOrNull { it.name == typeStr } ?: continue
                val subtasksRaw = item["subtasks"] as? List<*> ?: emptyList<Any?>()
                val subtasks = subtasksRaw.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
                add(
                    CoachActionCommand(
                        type = actionType,
                        taskId = item.lng("taskId"),
                        title = item.str("title"),
                        description = item.str("description"),
                        category = item.str("category"),
                        priority = item.str("priority"),
                        estimatedMinutes = item.int("estimatedMinutes"),
                        deadlineMinutesFromNow = item.int("deadlineMinutesFromNow"),
                        deadlineHoursFromNow = item.int("deadlineHoursFromNow"),
                        deadlineHourOfDay = item.int("deadlineHourOfDay"),
                        deadlineMinuteOfDay = item.int("deadlineMinuteOfDay"),
                        isMandatory = item.bool("isMandatory"),
                        requirePhoto = item.bool("requirePhoto"),
                        requireScreenshot = item.bool("requireScreenshot"),
                        requireWritten = item.bool("requireWritten"),
                        requireFocusSession = item.bool("requireFocusSession"),
                        requireManualConfirm = item.bool("requireManualConfirm"),
                        subtasks = subtasks,
                        routineId = item.lng("routineId"),
                        startHour = item.int("startHour"),
                        startMinute = item.int("startMinute"),
                        endHour = item.int("endHour"),
                        endMinute = item.int("endMinute"),
                        blockType = item.str("blockType"),
                        specificDateKey = item.str("specificDateKey"),
                        daysOfWeekMask = item.int("daysOfWeekMask"),
                        alarmEnabled = item.bool("alarmEnabled"),
                        voiceEnabled = item.bool("voiceEnabled"),
                        focusMinutes = item.int("focusMinutes"),
                        breakMinutes = item.int("breakMinutes"),
                        appNameOrPackage = item.str("appNameOrPackage"),
                        disciplineMode = item.str("disciplineMode"),
                        themeStyle = item.str("themeStyle"),
                        uiLanguage = item.str("uiLanguage"),
                        coachLanguage = item.str("coachLanguage"),
                        ttsEnabled = item.bool("ttsEnabled"),
                        autoSpeakReplies = item.bool("autoSpeakReplies"),
                        quietHoursEnabled = item.bool("quietHoursEnabled"),
                        ttsSpeechRate = item.dbl("ttsSpeechRate")?.toFloat(),
                        dailyFocusGoalMinutes = item.int("dailyFocusGoalMinutes"),
                        dailyLimitMinutes = item.int("dailyLimitMinutes"),
                        lockHours = item.int("lockHours"),
                        lockUntilMidnight = item.bool("lockUntilMidnight"),
                        completedTodayText = item.str("completedTodayText"),
                        failedToCompleteText = item.str("failedToCompleteText"),
                        improveTomorrowText = item.str("improveTomorrowText"),
                        targetScreen = item.str("targetScreen"),
                        query = item.str("query"),
                        channel = item.str("channel"),
                        recipient = item.str("recipient"),
                        subject = item.str("subject"),
                        messageBody = item.str("messageBody"),
                        alarmHour = item.int("alarmHour"),
                        alarmMinute = item.int("alarmMinute"),
                        alarmLabel = item.str("alarmLabel"),
                        phoneNumber = item.str("phoneNumber"),
                        locationQuery = item.str("locationQuery"),
                        eventTitle = item.str("eventTitle"),
                        eventDurationMinutes = item.int("eventDurationMinutes")
                    )
                )
            }
        }
        return CoachControlResponse(reply = reply, actions = parsedActions)
    }

    private val subtaskMarkerRegex = Regex(
        """sub\s*[-_ ]?\s*tasks?(?:\s*[:\-]|\s+(?:list|items?|steps?|styles?|designs?|patterns?|is|are|gulo|গুলো))*\s*[:\-]?\s*""",
        RegexOption.IGNORE_CASE
    )
    private val trailingDurationRegex = Regex(
        """[.,;।\-–—\s]*\b\d+(?:\.\d+)?\s*(?:min|mins|minute|minutes|munit|munite|munites|mnt|m|hr|hrs|hour|hours|ghonta|ghontay|মিনিট|মিনিটে|মিনিটের|ঘণ্টা|ঘন্টা|ঘণ্টায়|ঘন্টায়)\b(?:\s*(?:time\s*[ae]|সময়ে|সময়ে|porjonto|পর্যন্ত|dhor[eo]|ধরে|add\s*koro|যোগ\s*করো|set\s*koro|সেট\s*করো|please|pls|plz))?.*$""",
        RegexOption.IGNORE_CASE
    )
    private val trailingCommandNoiseRegex = Regex(
        """[.,;।\-–—\s]*(?:please|pls|plz|add\s*(?:kore\s*)?(?:dao|dibe|koro)|task\s*[ae]\s*add\s*koro|যোগ\s*কর[োে])\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val leadingStyleNoiseRegex = Regex(
        """^(?:(?:style|styles|design|designs|pattern|patterns)\s*[:\-]\s*|(?:and|ar|ও|এবং)\s+)""",
        RegexOption.IGNORE_CASE
    )

    private fun extractSubtaskSegment(raw: String): String {
        val normalized = normalizeDigits(raw)
        val markerMatch = subtaskMarkerRegex.find(normalized)
        val afterMarker = if (markerMatch != null && markerMatch.range.last + 1 < normalized.length) {
            normalized.substring(markerMatch.range.last + 1)
        } else {
            normalized
        }
        return afterMarker
            .replace(trailingDurationRegex, "")
            .replace(trailingCommandNoiseRegex, "")
            .trim()
    }

    private fun sanitizeSubtaskItem(raw: String): String {
        var cleaned = normalizeDigits(raw).trim()
        val markerMatch = subtaskMarkerRegex.find(cleaned)
        if (markerMatch != null && markerMatch.range.last + 1 < cleaned.length) {
            cleaned = cleaned.substring(markerMatch.range.last + 1).trim()
            cleaned = cleaned.replace(
                Regex("""^(?:style|styles|design|designs|pattern|patterns)\s+(?=[A-Za-z0-9\u0980-\u09FF])""", RegexOption.IGNORE_CASE),
                ""
            ).trim()
        }
        cleaned = cleaned
            .replace(trailingDurationRegex, "")
            .replace(trailingCommandNoiseRegex, "")
            .trim('"', '\'', '(', ')', '[', ']', ' ')
            .trimEnd('.', '।', ',', ';', ':', '-')
            .replace(leadingStyleNoiseRegex, "")
            .trim()
        return cleaned
    }

    private fun splitExplicitItems(rawList: String): List<String> {
        val segment = extractSubtaskSegment(rawList)
            .replace(
                Regex("""^(?:style|styles|design|designs|pattern|patterns)\s+(?=[A-Za-z0-9\u0980-\u09FF])""", RegexOption.IGNORE_CASE),
                ""
            )
        return segment
            .replace(Regex("""\s+(?:and|r|ar|ও|এবং)\s+""", RegexOption.IGNORE_CASE), ",")
            .split(',', '+', '&', '\n', ';', '/')
            .map { sanitizeSubtaskItem(it) }
            .filter { it.isNotBlank() && it.length in 2..48 }
            .distinctBy { it.lowercase() }
    }

    fun resolveTaskTitleAndSubtasks(
        userMessage: String,
        rawTitle: String,
        description: String,
        aiSubtasks: List<String>
    ): Pair<String, List<String>> {
        var cleanTitle = enrichTaskTitleIfGeneric(rawTitle, userMessage)
        val cleanedAiSubtasks = aiSubtasks
            .map { sanitizeSubtaskItem(it) }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        if (cleanedAiSubtasks.isNotEmpty()) {
            val formattedTitle = formatStyleNestPatternTitle(cleanTitle, userMessage, cleanedAiSubtasks.size)
            return formattedTitle to cleanedAiSubtasks
        }

        // 1. Check if AI stuffed styles inside parentheses in title, e.g., "Nest Pattern (Adanola, Nike, Zara)"
        val parenRegex = Regex("""^(.*?)\(([^()]{3,140})\)(.*)$""")
        parenRegex.matchEntire(cleanTitle)?.let { m ->
            val inside = m.groupValues[2]
            if (',' in inside || '&' in inside || '+' in inside || '/' in inside) {
                val items = splitExplicitItems(inside)
                if (items.size in 2..10) {
                    val base = (m.groupValues[1] + " " + m.groupValues[3]).trim().trimEnd('-', ':')
                    if (base.isNotBlank()) cleanTitle = base
                    return formatStyleNestPatternTitle(cleanTitle, userMessage, items.size) to items
                }
            }
        }

        // 2. Check if AI stuffed styles after a colon in title, e.g., "Nest Pattern: Adanola, Nike, Zara"
        val titleColonIdx = cleanTitle.indexOf(':')
        if (titleColonIdx in 2 until cleanTitle.length - 3) {
            val tail = cleanTitle.substring(titleColonIdx + 1)
            if (',' in tail || '&' in tail || '+' in tail || '/' in tail) {
                val items = splitExplicitItems(tail)
                if (items.size in 2..10) {
                    cleanTitle = cleanTitle.substring(0, titleColonIdx).trim()
                    return formatStyleNestPatternTitle(cleanTitle, userMessage, items.size) to items
                }
            }
        }

        // 3. Fall back to extracting from userMessage / description
        val inferred = inferFallbackSubtasksIfMentioned(userMessage, cleanTitle, description)
        return formatStyleNestPatternTitle(cleanTitle, userMessage, inferred.size) to inferred
    }

    private fun formatStyleNestPatternTitle(title: String, userMessage: String, subtaskCount: Int): String {
        val trimmed = title.trim()
        val lowerTitle = trimmed.lowercase()
        val lowerMsg = normalizeDigits(userMessage).lowercase()
        val hasNestPattern = "nest pattern" in lowerTitle || "nest pattern" in lowerMsg
        if (!hasNestPattern || subtaskCount < 2) return trimmed
        val alreadyHasStyleCount = Regex("""\b\d+\s*styles?\b""", RegexOption.IGNORE_CASE).containsMatchIn(trimmed)
        if (alreadyHasStyleCount) return trimmed
        val bareTitles = setOf("nest pattern", "office nest pattern", "office work", "work", "task")
        return if (lowerTitle in bareTitles || !lowerTitle.contains("style")) {
            "$subtaskCount Style Nest Pattern"
        } else {
            trimmed
        }
    }

    fun inferFallbackSubtasksIfMentioned(userMessage: String, title: String, description: String): List<String> {
        val combined = normalizeDigits("$userMessage $title $description")

        // A0) Prefer explicit "sub task ..." marker segment first so title prefix is never leaked
        for (source in listOf(userMessage, description)) {
            if (subtaskMarkerRegex.containsMatchIn(source)) {
                val markedItems = splitExplicitItems(source)
                if (markedItems.size in 1..10) {
                    return markedItems
                }
            }
        }

        // A) Check explicit colon list in userMessage or description
        for (source in listOf(userMessage, description, title)) {
            val colonIdx = source.indexOf(':')
            if (colonIdx in 0 until source.length - 2) {
                val tail = source.substring(colonIdx + 1)
                val namedItems = splitExplicitItems(tail)
                if (namedItems.size in 2..10) {
                    return namedItems
                }
            }
        }

        // B) Check inline comma/&/and list immediately preceding "style(s)/design(s)/pattern(s)" in userMessage or title
        val inlineStyleListRegex = Regex(
            """([A-Za-z0-9\u0980-\u09FF][A-Za-z0-9\u0980-\u09FF._-]*(?:\s+[A-Za-z0-9\u0980-\u09FF._-]+){0,2}(?:\s*(?:,|&|\+|and)\s*[A-Za-z0-9\u0980-\u09FF][A-Za-z0-9\u0980-\u09FF._-]*(?:\s+[A-Za-z0-9\u0980-\u09FF._-]+){0,2}?){1,9})\s*(?:er|r|এর|ai|ei)?\s*(?:style|styles|design|designs|pattern|patterns)\b""",
            RegexOption.IGNORE_CASE
        )
        for (source in listOf(userMessage, title)) {
            val inlineMatch = inlineStyleListRegex.find(source)
            if (inlineMatch != null) {
                val items = splitExplicitItems(inlineMatch.groupValues[1])
                if (items.size in 2..10) {
                    return items
                }
            }
        }

        // C) Numeric or word count + noun ("3 ta style er nest pattern", "tin ta style")
        val numMatch = countNounRegex.find(combined)
        val wordMatch = if (numMatch == null) wordCountNounRegex.find(combined) else null
        val count: Int
        val rawNounRaw: String
        if (numMatch != null) {
            count = numMatch.groupValues[1].toIntOrNull()?.coerceIn(2, 10) ?: return emptyList()
            rawNounRaw = numMatch.groupValues[2]
        } else if (wordMatch != null) {
            count = wordNumberMap[wordMatch.groupValues[1].lowercase()] ?: return emptyList()
            rawNounRaw = wordMatch.groupValues[2]
        } else {
            return emptyList()
        }

        val rawNoun = when (val n = rawNounRaw.lowercase().removeSuffix("s")) {
            "স্টাইল" -> "Style"
            "ডিজাইন" -> "Design"
            "প্যাটার্ন" -> "Pattern"
            "ধাপ" -> "Step"
            else -> n.replaceFirstChar { it.uppercase() }
        }
        val lowerCombined = combined.lowercase()
        val contextTopic = when {
            "nest pattern" in lowerCombined -> "Nest Pattern"
            "pattern" in lowerCombined || "প্যাটার্ন" in lowerCombined -> "Pattern"
            title.isNotBlank() && !title.contains(rawNoun, ignoreCase = true) -> title.trim().take(28)
            else -> ""
        }
        return (1..count).map { idx ->
            if (contextTopic.isNotEmpty()) "$rawNoun $idx: $contextTopic" else "$rawNoun $idx"
        }
    }

    fun enrichTaskTitleIfGeneric(aiTitle: String, userMessage: String): String {
        val trimmed = aiTitle.trim()
        val genericTitles = setOf(
            "office work", "work", "office task", "task", "new task", "daily task", "office", "nest pattern"
        )
        if (trimmed.lowercase() !in genericTitles) return trimmed
        val normalizedUser = normalizeDigits(userMessage)
        val lower = normalizedUser.lowercase()
        val match = countNounRegex.find(normalizedUser)
        val countNum = match?.groupValues?.getOrNull(1)
        val noun = match?.groupValues?.getOrNull(2)?.lowercase()?.removeSuffix("s")?.let {
            when (it) {
                "স্টাইল" -> "Style"
                "ডিজাইন" -> "Design"
                "প্যাটার্ন" -> "Pattern"
                else -> it.replaceFirstChar { c -> c.uppercase() }
            }
        }
        return when {
            "nest pattern" in lower && countNum != null && noun != null -> "$countNum $noun Nest Pattern"
            "nest pattern" in lower -> "Nest Pattern"
            "pattern" in lower && countNum != null && noun != null -> "$countNum $noun Pattern"
            else -> trimmed
        }
    }

    fun extractExplicitDurationMinutes(userMessage: String): Int? {
        val lower = normalizeDigits(userMessage).lowercase()
        val hourMatch = hourLimitRegex.find(lower)
        val minMatch = minuteLimitRegex.find(lower)
        val hourMins = hourMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.let { (it * 60.0).toInt() } ?: 0
        val minMins = minMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val total = hourMins + minMins
        return total.takeIf { it > 0 }?.coerceIn(5, 10_080)
    }

    fun resolveEstimatedMinutes(userMessage: String, cmd: CoachActionCommand): Int {
        val explicitUserDuration = extractExplicitDurationMinutes(userMessage)
        val aiEst = cmd.estimatedMinutes
        val raw = when {
            explicitUserDuration != null && (aiEst == null || (aiEst == 30 && explicitUserDuration != 30 && !normalizeDigits(userMessage).contains("30"))) ->
                explicitUserDuration
            aiEst != null -> aiEst
            explicitUserDuration != null -> explicitUserDuration
            cmd.deadlineMinutesFromNow != null -> cmd.deadlineMinutesFromNow
            cmd.deadlineHoursFromNow != null -> cmd.deadlineHoursFromNow * 60
            else -> 30
        }
        return raw.coerceIn(5, 480)
    }

    fun inferDeadlineMinutesIfMissing(userMessage: String, estimatedMinutes: Int): Int? {
        val normalized = normalizeDigits(userMessage)
        val lower = normalized.lowercase()
        val hasTimeFrameCue = "time a" in lower || "time-e" in lower || "time e" in lower ||
            "min e" in lower || "min a" in lower || "munit e" in lower || "munit a" in lower ||
            "hour e" in lower || "hours e" in lower || "hour a" in lower || "hours a" in lower ||
            "hr e" in lower || "hrs e" in lower || "ghonta" in lower ||
            "within" in lower || "moddhe" in lower || "vitore" in lower || "bhitore" in lower ||
            "ভিতরে" in lower || "মধ্যে" in lower || "ajke" in lower || "today" in lower ||
            "এখন" in lower || "আজকে" in lower || "next" in lower || "সময়ের" in lower || "সময়ের" in lower
        val explicitDuration = extractExplicitDurationMinutes(userMessage)
        if (explicitDuration != null && (hasTimeFrameCue || hourLimitRegex.containsMatchIn(lower) || minuteLimitRegex.containsMatchIn(lower))) {
            return explicitDuration.coerceIn(5, 10_080)
        }
        if (hasTimeFrameCue && estimatedMinutes > 0) {
            return estimatedMinutes.coerceIn(5, 10_080)
        }
        return null
    }

    fun resolveTaskCategory(raw: String?): TaskCategory {
        val norm = raw.orEmpty().trim().uppercase().replace(" ", "_")
        return TaskCategory.entries.firstOrNull { it.name == norm }
            ?: when {
                "OFFICE" in norm || "WORK" in norm || "JOB" in norm -> TaskCategory.OFFICE_WORK
                "FREELANC" in norm || "CLIENT" in norm -> TaskCategory.FREELANCING
                "ENGLISH" in norm -> TaskCategory.ENGLISH_LEARNING
                "WEB" in norm || "SITE" in norm || "CODE" in norm -> TaskCategory.WEBSITE_DEVELOPMENT
                "SKILL" in norm || "LEARN" in norm -> TaskCategory.SKILL_DEVELOPMENT
                "PERSONAL" in norm -> TaskCategory.PERSONAL_DEVELOPMENT
                "FAMILY" in norm || "HOME" in norm -> TaskCategory.FAMILY
                "HEALTH" in norm || "GYM" in norm || "EXERCISE" in norm -> TaskCategory.HEALTH
                else -> TaskCategory.OFFICE_WORK
            }
    }

    fun resolveTaskPriority(raw: String?): TaskPriority {
        val norm = raw.orEmpty().trim().uppercase()
        return TaskPriority.entries.firstOrNull { it.name == norm } ?: TaskPriority.HIGH
    }

    fun resolveDisciplineMode(raw: String?): DisciplineMode? {
        val norm = raw.orEmpty().trim().uppercase().replace(" ", "_")
        return DisciplineMode.entries.firstOrNull { it.name == norm }
            ?: when {
                "IRONCLAD" in norm || "ULTRA" in norm || "EXTREME" in norm || "KOTHOR" in norm -> DisciplineMode.IRONCLAD
                "NORMAL" in norm -> DisciplineMode.NORMAL
                "STRICT" in norm -> DisciplineMode.STRICT
                "HARD" in norm || "DEEP" in norm -> DisciplineMode.DEEP_FOCUS
                else -> null
            }
    }

    fun resolveThemeStyle(raw: String?): AppThemeStyle? {
        val norm = raw.orEmpty().trim().uppercase().replace(" ", "_")
        return AppThemeStyle.entries.firstOrNull { it.name == norm || it.label.uppercase().replace(" ", "_") == norm }
            ?: when {
                "AMOLED" in norm || "BLACK" in norm || "NOIR" in norm -> AppThemeStyle.AMOLED_NOIR
                "CYBER" in norm || "SLATE" in norm || "OCEAN" in norm -> AppThemeStyle.OCEAN_SLATE
                "EMERALD" in norm || "FOREST" in norm || "GREEN" in norm -> AppThemeStyle.FOREST_NIGHT
                "LIGHT" in norm || "DAY" in norm || "MINT" in norm -> AppThemeStyle.NATURAL_DAYLIGHT
                "WARM" in norm || "SAND" in norm || "SUNRISE" in norm -> AppThemeStyle.WARM_SUNRISE
                "LAVENDER" in norm || "VIOLET" in norm || "PURPLE" in norm || "LILAC" in norm || "PASTEL" in norm -> AppThemeStyle.LAVENDER_BLOOM
                "MIDNIGHT" in norm || "NAVY" in norm || "DARK" in norm -> AppThemeStyle.MIDNIGHT_COMMANDER
                else -> null
            }
    }

    fun resolveUiLanguage(raw: String?): UiLanguage? {
        val norm = raw.orEmpty().trim().uppercase()
        return UiLanguage.entries.firstOrNull { it.name == norm }
            ?: when {
                "BANGLA" in norm || "BENGALI" in norm || "BN" == norm -> UiLanguage.BANGLA
                "BANGLISH" in norm -> UiLanguage.BANGLISH
                "EN" in norm -> UiLanguage.ENGLISH
                else -> null
            }
    }

    fun resolveCoachLanguage(raw: String?): CoachLanguage? {
        val norm = raw.orEmpty().trim().uppercase()
        return CoachLanguage.entries.firstOrNull { it.name == norm }
            ?: when {
                "BILINGUAL" in norm || "BANGLISH" in norm || "BOTH" in norm -> CoachLanguage.BILINGUAL
                "BENGALI" in norm || "BANGLA" in norm || "BN" == norm -> CoachLanguage.BENGALI
                "EN" in norm -> CoachLanguage.ENGLISH
                else -> null
            }
    }

    fun resolveScreenTarget(raw: String?): AppScreenTarget? {
        val norm = raw.orEmpty().trim().uppercase().replace(" ", "_")
        return AppScreenTarget.entries.firstOrNull { it.name == norm }
            ?: when {
                "TASK" in norm -> AppScreenTarget.TASKS
                "FOCUS" in norm || "TIMER" in norm -> AppScreenTarget.FOCUS
                "SHIELD" in norm || "BLOCK" in norm -> AppScreenTarget.SHIELD
                "ROUTINE" in norm || "SCHEDULE" in norm -> AppScreenTarget.ROUTINE
                "ANALYTIC" in norm || "REPORT" in norm -> AppScreenTarget.ANALYTICS
                "LOG" in norm -> AppScreenTarget.DAILY_LOG
                "SETTING" in norm -> AppScreenTarget.SETTINGS
                "HOME" in norm || "DASH" in norm -> AppScreenTarget.HOME
                "COACH" in norm -> AppScreenTarget.COACH
                else -> null
            }
    }
}

private fun Map<*, *>.str(key: String): String? {
    val v = this[key] ?: return null
    val s = v.toString().trim()
    return s.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
}

private fun Map<*, *>.int(key: String): Int? =
    (this[key] as? Number)?.toInt() ?: this[key]?.toString()?.toDoubleOrNull()?.toInt()

private fun Map<*, *>.lng(key: String): Long? =
    (this[key] as? Number)?.toLong() ?: this[key]?.toString()?.toDoubleOrNull()?.toLong()

private fun Map<*, *>.dbl(key: String): Double? =
    (this[key] as? Number)?.toDouble() ?: this[key]?.toString()?.toDoubleOrNull()

private fun Map<*, *>.bool(key: String): Boolean? = when (val v = this[key]) {
    is Boolean -> v
    is String -> v.trim().lowercase().let {
        when (it) {
            "true" -> true
            "false" -> false
            else -> null
        }
    }
    else -> null
}
