package com.example.sync

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import android.util.Log
import com.example.R
import com.example.viewmodel.MainUiState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class LinkedDeviceSummary(
    val sessionId: String,
    val formattedCode: String,
    val deviceLabel: String,
    val createdAtMillis: Long,
    val lastActiveMillis: Long,
    val isConnected: Boolean
)

data class ActiveLinkQrSession(
    val sessionId: String,
    val formattedCode: String,
    val linkUrl: String,
    val qrBitmap: Bitmap
)

private data class StoredLinkedDevice(
    val sessionId: String,
    val normalizedCode: String,
    val formattedCode: String,
    val saltB64: String,
    val ownerUid: String,
    val createdAtMillis: Long,
    val deviceLabel: String = "Waiting for PC browser..."
)

object WebPairManager {
    private const val TAG = "WebPairManager"
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val CODE_LENGTH = 10
    private const val PBKDF2_ITERATIONS = 100_000
    private const val COLLECTION_LINKED = "linked_devices"
    private const val COLLECTION_COMMANDS = "commands"
    private const val PREFS_NAME = "fm_linked_devices_prefs"
    private const val PREFS_KEY_LIST = "devices_json"
    private const val DASHBOARD_BASE_URL = "https://focusmaster-app.vercel.app/dashboard.html"

    private val random = SecureRandom()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val listenersLock = Any()
    private val sessionDocListeners = mutableMapOf<String, ListenerRegistration>()
    private val commandListeners = mutableMapOf<String, ListenerRegistration>()
    private val cachedKeys = mutableMapOf<String, SecretKeySpec>()
    private val seqCounters = mutableMapOf<String, Long>()
    private val processedCmdIds = mutableSetOf<String>()

    private val _linkedDevices = MutableStateFlow<List<LinkedDeviceSummary>>(emptyList())
    val linkedDevicesFlow: StateFlow<List<LinkedDeviceSummary>> = _linkedDevices.asStateFlow()

    @Volatile
    private var lastCommandCallback: ((String, JSONObject) -> Unit)? = null

    @Volatile
    private var lastPushedStateHash: Int = 0

    @Volatile
    private var appContextRef: Context? = null

