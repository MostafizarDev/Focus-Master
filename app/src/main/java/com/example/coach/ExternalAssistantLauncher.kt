package com.example.coach

import android.app.Activity
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * One-shot external device action triggered by Assistant mode and executed
 * from the foreground [Activity] using zero-permission standard Android intents.
 */
sealed class ExternalActionRequest(val id: Long = nextRequestId.incrementAndGet()) {
    data class OpenApp(
        val query: String,
        val resolvedPackage: String? = null,
        val resolvedLabel: String? = null
    ) : ExternalActionRequest()

    data class PlayYouTube(
        val query: String
    ) : ExternalActionRequest()

    data class SendMessage(
        val channel: String,
        val recipient: String? = null,
        val subject: String? = null,
        val body: String
    ) : ExternalActionRequest()

    data class WebSearch(
        val query: String
    ) : ExternalActionRequest()

    data class SetAlarm(
        val hour: Int,
        val minute: Int,
        val label: String? = null
    ) : ExternalActionRequest()

    data class AddCalendarEvent(
        val title: String,
        val startHour: Int? = null,
        val startMinute: Int? = null,
        val durationMinutes: Int = 60
    ) : ExternalActionRequest()

    data class DialCall(
        val phoneNumber: String
    ) : ExternalActionRequest()

    data class OpenMaps(
        val locationQuery: String
    ) : ExternalActionRequest()

    companion object {
        private val nextRequestId = AtomicLong(0L)
    }
}

data class ResolvedExternalApp(
    val packageName: String,
    val label: String
)

data class ExternalActionOutcome(
    val success: Boolean,
    val message: String
)

/**
 * Resolves installed launchable apps and launches external apps, YouTube playback/search,
 * pre-filled messaging apps, and web searches using standard Android intents.
 */
object ExternalAssistantLauncher {

    const val YOUTUBE_PACKAGE = "com.google.android.youtube"
    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    private val banglaAndShortAliases = mapOf(
        "ইউটিউব" to "youtube",
        "yt" to "youtube",
        "ইউটিউব মিউজিক" to "youtube music",
        "yt music" to "youtube music",
        "ফেসবুক" to "facebook",
        "fb" to "facebook",
        "ফেসবুক লাইট" to "facebook lite",
        "fb lite" to "facebook lite",
        "হোয়াটসঅ্যাপ" to "whatsapp",
        "হোয়াটসঅ্যাপ" to "whatsapp",
        "হোয়াটস অ্যাপ" to "whatsapp",
        "হোয়াটস অ্যাপ" to "whatsapp",
        "wa" to "whatsapp",
        "মেসেঞ্জার" to "messenger",
        "ম্যাসেঞ্জার" to "messenger",
        "ইনস্টাগ্রাম" to "instagram",
        "ইন্সটাগ্রাম" to "instagram",
        "insta" to "instagram",
        "ig" to "instagram",
        "ক্রোম" to "chrome",
        "গুগল ক্রোম" to "chrome",
        "জিমেইল" to "gmail",
        "ইমেইল" to "gmail",
        "ক্যামেরা" to "camera",
        "গ্যালারি" to "gallery",
        "ফটো" to "photos",
        "ফটোস" to "photos",
        "সেটিংস" to "settings",
        "সেটিং" to "settings",
        "ক্যালকুলেটর" to "calculator",
        "ঘড়ি" to "clock",
        "ঘড়ি" to "clock",
        "অ্যালার্ম" to "clock",
        "ক্যালেন্ডার" to "calendar",
        "ফোন" to "phone",
        "ডায়ালার" to "phone",
        "ডায়ালার" to "phone",
        "কল" to "phone",
        "মেসেজ" to "messages",
        "এসএমএস" to "messages",
        "ম্যাপ" to "maps",
        "ম্যাপস" to "maps",
        "গুগল ম্যাপ" to "maps",
        "প্লে স্টোর" to "play store",
        "প্লেস্টোর" to "play store",
        "টেলিগ্রাম" to "telegram",
        "টিকটক" to "tiktok",
        "স্পটিফাই" to "spotify",
        "ইমো" to "imo",
        "ফাইল" to "files",
        "ফাইলস" to "files",
        "নোট" to "notes",
        "নোটস" to "notes",
        "বিকাশ" to "bkash",
        "নগদ" to "nagad",
        "রকেট" to "rocket",
        "দারাজ" to "daraz",
        "ফুডপান্ডা" to "foodpanda",
        "পাঠাও" to "pathao",
        "উবার" to "uber",
        "ওয়াইফাই" to "wifi",
        "ওয়াইফাই" to "wifi",
        "ব্লুটুথ" to "bluetooth",
        "চ্যাটজিপিটি" to "chatgpt"
    )

