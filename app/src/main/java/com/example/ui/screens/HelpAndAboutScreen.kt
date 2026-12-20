package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.blocker.EnforcementHealthEvaluator
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette

@Composable
fun HelpAndAboutScreen(
    onBack: (() -> Unit)? = null
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current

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
            item {
                GuideAndAboutCards()
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun GuideAndAboutCards() {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    val stepIcons = listOf(
        Icons.Default.BatteryChargingFull,
        Icons.Default.Shield,
        Icons.Default.Alarm,
        Icons.Default.CheckCircle,
        Icons.Default.Security
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // App Guide
        CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.MenuBook, contentDescription = null, tint = palette.tealPrimary)
                Text(strings.helpGuideTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            strings.helpGuideSteps.forEachIndexed { idx, step ->
                if (idx > 0) HorizontalDivider(color = palette.outline)
                GuideStep(
                    icon = stepIcons.getOrElse(idx) { Icons.Default.Info },
                    title = step.title,
                    body = step.body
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
                modifier = Modifier.fillMaxWidth()
            )
        }

        // About Info
        CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Info, contentDescription = null, tint = palette.blueSecondary)
                Text(strings.helpAboutTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            AboutInfoRow(strings.helpAboutAppLabel, "Focus Master")
            AboutInfoRow(strings.helpAboutVersionLabel, "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
            AboutInfoRow(strings.helpAboutDevLabel, "Focus Master Studio")
            AboutInfoRow(strings.helpAboutPhilosophyLabel, strings.helpAboutPhilosophyValue)
            AboutInfoRow(strings.helpAboutPrivacyLabel, strings.helpAboutPrivacyValue)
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
                    modifier = Modifier.weight(1f)
                )
                CommandTonalButton(
                    text = "Terms of Use",
                    icon = Icons.Default.Gavel,
                    accent = palette.blueSecondary,
                    onClick = { showTermsDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Update History
        CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.History, contentDescription = null, tint = palette.amberWarning)
                Text(strings.helpHistoryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            ChangelogEntry(
                version = "v${BuildConfig.VERSION_NAME}",
                accent = palette.emeraldSuccess,
                notes = strings.helpHistoryCurrentNotes
            )
            HorizontalDivider(color = palette.outline)
            ChangelogEntry(
                version = "v2.1.0",
                accent = palette.tealPrimary,
                notes = strings.helpHistoryPrevNotes
            )
        }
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
                        "No Ads or Data Sale: Focus Master shows no third-party ads and never sells or shares your personal data with data brokers.",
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

@Composable
private fun GuideStep(icon: ImageVector, title: String, body: String) {
    val palette = LocalFocusPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.padding(top = 2.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
private fun ChangelogEntry(version: String, accent: Color, notes: String) {
    val palette = LocalFocusPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StatusPill(text = version, accent = accent)
        Text(notes, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
    }
}