    private fun firestore(context: Context): FirebaseFirestore =
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )

    private fun generateNormalizedCode(): String = buildString(CODE_LENGTH) {
        repeat(CODE_LENGTH) {
            append(ALPHABET[random.nextInt(ALPHABET.length)])
        }
    }

    private fun formatCode(raw: String): String {
        val clean = raw.uppercase().filter { it.isLetterOrDigit() }
        return if (clean.length == 10) {
            "${clean.substring(0, 4)}-${clean.substring(4, 8)}-${clean.substring(8, 10)}"
        } else clean
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun deriveAesKey(sessionId: String, normalizedCode: String, salt: ByteArray): SecretKeySpec {
        synchronized(listenersLock) {
            cachedKeys[sessionId]?.let { return it }
        }
        val spec = PBEKeySpec(
            normalizedCode.toCharArray(),
            salt,
            PBKDF2_ITERATIONS,
            256
        )
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        return SecretKeySpec(bytes, "AES").also { key ->
            synchronized(listenersLock) {
                cachedKeys[sessionId] = key
            }
        }
    }

    private fun encryptWithKey(plainText: String, key: SecretKeySpec): Pair<String, String> {
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP) to
            Base64.encodeToString(iv, Base64.NO_WRAP)
    }

    private fun decryptWithKey(cipherB64: String, ivB64: String, key: SecretKeySpec): String {
        val cipherBytes = Base64.decode(cipherB64, Base64.NO_WRAP)
        val ivBytes = Base64.decode(ivB64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, ivBytes))
        val plain = cipher.doFinal(cipherBytes)
        return String(plain, Charsets.UTF_8)
    }

    private fun loadStoredDevices(context: Context): MutableList<StoredLinkedDevice> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(PREFS_KEY_LIST, null) ?: return mutableListOf()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        StoredLinkedDevice(
                            sessionId = o.getString("sessionId"),
                            normalizedCode = o.getString("normalizedCode"),
                            formattedCode = o.getString("formattedCode"),
                            saltB64 = o.getString("saltB64"),
                            ownerUid = o.getString("ownerUid"),
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            deviceLabel = o.optString("deviceLabel", "Waiting for PC browser...")
                        )
                    )
                }
            }.toMutableList()
        }.getOrElse { mutableListOf() }
    }

    private fun saveStoredDevices(context: Context, devices: List<StoredLinkedDevice>) {
        val arr = JSONArray()
        devices.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("sessionId", d.sessionId)
                    put("normalizedCode", d.normalizedCode)
                    put("formattedCode", d.formattedCode)
                    put("saltB64", d.saltB64)
                    put("ownerUid", d.ownerUid)
                    put("createdAtMillis", d.createdAtMillis)
                    put("deviceLabel", d.deviceLabel)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREFS_KEY_LIST, arr.toString())
            .apply()
    }

    fun hasActiveDevices(context: Context): Boolean {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return false
        return loadStoredDevices(context).any { it.ownerUid == uid }
    }

    fun getLatestSession(context: Context): ActiveLinkQrSession? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return null
        val latest = loadStoredDevices(context).firstOrNull { it.ownerUid == uid } ?: return null
        val linkUrl = "$DASHBOARD_BASE_URL#link=${latest.formattedCode}"
        val qrBitmap = generateQrBitmap(linkUrl)
        return ActiveLinkQrSession(
            sessionId = latest.sessionId,
            formattedCode = latest.formattedCode,
            linkUrl = linkUrl,
            qrBitmap = qrBitmap
        )
    }

    private fun buildFullStateJson(
        state: MainUiState,
        displayName: String,
        seq: Long
    ): String {
        val s = state.settings
        val root = JSONObject()
        root.put("seq", seq)
        root.put("displayName", displayName.ifBlank { "Focus User" })
        root.put("focusScore", state.focusScore.totalScore)
        root.put("streakDays", state.streakDays)
        root.put("todayFocusMinutes", state.todayFocusMinutes)
        root.put("todaySocialMinutes", state.todaySocialMinutes)
        root.put("availableEntertainmentMinutes", state.availableEntertainmentMinutes)
        root.put("isMonitorRunning", state.isMonitorRunning)
        root.put("pushedAtMillis", System.currentTimeMillis())

        // Settings
        root.put(
            "settings",
            JSONObject().apply {
                put("appThemeStyle", s.appThemeStyle.name)
                put("uiLanguage", s.uiLanguage.name)
                put("disciplineMode", s.disciplineMode.name)
                put("dailyFocusGoalMinutes", s.dailyFocusGoalMinutes)
                put("dailySocialLimitMinutes", s.dailySocialLimitMinutes)
                put("blockingScheduleEnabled", s.blockingScheduleEnabled)
                put("blockingStartHour", s.blockingStartHour)
                put("blockingEndHour", s.blockingEndHour)
                put("quietHoursEnabled", s.quietHoursEnabled)
                put("quietHoursStartHour", s.quietHoursStartHour)
                put("quietHoursEndHour", s.quietHoursEndHour)
                put("ttsEnabled", s.ttsEnabled)
                put("autoStartGuardOnFocus", s.autoStartGuardOnFocus)
                put("keepScreenOnDuringFocus", s.keepScreenOnDuringFocus)
                put("allowEssentialCommunicationApps", s.allowEssentialCommunicationApps)
                put("preferredUserName", s.preferredUserName)
            }
        )

        // Live Timer
        val t = state.timer
        root.put(
            "timer",
            JSONObject().apply {
                put("sessionId", t.sessionId ?: JSONObject.NULL)
                put("taskId", t.taskId ?: JSONObject.NULL)
                put("taskTitle", t.taskTitle)
                put("plannedMinutes", t.plannedMinutes)
                put("remainingSeconds", t.remainingSeconds)
                put("actualFocusedSeconds", t.actualFocusedSeconds)
                put("isRunning", t.isRunning)
                put("isPaused", t.isPaused)
                put("isBreakPhase", t.isBreakPhase)
                put("breakRemainingSeconds", t.breakRemainingSeconds)
            }
        )

        // Tasks (full editable fields)
        val tasksArr = JSONArray()
        state.tasks.take(100).forEach { task ->
            val subs = JSONArray()
            state.subtasksByTask[task.id].orEmpty().take(30).forEach { sub ->
                subs.put(
                    JSONObject().apply {
                        put("id", sub.id)
                        put("title", sub.title.take(120))
                        put("isDone", sub.isDone)
                    }
                )
            }
            tasksArr.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title.take(160))
                    put("description", task.description.take(400))
                    put("category", task.category)
                    put("priority", task.priority)
                    put("status", task.status)
                    put("mandatory", task.isMandatory)
                    put("recurrence", task.recurrence)
                    put("estimatedMinutes", task.estimatedMinutes)
                    put("deadlineMillis", task.deadlineMillis)
                    put("requirePhotoProof", task.requirePhotoProof)
                    put("requireScreenshotProof", task.requireScreenshotProof)
                    put("requireWrittenReport", task.requireWrittenReport)
                    put("requireFocusSession", task.requireFocusSession)
                    put("requireManualConfirm", task.requireManualConfirm)
                    put("reminderIntervalMinutes", task.reminderIntervalMinutes)
                    put("updatedAtMillis", task.updatedAtMillis)
                    put("subtasks", subs)
                }
            )
        }
        root.put("tasks", tasksArr)

        // Routines (full editable fields)
        val routinesArr = JSONArray()
        state.scheduleBlocks.take(60).forEach { b ->
            routinesArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title.take(120))
                    put("description", b.description.take(250))
                    put("startHour", b.startHour)
                    put("startMinute", b.startMinute)
                    put("endHour", b.endHour)
                    put("endMinute", b.endMinute)
                    put("blockType", b.blockType)
                    put("alarmEnabled", b.alarmEnabled)
                    put("voiceEnabled", b.voiceEnabled)
                    put("daysOfWeekMask", b.daysOfWeekMask)
                    put("completedDateKey", b.completedDateKey)
                    put("specificDateKey", b.specificDateKey)
                }
            )
        }
        root.put("routines", routinesArr)

        // Daily Logs
        val logsArr = JSONArray()
        state.dailyLogs.sortedByDescending { it.dateKey }.take(21).forEach { l ->
            logsArr.put(
                JSONObject().apply {
                    put("dateKey", l.dateKey)
                    put("focusScoreSnapshot", l.focusScoreSnapshot)
                    put("focusedWorkMinutes", l.focusedWorkMinutes)
                    put("socialMediaWastedMinutes", l.socialMediaWastedMinutes)
                    put("completedToday", l.completedToday.take(400))
                    put("failedToComplete", l.failedToComplete.take(300))
                    put("improveTomorrow", l.improveTomorrow.take(300))
                }
            )
        }
        root.put("logs", logsArr)

        // Focus Sessions
        val sessArr = JSONArray()
        state.sessions.sortedByDescending { it.startedAtMillis }.take(25).forEach { sess ->
            sessArr.put(
                JSONObject().apply {
                    put("id", sess.id)
                    put("taskTitle", sess.taskTitle.take(120))
                    put("plannedMinutes", sess.plannedMinutes)
                    put("actualFocusedSeconds", sess.actualFocusedSeconds)
                    put("startedAtMillis", sess.startedAtMillis)
                    put("completed", sess.completed)
                    put("interrupted", sess.interrupted)
                }
            )
        }
        root.put("sessions", sessArr)

        // Blocked Apps
        val blockedArr = JSONArray()
        state.blockedApps.take(60).forEach { a ->
            blockedArr.put(
                JSONObject().apply {
                    put("packageName", a.packageName)
                    put("appLabel", a.appLabel.take(100))
                    put("categoryLabel", a.categoryLabel.take(50))
                    put("isBlocked", a.isBlocked)
                    put("qualifiesForRewardUnlock", a.qualifiesForRewardUnlock)
                    put("dailyLimitMinutes", a.dailyLimitMinutes)
                    put("blockCount", a.blockCount)
                }
            )
        }
        root.put("blocked", blockedArr)
        return root.toString()
    }

    private fun generateQrBitmap(content: String, sizePx: Int = 560): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    suspend fun createLinkedDevice(
        context: Context,
        state: MainUiState,
        displayName: String
    ): Result<ActiveLinkQrSession> = withContext(Dispatchers.IO) {
        runCatching {
            val appCtx = context.applicationContext
            appContextRef = appCtx
            val user = FirebaseAuth.getInstance().currentUser
                ?: error("Please sign in with Google first to link your PC.")

            val normalizedCode = generateNormalizedCode()
            val formattedCode = formatCode(normalizedCode)
            val sessionId = sha256Hex("fm_link_$normalizedCode")
            val salt = ByteArray(16).also { random.nextBytes(it) }
            val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
            val aesKey = deriveAesKey(sessionId, normalizedCode, salt)
            val now = System.currentTimeMillis()

            val plainJson = buildFullStateJson(state, displayName, seq = 1L)
            val (cipherB64, ivB64) = encryptWithKey(plainJson, aesKey)
            require(cipherB64.length <= 390_000) { "Account snapshot too large to link." }

            val db = firestore(appCtx)
            db.collection(COLLECTION_LINKED).document(sessionId).set(
                mapOf(
                    "ownerUid" to user.uid,
                    "stateCipher" to cipherB64,
                    "stateIv" to ivB64,
                    "stateSalt" to saltB64,
                    "stateSeq" to 1L,
                    "revoked" to false,
                    "deviceLabel" to "Waiting for PC browser...",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenByWebMillis" to 0L
                )
            ).await()

            runCatching {
                db.collection("users").document(user.uid)
                    .collection(COLLECTION_LINKED).document(sessionId)
                    .set(
                        mapOf(
                            "sessionId" to sessionId,
                            "ownerUid" to user.uid,
                            "deviceLabel" to "Waiting for PC browser...",
                            "revoked" to false,
                            "createdAtMillis" to now,
                            "lastActiveMillis" to now,
                            "formattedCodeHint" to formattedCode.take(4) + "-••••"
                        )
                    ).await()
            }

            val stored = StoredLinkedDevice(
                sessionId = sessionId,
                normalizedCode = normalizedCode,
                formattedCode = formattedCode,
                saltB64 = saltB64,
                ownerUid = user.uid,
                createdAtMillis = now
            )
            val list = loadStoredDevices(appCtx).filterNot { it.sessionId == sessionId }.toMutableList()
            list.add(0, stored)
            saveStoredDevices(appCtx, list)
            synchronized(listenersLock) { seqCounters[sessionId] = 1L }

            lastCommandCallback?.let { cb -> attachListenersForDevice(appCtx, stored, cb) }
            emitSummaries(appCtx)

            val linkUrl = "$DASHBOARD_BASE_URL#link=$formattedCode"
            val qrBitmap = generateQrBitmap(linkUrl)

            ActiveLinkQrSession(
                sessionId = sessionId,
                formattedCode = formattedCode,
                linkUrl = linkUrl,
                qrBitmap = qrBitmap
            )
        }
    }

    fun startBridge(context: Context, onCommand: (String, JSONObject) -> Unit) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        lastCommandCallback = onCommand
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: run {
            stopBridge()
            return
        }
        val activeDevices = loadStoredDevices(appCtx).filter { it.ownerUid == uid }
        activeDevices.forEach { device ->
            attachListenersForDevice(appCtx, device, onCommand)
        }
        emitSummaries(appCtx)
    }

    fun stopBridge() {
        synchronized(listenersLock) {
            sessionDocListeners.values.forEach { it.remove() }
            sessionDocListeners.clear()
            commandListeners.values.forEach { it.remove() }
            commandListeners.clear()
        }
    }

    private fun detachDeviceListeners(sessionId: String) {
        synchronized(listenersLock) {
            sessionDocListeners.remove(sessionId)?.remove()
            commandListeners.remove(sessionId)?.remove()
            cachedKeys.remove(sessionId)
            seqCounters.remove(sessionId)
        }
    }

    private fun attachListenersForDevice(
        context: Context,
        device: StoredLinkedDevice,
        onCommand: (String, JSONObject) -> Unit
    ) {
        val db = firestore(context)
        val saltBytes = runCatching { Base64.decode(device.saltB64, Base64.NO_WRAP) }.getOrNull() ?: return
        val aesKey = deriveAesKey(device.sessionId, device.normalizedCode, saltBytes)

        synchronized(listenersLock) {
            if (sessionDocListeners.containsKey(device.sessionId)) return

            val docReg = db.collection(COLLECTION_LINKED).document(device.sessionId)
                .addSnapshotListener { snap, err ->
                    if (err != null) return@addSnapshotListener
                    if (snap == null || !snap.exists() || snap.getBoolean("revoked") == true) {
                        Log.i(TAG, "Linked session ${device.sessionId.take(8)} revoked/closed by web.")
                        removeLocalDeviceRecord(context, device.sessionId)
                        return@addSnapshotListener
                    }
                    val remoteLabel = snap.getString("deviceLabel").orEmpty()
                    val remoteSeen = snap.getLong("lastSeenByWebMillis") ?: 0L
                    if (remoteLabel.isNotBlank() && remoteLabel != device.deviceLabel) {
                        val updated = loadStoredDevices(context).map {
                            if (it.sessionId == device.sessionId) it.copy(deviceLabel = remoteLabel) else it
                        }
                        saveStoredDevices(context, updated)
                    }
                    updateSummaryItem(device.sessionId, remoteLabel.ifBlank { device.deviceLabel }, remoteSeen)
                }
            sessionDocListeners[device.sessionId] = docReg

            val cmdReg = db.collection(COLLECTION_LINKED).document(device.sessionId)
                .collection(COLLECTION_COMMANDS)
                .whereEqualTo("status", "PENDING")
                .addSnapshotListener { snap, err ->
                    if (err != null || snap == null) return@addSnapshotListener
                    for (docSnap in snap.documents) {
                        val cmdKey = "${device.sessionId}:${docSnap.id}"
                        val isNew = synchronized(listenersLock) { processedCmdIds.add(cmdKey) }
                        if (!isNew) continue

                        val cipherB64 = docSnap.getString("cmdCipher") ?: continue
                        val ivB64 = docSnap.getString("iv") ?: continue
                        scope.launch {
                            runCatching {
                                val plain = decryptWithKey(cipherB64, ivB64, aesKey)
                                val json = JSONObject(plain)
                                if (json.optString("type") == "LOGOUT") {
                                    revokeDevice(context, device.sessionId)
                                } else {
                                    onCommand(device.sessionId, json)
                                }
                            }.onFailure {
                                Log.w(TAG, "Failed decrypting PC command: ${it.message}")
                            }
                            runCatching {
                                docSnap.reference.delete().await()
                            }
                        }
                    }
                }
            commandListeners[device.sessionId] = cmdReg
        }
    }

    suspend fun pushStateToActiveDevices(
        context: Context,
        state: MainUiState,
        displayName: String,
        force: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@withContext
        val devices = loadStoredDevices(context).filter { it.ownerUid == uid }
        if (devices.isEmpty()) return@withContext

        val db = firestore(context)
        val probe = buildFullStateJson(state, displayName, seq = 0L)
        val hash = probe.substringBefore("\"pushedAtMillis\"").hashCode()
        if (!force && hash == lastPushedStateHash) return@withContext
        lastPushedStateHash = hash

        devices.forEach { device ->
            runCatching {
                val saltBytes = Base64.decode(device.saltB64, Base64.NO_WRAP)
                val key = deriveAesKey(device.sessionId, device.normalizedCode, saltBytes)
                val nextSeq = synchronized(listenersLock) {
                    val v = (seqCounters[device.sessionId] ?: 1L) + 1L
                    seqCounters[device.sessionId] = v
                    v
                }
                val json = buildFullStateJson(state, displayName, seq = nextSeq)
                val (cipherB64, ivB64) = encryptWithKey(json, key)
                if (cipherB64.length <= 390_000) {
                    db.collection(COLLECTION_LINKED).document(device.sessionId)
                        .update(
                            mapOf(
                                "stateCipher" to cipherB64,
                                "stateIv" to ivB64,
                                "stateSeq" to nextSeq,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
            }.onFailure { err ->
                Log.w(TAG, "Push to linked PC failed: ${err.message}")
            }
        }
    }

    private fun removeLocalDeviceRecord(context: Context, sessionId: String) {
        detachDeviceListeners(sessionId)
        val remaining = loadStoredDevices(context).filterNot { it.sessionId == sessionId }
        saveStoredDevices(context, remaining)
        emitSummaries(context)
    }

    private fun updateSummaryItem(sessionId: String, label: String, lastSeenMillis: Long) {
        val cur = _linkedDevices.value
        if (cur.none { it.sessionId == sessionId }) {
            appContextRef?.let { emitSummaries(it) }
            return
        }
        _linkedDevices.value = cur.map { item ->
            if (item.sessionId == sessionId) {
                item.copy(
                    deviceLabel = label,
                    lastActiveMillis = maxOf(item.lastActiveMillis, lastSeenMillis),
                    isConnected = lastSeenMillis > 0L
                )
            } else item
        }
    }

    fun emitSummaries(context: Context) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val devices = loadStoredDevices(context).filter { uid == null || it.ownerUid == uid }
        val prevMap = _linkedDevices.value.associateBy { it.sessionId }
        _linkedDevices.value = devices.map { d ->
            val prev = prevMap[d.sessionId]
            LinkedDeviceSummary(
                sessionId = d.sessionId,
                formattedCode = d.formattedCode,
                deviceLabel = d.deviceLabel,
                createdAtMillis = d.createdAtMillis,
                lastActiveMillis = prev?.lastActiveMillis ?: d.createdAtMillis,
                isConnected = prev?.isConnected ?: !d.deviceLabel.startsWith("Waiting")
            )
        }
    }

    suspend fun revokeDevice(context: Context, sessionId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                val db = firestore(appCtx)
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                runCatching {
                    db.collection(COLLECTION_LINKED).document(sessionId)
                        .update(
                            mapOf(
                                "revoked" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
                if (uid != null) {
                    runCatching {
                        db.collection("users").document(uid)
                            .collection(COLLECTION_LINKED).document(sessionId)
                            .delete().await()
                    }
                }
                removeLocalDeviceRecord(appCtx, sessionId)
                Unit
            }
        }

    suspend fun revokeAllDevices(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val all = loadStoredDevices(context).toList()
            all.forEach { d ->
                revokeDevice(context, d.sessionId)
            }
            Unit
        }
    }
}
