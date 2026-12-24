package com.example.sync

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.BuildConfig
import com.example.R
import com.example.data.hub.PersonalHubStore
import com.example.data.local.BlockedAppEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.FocusSessionEntity
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserSettings
import com.example.data.local.UserSettingsStore
import com.example.model.AppThemeStyle
import com.example.model.BlockingLevel
import com.example.model.CoachLanguage
import com.example.model.DisciplineMode
import com.example.model.ProofSystemMode
import com.example.model.RecurrenceType
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.model.UiLanguage
import com.example.model.VoiceGenderPreference
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

private val USER_PATH_UID_REGEX = Regex("users/[^/]+")

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val safePath = path?.replace(USER_PATH_UID_REGEX, "users/<redacted>")
    val code = (rootError as? FirebaseFirestoreException)?.code?.name ?: rootError.javaClass.simpleName

    if (!BuildConfig.DEBUG) {
        val summary = "op=${operationType.value} path=$safePath code=$code"
        Log.e("FirestoreError", summary)
        return summary
    }

    val currentUser = Firebase.auth.currentUser
    val providerIds = currentUser?.providerData?.mapNotNull { it.providerId } ?: emptyList()
    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("code", code)
        put("operationType", operationType.value)
        put("path", safePath)
        put("signedIn", currentUser != null)
        put("emailVerified", currentUser?.isEmailVerified)
        put("providers", JSONArray(providerIds))
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

data class SyncUserProfile(
    val uid: String,
    val displayName: String?,
    val email: String?,
    val photoUrl: String?
)

data class CloudSyncSummary(
    val tasks: Int = 0,
    val subtasks: Int = 0,
    val dailyLogs: Int = 0,
    val scheduleBlocks: Int = 0,
    val focusSessions: Int = 0,
    val blockedApps: Int = 0,
    val settingsSynced: Boolean = false,
    val personalHubSynced: Boolean = false
) {
    fun formatSummary(verb: String): String {
        val parts = buildList {
            if (tasks > 0) add("$tasks tasks")
            if (subtasks > 0) add("$subtasks subtasks")
            if (dailyLogs > 0) add("$dailyLogs logs")
            if (scheduleBlocks > 0) add("$scheduleBlocks routines")
            if (focusSessions > 0) add("$focusSessions sessions")
            if (blockedApps > 0) add("$blockedApps apps")
            if (settingsSynced) add("settings")
            if (personalHubSynced) add("hub")
        }
        return if (parts.isEmpty()) "$verb complete (0 changes)." else "$verb ${parts.joinToString(", ")}."
    }
}

private fun FirebaseUser.toProfile(): SyncUserProfile = SyncUserProfile(
    uid = uid,
    displayName = displayName?.takeIf { it.isNotBlank() },
    email = email?.takeIf { it.isNotBlank() },
    photoUrl = photoUrl?.toString()?.takeIf { it.isNotBlank() }
)

