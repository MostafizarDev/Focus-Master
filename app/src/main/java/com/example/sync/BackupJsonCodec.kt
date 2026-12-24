package com.example.sync

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.BlockedAppEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.EmergencyOverrideEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserSettings
import com.example.model.RecurrenceType
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ImportBackupSummary(
    val tasks: Int,
    val subtasks: Int,
    val dailyLogs: Int,
    val scheduleBlocks: Int,
    val blockedApps: Int,
    val personalHubJson: String? = null,
    val personalHubCount: Int = 0
) {
    fun format(): String {
        val base = "Imported $tasks tasks, $subtasks subtasks, $dailyLogs logs, $scheduleBlocks routines, $blockedApps apps"
        return if (personalHubCount > 0) "$base, $personalHubCount hub items." else "$base."
    }
}

object BackupJsonCodec {
    private const val SCHEMA_VERSION = 2
    const val MAX_IMPORT_BYTES = 5 * 1024 * 1024 // 5 MB
    private val VALID_BLOCK_TYPES = setOf(
        "ROUTINE", "WORK", "FAMILY", "PLANNING", "GROWTH", "REVIEW", "REST", "LEARNING", "HEALTH"
    )

    suspend fun exportToJson(
        db: FocusDatabase,
        settings: UserSettings,
        personalHubJson: String? = null
    ): String = withContext(Dispatchers.IO) {
        val tasks = db.taskDao().getAllTasksOnce()
        val subtasks = db.taskDao().getAllSubtasksOnce()
        val logs = db.dailyLogAndScheduleDao().getAllDailyLogsOnce()
        val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
        val apps = db.blockedAppDao().getAllBlockedAppsOnce()
        val overrides = db.proofAndRewardDao().getAllOverridesOnce()

        JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("disciplineMode", settings.disciplineMode.name)
            put("dailyFocusGoalMinutes", settings.dailyFocusGoalMinutes)
            put("dailySocialLimitMinutes", settings.dailySocialLimitMinutes)
            put("tasks", JSONArray().apply {
                tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("description", t.description)
                        put("category", t.category)
                        put("priority", t.priority)
                        put("status", t.status)
                        put("deadlineMillis", t.deadlineMillis)
                        put("estimatedMinutes", t.estimatedMinutes)
                        put("recurrence", t.recurrence)
                        put("mandatory", t.isMandatory)
                        put("requirePhotoProof", t.requirePhotoProof)
                        put("requireScreenshotProof", t.requireScreenshotProof)
                        put("requireWrittenReport", t.requireWrittenReport)
                        put("requireFocusSession", t.requireFocusSession)
                        put("requireManualConfirm", t.requireManualConfirm)
                        put("reminderIntervalMinutes", t.reminderIntervalMinutes)
                        put("createdAtMillis", t.createdAtMillis)
                        put("updatedAtMillis", t.updatedAtMillis)
                        t.completedAtMillis?.let { put("completedAtMillis", it) }
                        t.startTimeMillis?.let { put("startTimeMillis", it) }
                    })
                }
            })
            put("subtasks", JSONArray().apply {
                subtasks.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("taskId", s.taskId)
                        put("title", s.title)
                        put("isDone", s.isDone)
                        put("sortOrder", s.sortOrder)
                    })
                }
            })
            put("dailyLogs", JSONArray().apply {
                logs.forEach { l ->
                    put(JSONObject().apply {
                        put("dateKey", l.dateKey)
                        put("completedToday", l.completedToday)
                        put("failedToComplete", l.failedToComplete)
                        put("socialMediaWastedMinutes", l.socialMediaWastedMinutes)
                        put("focusedWorkMinutes", l.focusedWorkMinutes)
                        put("improveTomorrow", l.improveTomorrow)
                        put("focusScoreSnapshot", l.focusScoreSnapshot)
                    })
                }
            })
            put("scheduleBlocks", JSONArray().apply {
                blocks.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("startHour", b.startHour)
                        put("startMinute", b.startMinute)
                        put("endHour", b.endHour)
                        put("endMinute", b.endMinute)
                        put("title", b.title)
                        put("description", b.description)
                        put("blockType", b.blockType)
                        put("isCommitted", b.isCommitted)
                        put("sortOrder", b.sortOrder)
                        put("alarmEnabled", b.alarmEnabled)
                        put("completedDateKey", b.completedDateKey)
                        put("specificDateKey", b.specificDateKey)
                        put("daysOfWeekMask", b.daysOfWeekMask)
                        put("voiceEnabled", b.voiceEnabled)
                    })
                }
            })
            put("blockedApps", JSONArray().apply {
                apps.forEach { a ->
                    put(JSONObject().apply {
                        put("packageName", a.packageName)
                        put("appLabel", a.appLabel)
                        put("categoryLabel", a.categoryLabel)
                        put("isBlocked", a.isBlocked)
                        put("qualifiesForRewardUnlock", a.qualifiesForRewardUnlock)
                        put("dailyLimitMinutes", a.dailyLimitMinutes)
                        put("blockCount", a.blockCount)
                    })
                }
            })
            put("emergencyOverrides", JSONArray().apply {
                overrides.forEach { o ->
                    put(JSONObject().apply {
                        put("targetPackageName", o.targetPackageName)
                        put("targetApp", o.targetAppLabel)
                        put("reason", o.reason)
                        put("grantedMinutes", o.grantedMinutes)
                        put("timestamp", o.createdAtMillis)
                    })
                }
            })
            if (!personalHubJson.isNullOrBlank()) {
                runCatching { JSONObject(personalHubJson) }.getOrNull()?.let { hubObj ->
                    put("personalHub", hubObj)
                }
            }
        }.toString(2)
    }

    suspend fun writeBackupToCacheFile(context: Context, json: String): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(dir, "focus_master_backup_$stamp.json")
        file.writeText(json, Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun importFromUri(context: Context, uri: Uri, db: FocusDatabase): Result<ImportBackupSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_IMPORT_BYTES) {
                            throw IllegalArgumentException("Backup file is too large (max 5 MB).")
                        }
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                } ?: throw IllegalArgumentException("Unable to read selected backup file.")

                val json = bytes.toString(Charsets.UTF_8)
                importFromJson(json, db).getOrThrow()
            }
        }

    suspend fun importFromJson(json: String, db: FocusDatabase): Result<ImportBackupSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (json.length > MAX_IMPORT_BYTES) {
                    throw IllegalArgumentException("Backup content exceeds 5 MB limit.")
                }
                val root = JSONObject(json)
                val now = System.currentTimeMillis()
                val validTaskIds = db.taskDao().getAllTasksOnce().mapTo(HashSet()) { it.id }

                var tasksCount = 0
                val tasksArr = root.optJSONArray("tasks")
                if (tasksArr != null) {
                    for (i in 0 until tasksArr.length()) {
                        val o = tasksArr.optJSONObject(i) ?: continue
                        val title = o.optString("title").trim()
                        if (title.isEmpty()) continue
                        val id = o.optLong("id", 0L).coerceAtLeast(0L)
                        val entity = TaskEntity(
                            id = id,
                            title = title.take(160),
                            description = o.optString("description").trim().take(2000),
                            category = safeEnum<TaskCategory>(o.optString("category"), TaskCategory.OFFICE_WORK),
                            priority = safeEnum<TaskPriority>(o.optString("priority"), TaskPriority.HIGH),
                            status = safeEnum<TaskStatus>(o.optString("status"), TaskStatus.PENDING),
                            startTimeMillis = if (o.has("startTimeMillis") && !o.isNull("startTimeMillis")) o.optLong("startTimeMillis") else null,
                            deadlineMillis = o.optLong("deadlineMillis", now + 3_600_000L).coerceAtLeast(0L),
                            estimatedMinutes = o.optInt("estimatedMinutes", 45).coerceIn(1, 600),
                            recurrence = safeEnum<RecurrenceType>(o.optString("recurrence"), RecurrenceType.NONE),
                            isMandatory = o.optBoolean("mandatory", false),
                            requirePhotoProof = o.optBoolean("requirePhotoProof", false),
                            requireScreenshotProof = o.optBoolean("requireScreenshotProof", false),
                            requireWrittenReport = o.optBoolean("requireWrittenReport", false),
                            requireFocusSession = o.optBoolean("requireFocusSession", false),
                            requireManualConfirm = o.optBoolean("requireManualConfirm", true),
                            reminderIntervalMinutes = o.optInt("reminderIntervalMinutes", 30).coerceIn(5, 1440),
                            createdAtMillis = o.optLong("createdAtMillis", now).coerceAtLeast(0L),
                            updatedAtMillis = o.optLong("updatedAtMillis", now).coerceAtLeast(0L),
                            completedAtMillis = if (o.has("completedAtMillis") && !o.isNull("completedAtMillis")) o.optLong("completedAtMillis") else null
                        )
                        if (id > 0L && id in validTaskIds) {
                            db.taskDao().updateTask(entity)
                        } else {
                            val insertedId = db.taskDao().insertTask(entity)
                            validTaskIds += if (id > 0L) id else insertedId
                        }
                        tasksCount++
                    }
                }

                var subtasksCount = 0
                val subsArr = root.optJSONArray("subtasks")
                if (subsArr != null) {
                    val toInsert = mutableListOf<SubtaskEntity>()
                    for (i in 0 until subsArr.length()) {
                        val o = subsArr.optJSONObject(i) ?: continue
                        val title = o.optString("title").trim()
                        val taskId = o.optLong("taskId", 0L)
                        if (title.isEmpty() || taskId !in validTaskIds) continue
                        toInsert += SubtaskEntity(
                            id = o.optLong("id", 0L).coerceAtLeast(0L),
                            taskId = taskId,
                            title = title.take(200),
                            isDone = o.optBoolean("isDone", false),
                            sortOrder = o.optInt("sortOrder", i).coerceAtLeast(0)
                        )
                    }
                    if (toInsert.isNotEmpty()) {
                        db.taskDao().insertSubtasks(toInsert)
                        subtasksCount = toInsert.size
                    }
                }

                var logsCount = 0
                val logsArr = root.optJSONArray("dailyLogs")
                if (logsArr != null) {
                    for (i in 0 until logsArr.length()) {
                        val o = logsArr.optJSONObject(i) ?: continue
                        val dateKey = o.optString("dateKey").trim()
                        if (dateKey.length != 10) continue
                        db.dailyLogAndScheduleDao().upsertDailyLog(
                            DailyLogEntity(
                                dateKey = dateKey,
                                completedToday = o.optString("completedToday").take(2000),
                                failedToComplete = o.optString("failedToComplete").take(2000),
                                socialMediaWastedMinutes = o.optInt("socialMediaWastedMinutes", 0).coerceIn(0, 1440),
                                focusedWorkMinutes = o.optInt("focusedWorkMinutes", 0).coerceIn(0, 1440),
                                improveTomorrow = o.optString("improveTomorrow").take(2000),
                                focusScoreSnapshot = o.optInt("focusScoreSnapshot", 0).coerceIn(0, 100)
                            )
                        )
                        logsCount++
                    }
                }

                var blocksCount = 0
                val blocksArr = root.optJSONArray("scheduleBlocks")
                if (blocksArr != null) {
                    for (i in 0 until blocksArr.length()) {
                        val o = blocksArr.optJSONObject(i) ?: continue
                        val title = o.optString("title").trim()
                        if (title.isEmpty()) continue
                        db.dailyLogAndScheduleDao().insertScheduleBlock(
                            ScheduleBlockEntity(
                                id = o.optLong("id", 0L).coerceAtLeast(0L),
                                startHour = o.optInt("startHour", 8).coerceIn(0, 23),
                                startMinute = o.optInt("startMinute", 0).coerceIn(0, 59),
                                endHour = o.optInt("endHour", 9).coerceIn(0, 23),
                                endMinute = o.optInt("endMinute", 0).coerceIn(0, 59),
                                title = title.take(160),
                                description = o.optString("description").take(500),
                                blockType = o.optString("blockType").takeIf { it in VALID_BLOCK_TYPES } ?: "WORK",
                                isCommitted = o.optBoolean("isCommitted", true),
                                sortOrder = o.optInt("sortOrder", i).coerceAtLeast(0),
                                alarmEnabled = o.optBoolean("alarmEnabled", true),
                                completedDateKey = o.optString("completedDateKey").take(10),
                                specificDateKey = o.optString("specificDateKey").take(10),
                                daysOfWeekMask = o.optInt("daysOfWeekMask", 127).coerceIn(0, 127),
                                voiceEnabled = o.optBoolean("voiceEnabled", true)
                            )
                        )
                        blocksCount++
                    }
                }

                var appsCount = 0
                val appsArr = root.optJSONArray("blockedApps")
                if (appsArr != null) {
                    for (i in 0 until appsArr.length()) {
                        val o = appsArr.optJSONObject(i) ?: continue
                        val pkg = o.optString("packageName").trim()
                        if (pkg.isEmpty()) continue
                        db.blockedAppDao().upsertBlockedApp(
                            BlockedAppEntity(
                                packageName = pkg.take(200),
                                appLabel = o.optString("appLabel", pkg).take(120),
                                categoryLabel = o.optString("categoryLabel", "Distraction").take(60),
                                isBlocked = o.optBoolean("isBlocked", false),
                                qualifiesForRewardUnlock = o.optBoolean("qualifiesForRewardUnlock", true),
                                dailyLimitMinutes = o.optInt("dailyLimitMinutes", 15).coerceIn(0, 1440),
                                blockCount = o.optInt("blockCount", 0).coerceAtLeast(0)
                            )
                        )
                        appsCount++
                    }
                }

                val overridesArr = root.optJSONArray("emergencyOverrides")
                if (overridesArr != null) {
                    val existing = db.proofAndRewardDao().getAllOverridesOnce()
                        .mapTo(HashSet()) { it.createdAtMillis to it.targetAppLabel }
                    for (i in 0 until overridesArr.length()) {
                        val o = overridesArr.optJSONObject(i) ?: continue
                        val label = o.optString("targetApp").trim()
                        val ts = o.optLong("timestamp", 0L)
                        if (label.isEmpty() || ts <= 0L || (ts to label) in existing) continue
                        db.proofAndRewardDao().insertEmergencyOverride(
                            EmergencyOverrideEntity(
                                targetPackageName = o.optString("targetPackageName").take(200),
                                targetAppLabel = label.take(120),
                                reason = o.optString("reason").take(300),
                                grantedMinutes = o.optInt("grantedMinutes", 5).coerceIn(1, 60),
                                createdAtMillis = ts
                            )
                        )
                    }
                }

                val hubObj = root.optJSONObject("personalHub")
                val hubJsonStr = hubObj?.toString()
                val hubItemsCount = if (hubObj != null) {
                    (hubObj.optJSONArray("finance")?.length() ?: 0) +
                        (hubObj.optJSONArray("clients")?.length() ?: 0) +
                        (hubObj.optJSONArray("notes")?.length() ?: 0) +
                        (hubObj.optJSONArray("events")?.length() ?: 0)
                } else 0

                ImportBackupSummary(
                    tasks = tasksCount,
                    subtasks = subtasksCount,
                    dailyLogs = logsCount,
                    scheduleBlocks = blocksCount,
                    blockedApps = appsCount,
                    personalHubJson = hubJsonStr,
                    personalHubCount = hubItemsCount
                )
            }
        }

    private inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): String {
        if (raw.isNullOrBlank()) return default.name
        return enumValues<T>().firstOrNull { it.name == raw }?.name ?: default.name
    }
}
