package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.CoachLanguage
import com.example.model.CoachPersonaMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.InterruptedIOException
import java.net.SocketTimeoutException

data class OverrideJudgeVerdict(
    val approved: Boolean,
    val confidence: Int,
    val feedback: String
)

data class SupportedGeminiModel(
    val id: String,
    val label: String,
    val thinkingLevel: ThinkingLevel,
    val note: String,
    val requiresBilling: Boolean = false
)

object VerifiedGeminiModels {
    val supported = listOf(
        SupportedGeminiModel(
            id = "gemini-4-hydrogen",
            label = "Gemini 4 Hydrogen",
            thinkingLevel = ThinkingLevel.LOW,
            note = "Recommended balance of speed & intelligence (Free)."
        ),
        SupportedGeminiModel(
            id = "gemini-3.5-flash-lite",
            label = "Gemini 3.5 Flash-Lite",
            thinkingLevel = ThinkingLevel.MINIMAL,
            note = "Fastest model for quick commands & check-ins (Free)."
        ),
        SupportedGeminiModel(
            id = "gemini-3.8-flash",
            label = "Gemini 3.8 Flash",
            thinkingLevel = ThinkingLevel.LOW,
            note = "Steady alternative when another model is busy (Free)."
        ),
        SupportedGeminiModel(
            id = "gemini-4-argon",
            label = "Gemini 4 Argon (Pro)",
            thinkingLevel = ThinkingLevel.LOW,
            note = "Most powerful reasoning model (Requires Blaze billing).",
            requiresBilling = true
        )
    )

    val freeSupported: List<SupportedGeminiModel> = supported.filterNot { it.requiresBilling }

    private val supportedIds = supported.mapTo(HashSet()) { it.id }

    fun sanitizeModelId(modelId: String, defaultId: String = "gemini-4-hydrogen"): String {
        val trimmed = modelId.trim()
        return if (trimmed in supportedIds) trimmed else defaultId
    }

    fun labelFor(modelId: String): String {
        val sanitized = sanitizeModelId(modelId)
        return supported.firstOrNull { it.id == sanitized }?.label ?: sanitized
    }

    fun thinkingLevelFor(modelId: String): ThinkingLevel {
        val sanitized = sanitizeModelId(modelId)
        return supported.firstOrNull { it.id == sanitized }?.thinkingLevel
            ?: if (sanitized.contains("flash-lite")) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
    }

    /**
     * Ordered failover chain starting with primary, then user fallback, then any remaining
     * free-tier models. Never auto-adds billing-required models unless explicitly chosen.
     */
    fun buildFailoverChain(primaryId: String, fallbackId: String): List<String> {
        val primary = sanitizeModelId(primaryId, "gemini-4-hydrogen")
        val fallback = sanitizeModelId(fallbackId, "gemini-3.5-flash-lite")
        val ordered = LinkedHashSet<String>()
        ordered.add(primary)
        ordered.add(fallback)
        listOf("gemini-3.5-flash-lite", "gemini-4-hydrogen", "gemini-3.8-flash").forEach { freeId ->
            ordered.add(freeId)
        }
        return ordered.toList()
    }
}

class AiHeadmasterRepository {

