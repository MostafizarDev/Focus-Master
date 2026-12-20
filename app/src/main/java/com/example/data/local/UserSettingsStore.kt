package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeStyle
import com.example.model.BlockingLevel
import com.example.model.CoachLanguage
import com.example.model.CoachPersonaMode
import com.example.model.DisciplineMode
import com.example.model.ProofSystemMode
import com.example.model.UiLanguage
import com.example.model.VoiceGenderPreference
import com.example.model.VoiceProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focus_commander_settings"
)

data class UserSettings(
    val onboardingConfirmed: Boolean = false,
    val disciplineMode: DisciplineMode = DisciplineMode.STRICT,
    val uiLanguage: UiLanguage = UiLanguage.ENGLISH,
    val appThemeStyle: AppThemeStyle = AppThemeStyle.MIDNIGHT_COMMANDER,
    val coachLanguage: CoachLanguage = CoachLanguage.BENGALI,
    val ttsLanguage: CoachLanguage = CoachLanguage.BENGALI,
    val blockingLevel: BlockingLevel = BlockingLevel.MAXIMUM_SUPPORTED,
    val proofSystemMode: ProofSystemMode = ProofSystemMode.MIXED,
    val ttsEnabled: Boolean = true,
    val ttsSpeechRate: Float = 1.0f,
    val ttsVolume: Float = 0.9f,
    val ttsGenderPreference: VoiceGenderPreference = VoiceGenderPreference.AUTO,
    val quietHoursEnabled: Boolean = true,
    val quietHoursStartHour: Int = 23,
    val quietHoursEndHour: Int = 6,
    val repeatReminderIntervalMinutes: Int = 15,
    val focusMinutesPerRewardBlock: Int = 60,
    val rewardMinutesPerBlock: Int = 10,
    val mandatoryTasksBonusMinutes: Int = 15,
    val maxDailyEntertainmentMinutes: Int = 45,
    val maxEntertainmentSessionMinutes: Int = 15,
    val permittedEntertainmentStartHour: Int = 19,
    val permittedEntertainmentEndHour: Int = 22,
    val blockingScheduleEnabled: Boolean = true,
    val blockingStartHour: Int = 7,
    val blockingEndHour: Int = 23,
    val dailyFocusGoalMinutes: Int = 180,
    val primaryGeminiModel: String = "gemini-4-hydrogen",
    val fallbackGeminiModel: String = "gemini-3.5-flash-lite",
    val offlineCoachOnly: Boolean = false,
    val deviceOwnerConfirmed: Boolean = false,
    val cloudSyncEnabled: Boolean = false,
    val lastCloudSyncAtMillis: Long = 0L,
    val allowEssentialCommunicationApps: Boolean = true,
    val enforceEntertainmentTimeWindow: Boolean = false,
    val lastMorningGreetingDateKey: String = "",
    val autoMorningBriefingEnabled: Boolean = true,
    val autoSpeakCoachReplies: Boolean = true,
    val hiddenCoachPrompts: Set<String> = emptySet(),
    val appLockEnabled: Boolean = false,
    val screenshotProtectionEnabled: Boolean = false,
    val lastSyncedOwnerUid: String = "",
    val dailySocialLimitMinutes: Int = 0,
    val perAppLimitEnabledPackages: Set<String> = emptySet(),
    val ironcladLockUntilMillis: Long = 0L,
    val ironcladAntiTamperSettings: Boolean = false,
    val ironcladUntilMandatoryDone: Boolean = false,
    val partnerPinHash: String = "",
    val partnerPinSalt: String = "",
    val googleDriveConnected: Boolean = false,
    val googleDriveAutoBackup: Boolean = false,
    val lastDriveBackupAtMillis: Long = 0L,
    val lastDriveBackupFileName: String = "",
    val lastQuotaWarningDateKey: String = "",
    val coachPersonaMode: CoachPersonaMode = CoachPersonaMode.COACH,
    val aiNaturalVoiceEnabled: Boolean = true,
    val autoStartGuardOnFocus: Boolean = false,
    val keepScreenOnDuringFocus: Boolean = true,
    val voiceProfile: VoiceProfile = VoiceProfile.AUTO,
    val hasSeenAppTour: Boolean = false,
    val preferredUserName: String = ""
)

