package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import com.example.ui.components.AppUpdateDialog
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.example.update.UpdateCheckResult
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.blocker.EnforcementHealthEvaluator
import com.example.model.UiLanguage
import com.example.ui.components.AppWalkthroughTourDialog
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.FOCUS_MASTER_WEBSITE_URL
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette

private const val DEV_NAME = "Mostafizar Rahman"
private const val DEV_TELEGRAM_URL = "https://t.me/mostafizarfiz"
private const val DEV_WHATSAPP_URL = "https://wa.me/mostafizar.fiz"
private const val DEV_LINKTREE_URL = "https://linktr.ee/mostafizarfiz"

private data class GuideEntry(
    val icon: ImageVector,
    val title: String,
    val body: String
)

@Composable
fun HelpAndAboutScreen(
    uiLanguage: UiLanguage = UiLanguage.ENGLISH,
    onBack: (() -> Unit)? = null
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var showTour by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.helpTitle,
            subtitle = strings.helpSubtitle,
            leadingIcon = Icons.Default.Info,
            titleBlockBox = true,
            onBack = onBack,
            backContentDescription = strings.backToMore,
            trailing = {
                StatusPill(text = "v${BuildConfig.VERSION_NAME}", accent = palette.tealPrimary)
            }
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }
            item { HelpGuideSection(uiLanguage = uiLanguage, onStartTour = { showTour = true }) }
            item { AboutAndDeveloperSection(uiLanguage = uiLanguage) }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showTour) {
        AppWalkthroughTourDialog(
            uiLanguage = uiLanguage,
            onDismiss = { showTour = false }
        )
    }
}

@Composable
fun GuideAndAboutCards() {
    var showTour by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HelpGuideSection(uiLanguage = UiLanguage.ENGLISH, onStartTour = { showTour = true })
        AboutAndDeveloperSection(uiLanguage = UiLanguage.ENGLISH)
    }
    if (showTour) {
        AppWalkthroughTourDialog(
            uiLanguage = UiLanguage.ENGLISH,
            onDismiss = { showTour = false }
        )
    }
}

