package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val versionName: String,
    val versionCode: Int?,
    val apkUrl: String,
    val releasePageUrl: String,
    val releaseNotes: String,
    val forceUpdate: Boolean = false
)

sealed interface UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateChecker {
    private const val PREFS_NAME = "focus_master_update_prefs"
    private const val KEY_DISMISSED_VERSION = "dismissed_update_version"

    private const val VERSION_MANIFEST_URL = "https://focusmaster-app.vercel.app/version.json"
    private const val GITHUB_LATEST_RELEASE_API =
        "https://api.github.com/repos/MostafizarDev/Focus-Master/releases/latest"
    const val PERMANENT_RELEASES_URL =
        "https://github.com/MostafizarDev/Focus-Master/releases/latest"
    const val WEB_DASHBOARD_URL = "https://focusmaster-app.vercel.app/dashboard.html"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(
        context: Context,
        ignoreDismissed: Boolean = false
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = BuildConfig.VERSION_NAME
        val currentCode = BuildConfig.VERSION_CODE

        val manifestInfo = fetchFromWebsiteManifest()
        val githubInfo = fetchFromGitHubLatest()
        val fetched = pickNewerRelease(manifestInfo, githubInfo)
            ?: return@withContext UpdateCheckResult.Error("Unable to reach update server.")

        val hasNewerVersion = isRemoteNewer(
            remoteVersion = fetched.versionName,
            remoteCode = fetched.versionCode,
            currentVersion = currentVersion,
            currentCode = currentCode
        )

        if (!hasNewerVersion) {
            return@withContext UpdateCheckResult.UpToDate(currentVersion)
        }

        if (!ignoreDismissed && !fetched.forceUpdate) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val dismissed = prefs.getString(KEY_DISMISSED_VERSION, null)
            if (dismissed == fetched.versionName) {
                return@withContext UpdateCheckResult.UpToDate(currentVersion)
            }
        }

        UpdateCheckResult.Available(fetched)
    }

    fun dismissVersion(context: Context, versionName: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISMISSED_VERSION, versionName)
            .apply()
    }

    fun openDownload(context: Context, info: AppUpdateInfo) {
        val target = listOf(info.apkUrl, info.releasePageUrl, PERMANENT_RELEASES_URL)
            .firstOrNull { it.startsWith("https://") }
            ?: PERMANENT_RELEASES_URL
        val safeUri = runCatching { Uri.parse(target) }.getOrNull() ?: return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, safeUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    private fun pickNewerRelease(a: AppUpdateInfo?, b: AppUpdateInfo?): AppUpdateInfo? {
        if (a == null) return b
        if (b == null) return a
        val codeA = a.versionCode
        val codeB = b.versionCode
        if (codeA != null && codeB != null && codeA != codeB) {
            return if (codeA > codeB) a else b
        }
        val cmp = compareSemVer(b.versionName, a.versionName)
        return when {
            cmp > 0 -> b
            cmp < 0 -> a
            // Same version: prefer manifest when it has explicit versionCode/releaseNotes, else GitHub APK URL
            a.apkUrl.isNotBlank() -> a
            else -> b
        }
    }

    private fun fetchFromWebsiteManifest(): AppUpdateInfo? = runCatching {
        val req = Request.Builder()
            .url(VERSION_MANIFEST_URL)
            .header("Cache-Control", "no-cache")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string().orEmpty()
            val json = JSONObject(body)
            val versionName = json.optString("versionName").trim().removePrefix("v").removePrefix("V")
            if (versionName.isBlank()) return@runCatching null
            val versionCode = if (json.has("versionCode") && !json.isNull("versionCode")) {
                json.optInt("versionCode")
            } else null
            val apkUrl = json.optString("apkUrl").trim()
            val releaseUrl = json.optString("releaseUrl", PERMANENT_RELEASES_URL)
                .trim()
                .ifBlank { PERMANENT_RELEASES_URL }
            val notes = json.optString("releaseNotes").trim()
            val force = json.optBoolean("forceUpdate", false)
            if (apkUrl.isNotBlank() && !apkUrl.startsWith("https://")) return@runCatching null
            AppUpdateInfo(
                versionName = versionName,
                versionCode = versionCode,
                apkUrl = apkUrl,
                releasePageUrl = releaseUrl,
                releaseNotes = notes,
                forceUpdate = force
            )
        }
    }.getOrNull()

    private fun fetchFromGitHubLatest(): AppUpdateInfo? = runCatching {
        val req = Request.Builder()
            .url(GITHUB_LATEST_RELEASE_API)
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string().orEmpty()
            val json = JSONObject(body)
            val tag = json.optString("tag_name").trim().removePrefix("v").removePrefix("V")
            if (tag.isBlank()) return@runCatching null
            val htmlUrl = json.optString(
                "html_url",
                "https://github.com/MostafizarDev/Focus-Master/releases/latest"
            )
            var apkUrl = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                        apkUrl = url
                        break
                    }
                }
            }
            val notes = json.optString("body").trim().take(600)
            AppUpdateInfo(
                versionName = tag,
                versionCode = null,
                apkUrl = apkUrl,
                releasePageUrl = htmlUrl,
                releaseNotes = notes,
                forceUpdate = false
            )
        }
    }.getOrNull()

    internal fun isRemoteNewer(
        remoteVersion: String,
        remoteCode: Int?,
        currentVersion: String,
        currentCode: Int
    ): Boolean {
        if (remoteCode != null && remoteCode > currentCode) return true
        if (remoteCode != null && remoteCode < currentCode) return false
        return compareSemVer(remoteVersion, currentVersion) > 0
    }

    internal fun compareSemVer(a: String, b: String): Int {
        val partsA = a.removePrefix("v").removePrefix("V").split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val partsB = b.removePrefix("v").removePrefix("V").split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
