package com.example.sync

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class DriveBackupFile(
    val id: String,
    val name: String,
    val modifiedTime: String,
    val sizeBytes: Long
)

sealed interface DriveAuthResult {
    data class Authorized(val accessToken: String) : DriveAuthResult
    data class NeedsResolution(val intentSender: IntentSender) : DriveAuthResult
    data class Error(val message: String) : DriveAuthResult
}

/**
 * Manages optional backup & restore of Focus Master JSON snapshots inside a dedicated
 * "Focus Master Backups" folder in the user's own Google Drive using the narrow
 * `drive.file` scope (only files created by Focus Master are accessible).
 *
 * Security notes:
 * - Access tokens are obtained on demand via Google Identity AuthorizationClient,
 *   held strictly in memory for the single request, never persisted, and never logged.
 * - All requests use HTTPS to https://www.googleapis.com.
 * - File IDs are validated against a strict allowlist regex before use in URLs.
 * - Downloaded backup sizes are capped at [BackupJsonCodec.MAX_IMPORT_BYTES].
 */
class GoogleDriveBackupManager {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun requestAuthorization(context: Context): DriveAuthResult = withContext(Dispatchers.IO) {
        try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
                .build()
            val result = Identity.getAuthorizationClient(context).authorize(request).awaitTask()
            val pending = result.pendingIntent
            if (result.hasResolution() && pending != null) {
                DriveAuthResult.NeedsResolution(pending.intentSender)
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    DriveAuthResult.Authorized(token)
                } else {
                    DriveAuthResult.Error("Google Drive did not return an access token. Please sign in and retry.")
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            DriveAuthResult.Error(e.localizedMessage ?: "Unable to request Google Drive access.")
        }
    }

    fun extractTokenFromActivityResult(context: Context, data: Intent?): Result<String> = runCatching {
        if (data == null) error("Google Drive authorization was cancelled.")
        val result = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
        val token = result.accessToken
        require(!token.isNullOrBlank()) { "Authorization completed without a Drive token." }
        token
    }

    suspend fun uploadBackup(accessToken: String, jsonContent: String): Result<DriveBackupFile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val jsonBytes = jsonContent.toByteArray(Charsets.UTF_8)
                require(jsonBytes.size <= BackupJsonCodec.MAX_IMPORT_BYTES) {
                    "Backup snapshot exceeds 5 MB limit."
                }
                val folderId = findOrCreateBackupFolder(accessToken)
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                val fileName = "focus_master_backup_$stamp.json"

                val metadata = JSONObject().apply {
                    put("name", fileName)
                    put("mimeType", "application/json")
                    put("parents", org.json.JSONArray().put(folderId))
                }.toString()

                val body = MultipartBody.Builder()
                    .setType(MULTIPART_RELATED)
                    .addPart(metadata.toRequestBody(JSON_MEDIA_TYPE))
                    .addPart(jsonBytes.toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                val url = "$DRIVE_UPLOAD_BASE/files".toHttpUrl().newBuilder()
                    .addQueryParameter("uploadType", "multipart")
                    .addQueryParameter("fields", "id,name,modifiedTime,size")
                    .build()

                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .post(body)
                    .build()

                val uploaded = client.newCall(req).execute().use { resp ->
                    val respText = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error(friendlyDriveHttpError(resp.code))
                    }
                    parseBackupFile(JSONObject(respText))
                }