class UserSettingsStore(private val context: Context) {
    private object Keys {
        val ONBOARDING_CONFIRMED = booleanPreferencesKey("onboarding_confirmed")
        val DISCIPLINE_MODE = stringPreferencesKey("discipline_mode")
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val APP_THEME_STYLE = stringPreferencesKey("app_theme_style")
        val COACH_LANGUAGE = stringPreferencesKey("coach_language")
        val TTS_LANGUAGE = stringPreferencesKey("tts_language")
        val BLOCKING_LEVEL = stringPreferencesKey("blocking_level")
        val PROOF_SYSTEM_MODE = stringPreferencesKey("proof_system_mode")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_VOLUME = floatPreferencesKey("tts_volume")
        val TTS_GENDER = stringPreferencesKey("tts_gender")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val REMINDER_INTERVAL_MIN = intPreferencesKey("reminder_interval_min")
        val FOCUS_MIN_PER_BLOCK = intPreferencesKey("focus_min_per_block")
        val REWARD_MIN_PER_BLOCK = intPreferencesKey("reward_min_per_block")
        val MANDATORY_BONUS_MIN = intPreferencesKey("mandatory_bonus_min")
        val MAX_DAILY_ENT_MIN = intPreferencesKey("max_daily_ent_min")
        val MAX_SESSION_ENT_MIN = intPreferencesKey("max_session_ent_min")
        val PERMITTED_ENT_START = intPreferencesKey("permitted_ent_start")
        val PERMITTED_ENT_END = intPreferencesKey("permitted_ent_end")
        val BLOCKING_SCHEDULE_ENABLED = booleanPreferencesKey("blocking_schedule_enabled")
        val BLOCKING_START_HOUR = intPreferencesKey("blocking_start_hour")
        val BLOCKING_END_HOUR = intPreferencesKey("blocking_end_hour")
        val DAILY_FOCUS_GOAL = intPreferencesKey("daily_focus_goal")
        val PRIMARY_GEMINI_MODEL = stringPreferencesKey("primary_gemini_model")
        val FALLBACK_GEMINI_MODEL = stringPreferencesKey("fallback_gemini_model")
        val OFFLINE_COACH_ONLY = booleanPreferencesKey("offline_coach_only")
        val DEVICE_OWNER_CONFIRMED = booleanPreferencesKey("device_owner_confirmed")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
        val LAST_CLOUD_SYNC_AT = longPreferencesKey("last_cloud_sync_at")
        val ALLOW_ESSENTIAL_COMM = booleanPreferencesKey("allow_essential_comm")
        val ENFORCE_ENT_WINDOW = booleanPreferencesKey("enforce_ent_window")
        val LAST_MORNING_GREETING_DATE = stringPreferencesKey("last_morning_greeting_date")
        val AUTO_MORNING_BRIEFING = booleanPreferencesKey("auto_morning_briefing")
        val AUTO_SPEAK_COACH_REPLIES = booleanPreferencesKey("auto_speak_coach_replies")
        val HIDDEN_COACH_PROMPTS = stringSetPreferencesKey("hidden_coach_prompts")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val SCREENSHOT_PROTECTION_ENABLED = booleanPreferencesKey("screenshot_protection_enabled")
        val LAST_SYNCED_OWNER_UID = stringPreferencesKey("last_synced_owner_uid")
        val DAILY_SOCIAL_LIMIT_MIN = intPreferencesKey("daily_social_limit_min")
        val PER_APP_LIMIT_PACKAGES = stringSetPreferencesKey("per_app_limit_packages")
        val IRONCLAD_LOCK_UNTIL = longPreferencesKey("ironclad_lock_until")
        val IRONCLAD_ANTI_TAMPER = booleanPreferencesKey("ironclad_anti_tamper")
        val IRONCLAD_UNTIL_MANDATORY = booleanPreferencesKey("ironclad_until_mandatory")
        val PARTNER_PIN_HASH = stringPreferencesKey("partner_pin_hash")
        val PARTNER_PIN_SALT = stringPreferencesKey("partner_pin_salt")
        val GOOGLE_DRIVE_CONNECTED = booleanPreferencesKey("google_drive_connected")
        val GOOGLE_DRIVE_AUTO_BACKUP = booleanPreferencesKey("google_drive_auto_backup")
        val LAST_DRIVE_BACKUP_AT = longPreferencesKey("last_drive_backup_at")
        val LAST_DRIVE_BACKUP_FILE = stringPreferencesKey("last_drive_backup_file")
        val LAST_QUOTA_WARNING_DATE = stringPreferencesKey("last_quota_warning_date")
        val COACH_PERSONA_MODE = stringPreferencesKey("coach_persona_mode")
        val AI_NATURAL_VOICE_ENABLED = booleanPreferencesKey("ai_natural_voice_enabled")
        val AUTO_START_GUARD_ON_FOCUS = booleanPreferencesKey("auto_start_guard_on_focus")
        val KEEP_SCREEN_ON_DURING_FOCUS = booleanPreferencesKey("keep_screen_on_during_focus")
        val VOICE_PROFILE = stringPreferencesKey("voice_profile")
        val HAS_SEEN_APP_TOUR = booleanPreferencesKey("has_seen_app_tour")
        val PREFERRED_USER_NAME = stringPreferencesKey("preferred_user_name")
    }

