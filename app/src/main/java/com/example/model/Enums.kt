package com.example.model

enum class DisciplineMode(val title: String, val shortLabel: String, val subtitle: String) {
    NORMAL("Normal Mode", "Normal", "Blocks only your selected distracting apps during Focus Timer & reminders"),
    STRICT("Strict Mode", "Strict", "Default discipline: blocks selected distracting apps, requires proof & focus unlocks"),
    DEEP_FOCUS("Hard Mode (Deep Focus)", "Hard", "Maximum lock on selected distracting apps (no reward unlocks); work/bank apps stay safe"),
    IRONCLAD("Ironclad Mode (Ultra Hard)", "Ironclad", "Daily limits + multi-step lock with strict reason check; hardest to bypass")
}

enum class CoachPersonaMode(val label: String, val subtitle: String) {
    COACH("Coach", "Strict Headmaster for Focus Master tasks, timer & blocker"),
    ASSISTANT("Assistant", "Outside-app helper: open apps, play YouTube & write messages")
}

enum class UiLanguage(val label: String, val shortLabel: String) {
    ENGLISH("English", "EN"),
    BANGLA("বাংলা (Bangla)", "বাংলা"),
    BANGLISH("Banglish", "Banglish")
}

enum class AppThemeStyle(val label: String, val accentHex: Long, val bgHex: Long, val isDark: Boolean) {
    MIDNIGHT_COMMANDER("Midnight Commander", 0xFF14B8A6, 0xFF0D1B2A, true),
    OCEAN_SLATE("Ocean Slate", 0xFF0EA5E9, 0xFF0F172A, true),
    FOREST_NIGHT("Forest Night", 0xFF10B981, 0xFF0B1F1A, true),
    AMOLED_NOIR("AMOLED Noir", 0xFF14B8A6, 0xFF06080D, true),
    NATURAL_DAYLIGHT("Natural Daylight", 0xFF0D9488, 0xFFF2F7F6, false),
    WARM_SUNRISE("Warm Sunrise", 0xFFD97706, 0xFFFBF8F3, false),
    LAVENDER_BLOOM("Lavender Bloom", 0xFF5F33E1, 0xFFFAF9FF, false)
}

enum class CoachLanguage(val label: String, val bcp47Tag: String) {
    BENGALI("Bengali (বাংলা)", "bn-BD"),
    ENGLISH("English", "en-US"),
    BILINGUAL("Bilingual (বাংলা + English)", "bn-BD")
}

enum class BlockingLevel(val label: String) {
    STANDARD("Standard Schedule + Focus"),
    MAXIMUM_SUPPORTED("Maximum Supported (Always-On Guard)"),
    DEVICE_OWNER_ENHANCED("Device Owner Lock + Suspension")
}

enum class ProofSystemMode(val label: String) {
    MIXED("Mixed Proof (Screenshot + Note + Confirm)"),
    PHOTO_OR_SCREENSHOT("Visual Proof Required"),
    WRITTEN_REPORT("Written Completion Report"),
    FOCUS_SESSION("Focus Session + Confirm")
}

enum class TaskCategory(val label: String) {
    OFFICE_WORK("Office Work"),
    FREELANCING("Freelancing"),
    ENGLISH_LEARNING("English Learning"),
    WEBSITE_DEVELOPMENT("Website Development"),
    SKILL_DEVELOPMENT("Skill Development"),
    PERSONAL_DEVELOPMENT("Personal Development"),
    FAMILY("Family"),
    HEALTH("Health"),
    OTHER("Other")
}

enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    OVERDUE("Overdue"),
    PAUSED("Paused")
}

enum class TaskPriority(val label: String, val weight: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    CRITICAL("Critical", 4)
}

enum class ProofType(val label: String) {
    PHOTO("Photo Evidence"),
    SCREENSHOT("Screenshot Upload"),
    WRITTEN_REPORT("Written Completion Report"),
    FOCUS_SESSION("Focus Session Completion"),
    MANUAL_CONFIRMATION("Manual Confirmation")
}

enum class EnforcementHealthState(val badgeText: String) {
    PROTECTION_ACTIVE("PROTECTION ACTIVE"),
    PROTECTION_DEGRADED("PROTECTION DEGRADED"),
    PROTECTION_DISABLED("PROTECTION DISABLED")
}

enum class VoiceGenderPreference(val label: String) {
    AUTO("System Default"),
    FEMALE("Female (if available)"),
    MALE("Male (if available)")
}

enum class VoiceProfile(val label: String, val shortLabel: String, val subtitle: String) {
    AUTO("Auto (by Mode)", "Auto", "Strict Headmaster in Coach, Friendly in Assistant"),
    STRICT_HEADMASTER("Strict Headmaster", "Headmaster", "Deep, firm, commanding Bangladeshi teacher tone"),
    WARM_TEACHER("Warm Teacher", "Teacher", "Patient, caring, encouraging mentor voice"),
    FRIENDLY_ASSISTANT("Friendly Assistant", "Friendly", "Bright, polite, helpful everyday companion"),
    CALM_MENTOR("Calm Mentor", "Calm", "Steady, gentle, composed focus guide")
}

enum class RecurrenceType(val label: String) {
    NONE("One-Time"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly")
}