@Composable
fun HelpGuideSection(
    uiLanguage: UiLanguage,
    onStartTour: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val entries = remember(uiLanguage) { buildHelpGuideEntries(uiLanguage) }

    val tourTitle = when (uiLanguage) {
        UiLanguage.BANGLA -> "ইন্টারেক্টিভ অ্যাপ ট্যুর"
        UiLanguage.BANGLISH -> "Interactive App Tour"
        UiLanguage.ENGLISH -> "Interactive App Tour"
    }
    val tourDesc = when (uiLanguage) {
        UiLanguage.BANGLA -> "প্রথমবারের মতো অ্যাপের কোথায় কী আছে তা অ্যানিমেশনসহ ধাপে ধাপে দেখুন।"
        UiLanguage.BANGLISH -> "Prothombarer moto app-er kothay ki ache animation soho dhape dhape dekhun."
        UiLanguage.ENGLISH -> "Replay the animated step-by-step walkthrough showing where every feature lives."
    }
    val tourBtnLabel = when (uiLanguage) {
        UiLanguage.BANGLA -> "অ্যাপ ট্যুর চালু করুন"
        UiLanguage.BANGLISH -> "App Tour Chalu Koro"
        UiLanguage.ENGLISH -> "Start Guided Tour"
    }
    val guideHeading = when (uiLanguage) {
        UiLanguage.BANGLA -> "সম্পূর্ণ ব্যবহার নির্দেশিকা"
        UiLanguage.BANGLISH -> "Complete App Guide"
        UiLanguage.ENGLISH -> "Complete Usage Guide"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Animated Walkthrough Banner
        Surface(
            color = palette.tealPrimary.copy(alpha = if (palette.isDark) 0.14f else 0.10f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.tealPrimary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactIconBadge(
                        icon = Icons.Default.PlayCircle,
                        accent = palette.tealPrimary,
                        sizeDp = 38,
                        iconSizeDp = 21
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(tourTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(tourDesc, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
                CommandPrimaryButton(
                    text = tourBtnLabel,
                    icon = Icons.Default.PlayCircle,
                    onClick = onStartTour,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("help_start_tour_btn")
                )
            }
        }

        // Complete Feature Guide
        CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.MenuBook, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(19.dp))
                Text(guideHeading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            entries.forEachIndexed { idx, entry ->
                if (idx > 0) HorizontalDivider(color = palette.outline.copy(alpha = 0.45f))
                GuideStep(
                    icon = entry.icon,
                    accent = when (idx % 4) {
                        0 -> palette.tealPrimary
                        1 -> palette.blueSecondary
                        2 -> palette.amberWarning
                        else -> palette.emeraldSuccess
                    },
                    title = entry.title,
                    body = entry.body
                )
            }

            CommandTonalButton(
                text = strings.helpBatteryBtn,
                icon = Icons.Default.BatteryChargingFull,
                accent = palette.tealPrimary,
                onClick = {
                    runCatching {
                        context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context))
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("help_battery_settings_btn")
            )
        }
    }
}

@Composable
fun AboutAndDeveloperSection(
    uiLanguage: UiLanguage
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var foundUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

    val contactHeading = when (uiLanguage) {
        UiLanguage.BANGLA -> "ডেভেলপার ও যোগাযোগ"
        UiLanguage.BANGLISH -> "Developer & Contact"
        UiLanguage.ENGLISH -> "Developer & Contact"
    }
    val devRole = when (uiLanguage) {
        UiLanguage.BANGLA -> "নির্মাতা ও ডেভেলপার • Focus Master"
        UiLanguage.BANGLISH -> "Creator & Developer • Focus Master"
        UiLanguage.ENGLISH -> "Creator & Developer • Focus Master"
    }
    val openLinkError = when (uiLanguage) {
        UiLanguage.BANGLA -> "লিংকটি খোলা যায়নি।"
        UiLanguage.BANGLISH -> "Link-ta khola jayni."
        UiLanguage.ENGLISH -> "Unable to open link."
    }

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, openLinkError, Toast.LENGTH_SHORT).show()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Developer & Contact Card
        Surface(
            color = palette.card,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.9.dp, palette.blueSecondary.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("about_developer_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(2.dp, palette.blueSecondary.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_developer_mostafizar),
                            contentDescription = DEV_NAME,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(1.08f)
                                .clip(CircleShape)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = contactHeading,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.blueSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = DEV_NAME,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = devRole,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }

                // Telegram, WhatsApp & Linktree in one clean row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DevContactChipButton(
                        label = "Telegram",
                        icon = Icons.AutoMirrored.Filled.Send,
                        accent = palette.blueSecondary,
                        onClick = { openExternalUrl(DEV_TELEGRAM_URL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dev_telegram_btn")
                    )
                    DevContactChipButton(
                        label = "WhatsApp",
                        painter = painterResource(id = R.drawable.ic_whatsapp),
                        accent = palette.emeraldSuccess,
                        onClick = { openExternalUrl(DEV_WHATSAPP_URL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dev_whatsapp_btn")
                    )
                    DevContactChipButton(
                        label = "Linktree",
                        icon = Icons.Default.Link,
                        accent = palette.tealPrimary,
                        onClick = { openExternalUrl(DEV_LINKTREE_URL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dev_linktree_btn")
                    )
                }
            }
        }

        // App Info & Policies
        CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Info, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(19.dp))
                Text(strings.helpAboutTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            AboutInfoRow(strings.helpAboutAppLabel, "Focus Master")
            AboutInfoRow(strings.helpAboutVersionLabel, "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
            AboutInfoRow(strings.helpAboutDevLabel, DEV_NAME)
            AboutInfoRow("Website", "focusmaster-app.vercel.app")
            AboutInfoRow(strings.helpAboutPhilosophyLabel, strings.helpAboutPhilosophyValue)
            AboutInfoRow(strings.helpAboutPrivacyLabel, strings.helpAboutPrivacyValue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommandTonalButton(
                    text = when (uiLanguage) {
                        UiLanguage.BANGLA -> "ওয়েবসাইট"
                        UiLanguage.BANGLISH -> "Website"
                        UiLanguage.ENGLISH -> "Website"
                    },
                    icon = Icons.Default.Language,
                    accent = palette.tealPrimary,
                    onClick = { openExternalUrl(FOCUS_MASTER_WEBSITE_URL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_official_website_btn")
                )
                CommandTonalButton(
                    text = when (uiLanguage) {
                        UiLanguage.BANGLA -> "ওয়েব ড্যাশবোর্ড"
                        UiLanguage.BANGLISH -> "Web Dashboard"
                        UiLanguage.ENGLISH -> "Web Dashboard"
                    },
                    icon = Icons.Default.Dashboard,
                    accent = palette.blueSecondary,
                    onClick = { openExternalUrl(AppUpdateChecker.WEB_DASHBOARD_URL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_web_dashboard_btn")
                )
            }
            CommandTonalButton(
                text = when (uiLanguage) {
                    UiLanguage.BANGLA -> if (isCheckingUpdate) "আপডেট চেক হচ্ছে..." else "আপডেট চেক করুন"
                    UiLanguage.BANGLISH -> if (isCheckingUpdate) "Checking..." else "Check for Updates"
                    UiLanguage.ENGLISH -> if (isCheckingUpdate) "Checking..." else "Check for Updates"
                },
                icon = Icons.Default.SystemUpdate,
                accent = palette.emeraldSuccess,
                enabled = !isCheckingUpdate,
                onClick = {
                    if (isCheckingUpdate) return@CommandTonalButton
                    isCheckingUpdate = true
                    scope.launch {
                        val result = AppUpdateChecker.checkForUpdate(context, ignoreDismissed = true)
                        isCheckingUpdate = false
                        when (result) {
                            is UpdateCheckResult.Available -> foundUpdate = result.info
                            is UpdateCheckResult.UpToDate -> {
                                val msg = when (uiLanguage) {
                                    UiLanguage.BANGLA -> "আপনি সর্বশেষ ভার্সন (v${result.currentVersion}) ব্যবহার করছেন।"
                                    UiLanguage.BANGLISH -> "Apni latest version (v${result.currentVersion}) use korchen."
                                    UiLanguage.ENGLISH -> "You're on the latest version (v${result.currentVersion})."
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                            is UpdateCheckResult.Error -> {
                                val msg = when (uiLanguage) {
                                    UiLanguage.BANGLA -> "আপডেট চেক করা যায়নি। ইন্টারনেট সংযোগ দেখুন।"
                                    UiLanguage.BANGLISH -> "Update check kora jayni. Internet connection check korun."
                                    UiLanguage.ENGLISH -> "Couldn't check for updates. Please check your internet."
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .testTag("about_check_update_btn")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommandTonalButton(
                    text = "Privacy Policy",
                    icon = Icons.Default.PrivacyTip,
                    accent = palette.tealPrimary,
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_privacy_policy_btn")
                )
                CommandTonalButton(
                    text = "Terms of Use",
                    icon = Icons.Default.Gavel,
                    accent = palette.blueSecondary,
                    onClick = { showTermsDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_terms_btn")
                )
            }
        }

        // Update History
        CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.History, contentDescription = null, tint = palette.amberWarning, modifier = Modifier.size(19.dp))
                Text(strings.helpHistoryTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            ChangelogEntry(
                version = "v${BuildConfig.VERSION_NAME}",
                accent = palette.emeraldSuccess,
                notes = when (uiLanguage) {
                    UiLanguage.BANGLA ->
                        "নতুন ইন্টারেক্টিভ অ্যাপ ট্যুর, আলাদা Help ও About & Developer সেকশন, প্রোফাইল আইকনে মোড রঙের রিং, APK শেয়ার সাপোর্ট, স্পষ্ট রুটিন দিন সিলেকশন ও দ্রুত পারফরম্যান্স।"
                    UiLanguage.BANGLISH ->
                        "Notun animated app tour, alada Help ar About & Developer section, profile icon-e mode color ring, APK share support, clear routine day selection ar faster performance."
                    UiLanguage.ENGLISH ->
                        "Added animated app tour, separate Help and About & Developer sections, mode-colored profile ring, direct APK sharing, clearer routine day toggles, and performance optimizations."
                }
            )
            HorizontalDivider(color = palette.outline.copy(alpha = 0.45f))
            ChangelogEntry(
                version = "v2.2.0",
                accent = palette.tealPrimary,
                notes = strings.helpHistoryCurrentNotes
            )
        }
    }

    val updateInfo = foundUpdate
    if (updateInfo != null) {
        AppUpdateDialog(
            info = updateInfo,
            uiLanguage = uiLanguage,
            onUpdateNow = {
                AppUpdateChecker.openDownload(context, updateInfo)
                if (!updateInfo.forceUpdate) foundUpdate = null
            },
            onLater = { foundUpdate = null }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = palette.card,
            title = { Text("Privacy Policy", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Local-First Storage: Your tasks, subtasks, routines, focus sessions, daily logs, blocked-app preferences, and AI Coach history are stored locally on your device by default.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        "Optional Google Sign-In & Cloud Backup: If you choose to sign in with Google, Focus Master uses your verified account (UID, name, email, and profile photo) solely to store and restore your private backup in your own protected cloud workspace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        "Optional Google Drive Backup: If you connect Google Drive, Focus Master requests only the narrow drive.file permission, meaning it can solely create, view, and restore its own backup files inside the 'Focus Master Backups' folder in your Drive. Access tokens are never saved on disk or shared. Any Accountability Partner PIN you set is stored strictly locally on your device as a salted cryptographic hash and is never uploaded or synced.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        "Optional AI Coach Processing: When you send a message or request an optional proof review while Online mode is enabled, the prompt and relevant task summary are processed securely to generate your reply. You can switch to Offline mode anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        "Permissions: Usage Access and Display Over Other Apps are used strictly on-device to detect and block distracting apps you select. Notification permission is used for focus timers, task reminders, and routine alarms.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        "No Ads or Data Sale: Focus Master currently shows no third-party ads and never sells or shares your personal data with data brokers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        "Your Control & Deletion: You can export or import a JSON backup, clear local data on sign-out, or permanently delete your account and cloud backup at any time from Settings → Permissions & Cloud Backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = palette.card,
            title = { Text("Terms of Use", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Personal Productivity Tool: Focus Master is designed to help you manage tasks, build routines, track focus sessions, and limit distractions on your own device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        "Strict Mode & App Blocking: Blocking relies on standard Android permissions you grant. You remain responsible for keeping emergency, phone, messaging, and banking apps accessible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        "AI Coach Guidance: AI Coach suggestions are provided for personal motivation and organization and are not professional medical, legal, or financial advice. Destructive actions require your confirmation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        "Backups & Availability: Please keep periodic cloud or JSON backups before uninstalling the app or changing devices. Cloud backup and online AI features require an active internet connection.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) { Text("Close") }
            }
        )
    }
}

private fun buildHelpGuideEntries(lang: UiLanguage): List<GuideEntry> = when (lang) {
    UiLanguage.BANGLA -> listOf(
        GuideEntry(Icons.Default.Dashboard, "১. হোম ও প্রোফাইল রিং", "হোম ট্যাবে আজকের অগ্রগতি, ফোকাস মিনিট, রুটিন ও দ্রুত শর্টকাট পাবেন। উপরের প্রোফাইল আইকনের গোল রঙ ও ডট দেখে বুঝবেন কোন মোড চলছে (টিল = Normal, নীল = Strict, কমলা = Hard, লাল = Ironclad)।"),
        GuideEntry(Icons.Default.Checklist, "২. টাস্ক ও প্রুফ", "Tasks ট্যাবে গিয়ে + বাটনে ক্লিক করে সময়, সাবটাস্ক ও প্রায়োরিটিসহ কাজ যোগ করুন। ছবি বা স্ক্রিনশট প্রুফ চালু রাখলে আসল প্রমাণ ছাড়া কাজ বন্ধ হবে না।"),
        GuideEntry(Icons.Default.Timer, "৩. ফোকাস টাইমার", "Focus ট্যাব থেকে ডিপ ওয়ার্ক টাইমার চালু করুন। যে কাজের জন্য ফোকাস চলছে, সেই কাজ শেষ করলে ফোকাস সেশনও নিজে থেকেই শেষ হবে।"),
        GuideEntry(Icons.Default.Shield, "৪. অ্যাপ ব্লকার ও Ironclad", "Shield ট্যাবে গিয়ে বিরক্তিকর অ্যাপ ব্লক করুন, প্রতিদিনের সোশ্যাল লিমিট বসান, এবং Rules ট্যাব থেকে আপনার কঠোরতা মোড বেছে নিন।"),
        GuideEntry(Icons.Default.Alarm, "৫. রুটিন ও অ্যালার্ম", "Home → Routine থেকে প্রতিদিনের বা সাপ্তাহিক রুটিন ব্লক, অ্যালার্ম ও ভয়েস কলআউট সেট করুন। সব দিন সিলেক্ট থাকা অবস্থায় 'প্রতিদিন'-এ আবার ক্লিক করলে সব আনমার্ক হবে।"),
        GuideEntry(Icons.Default.Psychology, "৬. AI কোচ ও পার্সোনাল অ্যাসিস্ট্যান্ট", "AI Coach ট্যাবে উপরে Coach ও Assistant বেছে নিন। Coach ফোকাসে রাখে; Assistant অ্যাপ খোলে, YouTube গান চালায়, অ্যালার্ম/ম্যাপস খোলে এবং মেসেজ বা স্ক্রিনশট পড়ে।"),
        GuideEntry(Icons.Default.Share, "৭. ব্যাকআপ ও APK শেয়ার", "Settings থেকে Google Cloud/Drive বা JSON ব্যাকআপ নিন। অ্যাপটি বন্ধুদের দিতে চাইলে Settings → Share Focus Master থেকে সরাসরি APK ফাইল পাঠাতে পারবেন।")
    )
    UiLanguage.BANGLISH -> listOf(
        GuideEntry(Icons.Default.Dashboard, "1. Home & Profile Ring", "Home tab-e ajker progress, focus minute, routine ar shortcut paben. Profile icon-er round ring ar dot dekhei bujhben kon mode chalu ache (Teal = Normal, Blue = Strict, Amber = Hard, Red = Ironclad)."),
        GuideEntry(Icons.Default.Checklist, "2. Tasks & Proof", "Tasks tab-e + button diye somoy, subtask ar priority soho kaj add korun. Photo ba screenshot proof chalu rakhle asol proman chara task complete hobe na."),
        GuideEntry(Icons.Default.Timer, "3. Focus Timer", "Focus tab theke deep work timer chalu korun. Je task-er jonno focus chalu ache, sheta shesh korle focus session-o automatically bondho hobe."),
        GuideEntry(Icons.Default.Shield, "4. App Blocker & Ironclad", "Shield tab-e distracting app block korun, daily social limit bosan, ar Rules tab theke discipline mode change korun."),
        GuideEntry(Icons.Default.Alarm, "5. Routine & Alarms", "Home → Routine theke daily/weekly routine block, alarm ar voice reminder set korun. Sob din selected thakle 'Every Day'-te abar tap korle sob unmark hobe."),
        GuideEntry(Icons.Default.Psychology, "6. AI Coach & Assistant", "AI Coach tab-e Coach o Assistant switch korte parben. Coach focus-e rakhe; Assistant app khola, YouTube song, alarm, maps ar message/photo porar kaj kore."),
        GuideEntry(Icons.Default.Share, "7. Backup & Share APK", "Settings theke Google Cloud/Drive ba JSON backup nin. Bondhuder pathate chaile Settings → Share Focus Master theke direct APK file share korun.")
    )
    UiLanguage.ENGLISH -> listOf(
        GuideEntry(Icons.Default.Dashboard, "1. Home & Profile Mode Ring", "See daily progress, focus time, active routine, and shortcuts on Home. Your profile avatar ring and dot reflect your active mode (Teal = Normal, Blue = Strict, Amber = Hard, Red = Ironclad)."),
        GuideEntry(Icons.Default.Checklist, "2. Tasks & Proof", "Add timed tasks, priorities, and subtasks in Tasks. Turn on photo or screenshot proof when you want strict verification before closing a task."),
        GuideEntry(Icons.Default.Timer, "3. Focus Timer", "Start a deep work countdown in Focus with optional ambient audio. Completing the linked task automatically ends its active focus session."),
        GuideEntry(Icons.Default.Shield, "4. App Blocker & Ironclad", "Pick distracting apps and daily limits in Shield. Use the Rules tab to switch between Normal, Strict, Hard, or Ironclad protection."),
        GuideEntry(Icons.Default.Alarm, "5. Routine & Alarms", "Open Home → Routine to schedule time blocks, alarms, and voice callouts. When all days are selected, tap Every Day again to unmark them all."),
        GuideEntry(Icons.Default.Psychology, "6. AI Coach & Assistant", "Toggle between Coach (strict focus mentor) and Assistant (open apps, play YouTube songs, set alarms, search Maps, draft messages & read screenshots)."),
        GuideEntry(Icons.Default.Share, "7. Backup & Share APK", "Back up via Google Cloud, Google Drive, or JSON export in Settings. Use Settings → Share Focus Master to send the APK file directly to friends.")
    )
}

@Composable
private fun GuideStep(icon: ImageVector, accent: Color, title: String, body: String) {
    val palette = LocalFocusPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        CompactIconBadge(icon = icon, accent = accent, sizeDp = 30, iconSizeDp = 16)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.weight(0.4f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.6f))
    }
}

@Composable
private fun DevContactChipButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    painter: Painter? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when {
                painter != null -> Icon(
                    painter = painter,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                icon != null -> Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChangelogEntry(version: String, accent: Color, notes: String) {
    val palette = LocalFocusPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StatusPill(text = version, accent = accent)
        Text(notes, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
    }
}