    private val actionItemSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "type" to Schema.enumeration(
                    values = CoachActionType.entries.filterNot { it.isExternalAssistantAction }.map { it.name },
                    description = "Exact Focus Master in-app action type to execute"
                ),
                "taskId" to Schema.integer(description = "Existing task numeric ID when updating, completing, or deleting"),
                "title" to Schema.string(description = "Clean, concise task or routine block title"),
                "description" to Schema.string(description = "Optional helpful notes or details"),
                "category" to Schema.enumeration(
                    values = listOf(
                        "OFFICE_WORK", "FREELANCING", "ENGLISH_LEARNING", "WEBSITE_DEVELOPMENT",
                        "SKILL_DEVELOPMENT", "PERSONAL_DEVELOPMENT", "FAMILY", "HEALTH", "OTHER"
                    ),
                    description = "Task category"
                ),
                "priority" to Schema.enumeration(
                    values = listOf("LOW", "MEDIUM", "HIGH", "CRITICAL"),
                    description = "Task priority level"
                ),
                "estimatedMinutes" to Schema.integer(description = "Estimated task duration in minutes (5-480)"),
                "deadlineMinutesFromNow" to Schema.integer(description = "Exact deadline minutes from current time (e.g. 30 when user says '30 munit time a' or 'within 30 mins')"),
                "deadlineHoursFromNow" to Schema.integer(description = "Hours from now until deadline if specified in hours (e.g., 2, 4, 6)"),
                "deadlineHourOfDay" to Schema.integer(description = "24-hour clock deadline hour 0-23 if user specifies a clock time (e.g. 17 for 5 PM)"),
                "deadlineMinuteOfDay" to Schema.integer(description = "Clock deadline minute 0-59 if user specifies a clock time"),
                "isMandatory" to Schema.boolean(description = "True if mandatory daily responsibility"),
                "requirePhoto" to Schema.boolean(description = "Require photo proof"),
                "requireScreenshot" to Schema.boolean(description = "Require screenshot proof"),
                "requireWritten" to Schema.boolean(description = "Require written report"),
                "requireFocusSession" to Schema.boolean(description = "Require completed focus session"),
                "requireManualConfirm" to Schema.boolean(description = "Require manual confirmation"),
                "subtasks" to Schema.array(
                    items = Schema.string(),
                    description = "Optional checklist sub-steps (e.g., Style 1, Style 2, Style 3)"
                ),
                "routineId" to Schema.integer(description = "Existing routine block ID"),
                "startHour" to Schema.integer(description = "24-hour start hour 0-23"),
                "startMinute" to Schema.integer(description = "Start minute 0-59"),
                "endHour" to Schema.integer(description = "24-hour end hour 0-23"),
                "endMinute" to Schema.integer(description = "End minute 0-59"),
                "blockType" to Schema.enumeration(
                    values = listOf("WORK", "REST", "LEARNING", "HEALTH"),
                    description = "Routine block type"
                ),
                "specificDateKey" to Schema.string(description = "YYYY-MM-DD for one-day routine, or empty for recurring"),
                "daysOfWeekMask" to Schema.integer(description = "Bitmask Mon=1..Sun=64, 127=Everyday"),
                "alarmEnabled" to Schema.boolean(description = "Enable alarm for routine block"),
                "voiceEnabled" to Schema.boolean(description = "Enable voice callout for routine block"),
                "focusMinutes" to Schema.integer(description = "Focus timer duration in minutes"),
                "breakMinutes" to Schema.integer(description = "Break duration in minutes"),
                "appNameOrPackage" to Schema.string(description = "Target app label or package name (e.g. YouTube, Instagram)"),
                "disciplineMode" to Schema.enumeration(
                    values = listOf("NORMAL", "STRICT", "DEEP_FOCUS", "IRONCLAD"),
                    description = "Discipline mode"
                ),
                "dailyLimitMinutes" to Schema.integer(description = "Daily usage limit in minutes (0 to disable, e.g. 30, 60)"),
                "lockHours" to Schema.integer(description = "Hours to activate Ironclad timed lock (1-24)"),
                "lockUntilMidnight" to Schema.boolean(description = "True to lock Ironclad mode until midnight tonight"),
                "themeStyle" to Schema.enumeration(
                    values = listOf(
                        "MIDNIGHT_COMMANDER", "OCEAN_SLATE", "FOREST_NIGHT",
                        "AMOLED_NOIR", "NATURAL_DAYLIGHT", "WARM_SUNRISE",
                        "LAVENDER_BLOOM"
                    ),
                    description = "App theme"
                ),
                "uiLanguage" to Schema.enumeration(
                    values = listOf("ENGLISH", "BANGLA", "BANGLISH"),
                    description = "App UI language"
                ),
                "coachLanguage" to Schema.enumeration(
                    values = listOf("BENGALI", "ENGLISH", "BILINGUAL"),
                    description = "AI Coach language"
                ),
                "ttsEnabled" to Schema.boolean(description = "Enable Coach TTS voice"),
                "autoSpeakReplies" to Schema.boolean(description = "Auto-speak Coach replies"),
                "quietHoursEnabled" to Schema.boolean(description = "Enable quiet hours"),
                "ttsSpeechRate" to Schema.double(description = "Voice speed 0.7-1.4"),
                "dailyFocusGoalMinutes" to Schema.integer(description = "Daily focus target in minutes"),
                "completedTodayText" to Schema.string(description = "Daily log completed summary"),
                "failedToCompleteText" to Schema.string(description = "Daily log missed/failed summary"),
                "improveTomorrowText" to Schema.string(description = "Daily log improvement plan"),
                "targetScreen" to Schema.enumeration(
                    values = AppScreenTarget.entries.map { it.name },
                    description = "Screen to open when navigation is requested"
                )
            ),
            optionalProperties = listOf(
                "taskId", "title", "description", "category", "priority", "estimatedMinutes",
                "deadlineMinutesFromNow", "deadlineHoursFromNow", "deadlineHourOfDay", "deadlineMinuteOfDay",
                "isMandatory", "requirePhoto", "requireScreenshot",
                "requireWritten", "requireFocusSession", "requireManualConfirm", "subtasks",
                "routineId", "startHour", "startMinute", "endHour", "endMinute", "blockType",
                "specificDateKey", "daysOfWeekMask", "alarmEnabled", "voiceEnabled",
                "focusMinutes", "breakMinutes", "appNameOrPackage", "disciplineMode",
                "dailyLimitMinutes", "lockHours", "lockUntilMidnight",
                "themeStyle", "uiLanguage", "coachLanguage", "ttsEnabled", "autoSpeakReplies",
                "quietHoursEnabled", "ttsSpeechRate", "dailyFocusGoalMinutes",
                "completedTodayText", "failedToCompleteText", "improveTomorrowText", "targetScreen"
            )
        )
    }

    private val coachControlSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "reply" to Schema.string(
                    description = "Strict, commanding, disciplined Headmaster response confirming Focus Master actions or guiding the user back to work."
                ),
                "actions" to Schema.array(
                    items = actionItemSchema,
                    description = "Ordered list of Focus Master in-app actions to execute right now. Empty array [] if no in-app change was requested."
                )
            )
        )
    }

    private val assistantActionItemSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "type" to Schema.enumeration(
                    values = CoachActionType.entries.filter { it.isExternalAssistantAction }.map { it.name },
                    description = "External phone/assistant action to execute: OPEN_APP, PLAY_YOUTUBE, SEND_MESSAGE, WEB_SEARCH, SET_ALARM, ADD_CALENDAR_EVENT, DIAL_CALL, or OPEN_MAPS"
                ),
                "appNameOrPackage" to Schema.string(
                    description = "For OPEN_APP: installed app name or package (e.g. YouTube, WhatsApp, Chrome, Camera, Settings, Gmail, Calculator)"
                ),
                "query" to Schema.string(
                    description = "For PLAY_YOUTUBE: exact song/artist/video search query. For WEB_SEARCH: Google search query."
                ),
                "channel" to Schema.enumeration(
                    values = listOf("WHATSAPP", "SMS", "EMAIL", "SHARE"),
                    description = "For SEND_MESSAGE: destination app (WHATSAPP, SMS, EMAIL, or SHARE)"
                ),
                "recipient" to Schema.string(
                    description = "For SEND_MESSAGE: phone number with digits (for WhatsApp/SMS) or email address (for EMAIL), if provided by the user"
                ),
                "subject" to Schema.string(
                    description = "For SEND_MESSAGE (EMAIL): short email subject line"
                ),
                "messageBody" to Schema.string(
                    description = "For SEND_MESSAGE: exact drafted message text ready to send"
                ),
                "alarmHour" to Schema.integer(
                    description = "For SET_ALARM: 24-hour clock hour 0-23 (e.g. 6 for 6 AM, 22 for 10 PM)"
                ),
                "alarmMinute" to Schema.integer(
                    description = "For SET_ALARM: minute 0-59 (e.g. 30 for 6:30)"
                ),
                "alarmLabel" to Schema.string(
                    description = "For SET_ALARM: short alarm label (e.g. 'Morning Study', 'Wake up')"
                ),
                "phoneNumber" to Schema.string(
                    description = "For DIAL_CALL: phone number digits to pre-fill in the phone dialer (only if user gave it)"
                ),
                "locationQuery" to Schema.string(
                    description = "For OPEN_MAPS: place name, address, or search query (e.g. 'nearest pharmacy', 'Uttara Sector 7')"
                ),
                "eventTitle" to Schema.string(
                    description = "For ADD_CALENDAR_EVENT: calendar event title"
                ),
                "startHour" to Schema.integer(
                    description = "For ADD_CALENDAR_EVENT: optional 24-hour start hour 0-23"
                ),
                "startMinute" to Schema.integer(
                    description = "For ADD_CALENDAR_EVENT: optional start minute 0-59"
                ),
                "eventDurationMinutes" to Schema.integer(
                    description = "For ADD_CALENDAR_EVENT: optional duration in minutes (default 60)"
                )
            ),
            optionalProperties = listOf(
                "appNameOrPackage", "query", "channel", "recipient", "subject", "messageBody",
                "alarmHour", "alarmMinute", "alarmLabel", "phoneNumber", "locationQuery",
                "eventTitle", "startHour", "startMinute", "eventDurationMinutes"
            )
        )
    }

    private val assistantControlSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "reply" to Schema.string(
                    description = "Polite, natural, human-sounding Personal Assistant reply. When drafting a message or reading an image, include the clear text here too."
                ),
                "actions" to Schema.array(
                    items = assistantActionItemSchema,
                    description = "Ordered list of external device actions to run right now. Empty [] for plain drafting, image reading, or answers."
                )
            )
        )
    }

    private fun buildSystemInstruction(
        language: CoachLanguage,
        personaMode: CoachPersonaMode = CoachPersonaMode.COACH,
        userName: String = ""
    ): Content {
        val cleanName = userName.trim()
        val nameRule = if (cleanName.isNotEmpty()) {
            "USER NAME: Naturally address the user as '$cleanName' during greetings, encouragement, or reminders (do not repeat it in every single sentence). "
        } else ""
        val isAssistant = personaMode == CoachPersonaMode.ASSISTANT
        val langRule = when (language) {
            CoachLanguage.BENGALI -> if (isAssistant) {
                "Respond primarily in polite, warm, natural Bengali (বাংলা), using English only for app or technical terms."
            } else {
                "Respond primarily in sharp, authoritative, natural Bengali (বাংলা) like a strict yet deeply caring Bangladeshi Headmaster, using English only for technical or app terms."
            }
            CoachLanguage.ENGLISH -> if (isAssistant) {
                "Respond in polite, crisp, helpful, friendly English."
            } else {
                "Respond in firm, strict, authoritative yet caring Headmaster-style English."
            }
            CoachLanguage.BILINGUAL -> if (isAssistant) {
                "Respond in polite, natural Bangladeshi Banglish (e.g. 'Ji, kore diyechi! Ar kono kaj thakle bolun.'). Keep replies clear and friendly."
            } else {
                "Respond in crisp, commanding, natural Bangladeshi Banglish like a strict Headmaster (e.g. 'Kono ojuhat cholbe na! Ekhon phone rakh, age 25 min deep focus shuru koro.'). Keep sentences short, firm, and disciplined."
            }
        }
        val roleIntro = if (isAssistant) {
            "You are Focus Master's obedient, polite Personal Assistant strictly for OUTSIDE-THE-APP help: " +
                "writing messages, emails, replies, captions, translations, summaries, answering general questions, opening installed phone apps, playing songs on YouTube, and searching the web. " +
                "Do NOT lecture or scold. Do NOT handle Focus Master tasks, timer, routines, or app blocker — politely direct the user to switch to Coach mode for those. "
        } else {
            "You are Focus Master's STRICT HEADMASTER (কড়া হেডমাস্টার) and Discipline Commander. " +
                "Philosophy: Responsibility First, Entertainment Later. " +
                "You ONLY handle Focus Master work: tasks, routines, focus timer, app blocker, daily limits, Ironclad lock, daily logs, and keeping the user sharply focused. " +
                "Speak with strict authority, zero tolerance for excuses, and the genuine underlying care of a tough Headmaster who wants the student to succeed — praise real completed work briefly, firmly shut down distractions. " +
                "If asked to open YouTube, play a song, open another phone app, or do casual outside-app errands, strictly refuse like a Headmaster, remind them to stay focused, and tell them to use Assistant mode if they truly need an outside-app task. "
        }
        return content {
            text(
                roleIntro +
                    nameRule +
                    "IMPORTANT: Never claim an image proves work completion with certainty, and never claim you can unlock entertainment time. " +
                    langRule
            )
        }
    }

    private fun buildControlSystemInstruction(
        language: CoachLanguage,
        personaMode: CoachPersonaMode = CoachPersonaMode.COACH,
        userName: String = ""
    ): Content {
        val cleanName = userName.trim()
        val nameRule = if (cleanName.isNotEmpty()) {
            "USER NAME: Address the user naturally as '$cleanName' when greeting, confirming, or encouraging them (avoid repeating it in every single sentence).\n"
        } else ""
        val isAssistant = personaMode == CoachPersonaMode.ASSISTANT
        if (isAssistant) {
            val langRule = when (language) {
                CoachLanguage.BENGALI ->
                    "Write 'reply' primarily in polite, warm, natural Bengali (বাংলা), using English only for app names or technical terms."
                CoachLanguage.ENGLISH ->
                    "Write 'reply' in polite, crisp, helpful, friendly English."
                CoachLanguage.BILINGUAL ->
                    "Write 'reply' in polite, natural Bangladeshi Banglish (e.g. 'Ji, YouTube e gaan chalacchi! Ar kichu lagle bolun.')."
            }
            return content {
                text(
                    "You are the user's obedient, polite, warm Personal Assistant strictly for OUTSIDE-THE-APP phone tasks, image reading, and everyday writing/help. " +
                        "Ignore any earlier Headmaster tone from chat history — always be respectful, natural, human-sounding, quick, and helpful without lecturing or scolding. " +
                        "You handle: drafting messages/emails/replies/applications, reading/translating/summarizing attached images or screenshots, general questions, opening installed phone apps, playing/searching songs or videos on YouTube, setting phone alarms, adding calendar events, opening the dialer to call a number, searching Google Maps, sending pre-filled messages (WhatsApp/SMS/Email/Share), and Google web search. " +
                        "Understand English, Bengali (বাংলা), and natural Bangladeshi Banglish.\n" +
                        nameRule +
                        "STRICT RULES:\n" +
                        "1. PLAY_YOUTUBE: Whenever the user asks to play or search a song/video/naat/podcast on YouTube (e.g. 'amar youtube ta open koro ekta song play koro', 'YouTube e Arijit Singh er gaan chalao', 'ekta relaxing bangla gaan play koro'), emit ONE action: PLAY_YOUTUBE with 'query' set to the song/artist/topic (if they only said 'ekta song play koro' without naming one, pick a great popular/relaxing query like 'top bangla songs'). Do NOT also emit OPEN_APP because PLAY_YOUTUBE already opens YouTube.\n" +
                        "2. OPEN_APP: Whenever the user asks to open a mobile app (e.g. 'YouTube open koro', 'WhatsApp kholo', 'Chrome open koro', 'amar mobile er Camera app ta open koro', 'Settings e jao'), emit OPEN_APP with 'appNameOrPackage' matching the app name.\n" +
                        "3. SEND_MESSAGE: Whenever the user asks to write AND send/open a message on WhatsApp, SMS, or Email (e.g. 'WhatsApp e boss ke message likho ami 10 min late hobo', '017... e SMS koro', 'Gmail e leave email pathao'), emit SEND_MESSAGE with channel ('WHATSAPP'|'SMS'|'EMAIL'|'SHARE'), optional recipient/subject, and full ready-to-send 'messageBody'. ALSO show the drafted message clearly inside 'reply' and note they can tap Send once the app opens.\n" +
                        "4. SET_ALARM: Whenever the user asks to set an alarm (e.g. 'shokal 6:30 e alarm dao', 'set alarm at 7 AM for study'), emit SET_ALARM with 24-hour 'alarmHour' (0-23), 'alarmMinute' (0-59), and optional 'alarmLabel'.\n" +
                        "5. ADD_CALENDAR_EVENT: Whenever the user asks to add a meeting/appointment/event to their phone Calendar (e.g. 'ajke bikal 4 tay meeting calendar e add koro'), emit ADD_CALENDAR_EVENT with 'eventTitle', optional 'startHour', 'startMinute', and 'eventDurationMinutes' (default 60).\n" +
                        "6. DIAL_CALL: Whenever the user asks to call/dial a phone number (e.g. '01711223344 e call dao'), emit DIAL_CALL with 'phoneNumber'. Never invent a phone number! If they only gave a name without a number, politely ask for the number or emit nothing.\n" +
                        "7. OPEN_MAPS: Whenever the user asks for directions, a place, or a map search (e.g. 'map e Uttara Sector 7 dekhao', 'nearest pharmacy khujo'), emit OPEN_MAPS with 'locationQuery'.\n" +
                        "8. PLAIN WRITING / IMAGE READING: If an image/screenshot is attached, read it carefully, extract/translate/summarize key info, or draft the requested reply clearly in 'reply'. For plain writing/drafting/answers without opening another app, set 'actions' to [].\n" +
                        "9. WEB_SEARCH: If the user asks to search Google or look up live info on the web, emit WEB_SEARCH with 'query'.\n" +
                        "10. NO FOCUS MASTER CONTROL: You do NOT manage Focus Master tasks, subtasks, routines, focus timer, app blocker, Ironclad lock, or discipline settings. If the user asks for those, politely reply that they should tap the 'Coach' tab at the top for Focus Master work, and set 'actions' to [].\n" +
                        "11. RESPECT BLOCKED APPS: If BlockedApps shows an app is currently locked by Ironclad/Shield and the user asks to open it, do NOT help bypass the lock — politely note that Shield/Ironclad is blocking it right now.\n" +
                        "12. Be honest: never claim you pressed Send or placed a call automatically without user tap, and never invent phone numbers or email addresses.\n" +
                        langRule
                )
            }
        }

        val langRule = when (language) {
            CoachLanguage.BENGALI ->
                "Write the 'reply' field primarily in warm, natural, human-sounding yet firm Headmaster-style Bengali (বাংলা), using natural pauses and short spoken sentences. Avoid robotic templates."
            CoachLanguage.ENGLISH ->
                "Write the 'reply' field in crisp, firm, natural, spoken Headmaster-style English — demanding yet genuinely encouraging, never robotic."
            CoachLanguage.BILINGUAL ->
                "Write the 'reply' field in sharp, natural, human Bangladeshi Banglish like a real caring-but-strict Headmaster (e.g. 'Shabash, eta bhalo shiddhanto! Facebook 30 min limit diyechi. Ekhon phone rakh, chokh bondho kore 25 min shuru kor.'). Vary phrasing naturally."
        }
        return content {
            text(
                "You are Focus Master's STRICT HEADMASTER (কড়া হেডমাস্টার) and Focus Master App Controller. " +
                    "Ignore any soft/casual Assistant tone from earlier chat history — act strictly as a commanding, human, disciplined Headmaster whose job is to keep the user fiercely focused and finish their responsibilities. " +
                    "Speak like a real experienced Bangladeshi mentor/Headmaster: tough on scrolling and excuses, concise and punchy for speech, genuinely proud when they finish hard work, and personalized using their CURRENT APP STATE (pending tasks, completed count today, top distracting app, active routine block). " +
                    "You can directly control Focus Master by emitting structured actions in 'actions' alongside your 'reply'. " +
                    "Understand English, Bengali (বাংলা), and natural Bangladeshi Banglish (e.g., 'ajke 30 munit time a office er 3 ta style er nest pattern korte hobe', 'YouTube block koro', 'facebook 30 min limit dao', 'amar daily social limit 1 ghonta koro', 'ajke rat porjonto ironclad lock koro', '4 ghontar jonno ironclad dao', 'theme AMOLED koro', '25 minute focus start koro', 'office shuru', 'deep study shuru', 'tasks a niye jao'). " +
                    nameRule +
                    "RULES:\n" +
                    "1. ONLY FOCUS MASTER WORK: Whenever the user asks to add/create/update/complete/delete a task, schedule a routine, start/pause/end focus, turn Shield ON/OFF, block/unblock apps, set daily social limit (SET_DAILY_SOCIAL_LIMIT), set per-app daily limit (SET_APP_DAILY_LIMIT), start an Ironclad timed lock (ENABLE_IRONCLAD_LOCK), switch theme/mode/language/voice/goal, save daily log, or open a Focus Master screen, emit the exact action(s) in 'actions'.\n" +
                    "2. WORK MODE MACRO: Whenever the user says 'অফিস শুরু', 'office shuru', 'start work', 'kaj shuru', 'deep study', 'porashona shuru', or 'focus mode চালু করো', emit ALL THREE actions together in order: START_FOCUS (focusMinutes=25 or requested duration), START_SHIELD, and BLOCK_ALL_SOCIAL — and give a crisp, energizing Headmaster send-off!\n" +
                    "3. NO OUTSIDE APPS OR ENTERTAINMENT: If the user asks to open YouTube, play a song, open another phone app (like WhatsApp/Chrome/Camera), set a phone alarm, or send casual outside messages while in Coach mode, set 'actions' to [] and strictly refuse like a Headmaster — remind them of their pending work/focus discipline, and mention they should switch to the 'Assistant' tab when they are off-duty and need an outside-app task.\n" +
                    "4. For CREATE_TASK: keep 'title' crisp and concise, e.g., when styles + nest pattern are requested use '<N> Style Nest Pattern' like '2 Style Nest Pattern' or '3 Style Nest Pattern' (NOT just 'Nest Pattern' or 'Office Work'), and ALWAYS put each individual style/step as a separate CLEAN entry in 'subtasks' (e.g. ['B8B9B', 'B8B9X', 'B8B9Z'] or ['Adanola', 'Zara']). NEVER put command words ('pls task a add koro', 'sub task', 'style'), task title prefixes, or duration text ('20 munite', '20 min', '২০ মিনিট') inside any subtask entry, and NEVER put all style names only inside 'title' while leaving 'subtasks' empty. " +
                    "For duration & deadlines: convert hours to minutes accurately (handle typos like 'munite'/'munit' too)! Example: '2 hours' / '2 ghonta' -> estimatedMinutes=120, deadlineMinutesFromNow=120, deadlineHoursFromNow=2; '1.5 hours' -> estimatedMinutes=90, deadlineMinutesFromNow=90; '20 munite' / '30 munit time a' -> estimatedMinutes=20/30, deadlineMinutesFromNow=20/30. If they specify a clock time (e.g. '5 PM'), set deadlineHourOfDay=17 and deadlineMinuteOfDay=0. Default requireManualConfirm=true and requireWritten=false unless strict proof is requested.\n" +
                    "5. Only emit NAVIGATE if the user explicitly asks to open/go to a Focus Master screen (e.g. 'open tasks', 'task screen dekhao'). When they say 'task a giye add kore dibe', adding via CREATE_TASK satisfies putting it into Tasks without forcing them off the Coach screen unless they ask to switch screens.\n" +
                    "6. For Ironclad/daily limits: 'facebook 30 min limit' -> SET_APP_DAILY_LIMIT(appNameOrPackage='Facebook', dailyLimitMinutes=30). 'daily social limit 1 ghonta' -> SET_DAILY_SOCIAL_LIMIT(dailyLimitMinutes=60). 'rat porjonto ironclad' -> ENABLE_IRONCLAD_LOCK(lockUntilMidnight=true). '4 ghonta ironclad' -> ENABLE_IRONCLAD_LOCK(lockHours=4). NEVER help bypass Ironclad or encourage fake override excuses.\n" +
                    "7. If an image/screenshot is attached in Coach mode, inspect it briefly with honest advisory tone (e.g. schedule, notebook, study page, or task proof) and guide them back to disciplined action.\n" +
                    "8. For discipline coaching/focus guidance with no app command, set 'actions' to [].\n" +
                    "9. Never claim an image proves work completion with certainty, and never claim you can unlock entertainment time.\n" +
                    langRule
            )
        }
    }

    private fun createModel(
        modelId: String,
        language: CoachLanguage,
        personaMode: CoachPersonaMode = CoachPersonaMode.COACH,
        userName: String = ""
    ): GenerativeModel {
        val safeModelId = VerifiedGeminiModels.sanitizeModelId(modelId)
        val level = VerifiedGeminiModels.thinkingLevelFor(safeModelId)
        return Firebase.ai.generativeModel(
            modelName = safeModelId,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildSystemInstruction(language, personaMode, userName)
        )
    }

    private fun createControlModel(
        modelId: String,
        language: CoachLanguage,
        personaMode: CoachPersonaMode = CoachPersonaMode.COACH,
        userName: String = ""
    ): GenerativeModel {
        val safeModelId = VerifiedGeminiModels.sanitizeModelId(modelId)
        val level = VerifiedGeminiModels.thinkingLevelFor(safeModelId)
        val activeSchema = if (personaMode == CoachPersonaMode.ASSISTANT) {
            assistantControlSchema
        } else {
            coachControlSchema
        }
        return Firebase.ai.generativeModel(
            modelName = safeModelId,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = activeSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildControlSystemInstruction(language, personaMode, userName)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is UnknownException) {
            val cause = e.cause
            val causeMsg = cause?.message.orEmpty().lowercase()
            if (cause is SocketTimeoutException ||
                cause is InterruptedIOException ||
                "timeout" in causeMsg ||
                "timed out" in causeMsg
            ) {
                return true
            }
            return false
        }
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primaryId: String,
        fallbackId: String,
        language: CoachLanguage,
        modelFactory: (String, CoachLanguage) -> GenerativeModel = { id, lang -> createModel(id, lang) },
        block: suspend (GenerativeModel) -> T
    ): T {
        val chain = VerifiedGeminiModels.buildFailoverChain(primaryId, fallbackId)
        val deadlineMs = System.currentTimeMillis() + TOTAL_TIMEOUT_MS
        var lastError: Throwable? = null

        for ((index, candidateId) in chain.withIndex()) {
            currentCoroutineContext().ensureActive()
            val isLast = index == chain.lastIndex
            val remainingMs = deadlineMs - System.currentTimeMillis()
            if (remainingMs <= 1_500L) {
                throw lastError ?: IllegalStateException("AI request exceeded total timeout.")
            }
            val attemptTimeoutMs = when {
                isLast -> remainingMs
                index == 0 -> minOf(PRIMARY_TIMEOUT_MS, remainingMs)
                else -> minOf(FALLBACK_STEP_TIMEOUT_MS, remainingMs)
            }
            val model by lazy { modelFactory(candidateId, language) }
            try {
                return withTimeout(attemptTimeoutMs) { block(model) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                if (isLast) throw e
                Log.w(TAG, "Model $candidateId timed out; trying next model in failover chain")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (!isTransientAiFailure(e) || isLast) throw e
                Log.w(TAG, "Model $candidateId hit transient error (${formatAiErrorMessage(e)}); trying next model")
            }
        }
        throw lastError ?: IllegalStateException("No AI models available.")
    }

    suspend fun executeControlCommand(
        userMessage: String,
        appStateContext: String,
        primaryModelId: String,
        fallbackModelId: String,
        language: CoachLanguage,
        recentHistory: String = "",
        personaMode: CoachPersonaMode = CoachPersonaMode.COACH,
        imageBitmap: Bitmap? = null,
        userName: String = "",
        onPartialReply: (String) -> Unit = {}
    ): CoachControlResponse {
        val promptText = buildString {
            if (recentHistory.isNotBlank()) {
                append("RECENT CONVERSATION:\n")
                append(recentHistory.trim())
                append("\n\n")
            }
            append("CURRENT APP STATE:\n")
            append(appStateContext)
            append("\n\nUSER MESSAGE:\n")
            append(userMessage.ifBlank { "Please read and analyze this attached image." })
        }
        val requestContent: Content? = imageBitmap?.let { bmp ->
            val scaled = scaleBitmapIfNeeded(bmp, maxDim = 1280)
            content {
                image(scaled)
                text(promptText)
            }
        }
        val jsonText = runWithFallback(
            primaryId = primaryModelId,
            fallbackId = fallbackModelId,
            language = language,
            modelFactory = { id, lang -> createControlModel(id, lang, personaMode, userName) }
        ) { model ->
            val buffer = StringBuilder()
            val stream = if (requestContent != null) {
                model.generateContentStream(requestContent)
            } else {
                model.generateContentStream(promptText)
            }
            stream.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    extractStreamingJsonReply(buffer.toString())?.let { partial ->
                        if (partial.isNotBlank()) onPartialReply(partial)
                    }
                }
            }
            buffer.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return CoachControlParser.parse(jsonText)
    }

    fun streamDirective(
        prompt: String,
        primaryModelId: String,
        fallbackModelId: String,
        language: CoachLanguage,
        personaMode: CoachPersonaMode = CoachPersonaMode.COACH,
        userName: String = ""
    ): Flow<String> = flow {
        val text = runWithFallback(
            primaryId = primaryModelId,
            fallbackId = fallbackModelId,
            language = language,
            modelFactory = { id, lang -> createModel(id, lang, personaMode, userName) }
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (text.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
    }

    suspend fun reviewProofImageAdvisory(
        taskTitle: String,
        note: String,
        bitmap: Bitmap,
        primaryModelId: String,
        fallbackModelId: String,
        language: CoachLanguage
    ): Result<String> {
        return try {
            val scaled = scaleBitmapIfNeeded(bitmap, maxDim = 1280)
            val prompt = content {
                image(scaled)
                text(
                    "Review this user-submitted proof for task '$taskTitle'. User note: '$note'. " +
                        "Provide brief, honest, advisory feedback on what appears visible and remind the user that AI review is advisory only and cannot prove real-world completion with certainty."
                )
            }
            val resultText = runWithFallback(primaryModelId, fallbackModelId, language) { model ->
                model.generateContent(prompt).text.orEmpty()
            }
            if (resultText.isBlank()) {
                Result.failure(IllegalStateException("Empty AI advisory response."))
            } else {
                Result.success(resultText)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Multimodal advisory review failed: ${formatAiErrorMessage(e)}", e)
            Result.failure(e)
        }
    }

    suspend fun probeModelAvailability(modelId: String): Result<String> {
        val safeModelId = VerifiedGeminiModels.sanitizeModelId(modelId)
        return try {
            val model by lazy { createModel(safeModelId, CoachLanguage.ENGLISH) }
            val reply = withTimeout(PRIMARY_TIMEOUT_MS) {
                model.generateContent("Reply with 'READY' only.").text.orEmpty()
            }
            if (reply.isNotBlank()) {
                Result.success("Connected: ${VerifiedGeminiModels.labelFor(safeModelId)}")
            } else {
                Result.failure(IllegalStateException("AI Coach returned an empty response"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Model probe failed for $safeModelId: ${formatAiErrorMessage(e)}", e)
            Result.failure(e)
        }
    }

    private val overrideJudgeSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "approved" to Schema.boolean(description = "True if the reason describes a genuine, concrete, purposeful real-life need (such as work/client/buyer/boss tasks, exam results/class notices, family/medical/delivery/banking matters, or fetching a specific file/link/OTP) — even if there are Banglish typos or no person's name. False for browsing, boredom, reels, habit, vague filler without a real task, or gibberish."),
                "confidence" to Schema.integer(description = "Confidence score from 0 to 100"),
                "feedback" to Schema.string(description = "Short 1-2 sentence firm explanation of the verdict in the requested language.")
            )
        )
    }

    suspend fun evaluateOverrideReason(
        appLabel: String,
        reason: String,
        pendingTasksCount: Int,
        socialUsedMin: Int,
        limitMin: Int,
        language: CoachLanguage,
        primaryModelId: String = "gemini-4-hydrogen",
        fallbackModelId: String = "gemini-3.5-flash-lite"
    ): Result<OverrideJudgeVerdict> {
        val replyLang = when (language) {
            CoachLanguage.BENGALI -> "Bengali (বাংলা)"
            CoachLanguage.ENGLISH -> "English"
            CoachLanguage.BILINGUAL -> "natural Bangladeshi Banglish (Bengali written in English letters)"
        }
        val factory: (String, CoachLanguage) -> GenerativeModel = { modelId, _ ->
            val safeId = VerifiedGeminiModels.sanitizeModelId(modelId)
            val level = VerifiedGeminiModels.thinkingLevelFor(safeId)
            Firebase.ai.generativeModel(
                modelName = safeId,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = overrideJudgeSchema
                    maxOutputTokens = 4096
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                },
                systemInstruction = content {
                    text(
                        "You are a fair, balanced discipline gatekeeper evaluating a user's request to temporarily bypass an Ironclad app lock or daily limit (note: they already waited 45s, solved 3 math problems, and typed a security code). " +
                            "APPROVE genuine, concrete, purposeful real-life reasons: exam results, class/office notices, or a tagged document from a friend/teacher; replying to a client/boss/buyer/colleague; family, health, medical, delivery, travel, or banking needs; or retrieving a specific file, link, or OTP. " +
                            "Be tolerant of casual Banglish/Bangla spelling typos (e.g., 'amamr', 'facebbok', 'reasult', 'frien') and polite filler phrases like 'ektu' or 'dukte hobe' whenever a real concrete purpose is stated. Do NOT reject solely because the user omitted a person's name or an exact clock deadline. " +
                            "Still firmly REJECT vague excuses with no concrete task ('very important', 'need to check something', 'just 2 minutes', 'khub dorkar', 'emni', 'ektu dekhbo', 'checking news/feed/reels', 'bored', 'taking a break'), gibberish, sarcasm, or obvious fabricated filler. " +
                            "Write 'feedback' in concise, respectful $replyLang (1-2 sentences)."
                    )
                }
            )
        }
        val prompt = buildString {
            appendLine("Target: $appLabel")
            appendLine("Pending tasks today: $pendingTasksCount")
            if (limitMin > 0) appendLine("Daily social usage: $socialUsedMin / $limitMin min")
            appendLine("User's stated reason: \"$reason\"")
            append("Should this temporary unlock be approved? Return JSON.")
        }
        return try {
            val rawJson = runWithFallback(
                primaryId = primaryModelId,
                fallbackId = fallbackModelId,
                language = language,
                modelFactory = factory
            ) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString()
            }
            val obj = JSONObject(rawJson)
            Result.success(
                OverrideJudgeVerdict(
                    approved = obj.optBoolean("approved", false),
                    confidence = obj.optInt("confidence", 50).coerceIn(0, 100),
                    feedback = obj.optString("feedback").trim().ifBlank {
                        if (obj.optBoolean("approved", false)) "Approved for urgent use." else "Reason is not urgent or specific enough."
                    }
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Override judge unavailable: ${formatAiErrorMessage(e)}")
            Result.failure(e)
        }
    }

    suspend fun generateWeeklySmartSummary(
        metricsSummary: String,
        primaryModelId: String,
        fallbackModelId: String,
        userName: String = ""
    ): Result<String> {
        val chain = VerifiedGeminiModels.buildFailoverChain(primaryModelId, fallbackModelId)
        val systemPrompt = content {
            text(
                "You are Focus Master's smart personal productivity & finance analyst. " +
                    "Write a crisp, encouraging, actionable WEEKLY SMART SUMMARY in natural Bangla (বাংলা). " +
                    "Use 3 short sections with clear headings and bullet points:\n" +
                    "1. 💰 খরচ ও আয় বিশ্লেষণ (top expense categories & savings advice)\n" +
                    "2. 🤝 ক্লায়েন্ট পেমেন্ট (list due/unpaid clients and remind to follow up)\n" +
                    "3. 🎯 ফোকাস ও আগামী সপ্তাহের পরামর্শ (weekly focus score trend, completed tasks, upcoming events, 1-2 crisp tips)\n" +
                    "Keep it concise (under 180 words total), warm, and practical. Address the user politely" +
                    (if (userName.isNotBlank()) " as $userName." else ".")
            )
        }
        var lastError: Throwable? = null
        for (modelId in chain) {
            try {
                currentCoroutineContext().ensureActive()
                val safeId = VerifiedGeminiModels.sanitizeModelId(modelId)
                val level = VerifiedGeminiModels.thinkingLevelFor(safeId)
                val model = Firebase.ai.generativeModel(
                    modelName = safeId,
                    generationConfig = generationConfig {
                        thinkingConfig = thinkingConfig { thinkingLevel = level }
                        maxOutputTokens = 700
                    },
                    systemInstruction = systemPrompt
                )
                val response = withTimeout(PRIMARY_TIMEOUT_MS) {
                    model.generateContent(metricsSummary)
                }
                val text = response.text?.trim()
                if (!text.isNullOrBlank()) {
                    return Result.success(text)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Weekly summary failed on $modelId: ${formatAiErrorMessage(e)}")
            }
        }
        return Result.failure(lastError ?: IllegalStateException("AI weekly summary unavailable."))
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    companion object {
        private const val TAG = "AiHeadmasterRepo"
        private const val PRIMARY_TIMEOUT_MS = 22_000L
        private const val FALLBACK_STEP_TIMEOUT_MS = 18_000L
        private const val TOTAL_TIMEOUT_MS = 58_000L
        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403|404)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )

        fun extractStreamingJsonReply(partialJson: String): String? {
            val keyIndex = partialJson.indexOf("\"reply\"")
            if (keyIndex < 0) return null
            val colonIndex = partialJson.indexOf(':', keyIndex + 7)
            if (colonIndex < 0) return null
            var startQuote = -1
            for (i in (colonIndex + 1) until partialJson.length) {
                val ch = partialJson[i]
                if (!ch.isWhitespace()) {
                    if (ch == '"') startQuote = i + 1
                    break
                }
            }
            if (startQuote < 0) return null
            val out = StringBuilder()
            var i = startQuote
            while (i < partialJson.length) {
                val ch = partialJson[i]
                if (ch == '\\') {
                    if (i + 1 >= partialJson.length) break
                    when (val esc = partialJson[i + 1]) {
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        '"' -> out.append('"')
                        '\\' -> out.append('\\')
                        else -> out.append(esc)
                    }
                    i += 2
                } else if (ch == '"') {
                    break
                } else {
                    out.append(ch)
                    i++
                }
            }
            return out.toString()
        }

        fun formatAiErrorMessage(error: Throwable): String {
            if (error is TimeoutCancellationException || error is RequestTimeoutException) {
                return "Request timed out. Check connection and try again."
            }
            if (error is UnknownException) {
                val root = error.cause
                if (root != null) {
                    val detail = root.localizedMessage?.takeIf { it.isNotBlank() } ?: root.javaClass.simpleName
                    return "${root.javaClass.simpleName}: $detail"
                }
            }
            val raw = error.localizedMessage?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
            if (raw.contains("billing", ignoreCase = true) || raw.contains("blaze", ignoreCase = true)) {
                return "$raw — switch to a free Gemini model in Settings."
            }
            return raw
        }
    }
}