    private val knownPackages = mapOf(
        "youtube" to YOUTUBE_PACKAGE,
        "youtube music" to "com.google.android.apps.youtube.music",
        "whatsapp" to WHATSAPP_PACKAGE,
        "whatsapp business" to WHATSAPP_BUSINESS_PACKAGE,
        "facebook" to "com.facebook.katana",
        "facebook lite" to "com.facebook.lite",
        "messenger" to "com.facebook.orca",
        "instagram" to "com.instagram.android",
        "gmail" to "com.google.android.gm",
        "chrome" to "com.android.chrome",
        "maps" to "com.google.android.apps.maps",
        "google maps" to "com.google.android.apps.maps",
        "spotify" to "com.spotify.music",
        "telegram" to "org.telegram.messenger",
        "tiktok" to "com.zhiliaoapp.musically",
        "chatgpt" to "com.openai.chatgpt",
        "play store" to "com.android.vending",
        "google drive" to "com.google.android.apps.docs",
        "drive" to "com.google.android.apps.docs",
        "photos" to "com.google.android.apps.photos",
        "google photos" to "com.google.android.apps.photos",
        "meet" to "com.google.android.apps.tachyon",
        "google meet" to "com.google.android.apps.tachyon",
        "zoom" to "us.zoom.videomeetings",
        "linkedin" to "com.linkedin.android",
        "bkash" to "com.bKash.customerapp",
        "nagad" to "com.konasl.nagad",
        "daraz" to "com.daraz.android",
        "foodpanda" to "com.global.foodpanda.android",
        "imo" to "com.imo.android.imoim",
        "canva" to "com.canva.editor",
        "capcut" to "com.lemon.lvoverseas",
        "viber" to "com.viber.voip",
        "twitter" to "com.twitter.android",
        "x" to "com.twitter.android",
        "google" to "com.google.android.googlequicksearchbox",
        "messages" to "com.google.android.apps.messaging",
        "calculator" to "com.google.android.calculator",
        "calendar" to "com.google.android.calendar",
        "clock" to "com.google.android.deskclock"
    )

    fun normalizeAppQuery(raw: String): String {
        val trimmed = raw.trim().lowercase()
            .replace(Regex("""\s+(?:app|apps|টা|টি|এপ|অ্যাপ)$"""), "")
            .trim()
        return banglaAndShortAliases[trimmed] ?: trimmed
    }

    fun normalizeChannel(raw: String?): String {
        val norm = raw.orEmpty().trim().uppercase()
        return when {
            "WHATSAPP" in norm || norm == "WA" -> "WHATSAPP"
            "SMS" in norm || "TEXT" in norm -> "SMS"
            "EMAIL" in norm || "MAIL" in norm || "GMAIL" in norm -> "EMAIL"
            else -> "SHARE"
        }
    }

