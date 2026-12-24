package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AppScreenTarget
import com.example.ai.configureAppCheck
import com.example.blocker.AppMonitorService
import com.example.coach.ExternalAssistantLauncher
import com.example.model.AppThemeStyle
import com.example.ui.components.AppLockOverlay
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.AppWalkthroughTourDialog
import com.example.ui.components.canAuthenticateWithDevice
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.example.update.UpdateCheckResult
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.AiHeadmasterScreen
import com.example.ui.screens.AppBlockerScreen
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.FocusModeScreen
import com.example.ui.screens.HelpAndAboutScreen
import com.example.ui.screens.MoneyScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ReportsAndLogsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.FocusCommanderTheme
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainViewModel

private enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD(Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    TASKS(Icons.Filled.Checklist, Icons.Outlined.Checklist, "nav_tasks"),
    FOCUS(Icons.Filled.Timer, Icons.Outlined.Timer, "nav_focus"),
    BLOCKER(Icons.Filled.Shield, Icons.Outlined.Shield, "nav_blocker"),
    COACH(Icons.Filled.Psychology, Icons.Outlined.Psychology, "nav_coach");

    fun label(s: AppStrings): String = when (this) {
        DASHBOARD -> s.navHome
        TASKS -> s.navTasks
        FOCUS -> s.navFocus
        BLOCKER -> s.navBlocker
        COACH -> s.coachShort
    }
}

private enum class OverlayDestination {
    NONE,
    REPORTS_LOGS,
    SETTINGS,
    HELP_ABOUT,
    MONEY,
    CLIENTS,
    NOTES,
    EVENTS
}

class MainActivity : FragmentActivity() {

    private var returnToTasksTrigger by mutableStateOf(false)
    private var requestedTabTrigger by mutableStateOf<MainTab?>(null)
    private var requestedOverlayTrigger by mutableStateOf<OverlayDestination?>(null)
    private var requestedMoneyAddTrigger by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        handleNavigationExtras(intent)

        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.factory(application))
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            FocusCommanderTheme(
                themeStyle = uiState.settings.appThemeStyle,
                uiLanguage = uiState.settings.uiLanguage
            ) {
                val palette = LocalFocusPalette.current
                LaunchedEffect(uiState.settings.screenshotProtectionEnabled) {
                    if (uiState.settings.screenshotProtectionEnabled) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
                LaunchedEffect(palette.isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = if (palette.isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        }
                    )
                }
                FocusCommanderAppRoot(
                    viewModel = vm,
                    openTasksRequested = returnToTasksTrigger,
                    onConsumeOpenTasksRequest = { returnToTasksTrigger = false },
                    requestedTab = requestedTabTrigger,
                    onConsumeRequestedTab = { requestedTabTrigger = null },
                    requestedOverlay = requestedOverlayTrigger,
                    onConsumeRequestedOverlay = { requestedOverlayTrigger = null },
                    requestedMoneyAdd = requestedMoneyAddTrigger,
                    onConsumeRequestedMoneyAdd = { requestedMoneyAddTrigger = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationExtras(intent)
    }

    private fun handleNavigationExtras(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(AppMonitorService.EXTRA_RETURN_TO_TASKS, false)) {
            returnToTasksTrigger = true
        }
        when (intent.getStringExtra(com.example.reminders.ReminderActionReceiver.EXTRA_OPEN_TAB)) {
            "FOCUS" -> requestedTabTrigger = MainTab.FOCUS
            "TASKS" -> requestedTabTrigger = MainTab.TASKS
            "SHIELD" -> requestedTabTrigger = MainTab.BLOCKER
            "COACH" -> requestedTabTrigger = MainTab.COACH
            "EVENTS" -> requestedOverlayTrigger = OverlayDestination.EVENTS
            "MONEY" -> requestedOverlayTrigger = OverlayDestination.MONEY
            "MONEY_ADD" -> {
                requestedOverlayTrigger = OverlayDestination.MONEY
                requestedMoneyAddTrigger = true
            }
        }
    }
}