@Keep
@IgnoreExtraProperties
data class SyncedTaskDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val priority: String = "",
    val status: String = "",
    val mandatory: Boolean = false,
    val deadlineMillis: Long = 0L,
    val estimatedMinutes: Int = 45,
    val recurrence: String = RecurrenceType.NONE.name,
    val requirePhotoProof: Boolean = false,
    val requireScreenshotProof: Boolean = false,
    val requireWrittenReport: Boolean = false,
    val requireFocusSession: Boolean = false,
    val requireManualConfirm: Boolean = true,
    val reminderIntervalMinutes: Int = 30,
    val startTimeMillis: Long? = null,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val completedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedSubtaskDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val taskId: Long = 0L,
    val title: String = "",
    val isDone: Boolean = false,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedDailyLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val completedToday: String = "",
    val failedToComplete: String = "",
    val socialMediaWastedMinutes: Int = 0,
    val focusedWorkMinutes: Int = 0,
    val improveTomorrow: String = "",
    val focusScoreSnapshot: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedScheduleBlockDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val endHour: Int = 9,
    val endMinute: Int = 0,
    val title: String = "",
    val description: String = "",
    val blockType: String = "WORK",
    val isCommitted: Boolean = true,
    val sortOrder: Int = 0,
    val alarmEnabled: Boolean = true,
    val completedDateKey: String = "",
    val specificDateKey: String = "",
    val daysOfWeekMask: Int = 127,
    val voiceEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedFocusSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val taskId: Long? = null,
    val taskTitle: String = "",
    val plannedMinutes: Int = 25,
    val actualFocusedSeconds: Long = 0L,
    val breakMinutes: Int = 5,
    val startedAtMillis: Long = 0L,
    val endedAtMillis: Long? = null,
    val completed: Boolean = false,
    val interrupted: Boolean = false,
    val interruptionReason: String? = null,
    val rewardGranted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedBlockedAppDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val packageName: String = "",
    val appLabel: String = "",
    val categoryLabel: String = "",
    val isBlocked: Boolean = false,
    val qualifiesForRewardUnlock: Boolean = true,
    val dailyLimitMinutes: Int = 15,
    val blockCount: Int = 0,
    val lastBlockedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedSettingsDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val disciplineMode: String = DisciplineMode.STRICT.name,
    val uiLanguage: String = UiLanguage.ENGLISH.name,
    val appThemeStyle: String = AppThemeStyle.MIDNIGHT_COMMANDER.name,
    val coachLanguage: String = CoachLanguage.BENGALI.name,
    val ttsLanguage: String = CoachLanguage.BENGALI.name,
    val blockingLevel: String = BlockingLevel.MAXIMUM_SUPPORTED.name,
    val proofSystemMode: String = ProofSystemMode.MIXED.name,
    val ttsEnabled: Boolean = true,
    val ttsSpeechRate: Double = 1.0,
    val ttsVolume: Double = 0.9,
    val ttsGenderPreference: String = VoiceGenderPreference.AUTO.name,
    val quietHoursEnabled: Boolean = true,
    val quietHoursStartHour: Int = 23,
    val quietHoursEndHour: Int = 6,
    val repeatReminderIntervalMinutes: Int = 15,
    val dailyFocusGoalMinutes: Int = 180,
    val blockingScheduleEnabled: Boolean = true,
    val blockingStartHour: Int = 7,
    val blockingEndHour: Int = 23,
    val allowEssentialCommunicationApps: Boolean = true,
    val autoMorningBriefingEnabled: Boolean = true,
    val autoSpeakCoachReplies: Boolean = true,
    val offlineCoachOnly: Boolean = false,
    val dailySocialLimitMinutes: Int = 0,
    val ironcladAntiTamperSettings: Boolean = false,
    val ironcladUntilMandatoryDone: Boolean = false,
    val googleDriveAutoBackup: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