    private fun readFromPrefs(prefs: Preferences): UserSettings = UserSettings(
        onboardingConfirmed = prefs[Keys.ONBOARDING_CONFIRMED] ?: false,
        disciplineMode = enumOrDefault(prefs[Keys.DISCIPLINE_MODE], DisciplineMode.STRICT),
        uiLanguage = enumOrDefault(prefs[Keys.UI_LANGUAGE], UiLanguage.ENGLISH),
        appThemeStyle = enumOrDefault(prefs[Keys.APP_THEME_STYLE], AppThemeStyle.MIDNIGHT_COMMANDER),
        coachLanguage = enumOrDefault(prefs[Keys.COACH_LANGUAGE], CoachLanguage.BENGALI),
        ttsLanguage = enumOrDefault(prefs[Keys.TTS_LANGUAGE], CoachLanguage.BENGALI),
        blockingLevel = enumOrDefault(prefs[Keys.BLOCKING_LEVEL], BlockingLevel.MAXIMUM_SUPPORTED),
        proofSystemMode = enumOrDefault(prefs[Keys.PROOF_SYSTEM_MODE], ProofSystemMode.MIXED),
        ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
        ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f,
        ttsVolume = prefs[Keys.TTS_VOLUME] ?: 0.9f,
        ttsGenderPreference = enumOrDefault(prefs[Keys.TTS_GENDER], VoiceGenderPreference.AUTO),
        quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
        quietHoursStartHour = prefs[Keys.QUIET_START_HOUR] ?: 23,
        quietHoursEndHour = prefs[Keys.QUIET_END_HOUR] ?: 6,
        repeatReminderIntervalMinutes = prefs[Keys.REMINDER_INTERVAL_MIN] ?: 15,
        focusMinutesPerRewardBlock = prefs[Keys.FOCUS_MIN_PER_BLOCK] ?: 60,
        rewardMinutesPerBlock = prefs[Keys.REWARD_MIN_PER_BLOCK] ?: 10,
        mandatoryTasksBonusMinutes = prefs[Keys.MANDATORY_BONUS_MIN] ?: 15,
        maxDailyEntertainmentMinutes = prefs[Keys.MAX_DAILY_ENT_MIN] ?: 45,
        maxEntertainmentSessionMinutes = prefs[Keys.MAX_SESSION_ENT_MIN] ?: 15,
        permittedEntertainmentStartHour = prefs[Keys.PERMITTED_ENT_START] ?: 19,
        permittedEntertainmentEndHour = prefs[Keys.PERMITTED_ENT_END] ?: 22,
        blockingScheduleEnabled = prefs[Keys.BLOCKING_SCHEDULE_ENABLED] ?: true,
        blockingStartHour = prefs[Keys.BLOCKING_START_HOUR] ?: 7,
        blockingEndHour = prefs[Keys.BLOCKING_END_HOUR] ?: 23,
        dailyFocusGoalMinutes = prefs[Keys.DAILY_FOCUS_GOAL] ?: 180,
        primaryGeminiModel = prefs[Keys.PRIMARY_GEMINI_MODEL] ?: "gemini-4-hydrogen",
        fallbackGeminiModel = prefs[Keys.FALLBACK_GEMINI_MODEL] ?: "gemini-3.5-flash-lite",
        offlineCoachOnly = prefs[Keys.OFFLINE_COACH_ONLY] ?: false,
        deviceOwnerConfirmed = prefs[Keys.DEVICE_OWNER_CONFIRMED] ?: false,
        cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: false,
        lastCloudSyncAtMillis = prefs[Keys.LAST_CLOUD_SYNC_AT] ?: 0L,
        allowEssentialCommunicationApps = prefs[Keys.ALLOW_ESSENTIAL_COMM] ?: true,
        enforceEntertainmentTimeWindow = prefs[Keys.ENFORCE_ENT_WINDOW] ?: false,
        lastMorningGreetingDateKey = prefs[Keys.LAST_MORNING_GREETING_DATE] ?: "",
        autoMorningBriefingEnabled = prefs[Keys.AUTO_MORNING_BRIEFING] ?: true,
        autoSpeakCoachReplies = prefs[Keys.AUTO_SPEAK_COACH_REPLIES] ?: true,
        hiddenCoachPrompts = prefs[Keys.HIDDEN_COACH_PROMPTS] ?: emptySet(),
        appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
        screenshotProtectionEnabled = prefs[Keys.SCREENSHOT_PROTECTION_ENABLED] ?: false,
        lastSyncedOwnerUid = prefs[Keys.LAST_SYNCED_OWNER_UID] ?: "",
        dailySocialLimitMinutes = prefs[Keys.DAILY_SOCIAL_LIMIT_MIN] ?: 0,
        perAppLimitEnabledPackages = prefs[Keys.PER_APP_LIMIT_PACKAGES] ?: emptySet(),
        ironcladLockUntilMillis = prefs[Keys.IRONCLAD_LOCK_UNTIL] ?: 0L,
        ironcladAntiTamperSettings = prefs[Keys.IRONCLAD_ANTI_TAMPER] ?: false,
        ironcladUntilMandatoryDone = prefs[Keys.IRONCLAD_UNTIL_MANDATORY] ?: false,
        partnerPinHash = prefs[Keys.PARTNER_PIN_HASH] ?: "",
        partnerPinSalt = prefs[Keys.PARTNER_PIN_SALT] ?: "",
        googleDriveConnected = prefs[Keys.GOOGLE_DRIVE_CONNECTED] ?: false,
        googleDriveAutoBackup = prefs[Keys.GOOGLE_DRIVE_AUTO_BACKUP] ?: false,
        lastDriveBackupAtMillis = prefs[Keys.LAST_DRIVE_BACKUP_AT] ?: 0L,
        lastDriveBackupFileName = prefs[Keys.LAST_DRIVE_BACKUP_FILE] ?: "",
        lastQuotaWarningDateKey = prefs[Keys.LAST_QUOTA_WARNING_DATE] ?: "",
        coachPersonaMode = enumOrDefault(prefs[Keys.COACH_PERSONA_MODE], CoachPersonaMode.COACH),
        aiNaturalVoiceEnabled = prefs[Keys.AI_NATURAL_VOICE_ENABLED] ?: true,
        autoStartGuardOnFocus = prefs[Keys.AUTO_START_GUARD_ON_FOCUS] ?: false,
        keepScreenOnDuringFocus = prefs[Keys.KEEP_SCREEN_ON_DURING_FOCUS] ?: true,
        voiceProfile = enumOrDefault(prefs[Keys.VOICE_PROFILE], VoiceProfile.AUTO),
        hasSeenAppTour = prefs[Keys.HAS_SEEN_APP_TOUR] ?: false,
        preferredUserName = prefs[Keys.PREFERRED_USER_NAME] ?: ""
    )