@Composable
private fun FocusCommanderAppRoot(
    viewModel: MainViewModel,
    openTasksRequested: Boolean,
    onConsumeOpenTasksRequest: () -> Unit,
    requestedTab: MainTab?,
    onConsumeRequestedTab: () -> Unit,
    requestedOverlay: OverlayDestination?,
    onConsumeRequestedOverlay: () -> Unit,
    requestedMoneyAdd: Boolean,
    onConsumeRequestedMoneyAdd: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val coachMessages by viewModel.coachMessages.collectAsStateWithLifecycle()
    val coachUiState by viewModel.coachUiState.collectAsStateWithLifecycle()
    val pendingCoachActions by viewModel.pendingCoachActions.collectAsStateWithLifecycle()
    val modelProbeResult by viewModel.modelProbeResult.collectAsStateWithLifecycle()
    val syncUserProfile by viewModel.syncUserProfile.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val pendingAccountSwitchUid by viewModel.pendingAccountSwitchUid.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val snackbarEvent by viewModel.snackbarEvent.collectAsStateWithLifecycle()
    val pendingProofTask by viewModel.pendingProofTask.collectAsStateWithLifecycle()
    val navigationRequest by viewModel.navigationRequest.collectAsStateWithLifecycle()
    val externalActionRequest by viewModel.externalActionRequest.collectAsStateWithLifecycle()
    val isDriveBusy by viewModel.isDriveBusy.collectAsStateWithLifecycle()
    val driveMessage by viewModel.driveMessage.collectAsStateWithLifecycle()
    val driveBackups by viewModel.driveBackups.collectAsStateWithLifecycle()
    val pendingDriveAuthIntent by viewModel.pendingDriveAuthIntent.collectAsStateWithLifecycle()
    val lastOverrideReason by viewModel.lastOverrideReason.collectAsStateWithLifecycle()
    val personalHubState by viewModel.personalHubState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var overlayDest by rememberSaveable { mutableStateOf(OverlayDestination.NONE) }
    var requestedReportsTab by rememberSaveable { mutableIntStateOf(0) }
    var requestedShieldTab by rememberSaveable { mutableIntStateOf(0) }
    var isAppLocked by rememberSaveable { mutableStateOf(false) }
    var lastBackgroundMillis by rememberSaveable { mutableLongStateOf(0L) }
    var initialLockChecked by rememberSaveable { mutableStateOf(false) }
    var silentSignInAttempted by rememberSaveable { mutableStateOf(false) }
    var updateCheckDone by rememberSaveable { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    val currentAppLockEnabled by rememberUpdatedState(state.settings.appLockEnabled)

    val navigateToTarget: (AppScreenTarget) -> Unit = { target ->
        when (target) {
            AppScreenTarget.HOME -> {
                overlayDest = OverlayDestination.NONE
                currentTab = MainTab.DASHBOARD
            }
            AppScreenTarget.TASKS -> {
                overlayDest = OverlayDestination.NONE
                currentTab = MainTab.TASKS
            }
            AppScreenTarget.FOCUS -> {
                overlayDest = OverlayDestination.NONE
                currentTab = MainTab.FOCUS
            }
            AppScreenTarget.SHIELD -> {
                requestedShieldTab = 0
                overlayDest = OverlayDestination.NONE
                currentTab = MainTab.BLOCKER
            }
            AppScreenTarget.COACH -> {
                overlayDest = OverlayDestination.NONE
                currentTab = MainTab.COACH
            }
            AppScreenTarget.ROUTINE -> {
                requestedReportsTab = 0
                overlayDest = OverlayDestination.REPORTS_LOGS
            }
            AppScreenTarget.ANALYTICS -> {
                requestedReportsTab = 1
                overlayDest = OverlayDestination.REPORTS_LOGS
            }
            AppScreenTarget.DAILY_LOG -> {
                requestedReportsTab = 2
                overlayDest = OverlayDestination.REPORTS_LOGS
            }
            AppScreenTarget.SETTINGS -> {
                overlayDest = OverlayDestination.SETTINGS
            }
        }
    }

    LaunchedEffect(navigationRequest) {
        val target = navigationRequest ?: return@LaunchedEffect
        navigateToTarget(target)
        viewModel.consumeNavigationRequest()
    }

    LaunchedEffect(externalActionRequest) {
        val req = externalActionRequest ?: return@LaunchedEffect
        val activity = context as? Activity
        if (activity != null) {
            val outcome = ExternalAssistantLauncher.execute(activity, req)
            if (!outcome.success) {
                android.widget.Toast.makeText(activity, outcome.message, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        viewModel.consumeExternalActionRequest()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (currentAppLockEnabled) {
                        lastBackgroundMillis = System.currentTimeMillis()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshSystemState()
                    if (currentAppLockEnabled &&
                        lastBackgroundMillis > 0L &&
                        System.currentTimeMillis() - lastBackgroundMillis > 3_000L &&
                        canAuthenticateWithDevice(context)
                    ) {
                        isAppLocked = true
                    }
                    lastBackgroundMillis = 0L
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.settings.onboardingConfirmed) {
        if (state.settings.onboardingConfirmed) {
            if (!initialLockChecked) {
                initialLockChecked = true
                if (state.settings.appLockEnabled && canAuthenticateWithDevice(context)) {
                    isAppLocked = true
                }
            }
            if (!silentSignInAttempted && syncUserProfile == null) {
                silentSignInAttempted = true
                viewModel.attemptSilentSignIn(context)
            }
            if (!updateCheckDone) {
                updateCheckDone = true
                when (val result = AppUpdateChecker.checkForUpdate(context, ignoreDismissed = false)) {
                    is UpdateCheckResult.Available -> availableUpdate = result.info
                    else -> Unit
                }
            }
            viewModel.checkMorningBriefingIfDue()
        }
    }

    LaunchedEffect(openTasksRequested) {
        if (openTasksRequested) {
            currentTab = MainTab.TASKS
            overlayDest = OverlayDestination.NONE
            onConsumeOpenTasksRequest()
        }
    }

    LaunchedEffect(requestedTab) {
        val tab = requestedTab ?: return@LaunchedEffect
        currentTab = tab
        overlayDest = OverlayDestination.NONE
        onConsumeRequestedTab()
    }

    LaunchedEffect(requestedOverlay) {
        val ov = requestedOverlay ?: return@LaunchedEffect
        overlayDest = ov
        onConsumeRequestedOverlay()
    }

    LaunchedEffect(snackbarEvent) {
        val ev = snackbarEvent ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = ev.message,
            actionLabel = ev.actionLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            ev.onAction?.invoke()
        }
        viewModel.clearSnackbar()
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    if (!state.settings.onboardingConfirmed) {
        OnboardingScreen(
            settings = state.settings,
            healthReport = state.enforcementHealth,
            syncUserProfile = syncUserProfile,
            isSyncing = isSyncing,
            onSignInGoogle = { viewModel.signInForCloudSync(context) },
            onRefreshPermissions = { viewModel.refreshSystemState() },
            onUpdateSettings = { viewModel.updateSettings(it) },
            onConfirmStrictActivation = { viewModel.confirmOnboardingStrict() }
        )
        return
    }

    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val hasOverlay = overlayDest != OverlayDestination.NONE

    BackHandler(enabled = hasOverlay || currentTab != MainTab.DASHBOARD) {
        if (overlayDest == OverlayDestination.HELP_ABOUT) {
            overlayDest = OverlayDestination.SETTINGS
        } else if (hasOverlay) {
            overlayDest = OverlayDestination.NONE
        } else {
            currentTab = MainTab.DASHBOARD
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

        Scaffold(
            containerColor = palette.canvas,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !hasOverlay && !isImeVisible) {
                    Column {
                        HorizontalDivider(thickness = 0.5.dp, color = palette.outline.copy(alpha = 0.35f))
                        NavigationBar(
                            containerColor = palette.surface.copy(alpha = if (palette.isDark) 0.96f else 0.98f),
                            tonalElevation = 0.dp
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val label = tab.label(strings)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        currentTab = tab
                                        if (tab != MainTab.BLOCKER) requestedShieldTab = 0
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = palette.tealPrimary,
                                        selectedTextColor = palette.tealPrimary,
                                        unselectedIconColor = palette.textMuted,
                                        unselectedTextColor = palette.textMuted,
                                        indicatorColor = palette.tealContainer.copy(alpha = if (palette.isDark) 0.85f else 0.9f)
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !hasOverlay) {
                    NavigationRail(
                        containerColor = palette.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.weight(0.1f))
                        MainTab.entries.forEach { tab ->
                            val label = tab.label(strings)
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = {
                                    currentTab = tab
                                    if (tab != MainTab.BLOCKER) requestedShieldTab = 0
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.tealPrimary,
                                    selectedTextColor = palette.tealPrimary,
                                    unselectedIconColor = palette.textSecondary,
                                    unselectedTextColor = palette.textSecondary,
                                    indicatorColor = palette.tealContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                val isLavender = state.settings.appThemeStyle == AppThemeStyle.LAVENDER_BLOOM
                val glowColor = palette.tealPrimary.copy(alpha = if (palette.isDark) 0.10f else 0.05f)
                val secondaryGlow = palette.blueSecondary.copy(alpha = if (palette.isDark) 0.06f else 0.03f)
                val mintAura = palette.emeraldContainer.copy(alpha = 0.72f)
                val creamAura = palette.amberContainer.copy(alpha = 0.62f)
                val lilacAura = palette.tealContainer.copy(alpha = 0.55f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .drawBehind {
                            if (isLavender) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(mintAura, Color.Transparent),
                                        center = Offset(size.width * 0.08f, size.height * 0.22f),
                                        radius = size.maxDimension * 0.52f
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(creamAura, Color.Transparent),
                                        center = Offset(size.width * 0.94f, size.height * 0.08f),
                                        radius = size.maxDimension * 0.50f
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(lilacAura, Color.Transparent),
                                        center = Offset(size.width * 0.85f, size.height * 0.82f),
                                        radius = size.maxDimension * 0.52f
                                    )
                                )
                            } else {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(glowColor, Color.Transparent),
                                        center = Offset(size.width * 0.5f, 0f),
                                        radius = size.maxDimension * 0.6f
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(secondaryGlow, Color.Transparent),
                                        center = Offset(size.width * 0.92f, size.height * 0.85f),
                                        radius = size.maxDimension * 0.45f
                                    )
                                )
                            }
                        }
                ) {
                    Crossfade(
                        targetState = overlayDest to currentTab,
                        animationSpec = tween(durationMillis = 220),
                        label = "main_nav_crossfade"
                    ) { (activeOverlay, activeTab) ->
                    when (activeOverlay) {
                        OverlayDestination.REPORTS_LOGS -> ReportsAndLogsScreen(
                            state = state,
                            initialTab = requestedReportsTab,
                            onBack = { overlayDest = OverlayDestination.NONE },
                            onSaveDailyLog = { comp, fail, soc, foc, imp ->
                                viewModel.saveDailyLog(comp, fail, soc, foc, imp)
                            },
                            onSaveScheduleBlock = { block, allowOverwrite ->
                                viewModel.saveScheduleBlock(block, allowOverwrite)
                            },
                            onToggleRoutineDoneToday = { viewModel.toggleRoutineBlockCompletedToday(it) },
                            onTestRoutineVoice = { viewModel.testRoutineVoiceAlarm(it) },
                            onUpdateRoutineFlags = { block, alarm, voice ->
                                viewModel.updateRoutineBlockFlags(block, alarm, voice)
                            },
                            onDeleteScheduleBlock = { viewModel.deleteScheduleBlock(it) },
                            onRefreshUsage = { viewModel.refreshTodayUsage() }
                        )
                        OverlayDestination.SETTINGS -> SettingsScreen(
                            state = state,
                            modelProbeResult = modelProbeResult,
                            syncUserProfile = syncUserProfile,
                            isSyncing = isSyncing,
                            pendingAccountSwitchUid = pendingAccountSwitchUid,
                            syncMessage = syncMessage,
                            onBack = { overlayDest = OverlayDestination.NONE },
                            onOpenHelp = { overlayDest = OverlayDestination.HELP_ABOUT },
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onTestTtsVoice = { viewModel.testTtsVoice(it) },
                            onPreviewVoiceProfile = { viewModel.previewVoiceProfile(it) },
                            onTestGeminiModel = { viewModel.testGeminiModel(it) },
                            onRefreshPermissions = { viewModel.refreshSystemState() },
                            onSignInGoogle = { viewModel.signInForCloudSync(context) },
                            onSignOutGoogle = { clearLocal -> viewModel.signOutCloudSync(context, clearLocal) },
                            onResolveAccountSwitch = { clearLocal -> viewModel.resolveAccountSwitch(clearLocal) },
                            onDeleteAccount = { viewModel.deleteAccountAndCloudData(context) },
                            onBackupToCloud = { viewModel.backupToCloud() },
                            onRestoreFromCloud = { viewModel.restoreFromCloud() },
                            onExportJsonBackup = { viewModel.exportBackupFileUri() },
                            onImportJsonBackup = { uri -> viewModel.importBackupFromUri(uri) },
                            isDriveBusy = isDriveBusy,
                            driveMessage = driveMessage,
                            driveBackups = driveBackups,
                            pendingDriveAuthIntent = pendingDriveAuthIntent,
                            onDriveBackupNow = { viewModel.requestDriveBackup() },
                            onDriveRestoreList = { viewModel.requestDriveRestoreList() },
                            onDriveRestoreFile = { file -> viewModel.restoreFromDriveFile(file) },
                            onDriveAuthResult = { data -> viewModel.onDriveAuthResult(data) },
                            onConsumeDriveAuthIntent = { viewModel.consumePendingDriveAuthIntent() },
                            onDismissDriveBackups = { viewModel.clearDriveBackupList() },
                            onToggleDriveAutoBackup = { enabled -> viewModel.setDriveAutoBackup(enabled) },
                            onJudgeOverrideReason = { target, reason -> viewModel.judgeOverrideReason(target, reason) },
                            lastOverrideReason = lastOverrideReason
                        )
                        OverlayDestination.HELP_ABOUT -> HelpAndAboutScreen(
                            uiLanguage = state.settings.uiLanguage,
                            onBack = { overlayDest = OverlayDestination.SETTINGS }
                        )
                        OverlayDestination.MONEY -> MoneyScreen(
                            entries = personalHubState.financeEntries,
                            uiLanguage = state.settings.uiLanguage,
                            onBack = { overlayDest = OverlayDestination.NONE },
                            onAddEntry = { type, amount, cat, note, person, dateMillis ->
                                viewModel.addFinanceEntry(type, amount, cat, note, person, dateMillis)
                            },
                            onToggleSettled = { viewModel.toggleFinanceSettled(it) },
                            onDeleteEntry = { viewModel.deleteFinanceEntry(it) },
                            openAddOnStart = requestedMoneyAdd,
                            onConsumedOpenAdd = onConsumeRequestedMoneyAdd
                        )
                        OverlayDestination.CLIENTS -> ClientsScreen(
                            clients = personalHubState.clients,
                            uiLanguage = state.settings.uiLanguage,
                            onBack = { overlayDest = OverlayDestination.NONE },
                            onSaveClient = { id, name, country, contact, notes, bill, currency, markPaid ->
                                viewModel.saveClient(id, name, country, contact, notes, bill, currency, markPaid)
                            },
                            onTogglePaid = { clientId ->
                                viewModel.toggleClientPaidStatus(clientId)
                            },
                            onAddPayment = { clientId, amount, note ->
                                viewModel.addClientPayment(clientId, amount, note)
                            },
                            onDeleteClient = { viewModel.deleteClient(it) }
                        )
                        OverlayDestination.NOTES -> NotesScreen(
                            notes = personalHubState.notes,
                            uiLanguage = state.settings.uiLanguage,
                            onBack = { overlayDest = OverlayDestination.NONE },
                            onSaveNote = { id, title, content, tag ->
                                viewModel.savePersonalNote(id, title, content, tag)
                            },
                            onTogglePin = { viewModel.togglePersonalNotePin(it) },
                            onDeleteNote = { viewModel.deletePersonalNote(it) },
                            onConvertToTask = { note ->
                                viewModel.convertNoteToTask(note)
                                overlayDest = OverlayDestination.NONE
                                currentTab = MainTab.TASKS
                            }
                        )
                        OverlayDestination.EVENTS -> EventsScreen(
                            events = personalHubState.events,
                            uiLanguage = state.settings.uiLanguage,
                            onBack = { overlayDest = OverlayDestination.NONE },
                            onSaveEvent = { id, title, dateMillis, category, note ->
                                viewModel.saveEvent(id, title, dateMillis, category, note)
                            },
                            onDeleteEvent = { viewModel.deleteEvent(it) }
                        )
                        OverlayDestination.NONE -> when (activeTab) {
                            MainTab.DASHBOARD -> DashboardScreen(
                                state = state,
                                onStartFocusClick = { currentTab = MainTab.FOCUS },
                                onOpenTasksClick = { currentTab = MainTab.TASKS },
                                onOpenBlockerClick = {
                                    requestedShieldTab = 0
                                    currentTab = MainTab.BLOCKER
                                },
                                onOpenRewardsClick = {
                                    requestedShieldTab = 2
                                    currentTab = MainTab.BLOCKER
                                },
                                onOpenHeadmasterClick = { currentTab = MainTab.COACH },
                                onOpenReportsClick = {
                                    requestedReportsTab = 1
                                    overlayDest = OverlayDestination.REPORTS_LOGS
                                },
                                onOpenSettingsClick = { overlayDest = OverlayDestination.SETTINGS },
                                onOpenHelpClick = { overlayDest = OverlayDestination.HELP_ABOUT },
                                onOpenRoutineClick = {
                                    requestedReportsTab = 0
                                    overlayDest = OverlayDestination.REPORTS_LOGS
                                },
                                onOpenMoneyClick = { overlayDest = OverlayDestination.MONEY },
                                onOpenClientsClick = { overlayDest = OverlayDestination.CLIENTS },
                                onOpenNotesClick = { overlayDest = OverlayDestination.NOTES },
                                onOpenEventsClick = { overlayDest = OverlayDestination.EVENTS },
                                onToggleRoutineDoneToday = { viewModel.toggleRoutineBlockCompletedToday(it) },
                                onPlayDailyMotivation = { viewModel.playDailyMotivationNow() },
                                onQuickStartTaskFocus = { task ->
                                    viewModel.startFocusSession(task, task.estimatedMinutes.coerceIn(5, 240))
                                    currentTab = MainTab.FOCUS
                                },
                                onDismissAlert = { id -> viewModel.dismissNotification(id) },
                                syncUserProfile = syncUserProfile,
                                isSyncing = isSyncing,
                                onSignInGoogle = { viewModel.signInForCloudSync(context) },
                                onBackupToCloud = { viewModel.backupToCloud() },
                                onSignOutGoogle = { viewModel.signOutCloudSync(context, clearLocalData = false) }
                            )
                            MainTab.TASKS -> TasksScreen(
                                state = state,
                                pendingProofTask = pendingProofTask,
                                onDismissProofSheet = { viewModel.dismissProofSheet() },
                                onSaveTask = { existingId, title, desc, cat, prio, deadline, estMin, rec, mand, photo, shot, written, focusReq, confirmReq, remMin, initialSubtasks ->
                                    viewModel.saveTask(
                                        existingId, title, desc, cat, prio, deadline, estMin, rec, mand,
                                        photo, shot, written, focusReq, confirmReq, remMin, initialSubtasks
                                    )
                                },
                                onDeleteTask = { viewModel.deleteTask(it) },
                                onUpdateStatus = { task, status -> viewModel.updateTaskStatus(task, status) },
                                onAddSubtask = { taskId, title -> viewModel.addSubtask(taskId, title) },
                                onToggleSubtask = { viewModel.toggleSubtask(it) },
                                onDeleteSubtask = { viewModel.deleteSubtask(it) },
                                onSubmitProof = { task, report, photo, shot, confirmed, aiNote ->
                                    viewModel.submitProofForTask(task, report, photo, shot, confirmed, aiNote)
                                },
                                onRequestAiAdvisory = { title, note, uri ->
                                    viewModel.requestAiAdvisoryOnProofImage(title, note, uri)
                                },
                                onStartFocusForTask = { task ->
                                    viewModel.startFocusSession(task, task.estimatedMinutes.coerceIn(5, 240))
                                    currentTab = MainTab.FOCUS
                                }
                            )
                            MainTab.FOCUS -> FocusModeScreen(
                                state = state,
                                onStartFocus = { task, mins, brk -> viewModel.startFocusSession(task, mins, brk) },
                                onPause = { viewModel.pauseFocus() },
                                onResume = { viewModel.resumeFocus() },
                                onEnd = { viewModel.endFocus() },
                                onSkipBreak = { viewModel.skipBreak() }
                            )
                            MainTab.BLOCKER -> AppBlockerScreen(
                                state = state,
                                installedApps = installedApps,
                                initialTab = requestedShieldTab,
                                onRefreshHealth = { viewModel.refreshSystemState() },
                                onToggleMonitorService = { viewModel.toggleMonitorService(it) },
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onToggleBlockedApp = { pkg, label, blocked ->
                                    viewModel.toggleBlockedApp(pkg, label, blocked)
                                },
                                onBlockAllSocialDistractions = { viewModel.blockAllDefaultDistractions() },
                                onClearAllBlockedApps = { viewModel.clearAllBlockedApps() },
                                onUseEntertainment = { mins, label -> viewModel.useEntertainmentTime(mins, label) },
                                onToggleRewardQualifying = { viewModel.toggleRewardQualifying(it) },
                                onSetAppDailyLimit = { pkg, label, mins -> viewModel.setAppDailyLimit(pkg, label, mins) },
                                onSetGlobalSocialLimit = { mins -> viewModel.setGlobalDailySocialLimit(mins) },
                                onStartIroncladLock = { hrs -> viewModel.startIroncladLockout(hrs) },
                                onStartIroncladUntilMidnight = { viewModel.startIroncladUntilMidnight() },
                                onSetPartnerPin = { pin -> viewModel.setPartnerPin(pin) },
                                onClearPartnerPin = { pin -> viewModel.clearPartnerPin(pin) },
                                onJudgeOverrideReason = { target, reason -> viewModel.judgeOverrideReason(target, reason) },
                                lastOverrideReason = lastOverrideReason
                            )
                            MainTab.COACH -> AiHeadmasterScreen(
                                state = state,
                                messages = coachMessages,
                                coachUiState = coachUiState,
                                onBack = null,
                                onStartFocusAction = { currentTab = MainTab.FOCUS },
                                onOpenTasksAction = { currentTab = MainTab.TASKS },
                                onOpenBlockerAction = {
                                    requestedShieldTab = 0
                                    currentTab = MainTab.BLOCKER
                                },
                                onSendMessage = { prompt, speak -> viewModel.sendCoachMessage(prompt, speak) },
                                onSendMessageWithImage = { prompt, speak, uri -> viewModel.sendCoachMessage(prompt, speak, uri) },
                                onSpeakText = { viewModel.speakText(it) },
                                onStopSpeaking = { viewModel.stopSpeaking() },
                                onDeleteQuickPrompt = { viewModel.hideCoachPrompt(it) },
                                onRestoreQuickPrompts = { viewModel.restoreAllCoachPrompts() },
                                onNavigateToTarget = navigateToTarget,
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                pendingActions = pendingCoachActions,
                                onConfirmPendingAction = { viewModel.confirmPendingCoachAction(it) },
                                onDismissPendingAction = { viewModel.dismissPendingCoachAction(it) },
                                onClearHistory = { viewModel.clearCoachHistory() },
                                onRetryLastMessage = {
                                    viewModel.retryLastCoachMessage(
                                        state.settings.ttsEnabled && state.settings.autoSpeakCoachReplies
                                    )
                                }
                            )
                        }
                    }
                    }
                }
            }
        }
    }
        AppLockOverlay(
            visible = isAppLocked && state.settings.appLockEnabled,
            onUnlocked = { isAppLocked = false }
        )
        if (!state.settings.hasSeenAppTour && !(isAppLocked && state.settings.appLockEnabled)) {
            AppWalkthroughTourDialog(
                uiLanguage = state.settings.uiLanguage,
                onDismiss = { viewModel.updateSettings { it.copy(hasSeenAppTour = true) } }
            )
        }
        val updateInfo = availableUpdate
        if (updateInfo != null &&
            state.settings.hasSeenAppTour &&
            !(isAppLocked && state.settings.appLockEnabled)
        ) {
            AppUpdateDialog(
                info = updateInfo,
                uiLanguage = state.settings.uiLanguage,
                onUpdateNow = {
                    AppUpdateChecker.openDownload(context, updateInfo)
                    if (!updateInfo.forceUpdate) availableUpdate = null
                },
                onLater = {
                    AppUpdateChecker.dismissVersion(context, updateInfo.versionName)
                    availableUpdate = null
                }
            )
        }
    }
}