    fun listAllLaunchableApps(context: Context): List<ResolvedExternalApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val infos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())

        val seen = HashSet<String>()
        return infos.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName || !seen.add(pkg)) return@mapNotNull null
            val label = info.loadLabel(pm)?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: pkg
            ResolvedExternalApp(packageName = pkg, label = label)
        }.sortedBy { it.label.lowercase() }
    }

    fun resolveAppTarget(context: Context, rawQuery: String): ResolvedExternalApp? {
        val normalized = normalizeAppQuery(rawQuery)
        if (normalized.isBlank()) return null
        val apps = listAllLaunchableApps(context)

        // 1. Exact package match
        apps.firstOrNull { it.packageName.equals(normalized, ignoreCase = true) }?.let { return it }

        // 2. Known package alias that is actually installed
        knownPackages[normalized]?.let { knownPkg ->
            apps.firstOrNull { it.packageName.equals(knownPkg, ignoreCase = true) }?.let { return it }
            if (context.packageManager.getLaunchIntentForPackage(knownPkg) != null) {
                val label = normalized.split(" ")
                    .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
                return ResolvedExternalApp(knownPkg, label)
            }
        }

        // 3. Exact label match
        apps.firstOrNull { it.label.equals(normalized, ignoreCase = true) }?.let { return it }

        // 4. Label starts with query
        apps.firstOrNull { it.label.lowercase().startsWith(normalized) }?.let { return it }

        // 5. Label contains query
        apps.firstOrNull { it.label.lowercase().contains(normalized) }?.let { return it }

        // 6. All query tokens present in label or package
        val tokens = normalized.split(Regex("""\s+""")).filter { it.length >= 2 }
        if (tokens.isNotEmpty()) {
            apps.firstOrNull { app ->
                val hay = "${app.label.lowercase()} ${app.packageName.lowercase()}"
                tokens.all { it in hay }
            }?.let { return it }
        }

        // 7. Package contains query
        if (normalized.length >= 3) {
            apps.firstOrNull { it.packageName.lowercase().contains(normalized) }?.let { return it }
        }
        return null
    }

    fun isSystemShortcutQuery(rawQuery: String): Boolean {
        return normalizeAppQuery(rawQuery) in setOf(
            "settings", "phone settings", "system settings", "wifi", "wi-fi", "bluetooth", "camera", "phone", "dialer", "call"
        )
    }

    fun execute(activity: Activity, request: ExternalActionRequest): ExternalActionOutcome {
        return when (request) {
            is ExternalActionRequest.OpenApp -> launchApp(activity, request)
            is ExternalActionRequest.PlayYouTube -> launchYouTube(activity, request.query)
            is ExternalActionRequest.SendMessage -> launchMessage(activity, request)
            is ExternalActionRequest.WebSearch -> launchWebSearch(activity, request.query)
            is ExternalActionRequest.SetAlarm -> launchSetAlarm(activity, request)
            is ExternalActionRequest.AddCalendarEvent -> launchCalendarEvent(activity, request)
            is ExternalActionRequest.DialCall -> launchDialer(activity, request.phoneNumber)
            is ExternalActionRequest.OpenMaps -> launchMaps(activity, request.locationQuery)
        }
    }

    private fun launchApp(activity: Activity, req: ExternalActionRequest.OpenApp): ExternalActionOutcome {
        val normalized = normalizeAppQuery(req.query)
        val pkg = req.resolvedPackage ?: resolveAppTarget(activity, req.query)?.packageName
        if (!pkg.isNullOrBlank()) {
            val launchIntent = activity.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null && tryStart(activity, launchIntent)) {
                return ExternalActionOutcome(true, "Opened ${req.resolvedLabel ?: req.query}")
            }
        }

        val systemIntent = when (normalized) {
            "settings", "phone settings", "system settings" -> Intent(Settings.ACTION_SETTINGS)
            "wifi", "wi-fi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            "phone", "dialer", "call" -> Intent(Intent.ACTION_DIAL)
            else -> null
        }
        if (systemIntent != null && tryStart(activity, systemIntent)) {
            return ExternalActionOutcome(true, "Opened ${req.resolvedLabel ?: req.query}")
        }

        return ExternalActionOutcome(false, "Could not find \"${req.query}\" installed on this phone.")
    }

    private fun launchYouTube(activity: Activity, rawQuery: String): ExternalActionOutcome {
        val query = rawQuery.trim()
        if (query.isEmpty()) {
            return launchApp(activity, ExternalActionRequest.OpenApp("YouTube", YOUTUBE_PACKAGE, "YouTube"))
        }

        val playFromSearch = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            setPackage(YOUTUBE_PACKAGE)
            putExtra(SearchManager.QUERY, query)
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStart(activity, playFromSearch)) {
            return ExternalActionOutcome(true, "YouTube: $query")
        }

        val ytSearch = Intent(Intent.ACTION_SEARCH).apply {
            setPackage(YOUTUBE_PACKAGE)
            putExtra(SearchManager.QUERY, query)
            putExtra("query", query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStart(activity, ytSearch)) {
            return ExternalActionOutcome(true, "YouTube: $query")
        }

        val webFallback = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStart(activity, webFallback)) {
            return ExternalActionOutcome(true, "YouTube: $query")
        }

        return ExternalActionOutcome(false, "Unable to open YouTube right now.")
    }

    private fun launchMessage(activity: Activity, req: ExternalActionRequest.SendMessage): ExternalActionOutcome {
        val body = req.body.trim()
        val channel = normalizeChannel(req.channel)
        val digits = req.recipient.orEmpty().filter { it.isDigit() }

        when (channel) {
            "WHATSAPP" -> {
                if (digits.length >= 7) {
                    val waUri = Uri.parse("https://wa.me/$digits?text=${Uri.encode(body)}")
                    val targeted = Intent(Intent.ACTION_VIEW, waUri)
                        .setPackage(WHATSAPP_PACKAGE)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (tryStart(activity, targeted)) {
                        return ExternalActionOutcome(true, "WhatsApp opened with draft")
                    }
                    val anyWa = Intent(Intent.ACTION_VIEW, waUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (tryStart(activity, anyWa)) {
                        return ExternalActionOutcome(true, "WhatsApp opened with draft")
                    }
                }
                for (pkg in listOf(WHATSAPP_PACKAGE, WHATSAPP_BUSINESS_PACKAGE)) {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, body)
                        setPackage(pkg)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (tryStart(activity, sendIntent)) {
                        return ExternalActionOutcome(true, "WhatsApp opened — pick recipient & send")
                    }
                }
            }
            "SMS" -> {
                val smsUri = Uri.parse("smsto:$digits")
                val smsIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
                    putExtra("sms_body", body)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tryStart(activity, smsIntent)) {
                    return ExternalActionOutcome(true, "SMS opened with draft")
                }
            }
            "EMAIL" -> {
                val emailTarget = req.recipient?.trim()?.takeIf { "@" in it }.orEmpty()
                val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$emailTarget")).apply {
                    if (!req.subject.isNullOrBlank()) putExtra(Intent.EXTRA_SUBJECT, req.subject.trim())
                    putExtra(Intent.EXTRA_TEXT, body)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tryStart(activity, emailIntent)) {
                    return ExternalActionOutcome(true, "Email app opened with draft")
                }
            }
        }

        val shareIntent = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                if (!req.subject.isNullOrBlank()) putExtra(Intent.EXTRA_SUBJECT, req.subject.trim())
                putExtra(Intent.EXTRA_TEXT, body)
            },
            "Send message"
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (tryStart(activity, shareIntent)) {
            ExternalActionOutcome(true, "Share sheet opened")
        } else {
            ExternalActionOutcome(false, "No app available to send this message.")
        }
    }

    private fun launchWebSearch(activity: Activity, rawQuery: String): ExternalActionOutcome {
        val query = rawQuery.trim()
        if (query.isEmpty()) return ExternalActionOutcome(false, "Search query is empty.")
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (tryStart(activity, intent)) {
            ExternalActionOutcome(true, "Searched Google: $query")
        } else {
            ExternalActionOutcome(false, "Unable to open browser for search.")
        }
    }

    private fun launchSetAlarm(activity: Activity, req: ExternalActionRequest.SetAlarm): ExternalActionOutcome {
        val hour = req.hour.coerceIn(0, 23)
        val minute = req.minute.coerceIn(0, 59)
        val label = req.label?.trim().orEmpty()
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            if (label.isNotEmpty()) putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val formatted = formatClockTime(hour, minute)
        return if (tryStart(activity, intent)) {
            ExternalActionOutcome(true, "Alarm set screen opened for $formatted")
        } else {
            ExternalActionOutcome(false, "No Clock app found to set an alarm.")
        }
    }

    private fun launchCalendarEvent(
        activity: Activity,
        req: ExternalActionRequest.AddCalendarEvent
    ): ExternalActionOutcome {
        val title = req.title.trim().ifBlank { "Scheduled Event" }
        val cal = Calendar.getInstance()
        if (req.startHour != null) {
            cal.set(Calendar.HOUR_OF_DAY, req.startHour.coerceIn(0, 23))
            cal.set(Calendar.MINUTE, (req.startMinute ?: 0).coerceIn(0, 59))
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis < System.currentTimeMillis() - 60_000L) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val beginMillis = cal.timeInMillis
        val endMillis = beginMillis + req.durationMinutes.coerceIn(15, 720) * 60_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (tryStart(activity, intent)) {
            ExternalActionOutcome(true, "Calendar opened for \"$title\"")
        } else {
            ExternalActionOutcome(false, "No Calendar app found on this phone.")
        }
    }

    private fun launchDialer(activity: Activity, rawNumber: String): ExternalActionOutcome {
        val cleaned = rawNumber.trim().filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (cleaned.length < 3) {
            return ExternalActionOutcome(false, "Please provide a valid phone number.")
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(cleaned)}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (tryStart(activity, intent)) {
            ExternalActionOutcome(true, "Dialer opened for $cleaned")
        } else {
            ExternalActionOutcome(false, "No Phone dialer app available.")
        }
    }

    private fun launchMaps(activity: Activity, rawQuery: String): ExternalActionOutcome {
        val query = rawQuery.trim()
        if (query.isEmpty()) return ExternalActionOutcome(false, "Location query is empty.")
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStart(activity, geoIntent)) {
            return ExternalActionOutcome(true, "Maps opened for $query")
        }
        val webFallback = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(query)}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (tryStart(activity, webFallback)) {
            ExternalActionOutcome(true, "Maps opened for $query")
        } else {
            ExternalActionOutcome(false, "Unable to open Maps right now.")
        }
    }

    fun formatClockTime(hour: Int, minute: Int): String {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val period = if (h >= 12) "PM" else "AM"
        val displayHour = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", displayHour, m, period)
    }

    private fun tryStart(activity: Activity, intent: Intent): Boolean {
        return runCatching {
            activity.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