                // Best-effort pruning to keep the 5 most recent snapshots
                runCatching { pruneOldSnapshots(accessToken, folderId, MAX_SNAPSHOTS) }
                uploaded
            }
        }

    suspend fun listBackups(accessToken: String): Result<List<DriveBackupFile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val folderId = findBackupFolder(accessToken) ?: return@runCatching emptyList()
                listBackupsInFolder(accessToken, folderId, pageSize = 15)
            }
        }

    suspend fun downloadBackupJson(accessToken: String, fileId: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(FILE_ID_REGEX.matches(fileId)) { "Invalid Google Drive file identifier." }
                val url = "$DRIVE_API_BASE/files".toHttpUrl().newBuilder()
                    .addPathSegment(fileId)
                    .addQueryParameter("alt", "media")
                    .build()

                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error(friendlyDriveHttpError(resp.code))
                    }
                    val stream = resp.body?.byteStream() ?: error("Empty backup file returned from Drive.")
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = stream.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > BackupJsonCodec.MAX_IMPORT_BYTES) {
                            error("Drive backup exceeds 5 MB limit.")
                        }
                        out.write(buf, 0, read)
                    }
                    out.toString(Charsets.UTF_8.name())
                }
            }
        }

    private fun findOrCreateBackupFolder(accessToken: String): String {
        findBackupFolder(accessToken)?.let { return it }
        val metadata = JSONObject().apply {
            put("name", BACKUP_FOLDER_NAME)
            put("mimeType", FOLDER_MIME_TYPE)
        }.toString()

        val url = "$DRIVE_API_BASE/files".toHttpUrl().newBuilder()
            .addQueryParameter("fields", "id")
            .build()

        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .post(metadata.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return client.newCall(req).execute().use { resp ->
            val respText = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(friendlyDriveHttpError(resp.code))
            val id = JSONObject(respText).optString("id")
            require(FILE_ID_REGEX.matches(id)) { "Failed to create Drive backup folder." }
            id
        }
    }

    private fun findBackupFolder(accessToken: String): String? {
        val query = "name = '$BACKUP_FOLDER_NAME' and mimeType = '$FOLDER_MIME_TYPE' and trashed = false"
        val url = "$DRIVE_API_BASE/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("spaces", "drive")
            .addQueryParameter("fields", "files(id,name)")
            .addQueryParameter("pageSize", "1")
            .build()

        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        return client.newCall(req).execute().use { resp ->
            val respText = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(friendlyDriveHttpError(resp.code))
            val files = JSONObject(respText).optJSONArray("files") ?: return@use null
            if (files.length() == 0) return@use null
            val id = files.optJSONObject(0)?.optString("id").orEmpty()
            id.takeIf { FILE_ID_REGEX.matches(it) }
        }
    }

    private fun listBackupsInFolder(
        accessToken: String,
        folderId: String,
        pageSize: Int
    ): List<DriveBackupFile> {
        require(FILE_ID_REGEX.matches(folderId)) { "Invalid backup folder identifier." }
        val query = "'$folderId' in parents and mimeType = 'application/json' and trashed = false"
        val url = "$DRIVE_API_BASE/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("spaces", "drive")
            .addQueryParameter("orderBy", "modifiedTime desc")
            .addQueryParameter("fields", "files(id,name,modifiedTime,size)")
            .addQueryParameter("pageSize", pageSize.coerceIn(1, 50).toString())
            .build()

        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        return client.newCall(req).execute().use { resp ->
            val respText = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(friendlyDriveHttpError(resp.code))
            val arr = JSONObject(respText).optJSONArray("files") ?: return@use emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val parsed = parseBackupFile(obj)
                    if (FILE_ID_REGEX.matches(parsed.id)) add(parsed)
                }
            }
        }
    }

    private fun pruneOldSnapshots(accessToken: String, folderId: String, keepCount: Int) {
        val all = listBackupsInFolder(accessToken, folderId, pageSize = 25)
        if (all.size <= keepCount) return
        all.drop(keepCount).forEach { oldFile ->
            if (!FILE_ID_REGEX.matches(oldFile.id)) return@forEach
            val url = "$DRIVE_API_BASE/files".toHttpUrl().newBuilder()
                .addPathSegment(oldFile.id)
                .build()
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            runCatching { client.newCall(req).execute().close() }
        }
    }

    private fun parseBackupFile(obj: JSONObject): DriveBackupFile = DriveBackupFile(
        id = obj.optString("id"),
        name = obj.optString("name", "backup.json"),
        modifiedTime = obj.optString("modifiedTime"),
        sizeBytes = obj.optString("size").toLongOrNull() ?: obj.optLong("size", 0L)
    )

    private fun friendlyDriveHttpError(code: Int): String = when (code) {
        401 -> "Google Drive permission expired. Please tap again to reconnect."
        403 -> "Google Drive access denied. Confirm Drive permission in your Google account."
        404 -> "Selected backup file was not found in Google Drive."
        429 -> "Too many Drive requests right now. Please try again in a minute."
        in 500..599 -> "Google Drive is temporarily unavailable (HTTP $code)."
        else -> "Google Drive request failed (HTTP $code)."
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }

    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        const val BACKUP_FOLDER_NAME = "Focus Master Backups"
        private const val FOLDER_MIME_TYPE = "application/vnd.google-apps.folder"
        private const val DRIVE_API_BASE = "https://www.googleapis.com/drive/v3"
        private const val DRIVE_UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3"
        private const val MAX_SNAPSHOTS = 5
        private val FILE_ID_REGEX = Regex("^[a-zA-Z0-9_-]{8,128}$")
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val MULTIPART_RELATED = "multipart/related".toMediaType()
    }
}