private sealed interface BatchOp {
    data class Set(val ref: DocumentReference, val data: Map<String, Any>) : BatchOp
    data class Delete(val ref: DocumentReference) : BatchOp
}

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun currentUser(): FirebaseUser? = auth.currentUser

    fun currentProfile(): SyncUserProfile? = auth.currentUser?.toProfile()

    fun authStateFlow(): Flow<SyncUserProfile?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toProfile())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toProfile())
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In is required for Cloud Sync.")

    private fun userCollection(uid: String, name: String): CollectionReference =
        db.collection("users").document(uid).collection(name)

    private fun blockedAppDocId(packageName: String): String {
        val sanitized = packageName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(80).ifEmpty { "pkg" }
        val suffix = packageName.hashCode().toUInt().toString(16)
        return "app_${sanitized}_$suffix"
    }

    private suspend fun commitChunked(ops: List<BatchOp>) {
        if (ops.isEmpty()) return
        for (chunk in ops.chunked(BATCH_LIMIT)) {
            val batch = db.batch()
            for (op in chunk) {
                when (op) {
                    is BatchOp.Set -> batch.set(op.ref, op.data)
                    is BatchOp.Delete -> batch.delete(op.ref)
                }
            }
            batch.commit().await()
        }
    }

    suspend fun attemptSilentSignIn(context: Context): FirebaseUser? {
        auth.currentUser?.let { return it }
        val activity = context.findActivity() ?: return null
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull() ?: return null
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        return try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                auth.currentUser
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchInteractiveGoogleIdToken(context: Context): Result<String> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Unable to launch Google Sign-In without Activity context"))
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return Result.failure(IllegalStateException("Google Sign-In configuration missing."))
        }
        val credentialManager = CredentialManager.create(context)
        val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                Result.success(GoogleIdTokenCredential.createFrom(cred.data).idToken)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type"))
            }
        } catch (e: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Sign-in was cancelled."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun interactiveSignIn(context: Context): Result<FirebaseUser> {
        val tokenRes = fetchInteractiveGoogleIdToken(context)
        val token = tokenRes.getOrElse { return Result.failure(it) }
        return try {
            auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Signed-in user unavailable"))
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            val cm = CredentialManager.create(context)
            runCatching { cm.clearCredentialState(ClearCredentialStateRequest()) }
                .onFailure { Log.w("Auth", "Failed to clear credential state") }
            auth.signOut()
        }
    }

    suspend fun backupLocalDataToCloud(
        localDb: FocusDatabase,
        settings: UserSettings,
        personalHubJson: String? = null
    ): Result<CloudSyncSummary> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val tasks = localDb.taskDao().getAllTasksOnce().filter { it.title.isNotBlank() }
            val subtasks = localDb.taskDao().getAllSubtasksOnce().filter { it.title.isNotBlank() }
            val logs = localDb.dailyLogAndScheduleDao().getAllDailyLogsOnce().filter { it.dateKey.length == 10 }
            val blocks = localDb.dailyLogAndScheduleDao().getScheduleBlocksOnce().filter { it.title.isNotBlank() }
            val sessions = localDb.focusSessionDao().getAllSessionsOnce().take(MAX_SYNCED_SESSIONS)
            val blockedApps = localDb.blockedAppDao().getAllBlockedAppsOnce().filter { it.packageName.isNotBlank() }

            val tasksCol = userCollection(uid, "tasks")
            val subtasksCol = userCollection(uid, "subtasks")
            val logsCol = userCollection(uid, "daily_logs")
            val blocksCol = userCollection(uid, "schedule_blocks")
            val sessionsCol = userCollection(uid, "focus_sessions")
            val appsCol = userCollection(uid, "blocked_apps")
            val settingsRef = userCollection(uid, "settings").document("preferences")
            val hubRef = userCollection(uid, "personal_hub").document("snapshot")

            val existingTasks = tasksCol.get().await().documents.associate { it.id to it.getTimestamp("createdAt") }
            val existingSubtasks = subtasksCol.get().await().documents.associate { it.id to it.getTimestamp("createdAt") }
            val existingLogs = logsCol.get().await().documents.associate { it.id to it.getTimestamp("createdAt") }
            val existingBlocks = blocksCol.get().await().documents.associate { it.id to it.getTimestamp("createdAt") }
            val existingSessions = sessionsCol.get().await().documents.associate { it.id to it.getTimestamp("createdAt") }
            val existingApps = appsCol.get().await().documents.associate { it.id to it.getTimestamp("createdAt") }
            val existingSettingsCreated = settingsRef.get().await().getTimestamp("createdAt")
            val existingHubCreated = if (!personalHubJson.isNullOrBlank()) {
                runCatching { hubRef.get().await().getTimestamp("createdAt") }.getOrNull()
            } else null

            val ops = mutableListOf<BatchOp>()

            // Tasks (full metadata + stale deletion)
            val currentTaskDocIds = HashSet<String>()
            tasks.forEach { task ->
                val docId = "task_${task.id}"
                currentTaskDocIds += docId
                val validCategory = enumNameOrDefault<TaskCategory>(task.category, TaskCategory.OFFICE_WORK)
                val validPriority = enumNameOrDefault<TaskPriority>(task.priority, TaskPriority.HIGH)
                val validStatus = enumNameOrDefault<TaskStatus>(task.status, TaskStatus.PENDING)
                val validRecurrence = enumNameOrDefault<RecurrenceType>(task.recurrence, RecurrenceType.NONE)
                val payload = linkedMapOf<String, Any>(
                    "userId" to uid,
                    "localId" to task.id,
                    "title" to task.title.trim().take(160),
                    "description" to task.description.trim().take(2000),
                    "category" to validCategory,
                    "priority" to validPriority,
                    "status" to validStatus,
                    "mandatory" to task.isMandatory,
                    "deadlineMillis" to task.deadlineMillis.coerceAtLeast(0L),
                    "estimatedMinutes" to task.estimatedMinutes.coerceIn(1, 600),
                    "recurrence" to validRecurrence,
                    "requirePhotoProof" to task.requirePhotoProof,
                    "requireScreenshotProof" to task.requireScreenshotProof,
                    "requireWrittenReport" to task.requireWrittenReport,
                    "requireFocusSession" to task.requireFocusSession,
                    "requireManualConfirm" to task.requireManualConfirm,
                    "reminderIntervalMinutes" to task.reminderIntervalMinutes.coerceIn(5, 1440),
                    "createdAtMillis" to task.createdAtMillis.coerceAtLeast(0L),
                    "updatedAtMillis" to task.updatedAtMillis.coerceAtLeast(0L),
                    "createdAt" to (existingTasks[docId] ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                task.startTimeMillis?.coerceAtLeast(0L)?.let { payload["startTimeMillis"] = it }
                task.completedAtMillis?.coerceAtLeast(0L)?.let { payload["completedAtMillis"] = it }
                ops += BatchOp.Set(tasksCol.document(docId), payload)
            }
            existingTasks.keys.filterNot { it in currentTaskDocIds }.forEach { staleId ->
                ops += BatchOp.Delete(tasksCol.document(staleId))
            }

            // Subtasks (+ stale deletion)
            val currentSubIds = HashSet<String>()
            subtasks.forEach { sub ->
                val docId = "sub_${sub.id}"
                currentSubIds += docId
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "localId" to sub.id,
                    "taskId" to sub.taskId,
                    "title" to sub.title.trim().take(200),
                    "isDone" to sub.isDone,
                    "sortOrder" to sub.sortOrder.coerceIn(0, 10000),
                    "createdAt" to (existingSubtasks[docId] ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ops += BatchOp.Set(subtasksCol.document(docId), payload)
            }
            existingSubtasks.keys.filterNot { it in currentSubIds }.forEach { staleId ->
                ops += BatchOp.Delete(subtasksCol.document(staleId))
            }

            // Daily logs
            logs.forEach { log ->
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "dateKey" to log.dateKey,
                    "completedToday" to log.completedToday.take(2000),
                    "failedToComplete" to log.failedToComplete.take(2000),
                    "socialMediaWastedMinutes" to log.socialMediaWastedMinutes.coerceIn(0, 1440),
                    "focusedWorkMinutes" to log.focusedWorkMinutes.coerceIn(0, 1440),
                    "improveTomorrow" to log.improveTomorrow.take(2000),
                    "focusScoreSnapshot" to log.focusScoreSnapshot.coerceIn(0, 100),
                    "createdAt" to (existingLogs[log.dateKey] ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ops += BatchOp.Set(logsCol.document(log.dateKey), payload)
            }

            // Schedule blocks (+ stale deletion)
            val currentBlockIds = HashSet<String>()
            blocks.forEach { block ->
                val docId = "block_${block.id}"
                currentBlockIds += docId
                val safeBlockType = block.blockType.takeIf { it in VALID_BLOCK_TYPES } ?: "WORK"
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "localId" to block.id,
                    "startHour" to block.startHour.coerceIn(0, 23),
                    "startMinute" to block.startMinute.coerceIn(0, 59),
                    "endHour" to block.endHour.coerceIn(0, 23),
                    "endMinute" to block.endMinute.coerceIn(0, 59),
                    "title" to block.title.trim().take(160),
                    "description" to block.description.trim().take(500),
                    "blockType" to safeBlockType,
                    "isCommitted" to block.isCommitted,
                    "sortOrder" to block.sortOrder.coerceIn(0, 1000),
                    "alarmEnabled" to block.alarmEnabled,
                    "completedDateKey" to block.completedDateKey.take(10),
                    "specificDateKey" to block.specificDateKey.take(10),
                    "daysOfWeekMask" to block.daysOfWeekMask.coerceIn(0, 127),
                    "voiceEnabled" to block.voiceEnabled,
                    "createdAt" to (existingBlocks[docId] ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ops += BatchOp.Set(blocksCol.document(docId), payload)
            }
            existingBlocks.keys.filterNot { it in currentBlockIds }.forEach { staleId ->
                ops += BatchOp.Delete(blocksCol.document(staleId))
            }

            // Focus sessions (recent 200)
            sessions.forEach { s ->
                val docId = "session_${s.id}"
                val payload = linkedMapOf<String, Any>(
                    "userId" to uid,
                    "localId" to s.id,
                    "taskTitle" to s.taskTitle.trim().take(160).ifEmpty { "Deep Work Session" },
                    "plannedMinutes" to s.plannedMinutes.coerceIn(1, 480),
                    "actualFocusedSeconds" to s.actualFocusedSeconds.coerceIn(0L, 86400L),
                    "breakMinutes" to s.breakMinutes.coerceIn(0, 60),
                    "startedAtMillis" to s.startedAtMillis.coerceAtLeast(0L),
                    "completed" to s.completed,
                    "interrupted" to s.interrupted,
                    "rewardGranted" to s.rewardGranted,
                    "createdAt" to (existingSessions[docId] ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                s.taskId?.coerceAtLeast(0L)?.let { payload["taskId"] = it }
                s.endedAtMillis?.coerceAtLeast(0L)?.let { payload["endedAtMillis"] = it }
                s.interruptionReason?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    payload["interruptionReason"] = it.take(300)
                }
                ops += BatchOp.Set(sessionsCol.document(docId), payload)
            }

            // Blocked apps (sanitized doc IDs)
            blockedApps.forEach { app ->
                val docId = blockedAppDocId(app.packageName)
                val payload = linkedMapOf<String, Any>(
                    "userId" to uid,
                    "packageName" to app.packageName.take(200),
                    "appLabel" to app.appLabel.trim().take(120).ifEmpty { app.packageName.take(120) },
                    "categoryLabel" to app.categoryLabel.trim().take(60),
                    "isBlocked" to app.isBlocked,
                    "qualifiesForRewardUnlock" to app.qualifiesForRewardUnlock,
                    "dailyLimitMinutes" to app.dailyLimitMinutes.coerceIn(0, 1440),
                    "blockCount" to app.blockCount.coerceAtLeast(0),
                    "createdAt" to (existingApps[docId] ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                app.lastBlockedAtMillis?.coerceAtLeast(0L)?.let { payload["lastBlockedAtMillis"] = it }
                ops += BatchOp.Set(appsCol.document(docId), payload)
            }

            // Settings snapshot
            val settingsPayload = mapOf<String, Any>(
                "userId" to uid,
                "disciplineMode" to settings.disciplineMode.name,
                "uiLanguage" to settings.uiLanguage.name,
                "appThemeStyle" to settings.appThemeStyle.name,
                "coachLanguage" to settings.coachLanguage.name,
                "ttsLanguage" to settings.ttsLanguage.name,
                "blockingLevel" to settings.blockingLevel.name,
                "proofSystemMode" to settings.proofSystemMode.name,
                "ttsEnabled" to settings.ttsEnabled,
                "ttsSpeechRate" to settings.ttsSpeechRate.toDouble().coerceIn(0.5, 2.0),
                "ttsVolume" to settings.ttsVolume.toDouble().coerceIn(0.0, 1.0),
                "ttsGenderPreference" to settings.ttsGenderPreference.name,
                "quietHoursEnabled" to settings.quietHoursEnabled,
                "quietHoursStartHour" to settings.quietHoursStartHour.coerceIn(0, 23),
                "quietHoursEndHour" to settings.quietHoursEndHour.coerceIn(0, 23),
                "repeatReminderIntervalMinutes" to settings.repeatReminderIntervalMinutes.coerceIn(5, 240),
                "dailyFocusGoalMinutes" to settings.dailyFocusGoalMinutes.coerceIn(15, 1440),
                "blockingScheduleEnabled" to settings.blockingScheduleEnabled,
                "blockingStartHour" to settings.blockingStartHour.coerceIn(0, 23),
                "blockingEndHour" to settings.blockingEndHour.coerceIn(0, 23),
                "allowEssentialCommunicationApps" to settings.allowEssentialCommunicationApps,
                "autoMorningBriefingEnabled" to settings.autoMorningBriefingEnabled,
                "autoSpeakCoachReplies" to settings.autoSpeakCoachReplies,
                "offlineCoachOnly" to settings.offlineCoachOnly,
                "dailySocialLimitMinutes" to settings.dailySocialLimitMinutes.coerceIn(0, 1440),
                "ironcladAntiTamperSettings" to settings.ironcladAntiTamperSettings,
                "ironcladUntilMandatoryDone" to settings.ironcladUntilMandatoryDone,
                "googleDriveAutoBackup" to settings.googleDriveAutoBackup,
                "createdAt" to (existingSettingsCreated ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ops += BatchOp.Set(settingsRef, settingsPayload)

            var hubSynced = false
            if (!personalHubJson.isNullOrBlank() && personalHubJson.length in 2..MAX_HUB_JSON_CHARS) {
                val hubPayload = mapOf<String, Any>(
                    "userId" to uid,
                    "hubJson" to personalHubJson,
                    "updatedAtMillis" to System.currentTimeMillis(),
                    "createdAt" to (existingHubCreated ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ops += BatchOp.Set(hubRef, hubPayload)
                hubSynced = true
            }

            commitChunked(ops)

            Result.success(
                CloudSyncSummary(
                    tasks = tasks.size,
                    subtasks = subtasks.size,
                    dailyLogs = logs.size,
                    scheduleBlocks = blocks.size,
                    focusSessions = sessions.size,
                    blockedApps = blockedApps.size,
                    settingsSynced = true,
                    personalHubSynced = hubSynced
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/tasks")
            Result.failure(e)
        }
    }

    suspend fun restoreAllFromCloud(
        localDb: FocusDatabase,
        settingsStore: UserSettingsStore,
        personalHubStore: PersonalHubStore? = null
    ): Result<CloudSyncSummary> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val taskDocs = userCollection(uid, "tasks").get().await()
                .toObjects(SyncedTaskDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val subtaskDocs = userCollection(uid, "subtasks").get().await()
                .toObjects(SyncedSubtaskDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val logDocs = userCollection(uid, "daily_logs").get().await()
                .toObjects(SyncedDailyLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val blockDocs = userCollection(uid, "schedule_blocks").get().await()
                .toObjects(SyncedScheduleBlockDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val sessionDocs = userCollection(uid, "focus_sessions").get().await()
                .toObjects(SyncedFocusSessionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val appDocs = userCollection(uid, "blocked_apps").get().await()
                .toObjects(SyncedBlockedAppDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val settingsSnap = userCollection(uid, "settings").document("preferences").get().await()
            val settingsDoc = if (settingsSnap.exists()) {
                settingsSnap.toObject(SyncedSettingsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null

            // Restore tasks preserving exact localId to avoid duplicates
            var restoredTasks = 0
            val existingTaskIds = localDb.taskDao().getAllTasksOnce().mapTo(HashSet()) { it.id }
            taskDocs.forEach { doc ->
                if (doc.title.isBlank() || doc.localId <= 0L) return@forEach
                val now = System.currentTimeMillis()
                val entity = TaskEntity(
                    id = doc.localId,
                    title = doc.title.take(160),
                    description = doc.description.take(2000),
                    category = enumNameOrDefault<TaskCategory>(doc.category, TaskCategory.OFFICE_WORK),
                    priority = enumNameOrDefault<TaskPriority>(doc.priority, TaskPriority.HIGH),
                    status = enumNameOrDefault<TaskStatus>(doc.status, TaskStatus.PENDING),
                    startTimeMillis = doc.startTimeMillis,
                    deadlineMillis = doc.deadlineMillis,
                    estimatedMinutes = doc.estimatedMinutes.coerceIn(1, 600),
                    recurrence = enumNameOrDefault<RecurrenceType>(doc.recurrence, RecurrenceType.NONE),
                    isMandatory = doc.mandatory,
                    requirePhotoProof = doc.requirePhotoProof,
                    requireScreenshotProof = doc.requireScreenshotProof,
                    requireWrittenReport = doc.requireWrittenReport,
                    requireFocusSession = doc.requireFocusSession,
                    requireManualConfirm = doc.requireManualConfirm,
                    reminderIntervalMinutes = doc.reminderIntervalMinutes.coerceIn(5, 1440),
                    createdAtMillis = if (doc.createdAtMillis > 0L) doc.createdAtMillis else now,
                    updatedAtMillis = if (doc.updatedAtMillis > 0L) doc.updatedAtMillis else now,
                    completedAtMillis = doc.completedAtMillis
                )
                if (doc.localId in existingTaskIds) {
                    localDb.taskDao().updateTask(entity)
                } else {
                    localDb.taskDao().insertTask(entity)
                    existingTaskIds += doc.localId
                }
                restoredTasks++
            }

            // Restore subtasks only if parent task exists
            var restoredSubtasks = 0
            val validSubtasks = subtaskDocs.filter {
                it.title.isNotBlank() && it.localId > 0L && it.taskId in existingTaskIds
            }.map { doc ->
                SubtaskEntity(
                    id = doc.localId,
                    taskId = doc.taskId,
                    title = doc.title.take(200),
                    isDone = doc.isDone,
                    sortOrder = doc.sortOrder.coerceAtLeast(0)
                )
            }
            if (validSubtasks.isNotEmpty()) {
                localDb.taskDao().insertSubtasks(validSubtasks)
                restoredSubtasks = validSubtasks.size
            }

            // Restore daily logs
            var restoredLogs = 0
            logDocs.forEach { doc ->
                if (doc.dateKey.length != 10) return@forEach
                localDb.dailyLogAndScheduleDao().upsertDailyLog(
                    DailyLogEntity(
                        dateKey = doc.dateKey,
                        completedToday = doc.completedToday.take(2000),
                        failedToComplete = doc.failedToComplete.take(2000),
                        socialMediaWastedMinutes = doc.socialMediaWastedMinutes.coerceIn(0, 1440),
                        focusedWorkMinutes = doc.focusedWorkMinutes.coerceIn(0, 1440),
                        improveTomorrow = doc.improveTomorrow.take(2000),
                        focusScoreSnapshot = doc.focusScoreSnapshot.coerceIn(0, 100)
                    )
                )
                restoredLogs++
            }

            // Restore schedule blocks preserving localId
            var restoredBlocks = 0
            blockDocs.forEach { doc ->
                if (doc.title.isBlank() || doc.localId <= 0L) return@forEach
                localDb.dailyLogAndScheduleDao().insertScheduleBlock(
                    ScheduleBlockEntity(
                        id = doc.localId,
                        startHour = doc.startHour.coerceIn(0, 23),
                        startMinute = doc.startMinute.coerceIn(0, 59),
                        endHour = doc.endHour.coerceIn(0, 23),
                        endMinute = doc.endMinute.coerceIn(0, 59),
                        title = doc.title.take(160),
                        description = doc.description.take(500),
                        blockType = doc.blockType.takeIf { it in VALID_BLOCK_TYPES } ?: "WORK",
                        isCommitted = doc.isCommitted,
                        sortOrder = doc.sortOrder.coerceAtLeast(0),
                        alarmEnabled = doc.alarmEnabled,
                        completedDateKey = doc.completedDateKey.take(10),
                        specificDateKey = doc.specificDateKey.take(10),
                        daysOfWeekMask = doc.daysOfWeekMask.coerceIn(0, 127),
                        voiceEnabled = doc.voiceEnabled
                    )
                )
                restoredBlocks++
            }

            // Restore focus sessions preserving localId
            var restoredSessions = 0
            sessionDocs.forEach { doc ->
                if (doc.localId <= 0L) return@forEach
                localDb.focusSessionDao().insertSession(
                    FocusSessionEntity(
                        id = doc.localId,
                        taskId = doc.taskId,
                        taskTitle = doc.taskTitle.take(160).ifEmpty { "Deep Work Session" },
                        plannedMinutes = doc.plannedMinutes.coerceIn(1, 480),
                        actualFocusedSeconds = doc.actualFocusedSeconds.coerceIn(0L, 86400L),
                        breakMinutes = doc.breakMinutes.coerceIn(0, 60),
                        startedAtMillis = doc.startedAtMillis.coerceAtLeast(0L),
                        endedAtMillis = doc.endedAtMillis,
                        completed = doc.completed,
                        interrupted = doc.interrupted,
                        interruptionReason = doc.interruptionReason?.take(300),
                        rewardGranted = doc.rewardGranted
                    )
                )
                restoredSessions++
            }

            // Restore blocked apps
            var restoredApps = 0
            appDocs.forEach { doc ->
                if (doc.packageName.isBlank()) return@forEach
                localDb.blockedAppDao().upsertBlockedApp(
                    BlockedAppEntity(
                        packageName = doc.packageName.take(200),
                        appLabel = doc.appLabel.take(120).ifEmpty { doc.packageName.take(120) },
                        categoryLabel = doc.categoryLabel.take(60),
                        isBlocked = doc.isBlocked,
                        qualifiesForRewardUnlock = doc.qualifiesForRewardUnlock,
                        dailyLimitMinutes = doc.dailyLimitMinutes.coerceIn(0, 1440),
                        blockCount = doc.blockCount.coerceAtLeast(0),
                        lastBlockedAtMillis = doc.lastBlockedAtMillis
                    )
                )
                restoredApps++
            }

            // Restore settings safely
            if (settingsDoc != null) {
                settingsStore.update { cur ->
                    cur.copy(
                        onboardingConfirmed = true,
                        cloudSyncEnabled = true,
                        lastSyncedOwnerUid = uid,
                        disciplineMode = enumValueOrDefault(settingsDoc.disciplineMode, cur.disciplineMode),
                        uiLanguage = enumValueOrDefault(settingsDoc.uiLanguage, cur.uiLanguage),
                        appThemeStyle = enumValueOrDefault(settingsDoc.appThemeStyle, cur.appThemeStyle),
                        coachLanguage = enumValueOrDefault(settingsDoc.coachLanguage, cur.coachLanguage),
                        ttsLanguage = enumValueOrDefault(settingsDoc.ttsLanguage, cur.ttsLanguage),
                        blockingLevel = enumValueOrDefault(settingsDoc.blockingLevel, cur.blockingLevel),
                        proofSystemMode = enumValueOrDefault(settingsDoc.proofSystemMode, cur.proofSystemMode),
                        ttsEnabled = settingsDoc.ttsEnabled,
                        ttsSpeechRate = settingsDoc.ttsSpeechRate.toFloat().coerceIn(0.6f, 1.6f),
                        ttsVolume = settingsDoc.ttsVolume.toFloat().coerceIn(0.1f, 1.0f),
                        ttsGenderPreference = enumValueOrDefault(settingsDoc.ttsGenderPreference, cur.ttsGenderPreference),
                        quietHoursEnabled = settingsDoc.quietHoursEnabled,
                        quietHoursStartHour = settingsDoc.quietHoursStartHour.coerceIn(0, 23),
                        quietHoursEndHour = settingsDoc.quietHoursEndHour.coerceIn(0, 23),
                        repeatReminderIntervalMinutes = settingsDoc.repeatReminderIntervalMinutes.coerceIn(5, 240),
                        dailyFocusGoalMinutes = settingsDoc.dailyFocusGoalMinutes.coerceIn(30, 720),
                        blockingScheduleEnabled = settingsDoc.blockingScheduleEnabled,
                        blockingStartHour = settingsDoc.blockingStartHour.coerceIn(0, 23),
                        blockingEndHour = settingsDoc.blockingEndHour.coerceIn(0, 23),
                        allowEssentialCommunicationApps = settingsDoc.allowEssentialCommunicationApps,
                        autoMorningBriefingEnabled = settingsDoc.autoMorningBriefingEnabled,
                        autoSpeakCoachReplies = settingsDoc.autoSpeakCoachReplies,
                        offlineCoachOnly = settingsDoc.offlineCoachOnly,
                        dailySocialLimitMinutes = settingsDoc.dailySocialLimitMinutes.coerceIn(0, 1440),
                        ironcladAntiTamperSettings = settingsDoc.ironcladAntiTamperSettings,
                        ironcladUntilMandatoryDone = settingsDoc.ironcladUntilMandatoryDone,
                        googleDriveAutoBackup = settingsDoc.googleDriveAutoBackup
                    )
                }
            } else {
                settingsStore.update { it.copy(lastSyncedOwnerUid = uid) }
            }

            var hubRestored = false
            if (personalHubStore != null) {
                val hubSnap = runCatching {
                    userCollection(uid, "personal_hub").document("snapshot").get().await()
                }.getOrNull()
                val remoteHubJson = hubSnap?.getString("hubJson")
                if (!remoteHubJson.isNullOrBlank()) {
                    hubRestored = personalHubStore.importJson(remoteHubJson)
                }
            }

            Result.success(
                CloudSyncSummary(
                    tasks = restoredTasks,
                    subtasks = restoredSubtasks,
                    dailyLogs = restoredLogs,
                    scheduleBlocks = restoredBlocks,
                    focusSessions = restoredSessions,
                    blockedApps = restoredApps,
                    settingsSynced = settingsDoc != null,
                    personalHubSynced = hubRestored
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun backupDailyLogToCloud(log: DailyLogEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/daily_logs/${log.dateKey}"
        return try {
            val docRef = userCollection(uid, "daily_logs").document(log.dateKey)
            val existing = docRef.get().await()
            val existingCreatedAt = existing.getTimestamp("createdAt")
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "dateKey" to log.dateKey,
                "completedToday" to log.completedToday.take(2000),
                "failedToComplete" to log.failedToComplete.take(2000),
                "socialMediaWastedMinutes" to log.socialMediaWastedMinutes.coerceIn(0, 1440),
                "focusedWorkMinutes" to log.focusedWorkMinutes.coerceIn(0, 1440),
                "improveTomorrow" to log.improveTomorrow.take(2000),
                "focusScoreSnapshot" to log.focusScoreSnapshot.coerceIn(0, 100),
                "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reauthenticateAndDeleteAccount(context: Context): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("No signed-in account found."))
        val uid = user.uid
        return try {
            val collections = listOf(
                "tasks", "subtasks", "daily_logs", "schedule_blocks",
                "focus_sessions", "blocked_apps", "settings", "personal_hub"
            )
            val deleteOps = mutableListOf<BatchOp>()
            for (name in collections) {
                val snap = userCollection(uid, name).get().await()
                snap.documents.forEach { doc ->
                    deleteOps += BatchOp.Delete(doc.reference)
                }
            }
            commitChunked(deleteOps)

            try {
                user.delete().await()
            } catch (_: FirebaseAuthRecentLoginRequiredException) {
                val token = fetchInteractiveGoogleIdToken(context).getOrElse {
                    return Result.failure(
                        IllegalStateException("Cloud data cleared. Please sign in again to confirm deleting your account.")
                    )
                }
                user.reauthenticate(GoogleAuthProvider.getCredential(token, null)).await()
                user.delete().await()
            }

            signOut(context)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun syncPersonalHubToCloud(hubJson: String, updatedAtMillis: Long = System.currentTimeMillis()): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (hubJson.length !in 2..MAX_HUB_JSON_CHARS) {
            return Result.failure(IllegalArgumentException("Personal hub data exceeds 400 KB sync limit."))
        }
        val path = "users/$uid/personal_hub/snapshot"
        return try {
            val docRef = userCollection(uid, "personal_hub").document("snapshot")
            val existingCreated = runCatching { docRef.get().await().getTimestamp("createdAt") }.getOrNull()
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "hubJson" to hubJson,
                "updatedAtMillis" to updatedAtMillis.coerceAtLeast(0L),
                "createdAt" to (existingCreated ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePersonalHubFromCloud(): Flow<Pair<String, Long>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            close()
            return@callbackFlow
        }
        val reg = userCollection(uid, "personal_hub").document("snapshot")
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
                val json = snap.getString("hubJson") ?: return@addSnapshotListener
                val updatedAt = snap.getLong("updatedAtMillis") ?: 0L
                if (json.length in 2..MAX_HUB_JSON_CHARS) {
                    trySend(json to updatedAt)
                }
            }
        awaitClose { reg.remove() }
    }

    companion object {
        private const val BATCH_LIMIT = 400
        private const val MAX_SYNCED_SESSIONS = 200
        private const val MAX_HUB_JSON_CHARS = 390_000
        private val VALID_BLOCK_TYPES = setOf(
            "ROUTINE", "WORK", "FAMILY", "PLANNING", "GROWTH", "REVIEW", "REST", "LEARNING", "HEALTH"
        )
    }
}

private inline fun <reified T : Enum<T>> enumNameOrDefault(raw: String?, default: T): String =
    enumValueOrDefault(raw, default).name

private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name == raw } ?: default
}
