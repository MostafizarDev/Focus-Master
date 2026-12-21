package com.example.sync

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import com.example.R
import com.example.viewmodel.MainUiState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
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

data class ActivePairSession(
    val formattedCode: String,
    val sessionId: String,
    val pairUrl: String,
    val qrBitmap: Bitmap,
    val expiresAtMillis: Long
)

object WebPairManager {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val CODE_LENGTH = 10
    private const val EXPIRY_MILLIS = 10L * 60L * 1000L // 10 minutes
    private const val PBKDF2_ITERATIONS = 100_000
    private const val COLLECTION_PAIR = "pair_sessions"
    private const val DASHBOARD_BASE_URL = "https://focusmaster-app.vercel.app/dashboard.html"

    private val random = SecureRandom()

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

    private fun deriveAesKey(normalizedCode: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(
            normalizedCode.toCharArray(),
            salt,
            PBKDF2_ITERATIONS,
            256
        )
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        return SecretKeySpec(bytes, "AES")
    }

    private fun buildSnapshotJson(
        state: MainUiState,
        displayName: String,
        expiresAtMillis: Long
    ): String {
        val root = JSONObject()
        root.put("displayName", displayName.ifBlank { "Focus User" })
        root.put("appThemeStyle", state.settings.appThemeStyle.name)
        root.put("disciplineMode", state.settings.disciplineMode.name)
        root.put("focusScore", state.focusScore.totalScore)
        root.put("streakDays", state.streakDays)
        root.put("todayFocusMinutes", state.todayFocusMinutes)
        root.put("dailyFocusGoalMinutes", state.settings.dailyFocusGoalMinutes)
        root.put("dailySocialLimitMinutes", state.settings.dailySocialLimitMinutes)
        root.put("generatedAtMillis", System.currentTimeMillis())
        root.put("expiresAtMillis", expiresAtMillis)

        val tasksArr = JSONArray()
        state.tasks.take(60).forEach { task ->
            tasksArr.put(
                JSONObject().apply {
                    put("id", task.id.toString())
                    put("title", task.title.take(160))
                    put("category", task.category)
                    put("priority", task.priority)
                    put("status", task.status)
                    put("mandatory", task.isMandatory)
                    put("estimatedMinutes", task.estimatedMinutes)
                    put("updatedAtMillis", task.updatedAtMillis)
                }
            )
        }
        root.put("tasks", tasksArr)

        val routinesArr = JSONArray()
        state.scheduleBlocks.take(40).forEach { b ->
            routinesArr.put(
                JSONObject().apply {
                    put("title", b.title.take(120))
                    put("startHour", b.startHour)
                    put("startMinute", b.startMinute)
                    put("endHour", b.endHour)
                    put("endMinute", b.endMinute)
                    put("blockType", b.blockType)
                    put("alarmEnabled", b.alarmEnabled)
                    put("voiceEnabled", b.voiceEnabled)
                    put("daysOfWeekMask", b.daysOfWeekMask)
                }
            )
        }
        root.put("routines", routinesArr)

        val logsArr = JSONArray()
        state.dailyLogs.sortedByDescending { it.dateKey }.take(14).forEach { l ->
            logsArr.put(
                JSONObject().apply {
                    put("dateKey", l.dateKey)
                    put("focusScoreSnapshot", l.focusScoreSnapshot)
                    put("focusedWorkMinutes", l.focusedWorkMinutes)
                    put("socialMediaWastedMinutes", l.socialMediaWastedMinutes)
                    put("completedToday", l.completedToday.take(300))
                }
            )
        }
        root.put("logs", logsArr)

        val sessArr = JSONArray()
        state.sessions.sortedByDescending { it.startedAtMillis }.take(15).forEach { s ->
            sessArr.put(
                JSONObject().apply {
                    put("taskTitle", s.taskTitle.take(120))
                    put("plannedMinutes", s.plannedMinutes)
                    put("actualFocusedSeconds", s.actualFocusedSeconds)
                    put("completed", s.completed)
                }
            )
        }
        root.put("sessions", sessArr)

        val blockedArr = JSONArray()
        state.blockedApps.take(40).forEach { a ->
            blockedArr.put(
                JSONObject().apply {
                    put("packageName", a.packageName)
                    put("appLabel", a.appLabel.take(100))
                    put("isBlocked", a.isBlocked)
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

    suspend fun createPairSession(
        context: Context,
        state: MainUiState,
        displayName: String
    ): Result<ActivePairSession> = withContext(Dispatchers.IO) {
        runCatching {
            val user = FirebaseAuth.getInstance().currentUser
                ?: error("Please sign in with Google first to generate a temporary pairing key.")

            val normalizedCode = generateNormalizedCode()
            val formattedCode = formatCode(normalizedCode)
            val sessionId = sha256Hex("fm_pair_$normalizedCode")
            val expiresAtMillis = System.currentTimeMillis() + EXPIRY_MILLIS

            val salt = ByteArray(16).also { random.nextBytes(it) }
            val iv = ByteArray(12).also { random.nextBytes(it) }
            val key = deriveAesKey(normalizedCode, salt)

            val plainJson = buildSnapshotJson(state, displayName, expiresAtMillis)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val encryptedBytes = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

            val cipherB64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
            require(cipherB64.length <= 195_000) { "Snapshot too large to pair." }

            val docData = mapOf(
                "ownerUid" to user.uid,
                "cipherText" to cipherB64,
                "iv" to Base64.encodeToString(iv, Base64.NO_WRAP),
                "salt" to Base64.encodeToString(salt, Base64.NO_WRAP),
                "createdAt" to FieldValue.serverTimestamp(),
                "expiresAtMillis" to expiresAtMillis
            )

            firestore(context)
                .collection(COLLECTION_PAIR)
                .document(sessionId)
                .set(docData)
                .await()

            val pairUrl = "$DASHBOARD_BASE_URL#pair=$formattedCode"
            val qrBitmap = generateQrBitmap(pairUrl)

            ActivePairSession(
                formattedCode = formattedCode,
                sessionId = sessionId,
                pairUrl = pairUrl,
                qrBitmap = qrBitmap,
                expiresAtMillis = expiresAtMillis
            )
        }
    }

    suspend fun deletePairSession(context: Context, sessionId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                firestore(context)
                    .collection(COLLECTION_PAIR)
                    .document(sessionId)
                    .delete()
                    .await()
                Unit
            }
        }
}