    val settingsFlow: Flow<UserSettings> = context.userSettingsDataStore.data.map { readFromPrefs(it) }

    suspend fun confirmOnboardingStrictDefaults() {
        context.userSettingsDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_CONFIRMED] = true
            prefs[Keys.DISCIPLINE_MODE] = DisciplineMode.STRICT.name
            prefs[Keys.COACH_LANGUAGE] = CoachLanguage.BENGALI.name
            prefs[Keys.TTS_LANGUAGE] = CoachLanguage.BENGALI.name
            prefs[Keys.BLOCKING_LEVEL] = BlockingLevel.MAXIMUM_SUPPORTED.name
            prefs[Keys.PROOF_SYSTEM_MODE] = ProofSystemMode.MIXED.name
        }
    }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        context.userSettingsDataStore.edit { prefs ->
            val current = readFromPrefs(prefs)
            val next = transform(current)
            prefs[Keys.ONBOARDING_CONFIRMED] = next.onboardingConfirmed
            prefs[Keys.DISCIPLINE_MODE] = next.disciplineMode.name
            prefs[Keys.UI_LANGUAGE] = next.uiLanguage.name
            prefs[Keys.APP_THEME_STYLE] = next.appThemeStyle.name
            prefs[Keys.COACH_LANGUAGE] = next.coachLanguage.name
            prefs[Keys.TTS_LANGUAGE] = next.ttsLanguage.name
            prefs[Keys.BLOCKING_LEVEL] = next.blockingLevel.name
            prefs[Keys.PROOF_SYSTEM_MODE] = next.proofSystemMode.name
            prefs[Keys.TTS_ENABLED] = next.ttsEnabled
            prefs[Keys.TTS_SPEECH_RATE] = next.ttsSpeechRate
            prefs[Keys.TTS_VOLUME] = next.ttsVolume
            prefs[Keys.TTS_GENDER] = next.ttsGenderPreference.name
            prefs[Keys.QUIET_HOURS_ENABLED] = next.quietHoursEnabled
            prefs[Keys.QUIET_START_HOUR] = next.quietHoursStartHour
            prefs[Keys.QUIET_END_HOUR] = next.quietHoursEndHour
            prefs[Keys.REMINDER_INTERVAL_MIN] = next.repeatReminderIntervalMinutes
            prefs[Keys.FOCUS_MIN_PER_BLOCK] = next.focusMinutesPerRewardBlock
            prefs[Keys.REWARD_MIN_PER_BLOCK] = next.rewardMinutesPerBlock
            prefs[Keys.MANDATORY_BONUS_MIN] = next.mandatoryTasksBonusMinutes
            prefs[Keys.MAX_DAILY_ENT_MIN] = next.maxDailyEntertainmentMinutes
            prefs[Keys.MAX_SESSION_ENT_MIN] = next.maxEntertainmentSessionMinutes
            prefs[Keys.PERMITTED_ENT_START] = next.permittedEntertainmentStartHour
            prefs[Keys.PERMITTED_ENT_END] = next.permittedEntertainmentEndHour
            prefs[Keys.BLOCKING_SCHEDULE_ENABLED] = next.blockingScheduleEnabled
            prefs[Keys.BLOCKING_START_HOUR] = next.blockingStartHour
            prefs[Keys.BLOCKING_END_HOUR] = next.blockingEndHour
            prefs[Keys.DAILY_FOCUS_GOAL] = next.dailyFocusGoalMinutes
            prefs[Keys.PRIMARY_GEMINI_MODEL] = next.primaryGeminiModel
            prefs[Keys.FALLBACK_GEMINI_MODEL] = next.fallbackGeminiModel
            prefs[Keys.OFFLINE_COACH_ONLY] = next.offlineCoachOnly
            prefs[Keys.DEVICE_OWNER_CONFIRMED] = next.deviceOwnerConfirmed
            prefs[Keys.CLOUD_SYNC_ENABLED] = next.cloudSyncEnabled
            prefs[Keys.LAST_CLOUD_SYNC_AT] = next.lastCloudSyncAtMillis
            prefs[Keys.ALLOW_ESSENTIAL_COMM] = next.allowEssentialCommunicationApps
            prefs[Keys.ENFORCE_ENT_WINDOW] = next.enforceEntertainmentTimeWindow
            prefs[Keys.LAST_MORNING_GREETING_DATE] = next.lastMorningGreetingDateKey
            prefs[Keys.AUTO_MORNING_BRIEFING] = next.autoMorningBriefingEnabled
            prefs[Keys.AUTO_SPEAK_COACH_REPLIES] = next.autoSpeakCoachReplies
            prefs[Keys.HIDDEN_COACH_PROMPTS] = next.hiddenCoachPrompts
            prefs[Keys.APP_LOCK_ENABLED] = next.appLockEnabled
            prefs[Keys.SCREENSHOT_PROTECTION_ENABLED] = next.screenshotProtectionEnabled
            prefs[Keys.LAST_SYNCED_OWNER_UID] = next.lastSyncedOwnerUid
            prefs[Keys.DAILY_SOCIAL_LIMIT_MIN] = next.dailySocialLimitMinutes
            prefs[Keys.PER_APP_LIMIT_PACKAGES] = next.perAppLimitEnabledPackages
            prefs[Keys.IRONCLAD_LOCK_UNTIL] = next.ironcladLockUntilMillis
            prefs[Keys.IRONCLAD_ANTI_TAMPER] = next.ironcladAntiTamperSettings
            prefs[Keys.IRONCLAD_UNTIL_MANDATORY] = next.ironcladUntilMandatoryDone
            prefs[Keys.PARTNER_PIN_HASH] = next.partnerPinHash
            prefs[Keys.PARTNER_PIN_SALT] = next.partnerPinSalt
            prefs[Keys.GOOGLE_DRIVE_CONNECTED] = next.googleDriveConnected
            prefs[Keys.GOOGLE_DRIVE_AUTO_BACKUP] = next.googleDriveAutoBackup
            prefs[Keys.LAST_DRIVE_BACKUP_AT] = next.lastDriveBackupAtMillis
            prefs[Keys.LAST_DRIVE_BACKUP_FILE] = next.lastDriveBackupFileName
            prefs[Keys.LAST_QUOTA_WARNING_DATE] = next.lastQuotaWarningDateKey
            prefs[Keys.COACH_PERSONA_MODE] = next.coachPersonaMode.name
            prefs[Keys.AI_NATURAL_VOICE_ENABLED] = next.aiNaturalVoiceEnabled
            prefs[Keys.AUTO_START_GUARD_ON_FOCUS] = next.autoStartGuardOnFocus
            prefs[Keys.KEEP_SCREEN_ON_DURING_FOCUS] = next.keepScreenOnDuringFocus
            prefs[Keys.VOICE_PROFILE] = next.voiceProfile.name
            prefs[Keys.HAS_SEEN_APP_TOUR] = next.hasSeenAppTour
            prefs[Keys.PREFERRED_USER_NAME] = next.preferredUserName
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return enumValues<T>().firstOrNull { it.name == raw } ?: default
    }
}
