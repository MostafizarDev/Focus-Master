package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ai.OverrideJudgeVerdict
import com.example.ai.VerifiedGeminiModels
import com.example.blocker.EnforcementHealthEvaluator
import com.example.blocker.IroncladChallengeEngine
import com.example.coach.OfflineHeadmasterBank
import com.example.data.local.UserSettings
import com.example.model.AppThemeStyle
import com.example.model.BlockingLevel
import com.example.model.CoachLanguage
import com.example.model.CoachPersonaMode
import com.example.model.DisciplineMode
import com.example.model.ProofSystemMode
import com.example.model.UiLanguage
import com.example.model.VoiceGenderPreference
import com.example.model.VoiceProfile
import com.example.sync.DriveBackupFile
import com.example.sync.SyncUserProfile
import com.example.ui.components.AppWalkthroughTourDialog
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.GoogleProfileAvatar
import com.example.ui.components.disciplineModeColor
import com.example.ui.components.shareFocusMasterApk
import com.example.ui.components.shareFocusMasterApp
import com.example.ui.components.IroncladUnlockDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.StrictGuardUnlockDialog
import com.example.ui.components.WebPairDialog
import com.example.ui.components.canAuthenticateWithDevice
import com.example.ui.components.focusRankForScore
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.ui.theme.paletteFor
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    state: MainUiState,
    modelProbeResult: String?,
    syncUserProfile: SyncUserProfile?,
    isSyncing: Boolean = false,
    pendingAccountSwitchUid: String? = null,
    syncMessage: String?,
    onBack: (() -> Unit)? = null,
    onOpenHelp: () -> Unit = {},
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onTestTtsVoice: (CoachLanguage) -> Unit,
    onPreviewVoiceProfile: (VoiceProfile) -> Unit = {},
    onTestGeminiModel: (String) -> Unit,
    onRefreshPermissions: () -> Unit,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: (Boolean) -> Unit,
    onResolveAccountSwitch: (Boolean) -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onBackupToCloud: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onExportJsonBackup: suspend () -> Result<Uri>,
    onImportJsonBackup: (Uri) -> Unit = {},
    isDriveBusy: Boolean = false,
    driveMessage: String? = null,
    driveBackups: List<DriveBackupFile> = emptyList(),
    pendingDriveAuthIntent: IntentSender? = null,
    onDriveBackupNow: () -> Unit = {},
    onDriveRestoreList: () -> Unit = {},
    onDriveRestoreFile: (DriveBackupFile) -> Unit = {},
    onDriveAuthResult: (Intent?) -> Unit = {},
    onConsumeDriveAuthIntent: () -> Unit = {},
    onDismissDriveBackups: () -> Unit = {},
    onToggleDriveAutoBackup: (Boolean) -> Unit = {},
    onJudgeOverrideReason: suspend (String, String) -> OverrideJudgeVerdict? = { _, _ -> null },
    lastOverrideReason: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val settings = state.settings
    var expandedSection by remember { mutableIntStateOf(0) }
    var showAdvancedAi by remember { mutableStateOf(false) }
    var pendingDisciplineMode by remember { mutableStateOf<DisciplineMode?>(null) }
    var pendingGuardDisableSchedule by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showDeleteStep1 by remember { mutableStateOf(false) }
    var showDeleteStep2 by remember { mutableStateOf(false) }
    var deleteConfirmInput by remember { mutableStateOf("") }
    var showShareDialog by remember { mutableStateOf(false) }
    var showWebPairDialog by remember { mutableStateOf(false) }
    var isPreparingApk by remember { mutableStateOf(false) }
    var showAppTour by remember { mutableStateOf(false) }
    val hasDeviceLock = remember(context) { canAuthenticateWithDevice(context) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        onDriveAuthResult(result.data)
    }

    LaunchedEffect(pendingDriveAuthIntent) {
        val sender = pendingDriveAuthIntent ?: return@LaunchedEffect
        onConsumeDriveAuthIntent()
        runCatching {
            driveAuthLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }.onFailure {
            Toast.makeText(context, "Unable to open Google Drive permission prompt.", Toast.LENGTH_SHORT).show()
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportJsonBackup(uri)
        }
    }

    val lastSyncLabel = remember(settings.lastCloudSyncAtMillis) {
        if (settings.lastCloudSyncAtMillis > 0L) {
            "Last backup: " + SimpleDateFormat("MMM dd, hh:mm a", Locale.US)
                .format(Date(settings.lastCloudSyncAtMillis))
        } else {
            null
        }
    }

    val snap = state.enforcementHealth?.snapshot
    val grantedCount = listOf(
        snap?.hasUsageAccess == true,
        snap?.hasOverlayPermission == true,
        snap?.hasNotificationPermission == true,
        snap?.isBatteryOptimizationExempt == true
    ).count { it }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.settingsTitle,
            subtitle = "${settings.uiLanguage.label} • ${settings.appThemeStyle.label}",
            leadingIcon = Icons.Default.Settings,
            titleBlockBox = true,
            onBack = onBack,
            backContentDescription = strings.backToMore
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // 0. Account & Cloud Sync Profile Card
            item {
                CommandGlassCard(
                    borderColor = if (syncUserProfile != null) palette.emeraldSuccess.copy(alpha = 0.45f) else palette.tealPrimary.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_account_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GoogleProfileAvatar(
                            photoUrl = syncUserProfile?.photoUrl,
                            displayName = syncUserProfile?.displayName,
                            email = syncUserProfile?.email,
                            sizeDp = 58,
                            isSignedIn = syncUserProfile != null,
                            showVerifiedDot = true,
                            dotRingColor = palette.card,
                            statusAccentColor = disciplineModeColor(settings.disciplineMode)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = syncUserProfile?.displayName?.takeIf { it.isNotBlank() }
                                        ?: if (syncUserProfile != null) "Focus Master Account" else "Cloud Sync & Backup",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (syncUserProfile != null) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = "Verified Google account",
                                        tint = palette.emeraldSuccess,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = syncUserProfile?.email?.takeIf { it.isNotBlank() }
                                    ?: "Sign in with Google to back up tasks & settings",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (syncUserProfile != null) {
                                Text(
                                    text = "${focusRankForScore(state.focusScore.totalScore)} • ${state.focusScore.totalScore}/100 • ${state.streakDays}d streak",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.tealPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (lastSyncLabel != null) {
                                    Text(
                                        text = lastSyncLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.emeraldSuccess,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        StatusPill(
                            text = if (syncUserProfile != null) "Synced" else "Local",
                            accent = if (syncUserProfile != null) palette.emeraldSuccess else palette.blueSecondary,
                            icon = if (syncUserProfile != null) Icons.Default.CloudDone else null
                        )
                    }
                    if (syncUserProfile == null) {
                        CommandPrimaryButton(
                            text = strings.settingsGoogleSignInBtn,
                            icon = Icons.Default.CloudUpload,
                            loading = isSyncing,
                            onClick = onSignInGoogle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_card_signin_btn")
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CommandPrimaryButton(
                                text = strings.settingsBackupNowBtn,
                                icon = Icons.Default.CloudUpload,
                                loading = isSyncing,
                                onClick = onBackupToCloud,
                                modifier = Modifier.weight(1f)
                            )
                            CommandTonalButton(
                                text = strings.settingsRestoreBtn,
                                icon = Icons.Default.CloudDownload,
                                accent = palette.blueSecondary,
                                loading = isSyncing,
                                onClick = onRestoreFromCloud,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val connectPcLabel = when (settings.uiLanguage) {
                            UiLanguage.BANGLA -> "PC / Web কানেক্ট করুন (QR ও Key)"
                            UiLanguage.BANGLISH -> "Connect PC / Web (QR & Key)"
                            UiLanguage.ENGLISH -> "Connect PC / Web (QR & Temp Key)"
                        }
                        CommandTonalButton(
                            text = connectPcLabel,
                            icon = Icons.Default.QrCode2,
                            accent = palette.tealPrimary,
                            onClick = { showWebPairDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_connect_pc_btn")
                        )
                    }
                    if (!syncMessage.isNullOrBlank()) {
                        Text(syncMessage, style = MaterialTheme.typography.labelSmall, color = palette.blueSecondary)
                    }
                }
            }

            // 1. Theme & Language
            item {
                CollapsibleSettingsCard(
                    title = strings.appearanceThemeSection,
                    summary = "${settings.uiLanguage.label} • ${settings.appThemeStyle.label}",
                    icon = Icons.Default.Palette,
                    accent = palette.tealPrimary,
                    expanded = expandedSection == 0,
                    onToggle = { expandedSection = if (expandedSection == 0) -1 else 0 }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Translate, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(18.dp))
                        Text(strings.uiLanguageLabel, style = MaterialTheme.typography.labelLarge)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.uiLanguage == lang,
                                onClick = { onUpdateSettings { it.copy(uiLanguage = lang) } },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("settings_lang_${lang.name}")
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(18.dp))
                        Text(strings.colorThemeLabel, style = MaterialTheme.typography.labelLarge)
                    }
                    ThemeSelectorGallery(
                        selectedTheme = settings.appThemeStyle,
                        onSelectTheme = { theme -> onUpdateSettings { it.copy(appThemeStyle = theme) } },
                        testTagPrefix = "settings_theme"
                    )
                }
            }

            // 2. Discipline & Blocking Rules
            item {
                CollapsibleSettingsCard(
                    title = strings.disciplinePolicySection,
                    summary = "${settings.disciplineMode.shortLabel} • ${settings.blockingLevel.label.substringBefore(" (")}",
                    icon = Icons.Default.Shield,
                    accent = palette.crimsonError,
                    expanded = expandedSection == 1,
                    onToggle = { expandedSection = if (expandedSection == 1) -1 else 1 }
                ) {
                    Text("Discipline Mode", style = MaterialTheme.typography.labelLarge)
                    val modeRows = remember {
                        listOf(
                            DisciplineMode.NORMAL,
                            DisciplineMode.STRICT,
                            DisciplineMode.DEEP_FOCUS,
                            DisciplineMode.IRONCLAD
                        ).chunked(2)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        modeRows.forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowModes.forEach { mode ->
                                    val selected = settings.disciplineMode == mode
                                    val (modeIcon, modeAccent) = when (mode) {
                                        DisciplineMode.NORMAL -> Icons.Default.Shield to palette.tealPrimary
                                        DisciplineMode.STRICT -> Icons.Default.Bolt to palette.blueSecondary
                                        DisciplineMode.DEEP_FOCUS -> Icons.Default.LocalFireDepartment to palette.amberWarning
                                        DisciplineMode.IRONCLAD -> Icons.Default.GppGood to palette.crimsonError
                                    }
                                    Surface(
                                        onClick = {
                                            if (IroncladChallengeEngine.isDowngrade(settings.disciplineMode, mode)) {
                                                pendingDisciplineMode = mode
                                            } else {
                                                onUpdateSettings { it.copy(disciplineMode = mode) }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) modeAccent.copy(alpha = 0.16f) else palette.surface,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 0.75.dp,
                                            color = if (selected) modeAccent else palette.outline.copy(alpha = 0.65f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("settings_discipline_${mode.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = modeIcon,
                                                contentDescription = null,
                                                tint = if (selected) modeAccent else palette.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = mode.shortLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (selected) modeAccent else palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Selected mode",
                                                    tint = modeAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Surface(
                        color = palette.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.75.dp, palette.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = settings.disciplineMode.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    Text("Blocking Level", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BlockingLevel.entries.forEach { level ->
                            FilterChip(
                                selected = settings.blockingLevel == level,
                                onClick = { onUpdateSettings { it.copy(blockingLevel = level) } },
                                label = { Text(level.label) }
                            )
                        }
                    }
                    Text("Proof System", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProofSystemMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.proofSystemMode == mode,
                                onClick = { onUpdateSettings { it.copy(proofSystemMode = mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Blocking Schedule (${formatHourLabel(settings.blockingStartHour)}–${formatHourLabel(settings.blockingEndHour)})",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.blockingScheduleEnabled,
                            onCheckedChange = { enabled ->
                                if (!enabled && IroncladChallengeEngine.isIroncladActive(settings)) {
                                    pendingGuardDisableSchedule = true
                                } else {
                                    onUpdateSettings { it.copy(blockingScheduleEnabled = enabled) }
                                }
                            }
                        )
                    }
                    AnimatedVisibility(visible = settings.blockingScheduleEnabled) {
                        HourRangeStepperRow(
                            startHour = settings.blockingStartHour,
                            endHour = settings.blockingEndHour,
                            startLabel = "Start hour",
                            endLabel = "End hour",
                            onStartChange = { h -> onUpdateSettings { it.copy(blockingStartHour = h) } },
                            onEndChange = { h -> onUpdateSettings { it.copy(blockingEndHour = h) } }
                        )
                    }
                    val goalLabel = if (settings.dailyFocusGoalMinutes % 60 == 0) {
                        "${settings.dailyFocusGoalMinutes / 60}h"
                    } else {
                        "${settings.dailyFocusGoalMinutes}m"
                    }
                    Text("Daily Focus Goal ($goalLabel)", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(60, 120, 180, 240, 300).forEach { mins ->
                            FilterChip(
                                selected = settings.dailyFocusGoalMinutes == mins,
                                onClick = { onUpdateSettings { it.copy(dailyFocusGoalMinutes = mins) } },
                                label = { Text("${mins / 60}h") },
                                modifier = Modifier.testTag("settings_focus_goal_$mins")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Auto-start Shield during Focus", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Turn on App Blocker automatically when a focus timer starts",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = settings.autoStartGuardOnFocus,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoStartGuardOnFocus = enabled) } },
                            modifier = Modifier.testTag("settings_auto_start_guard_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Keep Screen On during Focus", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Prevent display from sleeping while viewing the active focus timer",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = settings.keepScreenOnDuringFocus,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(keepScreenOnDuringFocus = enabled) } },
                            modifier = Modifier.testTag("settings_keep_screen_on_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.protectWhatsappLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.allowEssentialCommunicationApps,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(allowEssentialCommunicationApps = enabled) } }
                        )
                    }
                    Text("Reminder (${settings.repeatReminderIntervalMinutes}m)", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 30, 60).forEach { mins ->
                            FilterChip(
                                selected = settings.repeatReminderIntervalMinutes == mins,
                                onClick = { onUpdateSettings { it.copy(repeatReminderIntervalMinutes = mins) } },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                    HorizontalDivider(color = palette.outline.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(18.dp))
                            Column {
                                Text("App Lock (Biometric / PIN)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (hasDeviceLock) {
                                        "Require fingerprint, face, or PIN after leaving the app"
                                    } else {
                                        "Set a screen lock in Android Settings to enable"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.appLockEnabled && hasDeviceLock,
                            enabled = hasDeviceLock || settings.appLockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !hasDeviceLock) {
                                    Toast.makeText(context, "Set a phone PIN, pattern, or biometric lock first.", Toast.LENGTH_SHORT).show()
                                } else {
                                    onUpdateSettings { it.copy(appLockEnabled = enabled) }
                                }
                            },
                            modifier = Modifier.testTag("settings_app_lock_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Screenshot Protection", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Block screenshots and hide preview in recent apps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.screenshotProtectionEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(screenshotProtectionEnabled = enabled) } },
                            modifier = Modifier.testTag("settings_screenshot_guard_switch")
                        )
                    }
                }
            }

            // 3. Coach Voice & Advanced AI
            item {
                CollapsibleSettingsCard(
                    title = strings.headmasterVoiceSection,
                    summary = "${settings.coachPersonaMode.label} • ${settings.ttsLanguage.label} • ${if (settings.ttsEnabled) "ON" else "OFF"}",
                    icon = Icons.Default.RecordVoiceOver,
                    accent = palette.blueSecondary,
                    expanded = expandedSection == 2,
                    onToggle = { expandedSection = if (expandedSection == 2) -1 else 2 }
                ) {
                    Text("AI Mode", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoachPersonaMode.entries.forEach { persona ->
                            FilterChip(
                                selected = settings.coachPersonaMode == persona,
                                onClick = { onUpdateSettings { it.copy(coachPersonaMode = persona) } },
                                label = { Text(persona.label) },
                                modifier = Modifier.testTag("settings_ai_persona_${persona.name}")
                            )
                        }
                    }
                    Text(
                        text = settings.coachPersonaMode.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))
                    run {
                        val googleFirst = OfflineHeadmasterBank.resolveUserFirstName("", syncUserProfile?.displayName)
                        var nameDraft by remember(settings.preferredUserName) {
                            mutableStateOf(settings.preferredUserName)
                        }
                        val activeCallName = OfflineHeadmasterBank.resolveUserFirstName(
                            settings.preferredUserName,
                            syncUserProfile?.displayName
                        )
                        val nameHelper = when (settings.uiLanguage) {
                            UiLanguage.BANGLA -> if (activeCallName.isNotEmpty()) {
                                "AI Coach, Assistant ও অ্যালার্ম এখন তোমাকে '$activeCallName' বলে ডাকবে। খালি রাখলে Google নাম ব্যবহার হবে।"
                            } else {
                                "AI Coach, Assistant ও অ্যালার্মে যে নামে ডাকতে চাও তা লিখো (যেমন: Fizar)।"
                            }
                            UiLanguage.BANGLISH -> if (activeCallName.isNotEmpty()) {
                                "AI Coach, Assistant o alarm ekhon tomake '$activeCallName' bole dakbe. Khali rakhle Google name use hobe."
                            } else {
                                "Je name e AI tomake dakbe sheta likho (jemon: Mostafizar ba Fizar)."
                            }
                            UiLanguage.ENGLISH -> if (activeCallName.isNotEmpty()) {
                                "AI Coach, Assistant & alarms will call you '$activeCallName'. Leave blank to use your Google first name."
                            } else {
                                "Enter a name or nickname for AI Coach, Assistant & voice alarms (e.g. Fizar)."
                            }
                        }
                        Text(
                            text = when (settings.uiLanguage) {
                                UiLanguage.BANGLA -> "তোমার নাম / ডাকনাম"
                                UiLanguage.BANGLISH -> "Tomar Name / Nickname"
                                UiLanguage.ENGLISH -> "Your Name / Nickname"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { if (it.length <= 30) nameDraft = it },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = palette.tealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            placeholder = {
                                Text(
                                    text = if (googleFirst.isNotEmpty()) "$googleFirst (Google)" else "e.g. Mostafizar or Fizar",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_preferred_name_input")
                        )
                        Text(
                            text = nameHelper,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    val trimmed = nameDraft.trim()
                                    onUpdateSettings { it.copy(preferredUserName = trimmed) }
                                    Toast.makeText(
                                        context,
                                        if (trimmed.isNotEmpty()) "Saved! AI will call you $trimmed" else "Using Google name automatically",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                enabled = nameDraft.trim() != settings.preferredUserName.trim(),
                                modifier = Modifier.testTag("settings_save_preferred_name_btn")
                            ) {
                                Text(
                                    text = when (settings.uiLanguage) {
                                        UiLanguage.BANGLA -> "সেভ করুন"
                                        else -> "Save Name"
                                    }
                                )
                            }
                            if (settings.preferredUserName.isNotBlank() && googleFirst.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        nameDraft = ""
                                        onUpdateSettings { it.copy(preferredUserName = "") }
                                        Toast.makeText(
                                            context,
                                            "Reset to Google name ($googleFirst)",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.testTag("settings_reset_google_name_btn")
                                ) {
                                    Text("Use Google ($googleFirst)")
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.coachVoiceLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.ttsEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(ttsEnabled = enabled) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(18.dp))
                            Column {
                                Text("AI Natural Voice (Teacher / Emotional)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Realistic expressive voice online; falls back to device voice offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.aiNaturalVoiceEnabled,
                            enabled = settings.ttsEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(aiNaturalVoiceEnabled = enabled) } },
                            modifier = Modifier.testTag("settings_ai_natural_voice_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.coachAutoSpeakSetting, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.autoSpeakCoachReplies,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoSpeakCoachReplies = enabled) } },
                            modifier = Modifier.testTag("auto_speak_coach_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Morning Briefing", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.autoMorningBriefingEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoMorningBriefingEnabled = enabled) } },
                            modifier = Modifier.testTag("auto_morning_briefing_switch")
                        )
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoachLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.ttsLanguage == lang,
                                onClick = { onUpdateSettings { it.copy(ttsLanguage = lang, coachLanguage = lang) } },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceGenderPreference.entries.forEach { pref ->
                            FilterChip(
                                selected = settings.ttsGenderPreference == pref,
                                onClick = { onUpdateSettings { it.copy(ttsGenderPreference = pref) } },
                                label = { Text(pref.label) }
                            )
                        }
                    }
                    Text(
                        text = "Voice Style: ${settings.voiceProfile.label}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = settings.voiceProfile.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceProfile.entries.forEach { profile ->
                            FilterChip(
                                selected = settings.voiceProfile == profile,
                                onClick = {
                                    onUpdateSettings { it.copy(voiceProfile = profile) }
                                    onPreviewVoiceProfile(profile)
                                },
                                label = { Text(profile.shortLabel) },
                                modifier = Modifier.testTag("voice_profile_chip_${profile.name.lowercase()}")
                            )
                        }
                    }
                    Text("Speed: ${"%.1fx".format(settings.ttsSpeechRate)} • Vol: ${(settings.ttsVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.ttsSpeechRate,
                        onValueChange = { rate -> onUpdateSettings { it.copy(ttsSpeechRate = rate) } },
                        valueRange = 0.6f..1.5f
                    )
                    Slider(
                        value = settings.ttsVolume,
                        onValueChange = { vol -> onUpdateSettings { it.copy(ttsVolume = vol) } },
                        valueRange = 0.2f..1.0f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quiet Hours (${formatHourLabel(settings.quietHoursStartHour)}–${formatHourLabel(settings.quietHoursEndHour)})",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.quietHoursEnabled,
                            onCheckedChange = { q -> onUpdateSettings { it.copy(quietHoursEnabled = q) } }
                        )
                    }
                    AnimatedVisibility(visible = settings.quietHoursEnabled) {
                        HourRangeStepperRow(
                            startHour = settings.quietHoursStartHour,
                            endHour = settings.quietHoursEndHour,
                            startLabel = "Quiet from",
                            endLabel = "Quiet until",
                            onStartChange = { h -> onUpdateSettings { it.copy(quietHoursStartHour = h) } },
                            onEndChange = { h -> onUpdateSettings { it.copy(quietHoursEndHour = h) } }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CommandTonalButton(
                            text = strings.settingsTestBanglaVoice,
                            accent = palette.tealPrimary,
                            onClick = { onTestTtsVoice(CoachLanguage.BENGALI) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_bengali_tts_btn")
                        )
                        CommandTonalButton(
                            text = strings.settingsTestEnglishVoice,
                            accent = palette.blueSecondary,
                            onClick = { onTestTtsVoice(CoachLanguage.ENGLISH) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CommandTonalButton(
                        text = strings.settingsVoicePacksBtn,
                        accent = palette.blueSecondary,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(color = palette.outline)

                    // Advanced AI Model tucked cleanly behind toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { showAdvancedAi = !showAdvancedAi }
                            .padding(vertical = 4.dp)
                            .testTag("settings_advanced_ai_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Psychology, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(18.dp))
                            Text(strings.settingsAdvancedAiLabel, style = MaterialTheme.typography.labelLarge)
                        }
                        Icon(
                            imageVector = if (showAdvancedAi) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }
                    AnimatedVisibility(visible = showAdvancedAi) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Primary Model", style = MaterialTheme.typography.labelLarge)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                VerifiedGeminiModels.supported.forEach { model ->
                                    val isSelected = settings.primaryGeminiModel == model.id
                                    val accent = if (model.requiresBilling) palette.amberWarning else palette.tealPrimary
                                    Surface(
                                        onClick = { onUpdateSettings { it.copy(primaryGeminiModel = model.id) } },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) accent.copy(alpha = 0.14f) else palette.surface,
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 0.75.dp,
                                            color = if (isSelected) accent else palette.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_ai_model_${model.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = model.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                StatusPill(
                                                    text = if (model.requiresBilling) "Blaze" else "Free",
                                                    accent = if (model.requiresBilling) palette.amberWarning else palette.emeraldSuccess
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = "Selected model",
                                                        tint = accent,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = model.note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary
                                            )
                                            Text(
                                                text = model.id,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                            Text("Fallback Model (Auto-switch on limit)", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VerifiedGeminiModels.freeSupported.forEach { model ->
                                    FilterChip(
                                        selected = settings.fallbackGeminiModel == model.id,
                                        onClick = { onUpdateSettings { it.copy(fallbackGeminiModel = model.id) } },
                                        label = { Text(model.label) },
                                        modifier = Modifier.testTag("settings_ai_fallback_${model.id}")
                                    )
                                }
                            }
                            Text(
                                text = "If a model hits a rate limit or timeout, the app automatically switches across the other free models.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            CommandTonalButton(
                                text = "Test AI Connection",
                                accent = palette.tealPrimary,
                                onClick = { onTestGeminiModel(settings.primaryGeminiModel) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("test_gemini_model_btn")
                            )
                            if (!modelProbeResult.isNullOrBlank()) {
                                Text(modelProbeResult, style = MaterialTheme.typography.bodySmall, color = palette.blueSecondary)
                            }
                        }
                    }
                }
            }

            // 4. Permissions & Cloud Backup
            item {
                CollapsibleSettingsCard(
                    title = "${strings.permissionsSection} & ${strings.cloudSyncSection}",
                    summary = "$grantedCount/4 ${strings.permOk} • ${if (syncUserProfile != null) "Synced" else "Local"}",
                    icon = Icons.Default.CloudUpload,
                    accent = palette.emeraldSuccess,
                    expanded = expandedSection == 3,
                    onToggle = { expandedSection = if (expandedSection == 3) -1 else 3 }
                ) {
                    PermStatusLine(strings.permUsageAccess, snap?.hasUsageAccess == true) {
                        context.startActivity(EnforcementHealthEvaluator.usageAccessSettingsIntent(context))
                    }
                    PermStatusLine(strings.permOverlay, snap?.hasOverlayPermission == true) {
                        context.startActivity(EnforcementHealthEvaluator.overlaySettingsIntent(context))
                    }
                    PermStatusLine(strings.permNotifications, snap?.hasNotificationPermission == true) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context))
                        }
                    }
                    PermStatusLine(strings.permBattery, snap?.isBatteryOptimizationExempt == true) {
                        context.startActivity(EnforcementHealthEvaluator.batteryOptimizationSettingsIntent(context))
                    }

                    HorizontalDivider(color = palette.outline)

                    if (syncUserProfile != null) {
                        Text(
                            text = syncUserProfile.email ?: syncUserProfile.displayName ?: "Signed in",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.emeraldSuccess
                        )
                    }
                    if (syncUserProfile == null) {
                        CommandPrimaryButton(
                            text = strings.settingsGoogleSignInBtn,
                            icon = Icons.Default.CloudUpload,
                            loading = isSyncing,
                            onClick = onSignInGoogle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_signin_btn")
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CommandPrimaryButton(
                                text = strings.settingsBackupNowBtn,
                                loading = isSyncing,
                                onClick = onBackupToCloud,
                                modifier = Modifier.weight(1f)
                            )
                            CommandTonalButton(
                                text = strings.settingsRestoreBtn,
                                accent = palette.blueSecondary,
                                loading = isSyncing,
                                onClick = onRestoreFromCloud,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        CommandTonalButton(
                            text = strings.settingsSignOutBtn,
                            icon = Icons.Default.Logout,
                            accent = palette.amberWarning,
                            enabled = !isSyncing,
                            onClick = { showSignOutDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_signout_btn")
                        )
                        CommandTonalButton(
                            text = "Delete Account & Cloud Data",
                            icon = Icons.Default.DeleteForever,
                            accent = palette.crimsonError,
                            enabled = !isSyncing,
                            onClick = { showDeleteStep1 = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_account_btn")
                        )
                    }
                    if (!syncMessage.isNullOrBlank()) {
                        Text(syncMessage, style = MaterialTheme.typography.bodySmall, color = palette.blueSecondary)
                    }

                    HorizontalDivider(color = palette.outline)

                    // Google Drive Backup (User's own Gmail Drive -> Focus Master Backups folder)
                    val lastDriveLabel = remember(settings.lastDriveBackupAtMillis) {
                        if (settings.lastDriveBackupAtMillis > 0L) {
                            SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date(settings.lastDriveBackupAtMillis))
                        } else null
                    }
                    Surface(
                        color = palette.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.75.dp, palette.tealPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_google_drive_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (settings.uiLanguage) {
                                            UiLanguage.BANGLA -> "গুগল ড্রাইভ ব্যাকআপ"
                                            UiLanguage.BANGLISH -> "Google Drive Backup"
                                            UiLanguage.ENGLISH -> "Google Drive Backup"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = when (settings.uiLanguage) {
                                            UiLanguage.BANGLA -> "আপনার ড্রাইভের 'Focus Master Backups' ফোল্ডারে সেভ হয় (শুধু এই অ্যাপের ফাইল)"
                                            UiLanguage.BANGLISH -> "আপনার Drive-এর 'Focus Master Backups' folder-এ save হবে"
                                            UiLanguage.ENGLISH -> "Saved in your Drive's 'Focus Master Backups' folder (app files only)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                    if (lastDriveLabel != null) {
                                        Text(
                                            text = "Last Drive backup: $lastDriveLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.emeraldSuccess
                                        )
                                    }
                                }
                                StatusPill(
                                    text = if (settings.googleDriveConnected) "Connected" else "Ready",
                                    accent = if (settings.googleDriveConnected) palette.emeraldSuccess else palette.blueSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CommandPrimaryButton(
                                    text = if (settings.uiLanguage == UiLanguage.BANGLA) "ড্রাইভে ব্যাকআপ" else "Back up to Drive",
                                    icon = Icons.Default.CloudUpload,
                                    loading = isDriveBusy,
                                    onClick = onDriveBackupNow,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("drive_backup_now_btn")
                                )
                                CommandTonalButton(
                                    text = if (settings.uiLanguage == UiLanguage.BANGLA) "ড্রাইভ রিস্টোর" else "Restore Drive",
                                    icon = Icons.Default.CloudDownload,
                                    accent = palette.tealPrimary,
                                    loading = isDriveBusy,
                                    onClick = onDriveRestoreList,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("drive_restore_btn")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (settings.uiLanguage) {
                                        UiLanguage.BANGLA -> "প্রতিদিন অটো-ব্যাকআপ (ইন্টারনেট থাকলে)"
                                        UiLanguage.BANGLISH -> "প্রতিদিন Auto-Backup (Online থাকলে)"
                                        UiLanguage.ENGLISH -> "Auto-backup daily when online"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = settings.googleDriveAutoBackup,
                                    onCheckedChange = onToggleDriveAutoBackup,
                                    modifier = Modifier.testTag("drive_auto_backup_switch")
                                )
                            }
                            if (!driveMessage.isNullOrBlank()) {
                                Text(
                                    text = driveMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.tealPrimary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CommandTonalButton(
                            text = strings.settingsExportJsonBtn,
                            icon = Icons.Default.FileUpload,
                            accent = palette.blueSecondary,
                            onClick = {
                                scope.launch {
                                    onExportJsonBackup().onSuccess { uri ->
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_SUBJECT, "Focus Master Backup")
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            clipData = ClipData.newRawUri("Focus Master Backup", uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(sendIntent, strings.settingsExportJsonBtn))
                                        }.onFailure {
                                            Toast.makeText(context, "No app available to share backup file.", Toast.LENGTH_SHORT).show()
                                        }
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.localizedMessage ?: "Export failed.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_json_backup_btn")
                        )
                        CommandTonalButton(
                            text = "Import JSON",
                            icon = Icons.Default.FileDownload,
                            accent = palette.tealPrimary,
                            onClick = {
                                runCatching {
                                    importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                                }.onFailure {
                                    Toast.makeText(context, "Unable to open file picker.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_json_backup_btn")
                        )
                    }
                    Text(
                        text = strings.settingsPrivacyNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }

            // Support & Info Group Label
            item {
                val supportHeader = when (settings.uiLanguage) {
                    UiLanguage.BANGLA -> "সাহায্য ও তথ্য"
                    UiLanguage.BANGLISH -> "HELP & INFORMATION"
                    UiLanguage.ENGLISH -> "SUPPORT & INFO"
                }
                Text(
                    text = supportHeader,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textMuted,
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp)
                )
            }

            // 5. Help & App Guide (standalone)
            item {
                val helpSectionTitle = when (settings.uiLanguage) {
                    UiLanguage.BANGLA -> "সাহায্য ও অ্যাপ গাইড"
                    UiLanguage.BANGLISH -> "Help & App Guide"
                    UiLanguage.ENGLISH -> "Help & App Guide"
                }
                val helpSectionSummary = when (settings.uiLanguage) {
                    UiLanguage.BANGLA -> "অ্যানিমেটেড ট্যুর, কোথায় কী আছে ও টিপস"
                    UiLanguage.BANGLISH -> "Animated tour, kothay ki ache o tips"
                    UiLanguage.ENGLISH -> "Animated tour, where everything is & tips"
                }
                CollapsibleSettingsCard(
                    title = helpSectionTitle,
                    summary = helpSectionSummary,
                    icon = Icons.Default.MenuBook,
                    accent = palette.tealPrimary,
                    expanded = expandedSection == 4,
                    onToggle = { expandedSection = if (expandedSection == 4) -1 else 4 },
                    modifier = Modifier.testTag("settings_help_section")
                ) {
                    HelpGuideSection(
                        uiLanguage = settings.uiLanguage,
                        onStartTour = { showAppTour = true }
                    )
                }
            }

            // 6. About & Developer (standalone)
            item {
                val aboutSectionTitle = when (settings.uiLanguage) {
                    UiLanguage.BANGLA -> "অ্যাপ ও ডেভেলপার"
                    UiLanguage.BANGLISH -> "About & Developer"
                    UiLanguage.ENGLISH -> "About & Developer"
                }
                CollapsibleSettingsCard(
                    title = aboutSectionTitle,
                    summary = "Focus Master v${BuildConfig.VERSION_NAME} • Mostafizar Rahman",
                    icon = Icons.Default.Info,
                    accent = palette.blueSecondary,
                    expanded = expandedSection == 5,
                    onToggle = { expandedSection = if (expandedSection == 5) -1 else 5 },
                    modifier = Modifier.testTag("settings_about_developer_section")
                ) {
                    AboutAndDeveloperSection(uiLanguage = settings.uiLanguage)
                }
            }

            // 6. Share Focus Master
            item {
                val shareTitle = when (settings.uiLanguage) {
                    UiLanguage.BANGLA -> "Focus Master শেয়ার করুন"
                    UiLanguage.BANGLISH -> "Share Focus Master"
                    UiLanguage.ENGLISH -> "Share Focus Master"
                }
                val shareSubtitle = when (settings.uiLanguage) {
                    UiLanguage.BANGLA -> "সরাসরি APK ফাইল অথবা ডাউনলোড ও ওয়েবসাইট লিংক শেয়ার করুন"
                    UiLanguage.BANGLISH -> "Direct APK file ba download & website link share koro"
                    UiLanguage.ENGLISH -> "Send the APK file directly or share the download link"
                }
                val shareBtnText = when (settings.uiLanguage) {
                    UiLanguage.BANGLA -> "শেয়ার"
                    UiLanguage.BANGLISH -> "Share"
                    UiLanguage.ENGLISH -> "Share"
                }
                CommandGlassCard(
                    borderColor = palette.tealPrimary.copy(alpha = 0.35f),
                    onClick = { showShareDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_share_app_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CompactIconBadge(
                            icon = Icons.Default.Share,
                            accent = palette.tealPrimary,
                            sizeDp = 38,
                            iconSizeDp = 19
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = shareTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = shareSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        CommandTonalButton(
                            text = shareBtnText,
                            icon = Icons.Default.Share,
                            accent = palette.tealPrimary,
                            onClick = { showShareDialog = true },
                            modifier = Modifier.testTag("settings_share_app_btn")
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showShareDialog) {
        val dlgTitle = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "Focus Master শেয়ার করুন"
            UiLanguage.BANGLISH -> "Share Focus Master"
            UiLanguage.ENGLISH -> "Share Focus Master"
        }
        val dlgDesc = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "সরাসরি APK ফাইল পাঠাতে পারবেন অথবা প্রিভিউ টেক্সটসহ ডাউনলোড ও ওয়েবসাইট লিংক (focusmaster-app.vercel.app) শেয়ার করতে পারবেন।"
            UiLanguage.BANGLISH -> "Direct APK file pathate parben ba preview text soho download & website link (focusmaster-app.vercel.app) share korte parben."
            UiLanguage.ENGLISH -> "Send the installed APK file directly or share the official download & website link (focusmaster-app.vercel.app) with a short preview."
        }
        val apkBtnLabel = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "APK ফাইল শেয়ার করুন"
            UiLanguage.BANGLISH -> "Share APK File"
            UiLanguage.ENGLISH -> "Share APK File"
        }
        val msgBtnLabel = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "ডাউনলোড ও ওয়েবসাইট লিংক শেয়ার"
            UiLanguage.BANGLISH -> "Share Download Link"
            UiLanguage.ENGLISH -> "Share Download & Website Link"
        }
        AlertDialog(
            onDismissRequest = { if (!isPreparingApk) showShareDialog = false },
            containerColor = palette.card,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(dlgTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = dlgDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    CommandPrimaryButton(
                        text = apkBtnLabel,
                        icon = Icons.Default.FileUpload,
                        loading = isPreparingApk,
                        onClick = {
                            if (isPreparingApk) return@CommandPrimaryButton
                            isPreparingApk = true
                            scope.launch {
                                val res = shareFocusMasterApk(context, settings.uiLanguage)
                                isPreparingApk = false
                                showShareDialog = false
                                res.onFailure {
                                    Toast.makeText(
                                        context,
                                        "Could not share APK file. Sharing download link instead.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    shareFocusMasterApp(context, settings.uiLanguage)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_dialog_apk_btn")
                    )
                    CommandTonalButton(
                        text = msgBtnLabel,
                        icon = Icons.Default.Share,
                        accent = palette.blueSecondary,
                        enabled = !isPreparingApk,
                        onClick = {
                            showShareDialog = false
                            shareFocusMasterApp(context, settings.uiLanguage)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_dialog_msg_btn")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showShareDialog = false },
                    enabled = !isPreparingApk
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (showWebPairDialog) {
        WebPairDialog(
            state = state,
            displayName = syncUserProfile?.displayName?.takeIf { it.isNotBlank() }
                ?: settings.preferredUserName.ifBlank { "Focus User" },
            uiLanguage = settings.uiLanguage,
            onDismiss = { showWebPairDialog = false }
        )
    }

    if (showAppTour) {
        AppWalkthroughTourDialog(
            uiLanguage = settings.uiLanguage,
            onDismiss = { showAppTour = false }
        )
    }

    val targetMode = pendingDisciplineMode
    val guardVisible = targetMode != null || pendingGuardDisableSchedule
    val guardActionLabel = if (targetMode != null) {
        "Switch to ${targetMode.shortLabel} Mode"
    } else {
        "Disable Blocking Schedule"
    }
    val onGuardUnlocked: () -> Unit = {
        if (targetMode != null) {
            onUpdateSettings {
                it.copy(
                    disciplineMode = targetMode,
                    ironcladLockUntilMillis = if (targetMode != DisciplineMode.IRONCLAD) 0L else it.ironcladLockUntilMillis
                )
            }
            pendingDisciplineMode = null
        } else if (pendingGuardDisableSchedule) {
            onUpdateSettings { it.copy(blockingScheduleEnabled = false) }
            pendingGuardDisableSchedule = false
        }
    }
    val onGuardDismiss: () -> Unit = {
        pendingDisciplineMode = null
        pendingGuardDisableSchedule = false
    }
    if (IroncladChallengeEngine.isIroncladActive(settings)) {
        IroncladUnlockDialog(
            visible = guardVisible,
            actionLabel = guardActionLabel,
            settings = settings,
            previousReason = lastOverrideReason,
            onJudgeReason = { reason -> onJudgeOverrideReason(guardActionLabel, reason) },
            onUnlocked = onGuardUnlocked,
            onDismiss = onGuardDismiss
        )
    } else {
        StrictGuardUnlockDialog(
            visible = guardVisible,
            actionLabel = guardActionLabel,
            onUnlocked = onGuardUnlocked,
            onDismiss = onGuardDismiss
        )
    }

    if (driveBackups.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = onDismissDriveBackups,
            containerColor = palette.card,
            title = { Text("Choose Drive Backup", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Select a snapshot from 'Focus Master Backups' to restore:",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    driveBackups.forEach { file ->
                        val kb = (file.sizeBytes / 1024L).coerceAtLeast(1L)
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.75.dp, palette.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDriveRestoreFile(file) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(file.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${file.modifiedTime.replace('T', ' ').take(16)} • ${kb} KB", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissDriveBackups) { Text("Close") }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = palette.card,
            title = { Text("Sign out of Google?", fontWeight = FontWeight.Bold) },
            text = { Text("Choose whether to keep your tasks and settings on this device or clear local data for privacy.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOutGoogle(true)
                    }
                ) {
                    Text("Sign out & clear local data", color = palette.crimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { showSignOutDialog = false }) { Text("Cancel") }
                    TextButton(
                        onClick = {
                            showSignOutDialog = false
                            onSignOutGoogle(false)
                        }
                    ) {
                        Text("Keep local data")
                    }
                }
            }
        )
    }

    if (pendingAccountSwitchUid != null) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = palette.card,
            title = { Text("Different Google account", fontWeight = FontWeight.Bold) },
            text = { Text("This device already has local data previously synced with another account. Would you like to clear local data before using this account?") },
            confirmButton = {
                TextButton(onClick = { onResolveAccountSwitch(true) }) {
                    Text("Clear local data", color = palette.crimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { onResolveAccountSwitch(false) }) {
                    Text("Keep local data")
                }
            }
        )
    }

    if (showDeleteStep1) {
        AlertDialog(
            onDismissRequest = { showDeleteStep1 = false },
            containerColor = palette.card,
            title = { Text("Delete account & cloud data?", fontWeight = FontWeight.Bold) },
            text = { Text("This permanently deletes your Focus Master account and all cloud-synced tasks, subtasks, routines, logs, sessions, blocked apps, and settings. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteStep1 = false
                        deleteConfirmInput = ""
                        showDeleteStep2 = true
                    }
                ) {
                    Text("Continue", color = palette.crimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteStep1 = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteStep2) {
        AlertDialog(
            onDismissRequest = { showDeleteStep2 = false },
            containerColor = palette.card,
            title = { Text("Type DELETE to confirm", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("You will be asked to re-verify with Google before deletion completes.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = deleteConfirmInput,
                        onValueChange = { deleteConfirmInput = it },
                        placeholder = { Text("DELETE") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = deleteConfirmInput.trim() == "DELETE",
                    onClick = {
                        showDeleteStep2 = false
                        deleteConfirmInput = ""
                        onDeleteAccount()
                    }
                ) {
                    Text("Delete Forever", color = if (deleteConfirmInput.trim() == "DELETE") palette.crimsonError else palette.textMuted, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteStep2 = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CollapsibleSettingsCard(
    title: String,
    summary: String,
    icon: ImageVector,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalFocusPalette.current
    CommandGlassCard(
        borderColor = if (expanded) accent.copy(alpha = 0.50f) else palette.outline.copy(alpha = 0.55f),
        cornerRadius = 15.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactIconBadge(icon = icon, accent = accent, sizeDp = 38, iconSizeDp = 20)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = palette.textSecondary
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}

@Composable
private fun PermStatusLine(label: String, granted: Boolean, onOpen: () -> Unit) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            StatusPill(
                text = if (granted) strings.permGranted else strings.permMissing,
                accent = if (granted) palette.emeraldSuccess else palette.crimsonError
            )
        }
        CommandTonalButton(
            text = if (granted) strings.permInspect else strings.permGrant,
            accent = if (granted) palette.emeraldSuccess else palette.amberWarning,
            onClick = onOpen
        )
    }
}

@Composable
fun ThemeSelectorGallery(
    selectedTheme: AppThemeStyle,
    onSelectTheme: (AppThemeStyle) -> Unit,
    testTagPrefix: String
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppThemeStyle.entries.forEach { theme ->
            val preview = paletteFor(theme)
            val isSelected = selectedTheme == theme
            Surface(
                color = preview.canvas,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) palette.tealPrimary else preview.outline
                ),
                modifier = Modifier
                    .width(126.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectTheme(theme) }
                    .testTag("${testTagPrefix}_${theme.name}")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(preview.tealPrimary)
                            )
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(preview.blueSecondary)
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Selected theme",
                                tint = preview.tealPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (preview.isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = preview.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // Mini UI card mockup inside the swatch
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(preview.card)
                            .border(1.dp, preview.outline, RoundedCornerShape(9.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(preview.tealPrimary)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.5f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(preview.textSecondary.copy(alpha = 0.55f))
                        )
                    }

                    Column {
                        Text(
                            text = theme.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = preview.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (preview.isDark) strings.themePreviewDarkLabel else strings.themePreviewLightLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = preview.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HourRangeStepperRow(
    startHour: Int,
    endHour: Int,
    startLabel: String,
    endLabel: String,
    onStartChange: (Int) -> Unit,
    onEndChange: (Int) -> Unit
) {
    val palette = LocalFocusPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.75.dp, palette.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) {
            SingleHourStepperLine(
                label = startLabel,
                hour = startHour,
                onDecrement = { onStartChange((startHour + 23) % 24) },
                onIncrement = { onStartChange((startHour + 1) % 24) }
            )
            HorizontalDivider(color = palette.outline.copy(alpha = 0.4f))
            SingleHourStepperLine(
                label = endLabel,
                hour = endHour,
                onDecrement = { onEndChange((endHour + 23) % 24) },
                onIncrement = { onEndChange((endHour + 1) % 24) }
            )
        }
    }
}

@Composable
private fun SingleHourStepperLine(
    label: String,
    hour: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrement) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Decrease $label",
                    tint = palette.tealPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = formatHourLabel(hour),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1,
                modifier = Modifier.widthIn(min = 56.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(onClick = onIncrement) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Increase $label",
                    tint = palette.tealPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatHourLabel(hour: Int): String {
    val normalized = ((hour % 24) + 24) % 24
    val suffix = if (normalized < 12) "AM" else "PM"
    val display = when (normalized % 12) {
        0 -> 12
        else -> normalized % 12
    }
    return "$display $suffix"
}
