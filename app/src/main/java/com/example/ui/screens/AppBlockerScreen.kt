package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.OverrideJudgeVerdict
import com.example.blocker.EnforcementHealthEvaluator
import com.example.blocker.InstalledLauncherApp
import com.example.blocker.IroncladChallengeEngine
import com.example.data.local.UserSettings
import com.example.model.DisciplineMode
import com.example.model.EnforcementHealthState
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactFilterToggle
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.CompactSearchField
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.FixedSegmentedTabBar
import com.example.ui.components.IconTagChip
import com.example.ui.components.InstalledAppIconBadge
import com.example.ui.components.IroncladUnlockDialog
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.components.StatusPill
import com.example.ui.components.StrictGuardUnlockDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState

private data class PendingStrictAction(
    val label: String,
    val action: () -> Unit
)

@Composable
fun AppBlockerScreen(
    state: MainUiState,
    installedApps: List<InstalledLauncherApp>,
    initialTab: Int = 0,
    onRefreshHealth: () -> Unit,
    onToggleMonitorService: (Boolean) -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onToggleBlockedApp: (String, String, Boolean) -> Unit,
    onBlockAllSocialDistractions: () -> Unit = {},
    onClearAllBlockedApps: () -> Unit = {},
    onUseEntertainment: (Int, String) -> Unit = { _, _ -> },
    onToggleRewardQualifying: (com.example.data.local.BlockedAppEntity) -> Unit = {},
    onSetAppDailyLimit: (String, String, Int) -> Unit = { _, _, _ -> },
    onSetGlobalSocialLimit: (Int) -> Unit = {},
    onStartIroncladLock: (Int) -> Unit = {},
    onStartIroncladUntilMidnight: () -> Unit = {},
    onSetPartnerPin: (String) -> Unit = {},
    onClearPartnerPin: (String) -> Boolean = { false },
    onJudgeOverrideReason: suspend (String, String) -> OverrideJudgeVerdict? = { _, _ -> null },
    lastOverrideReason: String? = null
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableIntStateOf(initialTab) }
    androidx.compose.runtime.LaunchedEffect(initialTab) {
        activeTab = initialTab
    }
    var searchQuery by remember { mutableStateOf("") }
    var showBlockedOnly by remember { mutableStateOf(false) }
    var pendingStrictAction by remember { mutableStateOf<PendingStrictAction?>(null) }
    var limitPickerApp by remember { mutableStateOf<InstalledLauncherApp?>(null) }
    var showPartnerPinDialog by remember { mutableStateOf(false) }

    val usageByPkg = remember(state.todayUsage) {
        state.todayUsage.associate { it.packageName to it.foregroundMinutes }
    }

    val blockedMap = remember(state.blockedApps) { state.blockedApps.associateBy { it.packageName } }
    val validBlockedApps = remember(state.blockedApps) {
        state.blockedApps.filterNot {
            com.example.blocker.UsageStatsHelper.isBankOrFinancialApp(context, it.packageName, it.appLabel) ||
                com.example.blocker.UsageStatsHelper.isSystemUtilityApp(it.packageName, it.appLabel)
        }
    }
    val blockedCount = remember(validBlockedApps) { validBlockedApps.count { it.isBlocked } }
    val displayApps = remember(installedApps, validBlockedApps, searchQuery, showBlockedOnly) {
        val merged = buildList {
            validBlockedApps.forEach { b ->
                add(InstalledLauncherApp(b.packageName, b.appLabel, true))
            }
            installedApps.forEach { app ->
                if (blockedMap[app.packageName] == null &&
                    !com.example.blocker.UsageStatsHelper.isBankOrFinancialApp(context, app.packageName, app.label) &&
                    !com.example.blocker.UsageStatsHelper.isSystemUtilityApp(app.packageName, app.label)
                ) {
                    add(app)
                }
            }
        }
        merged.filter { app ->
            val isBlocked = blockedMap[app.packageName]?.isBlocked == true
            val blockedFilterOk = !showBlockedOnly || isBlocked
            val searchOk = searchQuery.isBlank() ||
                app.label.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            blockedFilterOk && searchOk
        }
    }

    val health = state.enforcementHealth
    val healthState = health?.state ?: EnforcementHealthState.PROTECTION_DISABLED
    val (badgeBg, badgeFg) = when (healthState) {
        EnforcementHealthState.PROTECTION_ACTIVE -> palette.emeraldContainer to palette.emeraldSuccess
        EnforcementHealthState.PROTECTION_DEGRADED -> palette.amberContainer to palette.amberWarning
        EnforcementHealthState.PROTECTION_DISABLED -> palette.crimsonContainer to palette.crimsonError
    }
    val isIroncladActive = IroncladChallengeEngine.isIroncladActive(state.settings)
    val strictLockRequired = state.settings.disciplineMode != DisciplineMode.NORMAL || isIroncladActive

    fun runWithStrictGuard(label: String, action: () -> Unit) {
        if (strictLockRequired) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            pendingStrictAction = PendingStrictAction(label, action)
        } else {
            action()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.appBlockerTitle,
            leadingIcon = Icons.Default.Shield,
            titleBlockBox = true,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { activeTab = 1 },
                        contentAlignment = Alignment.Center
                    ) {
                        StatusPill(
                            text = when (healthState) {
                                EnforcementHealthState.PROTECTION_ACTIVE -> "ACTIVE"
                                EnforcementHealthState.PROTECTION_DEGRADED -> "DEGRADED"
                                EnforcementHealthState.PROTECTION_DISABLED -> if (state.isMonitorRunning) "SETUP" else "OFF"
                            },
                            accent = badgeFg
                        )
                    }
                    IconButton(
                        onClick = onRefreshHealth,
                        modifier = Modifier.testTag("refresh_blocker_health_btn")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refresh status",
                            tint = palette.textPrimary
                        )
                    }
                }
            },
            bottomContent = {
                FixedSegmentedTabBar(
                    tabs = listOf("${strings.blockerAppsTab} ($blockedCount)", strings.blockerRulesTab, strings.entertainment),
                    icons = listOf(Icons.Default.Apps, Icons.Default.Tune, Icons.Default.EmojiEvents),
                    selectedIndex = activeTab,
                    onSelect = { activeTab = it },
                    testTags = listOf("shield_tab_apps", "shield_tab_rules", "shield_tab_rewards")
                )
                if (activeTab == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = strings.searchTasksHint,
                            testTag = "blocker_search_input",
                            modifier = Modifier.weight(1f)
                        )
                        CompactFilterToggle(
                            label = if (showBlockedOnly) strings.blockerBlockedOnlyLabel else strings.allFilterLabel,
                            selected = showBlockedOnly,
                            onClick = { showBlockedOnly = !showBlockedOnly },
                            testTag = "blocker_filter_toggle"
                        )
                    }
                }
            }
        )

        if (activeTab == 2) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                ProofRewardsScreen(
                    state = state,
                    embedded = true,
                    onUseEntertainment = onUseEntertainment,
                    onToggleRewardQualifying = onToggleRewardQualifying,
                    onUpdateSettings = onUpdateSettings
                )
            }
        } else {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (activeTab == 0) 7.dp else 10.dp)
        ) {
            if (activeTab == 0) {
                if (state.settings.dailySocialLimitMinutes > 0) {
                    item(key = "apps_daily_social_quota") {
                        DailySocialQuotaBar(
                            usedMinutes = state.todaySocialMinutes,
                            limitMinutes = state.settings.dailySocialLimitMinutes,
                            lang = state.settings.uiLanguage
                        )
                    }
                }

                if (displayApps.isEmpty()) {
                    item {
                        com.example.ui.components.EmptyStateCard(
                            icon = Icons.Default.Apps,
                            title = strings.blockerNoAppsMatch,
                            subtitle = "Try clearing the search query or switching off the Blocked-only filter.",
                            accent = palette.tealPrimary
                        )
                    }
                } else {
                    items(displayApps, key = { it.packageName }) { app ->
                        val isProtectedMsg = state.settings.allowEssentialCommunicationApps &&
                            com.example.blocker.UsageStatsHelper.isEssentialCommunicationPackage(app.packageName)
                        val isBlocked = !isProtectedMsg && blockedMap[app.packageName]?.isBlocked == true
                        val blockCount = blockedMap[app.packageName]?.blockCount ?: 0
                        val hasPerAppLimit = app.packageName in state.settings.perAppLimitEnabledPackages
                        val appLimitMin = if (hasPerAppLimit) (blockedMap[app.packageName]?.dailyLimitMinutes ?: 0) else 0
                        val usedMin = usageByPkg[app.packageName] ?: 0
                        val limitReached = appLimitMin > 0 && usedMin >= appLimitMin
                        val itemAccent = when {
                            isProtectedMsg -> palette.emeraldSuccess
                            isBlocked || limitReached -> palette.crimsonError
                            appLimitMin > 0 -> palette.amberWarning
                            else -> palette.tealPrimary
                        }

                        CommandGlassCard(
                            borderColor = when {
                                isProtectedMsg -> palette.emeraldSuccess.copy(alpha = 0.45f)
                                isBlocked || limitReached -> palette.crimsonError.copy(alpha = 0.55f)
                                appLimitMin > 0 -> palette.amberWarning.copy(alpha = 0.45f)
                                else -> null
                            },
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            contentSpacing = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                InstalledAppIconBadge(
                                    packageName = app.packageName,
                                    contentDescription = app.label,
                                    fallbackIcon = if (isProtectedMsg) Icons.Default.VerifiedUser else if (isBlocked || limitReached) Icons.Default.Lock else Icons.Default.Shield,
                                    accent = itemAccent,
                                    sizeDp = 36
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isProtectedMsg) {
                                        Text(
                                            text = "Protected",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.emeraldSuccess,
                                            maxLines = 1
                                        )
                                    } else if (usedMin > 0 || blockCount > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (usedMin > 0) {
                                                Text(
                                                    text = "${usedMin}m today",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    color = if (limitReached) palette.crimsonError else palette.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                            if (usedMin > 0 && blockCount > 0) {
                                                Text(
                                                    text = "•",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textMuted,
                                                    maxLines = 1
                                                )
                                            }
                                            if (blockCount > 0) {
                                                Text(
                                                    text = "${blockCount}x",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.Medium,
                                                    color = palette.crimsonError,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (!isProtectedMsg) {
                                        val chipAccent = when {
                                            limitReached -> palette.crimsonError
                                            appLimitMin > 0 -> palette.amberWarning
                                            else -> palette.blueSecondary
                                        }
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(50))
                                                .clickable { limitPickerApp = app }
                                                .testTag("app_limit_chip_${app.packageName}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(chipAccent.copy(alpha = 0.12f))
                                                    .border(0.75.dp, chipAccent.copy(alpha = 0.42f), RoundedCornerShape(50))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Timer,
                                                    contentDescription = "Set daily limit for ${app.label}",
                                                    tint = chipAccent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (appLimitMin > 0) "${appLimitMin}m" else "Limit",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = chipAccent,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    Switch(
                                        checked = isBlocked,
                                        onCheckedChange = {
                                            if (isBlocked) {
                                                runWithStrictGuard("Unblock ${app.label}") {
                                                    onToggleBlockedApp(app.packageName, app.label, true)
                                                }
                                            } else {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleBlockedApp(app.packageName, app.label, false)
                                            }
                                        },
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = 0.86f
                                                scaleY = 0.86f
                                            }
                                            .testTag("block_switch_${app.packageName}")
                                    )
                                }
                            }
                            if (!isProtectedMsg && appLimitMin > 0) {
                                val ratio = (usedMin.toFloat() / appLimitMin.toFloat()).coerceIn(0f, 1f)
                                val barColor = when {
                                    ratio >= 1f -> palette.crimsonError
                                    ratio >= 0.8f -> palette.amberWarning
                                    else -> palette.tealPrimary
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = barColor,
                                    trackColor = palette.outline.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 4.dp, bottom = 5.dp)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }
            } else if (activeTab == 1) {
                // Rules Tab: Mode Selector moved into scroll body + Permissions
                item {
                    CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Discipline Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val modeItems = listOf(
                            Triple(DisciplineMode.NORMAL, DisciplineMode.NORMAL.shortLabel to Icons.Default.Shield, palette.tealPrimary),
                            Triple(DisciplineMode.STRICT, DisciplineMode.STRICT.shortLabel to Icons.Default.Bolt, palette.blueSecondary),
                            Triple(DisciplineMode.DEEP_FOCUS, DisciplineMode.DEEP_FOCUS.shortLabel to Icons.Default.LocalFireDepartment, palette.amberWarning),
                            Triple(DisciplineMode.IRONCLAD, DisciplineMode.IRONCLAD.shortLabel to Icons.Default.GppGood, palette.crimsonError)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            modeItems.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { (mode, labelIcon, accent) ->
                                        val (label, icon) = labelIcon
                                        val selected = state.settings.disciplineMode == mode
                                        Surface(
                                            color = if (selected) accent else palette.surface,
                                            contentColor = if (selected) palette.onPrimaryAccent else accent,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, if (selected) accent else accent.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clickable {
                                                    if (selected) return@clickable
                                                    if (IroncladChallengeEngine.isDowngrade(state.settings.disciplineMode, mode)) {
                                                        runWithStrictGuard("Switch to ${mode.title}") {
                                                            onUpdateSettings {
                                                                it.copy(
                                                                    disciplineMode = mode,
                                                                    ironcladLockUntilMillis = if (mode != DisciplineMode.IRONCLAD) 0L else it.ironcladLockUntilMillis
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onUpdateSettings { it.copy(disciplineMode = mode) }
                                                        if (mode == DisciplineMode.IRONCLAD && !state.isMonitorRunning) {
                                                            onToggleMonitorService(true)
                                                        }
                                                    }
                                                }
                                                .testTag("blocker_mode_${label.lowercase()}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                            ) {
                                                Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(Modifier.size(6.dp))
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "ironclad_vault_section") {
                    IroncladVaultCard(
                        settings = state.settings,
                        todaySocialMinutes = state.todaySocialMinutes,
                        onSelectGlobalLimit = { newLimit ->
                            val cur = state.settings.dailySocialLimitMinutes
                            val isRelaxing = cur > 0 && (newLimit == 0 || newLimit > cur)
                            if (isRelaxing && strictLockRequired) {
                                runWithStrictGuard("Raise Daily Social Limit") {
                                    onSetGlobalSocialLimit(newLimit)
                                }
                            } else {
                                onSetGlobalSocialLimit(newLimit)
                            }
                        },
                        onStartTimedLockHours = { hrs ->
                            onStartIroncladLock(hrs)
                        },
                        onStartLockUntilMidnight = {
                            onStartIroncladUntilMidnight()
                        },
                        onToggleUntilMandatoryDone = { enabled ->
                            if (!enabled && strictLockRequired) {
                                runWithStrictGuard("Disable Mandatory-Task Lock") {
                                    onUpdateSettings { it.copy(ironcladUntilMandatoryDone = false) }
                                }
                            } else {
                                onUpdateSettings { it.copy(ironcladUntilMandatoryDone = enabled) }
                            }
                        },
                        onToggleAntiTamper = { enabled ->
                            if (!enabled && strictLockRequired) {
                                runWithStrictGuard("Disable Anti-Tamper Guard") {
                                    onUpdateSettings { it.copy(ironcladAntiTamperSettings = false) }
                                }
                            } else {
                                onUpdateSettings { it.copy(ironcladAntiTamperSettings = enabled) }
                            }
                        },
                        onOpenPartnerPinDialog = { showPartnerPinDialog = true }
                    )
                }

                item {
                    val snap = health?.snapshot
                    val healthShape = RoundedCornerShape(18.dp)
                    Card(
                        shape = healthShape,
                        colors = CardDefaults.cardColors(containerColor = badgeBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.75.dp, badgeFg.copy(alpha = 0.45f), healthShape)
                            .testTag("enforcement_health_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = healthState.badgeText,
                                    accent = badgeFg,
                                    icon = if (healthState == EnforcementHealthState.PROTECTION_ACTIVE) Icons.Default.VerifiedUser else Icons.Default.WarningAmber
                                )
                                if (snap?.isAggressiveOem == true) {
                                    IconTagChip(icon = Icons.Default.BatteryChargingFull, label = snap.manufacturer, accent = palette.amberWarning)
                                }
                            }

                            PermissionCheckTile(
                                icon = Icons.Default.QueryStats,
                                label = strings.permUsageAccess,
                                granted = snap?.hasUsageAccess == true,
                                onClick = { context.startActivity(EnforcementHealthEvaluator.usageAccessSettingsIntent(context)) }
                            )
                            PermissionCheckTile(
                                icon = Icons.Default.Layers,
                                label = strings.permOverlay,
                                granted = snap?.hasOverlayPermission == true,
                                onClick = { context.startActivity(EnforcementHealthEvaluator.overlaySettingsIntent(context)) }
                            )
                            PermissionCheckTile(
                                icon = Icons.Default.Notifications,
                                label = strings.permNotifications,
                                granted = snap?.hasNotificationPermission == true,
                                onClick = { context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context)) }
                            )
                            PermissionCheckTile(
                                icon = Icons.Default.BatteryChargingFull,
                                label = strings.permBattery,
                                granted = snap?.isBatteryOptimizationExempt == true,
                                testTag = "open_app_info_battery_btn",
                                onClick = { context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context)) }
                            )
                        }
                    }
                }

                item {
                    CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CompactIconBadge(icon = Icons.Default.Chat, accent = palette.emeraldSuccess)
                                Text(strings.protectWhatsappLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = state.settings.allowEssentialCommunicationApps,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { it.copy(allowEssentialCommunicationApps = enabled) }
                                },
                                modifier = Modifier.testTag("protect_whatsapp_switch")
                            )
                        }
                    }
                }

            }

            item { Spacer(Modifier.height(10.dp)) }
        }
        }

        if (activeTab != 2) {
            PinnedBottomActionDock {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommandPrimaryButton(
                        text = if (state.isMonitorRunning) strings.stopGuard else strings.startGuard,
                        icon = Icons.Default.Shield,
                        onClick = {
                            if (state.isMonitorRunning) {
                                runWithStrictGuard(strings.stopGuard) { onToggleMonitorService(false) }
                            } else {
                                onToggleMonitorService(true)
                            }
                        },
                        modifier = Modifier
                            .weight(if (activeTab == 0) 1.3f else 1f)
                            .testTag("toggle_monitor_service_btn")
                    )
                    if (activeTab == 0) {
                        if (blockedCount > 0) {
                            CommandTonalButton(
                                text = strings.unblockAll,
                                accent = palette.blueSecondary,
                                onClick = {
                                    runWithStrictGuard(strings.unblockAll, onClearAllBlockedApps)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("clear_all_blocked_apps_btn")
                            )
                        } else {
                            CommandTonalButton(
                                text = strings.lockSocialDefaults,
                                icon = Icons.Default.Lock,
                                accent = palette.crimsonError,
                                onClick = onBlockAllSocialDistractions,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (isIroncladActive) {
        IroncladUnlockDialog(
            visible = pendingStrictAction != null,
            actionLabel = pendingStrictAction?.label.orEmpty(),
            settings = state.settings,
            previousReason = lastOverrideReason,
            onJudgeReason = { reason ->
                onJudgeOverrideReason(pendingStrictAction?.label.orEmpty(), reason)
            },
            onUnlocked = {
                val pending = pendingStrictAction
                pendingStrictAction = null
                pending?.action?.invoke()
            },
            onDismiss = { pendingStrictAction = null }
        )
    } else {
        StrictGuardUnlockDialog(
            visible = pendingStrictAction != null,
            actionLabel = pendingStrictAction?.label.orEmpty(),
            onUnlocked = {
                val pending = pendingStrictAction
                pendingStrictAction = null
                pending?.action?.invoke()
            },
            onDismiss = { pendingStrictAction = null }
        )
    }

    val pickerTarget = limitPickerApp
    if (pickerTarget != null) {
        val currentEnabled = pickerTarget.packageName in state.settings.perAppLimitEnabledPackages
        val currentLimit = if (currentEnabled) (blockedMap[pickerTarget.packageName]?.dailyLimitMinutes ?: 0) else 0
        AppDailyLimitPickerDialog(
            appLabel = pickerTarget.label,
            currentLimitMinutes = currentLimit,
            lang = state.settings.uiLanguage,
            onSelect = { newLimit ->
                limitPickerApp = null
                val isRelaxing = currentEnabled && currentLimit > 0 && (newLimit == 0 || newLimit > currentLimit)
                if (isRelaxing && strictLockRequired) {
                    runWithStrictGuard("Raise limit for ${pickerTarget.label}") {
                        onSetAppDailyLimit(pickerTarget.packageName, pickerTarget.label, newLimit)
                    }
                } else {
                    onSetAppDailyLimit(pickerTarget.packageName, pickerTarget.label, newLimit)
                }
            },
            onDismiss = { limitPickerApp = null }
        )
    }

    if (showPartnerPinDialog) {
        PartnerPinDialog(
            hasExistingPin = IroncladChallengeEngine.hasPartnerPin(state.settings),
            lang = state.settings.uiLanguage,
            onSetPin = onSetPartnerPin,
            onClearPin = onClearPartnerPin,
            onDismiss = { showPartnerPinDialog = false }
        )
    }

}

@Composable
private fun PermissionCheckTile(
    icon: ImageVector,
    label: String,
    granted: Boolean,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val accent = if (granted) palette.emeraldSuccess else palette.amberWarning
    Surface(
        color = palette.card.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.38f)),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = if (granted) "Granted" else "Grant",
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
