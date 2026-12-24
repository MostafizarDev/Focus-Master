package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiHeadmasterRepository
import com.example.ai.AppScreenTarget
import com.example.ai.CoachActionCommand
import com.example.ai.CoachActionType
import com.example.ai.CoachControlParser
import com.example.ai.ExecutedCoachAction
import com.example.ai.OverrideJudgeVerdict
import com.example.blocker.AppMonitorService
import com.example.blocker.DeviceOwnerController
import com.example.blocker.DeviceOwnerEligibility
import com.example.blocker.EnforcementHealthEvaluator
import com.example.blocker.EnforcementHealthReport
import com.example.blocker.InstalledLauncherApp
import com.example.blocker.IroncladChallengeEngine
import com.example.blocker.UsageStatsHelper
import com.example.coach.ExternalActionRequest
import com.example.coach.ExternalAssistantLauncher
import com.example.coach.GeminiVoiceSynthesizer
import com.example.coach.HeadmasterTtsManager
import com.example.coach.OfflineHeadmasterBank
import com.example.coach.TtsStatus
import com.example.data.hub.FinanceType
import com.example.data.hub.PersonalHubState
import com.example.data.hub.PersonalHubStore
import com.example.data.hub.PersonalNote
import com.example.data.hub.formatClientMoney
import com.example.data.hub.formatMoneyAmount
import com.example.data.hub.resolveFinanceCategoryLabel
import com.example.widget.FocusMasterWidgetProvider
import com.example.data.local.AppUsageRecordEntity
import com.example.data.local.BlockedAppEntity
import com.example.data.local.CoachMessageEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DisciplineNotificationEntity
import com.example.data.local.EmergencyOverrideEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.FocusSessionEntity
import com.example.data.local.ProofRecordEntity
import com.example.data.local.RewardLedgerEntity
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserSettings
import com.example.data.local.UserSettingsStore
import com.example.domain.DateKeys
import com.example.domain.EntertainmentUnlockState
import com.example.domain.FocusScoreBreakdown
import com.example.domain.FocusScoreEngine
import com.example.domain.RewardIntegrityEngine
import com.example.domain.ScheduleFallbackAdvisor
import com.example.domain.TaskCompletionCheck
import com.example.focus.FocusAmbientSoundPlayer
import com.example.focus.FocusTimerService
import com.example.focus.FocusTimerSnapshot
import com.example.model.CoachLanguage
import com.example.model.CoachPersonaMode
import com.example.model.DisciplineMode
import com.example.model.EnforcementHealthState
import com.example.model.ProofType
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.model.VoiceProfile
import com.example.reminders.EventAlarmScheduler
import com.example.reminders.ReminderScheduler
import com.example.reminders.RoutineAlarmScheduler
import com.example.reminders.SmartReminderWorker
import com.example.sync.BackupJsonCodec
import com.example.sync.CloudSyncRepository
import com.example.sync.DriveAuthResult
import com.example.sync.DriveAutoBackupWorker
import com.example.sync.DriveBackupFile
import com.example.sync.GoogleDriveBackupManager
import com.example.sync.LinkedPcCommandHandler
import com.example.sync.SyncUserProfile
import com.example.sync.WebPairManager
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

data class CoachMessage(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val isOfflineFallback: Boolean = false,
    val executedActions: List<ExecutedCoachAction> = emptyList()
)

data class PendingCoachAction(
    val id: Long,
    val command: CoachActionCommand,
    val summary: String,
    val userMessage: String
)

data class SnackbarEvent(
    val id: Long = System.nanoTime(),
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val text: String) : CoachUiState
    data class Success(val text: String) : CoachUiState
    data class Error(val message: String) : CoachUiState
}

data class MainUiState(
    val settings: UserSettings = UserSettings(),
    val tasks: List<TaskEntity> = emptyList(),
    val subtasksByTask: Map<Long, List<SubtaskEntity>> = emptyMap(),
    val sessions: List<FocusSessionEntity> = emptyList(),
    val blockedApps: List<BlockedAppEntity> = emptyList(),
    val todayUsage: List<AppUsageRecordEntity> = emptyList(),
    val allUsage: List<AppUsageRecordEntity> = emptyList(),
    val proofRecords: List<ProofRecordEntity> = emptyList(),
    val rewardLedger: List<RewardLedgerEntity> = emptyList(),
    val dailyLogs: List<DailyLogEntity> = emptyList(),
    val scheduleBlocks: List<ScheduleBlockEntity> = emptyList(),
    val emergencyOverrides: List<EmergencyOverrideEntity> = emptyList(),
    val notifications: List<DisciplineNotificationEntity> = emptyList(),
    val timer: FocusTimerSnapshot = FocusTimerSnapshot(),
    val isMonitorRunning: Boolean = false,
    val enforcementHealth: EnforcementHealthReport? = null,
    val ttsStatus: TtsStatus = TtsStatus(),
    val focusScore: FocusScoreBreakdown = FocusScoreBreakdown(0, 0, 0, 0, 0, 0, ""),
    val streakDays: Int = 0,
    val todayFocusMinutes: Int = 0,
    val todaySocialMinutes: Int = 0,
    val availableEntertainmentMinutes: Int = 0,
    val entertainmentUnlockState: EntertainmentUnlockState = EntertainmentUnlockState.Locked("No focus earned", 0)
)

class MainViewModel(
    private val appContext: Context,
    private val db: FocusDatabase,
    private val settingsStore: UserSettingsStore,
    private val rewardEngine: RewardIntegrityEngine,
    private val aiRepo: AiHeadmasterRepository,
    private val cloudSync: CloudSyncRepository,
    private val ttsManager: HeadmasterTtsManager
) : ViewModel() {

    private val _installedApps = MutableStateFlow<List<InstalledLauncherApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledLauncherApp>> = _installedApps.asStateFlow()

    val personalHubStore = PersonalHubStore(appContext)
    val personalHubState: StateFlow<PersonalHubState> = personalHubStore.state
    private val hubSyncPrefs = appContext.getSharedPreferences("focus_master_hub_sync", Context.MODE_PRIVATE)
    private var hubPushJob: Job? = null
    private var hubListenJob: Job? = null
    private var suppressNextRemoteApply = false

    private val _enforcementHealth = MutableStateFlow<EnforcementHealthReport?>(null)
    private val _deviceOwnerEligibility = MutableStateFlow(DeviceOwnerController.checkEligibility(appContext))
    val deviceOwnerEligibility: StateFlow<DeviceOwnerEligibility> = _deviceOwnerEligibility.asStateFlow()

    private val geminiVoice = GeminiVoiceSynthesizer.sharedInstance()
    private var activeSpeechJob: Job? = null

    private val pendingActionIdGen = AtomicLong(1L)
    private fun nextPendingActionId(): Long = pendingActionIdGen.getAndIncrement()

    private val coachWelcomeMessage = CoachMessage(
        id = -1L,
        isUser = false,
        text = "আসসালামু আলাইকুম! আমি আপনার কড়া হেডমাস্টার। আজকের কাজ, ফোকাস সেশন বা distraction বন্ধ করতে আমাকে বলুন — অথবা লিখুন 'অফিস শুরু'।",
        isOfflineFallback = false
    )

    private val assistantWelcomeMessage = CoachMessage(
        id = -2L,
        isUser = false,
        text = "হ্যালো! আমি আপনার Personal Assistant। অ্যাপ ওপেন করা, YouTube-এ গান চালানো, অ্যালার্ম সেট করা, ম্যাপস খোঁজা, মেসেজ লেখা বা স্ক্রিনশট পড়া—বলুন কী করে দেব?",
        isOfflineFallback = false
    )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val coachMessages: StateFlow<List<CoachMessage>> = settingsStore.settingsFlow
        .map { it.coachPersonaMode }
        .distinctUntilChanged()
        .flatMapLatest { mode ->
            val welcome = if (mode == CoachPersonaMode.ASSISTANT) assistantWelcomeMessage else coachWelcomeMessage
            db.coachMessageDao().observeMessagesByPersona(mode.name).map { entities ->
                if (entities.isEmpty()) {
                    listOf(welcome)
                } else {
                    entities.map { entity ->
                        CoachMessage(
                            id = entity.id,
                            isUser = entity.isUser,
                            text = entity.text,
                            isOfflineFallback = entity.isOfflineFallback,
                            executedActions = decodeCoachActions(entity.actionsJson)
                        )
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), listOf(coachWelcomeMessage))

    private val _coachUiState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val coachUiState: StateFlow<CoachUiState> = _coachUiState.asStateFlow()

    private val _pendingCoachActions = MutableStateFlow<List<PendingCoachAction>>(emptyList())
    val pendingCoachActions: StateFlow<List<PendingCoachAction>> = _pendingCoachActions.asStateFlow()

    private var lastOnlineSendAtMillis = 0L
    private val onlineSendTimestamps = ArrayDeque<Long>()
    private var lastFailedPrompt: String? = null

    private val _modelProbeResult = MutableStateFlow<String?>(null)
    val modelProbeResult: StateFlow<String?> = _modelProbeResult.asStateFlow()

    val syncUserProfile: StateFlow<SyncUserProfile?> = cloudSync.authStateFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), cloudSync.currentProfile())

    val syncUserEmail: StateFlow<String?> = syncUserProfile
        .map { it?.email ?: it?.uid }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), cloudSync.currentUser()?.email)

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _pendingAccountSwitchUid = MutableStateFlow<String?>(null)
    val pendingAccountSwitchUid: StateFlow<String?> = _pendingAccountSwitchUid.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private enum class PendingDriveAction { BACKUP, LIST_RESTORE, DOWNLOAD }

    private val driveManager = GoogleDriveBackupManager()
    private var pendingDriveAction: PendingDriveAction? = null
    private var pendingDownloadFile: DriveBackupFile? = null

    private val _isDriveBusy = MutableStateFlow(false)
    val isDriveBusy: StateFlow<Boolean> = _isDriveBusy.asStateFlow()

    private val _driveMessage = MutableStateFlow<String?>(null)
    val driveMessage: StateFlow<String?> = _driveMessage.asStateFlow()

    private val _driveBackups = MutableStateFlow<List<DriveBackupFile>>(emptyList())
    val driveBackups: StateFlow<List<DriveBackupFile>> = _driveBackups.asStateFlow()

    private val _pendingDriveAuthIntent = MutableStateFlow<IntentSender?>(null)
    val pendingDriveAuthIntent: StateFlow<IntentSender?> = _pendingDriveAuthIntent.asStateFlow()

    val lastOverrideReason: StateFlow<String?> = db.proofAndRewardDao()
        .observeEmergencyOverrides()
        .map { it.firstOrNull()?.reason }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _snackbarEvent = MutableStateFlow<SnackbarEvent?>(null)
    val snackbarEvent: StateFlow<SnackbarEvent?> = _snackbarEvent.asStateFlow()

    private val _pendingProofTask = MutableStateFlow<TaskEntity?>(null)
    val pendingProofTask: StateFlow<TaskEntity?> = _pendingProofTask.asStateFlow()

    private val _navigationRequest = MutableStateFlow<AppScreenTarget?>(null)
    val navigationRequest: StateFlow<AppScreenTarget?> = _navigationRequest.asStateFlow()

    fun consumeNavigationRequest() {
        _navigationRequest.value = null
    }

    private val _externalActionRequest = MutableStateFlow<ExternalActionRequest?>(null)
    val externalActionRequest: StateFlow<ExternalActionRequest?> = _externalActionRequest.asStateFlow()

    fun consumeExternalActionRequest() {
        _externalActionRequest.value = null
    }

    private val coreA = combine(
        settingsStore.settingsFlow,
        db.taskDao().observeAllTasks(),
        db.taskDao().observeAllSubtasks(),
        db.focusSessionDao().observeAllSessions(),
        db.blockedAppDao().observeBlockedApps()
    ) { settings, tasks, subtasks, sessions, blockedApps ->
        CoreBundleA(settings, tasks, subtasks, sessions, blockedApps)
    }

    private val coreB = combine(
        db.appUsageDao().observeUsageForDate(DateKeys.today()),
        db.appUsageDao().observeAllUsage(),
        db.proofAndRewardDao().observeProofRecords(),
        db.proofAndRewardDao().observeRewardLedger(),
        db.dailyLogAndScheduleDao().observeDailyLogs()
    ) { todayUsage, allUsage, proofs, ledger, logs ->
        CoreBundleB(todayUsage, allUsage, proofs, ledger, logs)
    }

    private val coreC = combine(
        db.dailyLogAndScheduleDao().observeScheduleBlocks(),
        db.proofAndRewardDao().observeEmergencyOverrides(),
        db.dailyLogAndScheduleDao().observeNotifications(),
        FocusTimerService.timerState,
        AppMonitorService.isRunning
    ) { schedule, overrides, notifications, timer, monitorRunning ->
        CoreBundleC(schedule, overrides, notifications, timer, monitorRunning)
    }

    val uiState: StateFlow<MainUiState> = combine(
        coreA,
        coreB,
        coreC,
        _enforcementHealth,
        ttsManager.status
    ) { a, b, c, health, ttsStatus ->
        val currentDayKey = DateKeys.today()
        val todaySessions = a.sessions.filter { DateKeys.fromMillis(it.startedAtMillis) == currentDayKey }
        val todayFocusMinutes = (todaySessions.sumOf { it.actualFocusedSeconds } / 60L).toInt()
        val todaySocialMinutes = b.todayUsage.filter { it.isSocialOrEntertainment }.sumOf { it.foregroundMinutes }
        val todayOverrides = FocusScoreEngine.countOverridesForDate(c.overrides, currentDayKey)
        val hasTodayLog = b.logs.any { it.dateKey == currentDayKey }
        val focusScore = FocusScoreEngine.compute(
            tasks = a.tasks,
            todayFocusMinutes = todayFocusMinutes,
            dailyFocusGoalMinutes = a.settings.dailyFocusGoalMinutes,
            socialMediaMinutes = todaySocialMinutes,
            todayOverridesCount = todayOverrides,
            hasTodayDailyLog = hasTodayLog
        )
        val netRewardToday = b.ledger
            .filter { it.dateKey == currentDayKey }
            .sumOf { it.minutesDelta }
            .coerceAtLeast(0)
        val unlockState = rewardEngine.evaluateEntertainmentUnlock(a.tasks, netRewardToday, a.settings)
        val streak = FocusScoreEngine.calculateStreakDays(b.logs, a.sessions)

        MainUiState(
            settings = a.settings,
            tasks = a.tasks,
            subtasksByTask = a.subtasks.groupBy { it.taskId },
            sessions = a.sessions,
            blockedApps = a.blockedApps,
            todayUsage = b.todayUsage,
            allUsage = b.allUsage,
            proofRecords = b.proofs,
            rewardLedger = b.ledger,
            dailyLogs = b.logs,
            scheduleBlocks = c.schedule,
            emergencyOverrides = c.overrides,
            notifications = c.notifications,
            timer = c.timer,
            isMonitorRunning = c.monitorRunning,
            enforcementHealth = health,
            ttsStatus = ttsStatus,
            focusScore = focusScore,
            streakDays = streak,
            todayFocusMinutes = todayFocusMinutes,
            todaySocialMinutes = todaySocialMinutes,
            availableEntertainmentMinutes = netRewardToday,
            entertainmentUnlockState = unlockState
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), MainUiState())

    @OptIn(kotlinx.coroutines.FlowPreview::class)
    private fun startLinkedPcSyncLoop() {
        viewModelScope.launch {
            syncUserProfile.collect { profile ->
                if (profile != null) {
                    WebPairManager.startBridge(appContext) { _, cmd ->
                        viewModelScope.launch {
                            LinkedPcCommandHandler.execute(this@MainViewModel, cmd)
                        }
                    }
                    forcePushLinkedPcSnapshot()
                } else {
                    WebPairManager.stopBridge()
                }
            }
        }
        viewModelScope.launch {
            uiState
                .debounce(700L)
                .collect { state ->
                    if (WebPairManager.hasActiveDevices(appContext)) {
                        val name = resolveActiveUserName(state.settings)
                            .ifBlank { syncUserProfile.value?.displayName.orEmpty() }
                            .ifBlank { "Focus User" }
                        WebPairManager.pushStateToActiveDevices(appContext, state, name)
                    }
                }
        }
    }

    fun forcePushLinkedPcSnapshot() {
        viewModelScope.launch {
            val state = uiState.value
            val name = resolveActiveUserName(state.settings)
                .ifBlank { syncUserProfile.value?.displayName.orEmpty() }
                .ifBlank { "Focus User" }
            WebPairManager.pushStateToActiveDevices(appContext, state, name, force = true)
        }
    }

    init {
        refreshSystemState()
        startLinkedPcSyncLoop()
        startPersonalHubCloudSync()
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearSnackbar() {
        _snackbarEvent.value = null
    }

    fun dismissProofSheet() {
        _pendingProofTask.value = null
    }

    fun openProofSheet(task: TaskEntity) {
        _pendingProofTask.value = task
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            val snapshot = EnforcementHealthEvaluator.captureSnapshot(appContext, AppMonitorService.isRunning.value)
            val settings = uiState.value.settings
            val expected = settings.onboardingConfirmed && (settings.blockingScheduleEnabled || settings.disciplineMode != DisciplineMode.NORMAL)
            _enforcementHealth.value = EnforcementHealthEvaluator.evaluate(snapshot, expected)
            _deviceOwnerEligibility.value = DeviceOwnerController.checkEligibility(appContext)

            val apps = withContext(Dispatchers.IO) {
                db.blockedAppDao().getActiveBlockedAppsOnce()
                    .filter {
                        UsageStatsHelper.isBankOrFinancialApp(appContext, it.packageName, it.appLabel) ||
                            UsageStatsHelper.isSystemUtilityApp(it.packageName, it.appLabel) ||
                            UsageStatsHelper.isEssentialProtectedPackage(appContext, it.packageName)
                    }
                    .forEach { db.blockedAppDao().removeBlockedApp(it.packageName) }
                UsageStatsHelper.getInstalledLaunchableApps(appContext)
            }
            _installedApps.value = apps

            val blocks = withContext(Dispatchers.IO) {
                db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
            }
            RoutineAlarmScheduler.rescheduleAll(appContext, blocks)
            EventAlarmScheduler.rescheduleAll(appContext, personalHubStore.state.value.events)

            refreshTodayUsage()
            checkMorningBriefingIfDue()
        }
    }

    private fun resolveActiveUserName(settings: UserSettings): String {
        val googleName = syncUserProfile.value?.displayName
            ?: runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.displayName }.getOrNull()
        return OfflineHeadmasterBank.resolveUserFirstName(settings.preferredUserName, googleName)
    }

    fun checkMorningBriefingIfDue() {
        viewModelScope.launch {
            val settings = settingsStore.settingsFlow.first()
            if (!settings.onboardingConfirmed || !settings.autoMorningBriefingEnabled) return@launch
            val today = DateKeys.today()
            if (settings.lastMorningGreetingDateKey == today) return@launch

            val cal = java.util.Calendar.getInstance()
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
            settingsStore.update { it.copy(lastMorningGreetingDateKey = today) }

            val state = uiState.value
            val pending = state.tasks.count { it.status != TaskStatus.COMPLETED.name }
            val userName = resolveActiveUserName(settings)
            val speech = OfflineHeadmasterBank.buildMorningGreetingSpeech(
                language = settings.ttsLanguage,
                pendingTasks = pending,
                streakDays = state.streakDays,
                dayIndex = dayOfYear,
                hour = hour,
                userName = userName
            )
            if (settings.ttsEnabled) {
                ttsManager.speak(speech, settings)
            }
        }
    }

    fun playDailyMotivationNow() {
        val state = uiState.value
        val cal = java.util.Calendar.getInstance()
        val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
        val pending = state.tasks.count { it.status != TaskStatus.COMPLETED.name }
        val userName = resolveActiveUserName(state.settings)
        val speech = OfflineHeadmasterBank.buildMorningGreetingSpeech(
            language = state.settings.ttsLanguage,
            pendingTasks = pending,
            streakDays = state.streakDays,
            dayIndex = dayOfYear,
            hour = hour,
            userName = userName
        )
        speakWithBestVoice(
            text = speech,
            settings = state.settings.copy(ttsEnabled = true),
            forceBypassCooldown = true,
            showUnavailableToast = true
        )
    }

    fun refreshTodayUsage() {
        viewModelScope.launch(Dispatchers.IO) {
            if (!EnforcementHealthEvaluator.hasUsageStatsPermission(appContext)) return@launch
            val blockedPkgs = db.blockedAppDao().getActiveBlockedAppsOnce().map { it.packageName }.toSet()
            val records = UsageStatsHelper.queryTodayAppUsage(appContext, blockedPkgs)
            db.appUsageDao().replaceForDate(DateKeys.today(), records)
        }
    }

    fun confirmOnboardingStrict() {
        viewModelScope.launch {
            settingsStore.confirmOnboardingStrictDefaults()
            ReminderScheduler.scheduleAll(appContext, uiState.value.settings.repeatReminderIntervalMinutes)
            val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
            RoutineAlarmScheduler.rescheduleAll(appContext, blocks)
            val startRes = AppMonitorService.start(appContext)
            if (startRes.isFailure) {
                _toastMessage.value = "Strict Mode enabled. Grant permissions in App Blocker to activate guard."
            } else {
                _toastMessage.value = "Strict Mode activated with Bengali Headmaster voice."
            }
            refreshSystemState()
        }
    }

    fun toggleMonitorService(start: Boolean) {
        viewModelScope.launch {
            if (start) {
                val res = AppMonitorService.start(appContext)
                if (res.isFailure) {
                    _toastMessage.value = "Unable to start Monitor Service: ${res.exceptionOrNull()?.localizedMessage}"
                }
            } else {
                AppMonitorService.stop(appContext)
            }
            refreshSystemState()
        }
    }

    fun saveTask(
        existingId: Long?,
        title: String,
        description: String,
        category: TaskCategory,
        priority: TaskPriority,
        deadlineMillis: Long,
        estimatedMinutes: Int,
        recurrenceName: String,
        isMandatory: Boolean,
        requirePhoto: Boolean,
        requireScreenshot: Boolean,
        requireWritten: Boolean,
        requireFocusSession: Boolean,
        requireManualConfirm: Boolean,
        reminderIntervalMinutes: Int,
        initialSubtasks: List<String> = emptyList()
    ) {
        if (title.isBlank()) {
            _toastMessage.value = "Task title cannot be empty."
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = existingId?.let { db.taskDao().getTaskById(it) }
            val entity = TaskEntity(
                id = existing?.id ?: 0L,
                title = title.trim(),
                description = description.trim(),
                category = category.name,
                priority = priority.name,
                status = existing?.status ?: TaskStatus.PENDING.name,
                startTimeMillis = existing?.startTimeMillis ?: now,
                deadlineMillis = deadlineMillis,
                estimatedMinutes = estimatedMinutes.coerceIn(5, 480),
                recurrence = recurrenceName,
                isMandatory = isMandatory,
                requirePhotoProof = requirePhoto,
                requireScreenshotProof = requireScreenshot,
                requireWrittenReport = requireWritten,
                requireFocusSession = requireFocusSession,
                requireManualConfirm = requireManualConfirm,
                reminderIntervalMinutes = reminderIntervalMinutes.coerceIn(10, 240),
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now,
                completedAtMillis = existing?.completedAtMillis
            )
            val savedId = if (existing != null) {
                db.taskDao().updateTask(entity)
                existing.id
            } else {
                db.taskDao().insertTask(entity)
            }
            val cleanedSubtasks = initialSubtasks.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
            if (cleanedSubtasks.isNotEmpty()) {
                val currentSubs = db.taskDao().getSubtasksForTaskOnce(savedId)
                val existingLower = currentSubs.map { it.title.trim().lowercase() }.toHashSet()
                var nextOrder = (currentSubs.maxOfOrNull { it.sortOrder } ?: -1) + 1
                val toAdd = cleanedSubtasks.filter { existingLower.add(it.lowercase()) }.map { sub ->
                    SubtaskEntity(taskId = savedId, title = sub, sortOrder = nextOrder++)
                }
                if (toAdd.isNotEmpty()) db.taskDao().insertSubtasks(toAdd)
            }
            FocusMasterWidgetProvider.refreshAll(appContext)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            val snapshot = db.taskDao().getTaskById(taskId) ?: return@launch
            val subtasksSnapshot = db.taskDao().getSubtasksForTaskOnce(taskId)
            db.taskDao().deleteTaskById(taskId)
            _snackbarEvent.value = SnackbarEvent(
                message = "Deleted \"${snapshot.title}\"",
                actionLabel = "Undo",
                onAction = {
                    viewModelScope.launch {
                        db.taskDao().insertTask(snapshot)
                        if (subtasksSnapshot.isNotEmpty()) {
                            db.taskDao().insertSubtasks(subtasksSnapshot)
                        }
                    }
                }
            )
        }
    }

    fun updateTaskStatus(task: TaskEntity, targetStatus: TaskStatus) {
        if (targetStatus == TaskStatus.COMPLETED) {
            attemptCompleteTask(task)
            return
        }
        updateTaskStatusDirect(task, targetStatus)
    }

    fun updateTaskStatusDirect(task: TaskEntity, targetStatus: TaskStatus) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updated = task.copy(
                status = targetStatus.name,
                updatedAtMillis = now,
                completedAtMillis = if (targetStatus == TaskStatus.COMPLETED) now else null
            )
            db.taskDao().updateTask(updated)
            if (targetStatus == TaskStatus.COMPLETED) {
                endFocusIfLinkedToTask(task)
            }
        }
    }

    fun attemptCompleteTask(task: TaskEntity) {
        viewModelScope.launch {
            when (val check = rewardEngine.validateTaskCompletion(task)) {
                is TaskCompletionCheck.Ready -> {
                    val now = System.currentTimeMillis()
                    db.taskDao().updateTask(
                        task.copy(
                            status = TaskStatus.COMPLETED.name,
                            completedAtMillis = now,
                            updatedAtMillis = now
                        )
                    )
                    SmartReminderWorker.cancelTaskNotification(appContext, task.id)
                    val endedFocus = endFocusIfLinkedToTask(task)
                    val bonus = rewardEngine.evaluateAndGrantMandatoryDailyBonus(uiState.value.settings)
                    if (bonus > 0 && endedFocus) {
                        _toastMessage.value = "Task completed! Focus finished & +${bonus}m bonus earned."
                    } else if (bonus > 0) {
                        _toastMessage.value = "Task completed! +${bonus}m mandatory completion bonus earned."
                    } else if (endedFocus) {
                        _toastMessage.value = "Task completed — Focus session finished!"
                    }
                    FocusMasterWidgetProvider.refreshAll(appContext)
                }
                is TaskCompletionCheck.MissingRequirements -> {
                    _pendingProofTask.value = task
                    val strings = stringsFor(uiState.value.settings.uiLanguage)
                    val localizedMissing = localizeMissingProofReasons(check.missing, strings)
                    _toastMessage.value = "${strings.proofSavedMissingPrefix} ${localizedMissing.joinToString(", ")}"
                }
            }
        }
    }

    private fun localizeMissingProofReasons(
        raw: List<String>,
        strings: com.example.ui.i18n.AppStrings
    ): List<String> = raw.map { item ->
        when {
            item.contains("Photo", ignoreCase = true) -> strings.proofItemPhoto
            item.contains("Screenshot", ignoreCase = true) -> strings.proofItemScreenshot
            item.contains("Written", ignoreCase = true) -> strings.proofItemReport
            item.contains("Focus Session", ignoreCase = true) -> strings.proofItemFocusSession
            item.contains("Manual", ignoreCase = true) -> strings.proofItemManualConfirm
            else -> item
        }
    }

    fun submitProofForTask(
        task: TaskEntity,
        writtenReport: String,
        photoUri: Uri?,
        screenshotUri: Uri?,
        manualConfirmed: Boolean,
        aiAdvisoryNote: String?
    ) {
        viewModelScope.launch {
            val effectiveScreenshot = screenshotUri ?: if (task.requireScreenshotProof && !task.requirePhotoProof) photoUri else null
            val effectivePhoto = photoUri ?: if (task.requirePhotoProof && !task.requireScreenshotProof) screenshotUri else null
            val types = buildList {
                if (effectivePhoto != null) add(ProofType.PHOTO.name)
                if (effectiveScreenshot != null) add(ProofType.SCREENSHOT.name)
                if (writtenReport.trim().length >= 10) add(ProofType.WRITTEN_REPORT.name)
                if (manualConfirmed) add(ProofType.MANUAL_CONFIRMATION.name)
            }
            val completedById = db.focusSessionDao().getCompletedSessionsForTask(task.id)
            val completedSessions = if (completedById.isNotEmpty()) {
                completedById
            } else {
                uiState.value.sessions.filter {
                    it.completed && !it.interrupted &&
                        (it.taskId == task.id || it.taskTitle.equals(task.title, ignoreCase = true)) &&
                        it.startedAtMillis >= task.createdAtMillis - 60_000L
                }
            }
            val allTypes = if (completedSessions.isNotEmpty()) types + ProofType.FOCUS_SESSION.name else types

            val record = ProofRecordEntity(
                taskId = task.id,
                taskTitle = task.title,
                proofTypesSubmitted = allTypes.joinToString(","),
                writtenReport = writtenReport.trim(),
                mediaUriString = (effectiveScreenshot ?: effectivePhoto)?.toString(),
                proofTypePrimary = allTypes.firstOrNull() ?: ProofType.WRITTEN_REPORT.name,
                focusSessionId = completedSessions.firstOrNull()?.id,
                aiAdvisoryNote = aiAdvisoryNote,
                manualConfirmed = manualConfirmed
            )

            val result = rewardEngine.submitProofAndAttemptCompletion(record, task)
            val completed = result.getOrDefault(false)
            val strings = stringsFor(uiState.value.settings.uiLanguage)
            if (completed) {
                SmartReminderWorker.cancelTaskNotification(appContext, task.id)
                val endedFocus = endFocusIfLinkedToTask(task)
                val bonus = rewardEngine.evaluateAndGrantMandatoryDailyBonus(uiState.value.settings)
                _pendingProofTask.value = null
                _toastMessage.value = when {
                    bonus > 0 && endedFocus -> "${strings.proofSuccessToast} (+${bonus}m) • Focus finished"
                    bonus > 0 -> "${strings.proofSuccessToast} (+${bonus}m)"
                    endedFocus -> "${strings.proofSuccessToast} • Focus finished"
                    else -> strings.proofSuccessToast
                }
            } else {
                val check = rewardEngine.validateTaskCompletion(task)
                val missingList = (check as? TaskCompletionCheck.MissingRequirements)?.missing.orEmpty()
                val localized = localizeMissingProofReasons(missingList, strings)
                _toastMessage.value = "${strings.proofSavedMissingPrefix} ${localized.joinToString(", ")}"
            }
        }
    }

    suspend fun requestAiAdvisoryOnProofImage(taskTitle: String, note: String, uri: Uri): Result<String> {
        val settings = uiState.value.settings
        if (settings.offlineCoachOnly) {
            return Result.failure(IllegalStateException("Offline-only Coach mode is enabled in Settings."))
        }
        val bitmap = withContext(Dispatchers.IO) {
            appContext.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } ?: return Result.failure(IllegalStateException("Unable to decode selected image."))
        return aiRepo.reviewProofImageAdvisory(
            taskTitle = taskTitle,
            note = note,
            bitmap = bitmap,
            primaryModelId = settings.primaryGeminiModel,
            fallbackModelId = settings.fallbackGeminiModel,
            language = settings.coachLanguage
        )
    }

    fun addSubtask(taskId: Long, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            db.taskDao().insertSubtask(SubtaskEntity(taskId = taskId, title = title.trim()))
        }
    }

    fun toggleSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch {
            db.taskDao().updateSubtask(subtask.copy(isDone = !subtask.isDone))
        }
    }

    fun deleteSubtask(subtaskId: Long) {
        viewModelScope.launch {
            val snapshot = db.taskDao().getSubtaskById(subtaskId) ?: return@launch
            db.taskDao().deleteSubtaskById(subtaskId)
            _snackbarEvent.value = SnackbarEvent(
                message = "Subtask removed.",
                actionLabel = "Undo",
                onAction = {
                    viewModelScope.launch {
                        db.taskDao().insertSubtask(snapshot)
                    }
                }
            )
        }
    }

    fun startFocusSession(task: TaskEntity?, minutes: Int, breakMinutes: Int = 5) {
        FocusTimerService.start(
            context = appContext,
            taskId = task?.id,
            taskTitle = task?.title ?: "Deep Focus Work",
            minutes = minutes,
            breakMinutes = breakMinutes
        )
        val curSettings = uiState.value.settings
        if (curSettings.disciplineMode != DisciplineMode.NORMAL || curSettings.autoStartGuardOnFocus) {
            AppMonitorService.start(appContext)
        }
    }

    private fun endFocusIfLinkedToTask(task: TaskEntity): Boolean {
        val timer = uiState.value.timer
        if (!timer.isRunning && !timer.isBreakPhase) return false
        val matchesTask = (timer.taskId != null && timer.taskId == task.id) ||
            (timer.taskId == null && timer.taskTitle.equals(task.title, ignoreCase = true))
        if (!matchesTask) return false
        FocusAmbientSoundPlayer.stop()
        FocusTimerService.sendAction(appContext, FocusTimerService.ACTION_COMPLETE_BY_TASK)
        return true
    }

    fun pauseFocus() = FocusTimerService.sendAction(appContext, FocusTimerService.ACTION_PAUSE)
    fun resumeFocus() = FocusTimerService.sendAction(appContext, FocusTimerService.ACTION_RESUME)
    fun endFocus() {
        FocusAmbientSoundPlayer.stop()
        FocusTimerService.sendAction(appContext, FocusTimerService.ACTION_END)
    }
    fun skipBreak() = FocusTimerService.sendAction(appContext, FocusTimerService.ACTION_SKIP_BREAK)

    fun toggleBlockedApp(pkg: String, label: String, currentlyBlocked: Boolean) {
        viewModelScope.launch {
            if (!currentlyBlocked && UsageStatsHelper.isBankOrFinancialApp(appContext, pkg, label)) {
                _toastMessage.value = "$label is a banking/financial app and is permanently excluded for your security."
                return@launch
            }
            if (!currentlyBlocked &&
                uiState.value.settings.allowEssentialCommunicationApps &&
                UsageStatsHelper.isEssentialCommunicationPackage(pkg)
            ) {
                _toastMessage.value = "$label is protected for urgent messages. Turn off 'Protect WhatsApp & Urgent Messaging' first if you really want to block it."
                return@launch
            }
            val existing = db.blockedAppDao().getBlockedApp(pkg)
            db.blockedAppDao().upsertBlockedApp(
                existing?.copy(isBlocked = !currentlyBlocked, appLabel = label)
                    ?: BlockedAppEntity(packageName = pkg, appLabel = label, isBlocked = !currentlyBlocked)
            )
            if (uiState.value.settings.deviceOwnerConfirmed && _deviceOwnerEligibility.value.isDeviceOwner) {
                DeviceOwnerController.setPackagesSuspended(appContext, listOf(pkg), !currentlyBlocked)
            }
        }
    }

    fun clearAllBlockedApps() {
        viewModelScope.launch {
            val previouslyBlocked = db.blockedAppDao().getActiveBlockedAppsOnce().map { it.packageName }
            db.blockedAppDao().clearAllBlockedApps()
            if (previouslyBlocked.isNotEmpty() &&
                uiState.value.settings.deviceOwnerConfirmed &&
                _deviceOwnerEligibility.value.isDeviceOwner
            ) {
                DeviceOwnerController.setPackagesSuspended(appContext, previouslyBlocked, false)
            }
            _toastMessage.value = "All app blocks cleared. Switch ON only the apps you want blocked."
        }
    }

    fun blockAllDefaultDistractions() {
        viewModelScope.launch {
            val defaults = FocusDatabase.defaultWatchlistApps()
            defaults.forEach { defaultApp ->
                val existing = db.blockedAppDao().getBlockedApp(defaultApp.packageName)
                db.blockedAppDao().upsertBlockedApp(
                    existing?.copy(isBlocked = true) ?: defaultApp.copy(isBlocked = true)
                )
            }
            if (uiState.value.settings.deviceOwnerConfirmed && _deviceOwnerEligibility.value.isDeviceOwner) {
                DeviceOwnerController.setPackagesSuspended(appContext, defaults.map { it.packageName }, true)
            }
            _toastMessage.value = "All major social media & short-video apps are now blocked."
        }
    }

    fun toggleRewardQualifying(app: BlockedAppEntity) {
        viewModelScope.launch {
            db.blockedAppDao().upsertBlockedApp(app.copy(qualifiesForRewardUnlock = !app.qualifiesForRewardUnlock))
        }
    }

    fun setGlobalDailySocialLimit(limitMinutes: Int) {
        val clean = limitMinutes.coerceIn(0, 720)
        viewModelScope.launch {
            settingsStore.update { it.copy(dailySocialLimitMinutes = clean) }
            if (clean > 0) {
                AppMonitorService.start(appContext)
                _toastMessage.value = "Daily social limit set to ${clean}m."
            } else {
                _toastMessage.value = "Daily social limit cleared."
            }
        }
    }

    fun setAppDailyLimit(pkg: String, label: String, limitMinutes: Int) {
        val clean = limitMinutes.coerceIn(0, 720)
        viewModelScope.launch {
            if (clean > 0 && UsageStatsHelper.isBankOrFinancialApp(appContext, pkg, label)) {
                _toastMessage.value = "$label is a banking/financial app and stays permanently excluded."
                return@launch
            }
            val existing = db.blockedAppDao().getBlockedApp(pkg)
            if (clean > 0) {
                db.blockedAppDao().upsertBlockedApp(
                    existing?.copy(dailyLimitMinutes = clean, appLabel = label)
                        ?: BlockedAppEntity(
                            packageName = pkg,
                            appLabel = label,
                            isBlocked = false,
                            dailyLimitMinutes = clean
                        )
                )
                settingsStore.update { it.copy(perAppLimitEnabledPackages = it.perAppLimitEnabledPackages + pkg) }
                AppMonitorService.start(appContext)
                _toastMessage.value = "$label daily limit set to ${clean}m."
            } else {
                if (existing != null) {
                    db.blockedAppDao().updateDailyLimit(pkg, 0)
                }
                settingsStore.update { it.copy(perAppLimitEnabledPackages = it.perAppLimitEnabledPackages - pkg) }
                _toastMessage.value = "$label daily limit removed."
            }
        }
    }

    fun startIroncladLockout(durationHours: Int) {
        val hrs = durationHours.coerceIn(1, 24)
        val until = System.currentTimeMillis() + hrs * 3_600_000L
        viewModelScope.launch {
            settingsStore.update {
                it.copy(
                    disciplineMode = DisciplineMode.IRONCLAD,
                    ironcladLockUntilMillis = maxOf(it.ironcladLockUntilMillis, until)
                )
            }
            AppMonitorService.start(appContext)
            _toastMessage.value = "Ironclad Lock enabled for ${hrs}h."
        }
    }

    fun startIroncladUntilMidnight() {
        val cal = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val until = cal.timeInMillis
        viewModelScope.launch {
            settingsStore.update {
                it.copy(
                    disciplineMode = DisciplineMode.IRONCLAD,
                    ironcladLockUntilMillis = maxOf(it.ironcladLockUntilMillis, until)
                )
            }
            AppMonitorService.start(appContext)
            _toastMessage.value = "Ironclad Lock enabled until midnight."
        }
    }

    fun setPartnerPin(pin: String) {
        val clean = pin.trim()
        if (clean.length !in 4..12) {
            _toastMessage.value = "Partner PIN must be 4–12 characters."
            return
        }
        viewModelScope.launch {
            val (salt, hash) = withContext(Dispatchers.Default) {
                IroncladChallengeEngine.hashPartnerPin(clean)
            }
            settingsStore.update { it.copy(partnerPinSalt = salt, partnerPinHash = hash) }
            _toastMessage.value = "Accountability Partner PIN saved locally."
        }
    }

    fun clearPartnerPin(currentPin: String): Boolean {
        val settings = uiState.value.settings
        val valid = IroncladChallengeEngine.verifyPartnerPin(
            pin = currentPin.trim(),
            saltBase64 = settings.partnerPinSalt,
            expectedHashBase64 = settings.partnerPinHash
        )
        if (!valid) return false
        viewModelScope.launch {
            settingsStore.update { it.copy(partnerPinSalt = "", partnerPinHash = "") }
            _toastMessage.value = "Accountability Partner PIN removed."
        }
        return true
    }

    suspend fun judgeOverrideReason(targetLabel: String, reason: String): OverrideJudgeVerdict? {
        val state = uiState.value
        if (state.settings.offlineCoachOnly) return null
        val pendingCount = state.tasks.count { it.status != TaskStatus.COMPLETED.name }
        return try {
            aiRepo.evaluateOverrideReason(
                appLabel = targetLabel,
                reason = reason,
                pendingTasksCount = pendingCount,
                socialUsedMin = state.todaySocialMinutes,
                limitMin = state.settings.dailySocialLimitMinutes,
                language = state.settings.coachLanguage,
                primaryModelId = state.settings.primaryGeminiModel,
                fallbackModelId = state.settings.fallbackGeminiModel
            ).getOrNull()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    fun useEntertainmentTime(minutes: Int, appLabel: String) {
        viewModelScope.launch {
            val unlock = uiState.value.entertainmentUnlockState
            if (unlock is EntertainmentUnlockState.Locked) {
                _toastMessage.value = "Locked: ${unlock.reason}"
                return@launch
            }
            rewardEngine.consumeEntertainmentMinutes(minutes, appLabel).onSuccess { used ->
                _toastMessage.value = if (used > 0) "Used ${used}m entertainment on $appLabel." else "No minutes left."
            }
        }
    }

    fun clearCoachHistory() {
        viewModelScope.launch {
            val mode = uiState.value.settings.coachPersonaMode
            db.coachMessageDao().clearMessagesByPersona(mode.name)
            _pendingCoachActions.value = emptyList()
            _coachUiState.value = CoachUiState.Idle
            lastFailedPrompt = null
            _toastMessage.value = "${mode.label} chat history cleared."
        }
    }

    fun retryLastCoachMessage(speakReply: Boolean = false) {
        val prompt = lastFailedPrompt ?: return
        sendCoachMessage(prompt, speakReply)
    }

    fun confirmPendingCoachAction(actionId: Long) {
        val pending = _pendingCoachActions.value.firstOrNull { it.id == actionId } ?: return
        _pendingCoachActions.value = _pendingCoachActions.value.filterNot { it.id == actionId }
        viewModelScope.launch {
            val executed = executeCoachActions(
                actions = listOf(pending.command),
                userMessage = pending.userMessage,
                confirmed = true
            )
            if (executed.isNotEmpty()) {
                val msg = executed.joinToString("\n") { it.summary }
                db.coachMessageDao().insertMessage(
                    CoachMessageEntity(
                        isUser = false,
                        text = msg,
                        actionsJson = encodeCoachActions(executed),
                        personaMode = uiState.value.settings.coachPersonaMode.name
                    )
                )
                _toastMessage.value = executed.first().summary
            }
        }
    }

    fun dismissPendingCoachAction(actionId: Long) {
        _pendingCoachActions.value = _pendingCoachActions.value.filterNot { it.id == actionId }
    }

    fun sendCoachMessage(prompt: String, speakReply: Boolean = false, imageUri: Uri? = null) {
        val clean = prompt.trim()
        if (clean.isBlank() && imageUri == null) return
        if (_coachUiState.value is CoachUiState.Loading || _coachUiState.value is CoachUiState.Streaming) return
        val settings = uiState.value.settings
        val state = uiState.value
        val activeMode = settings.coachPersonaMode
        val activePersonaName = activeMode.name
        val displayPrompt = when {
            clean.isNotBlank() && imageUri != null -> "📎 $clean"
            imageUri != null -> "📎 Attached photo/screenshot"
            else -> clean
        }
        val effectivePrompt = clean.ifBlank { "Please read, explain, and help with this attached image." }

        if (!settings.offlineCoachOnly) {
            val now = System.currentTimeMillis()
            if (now - lastOnlineSendAtMillis < COACH_MIN_INTERVAL_MS) {
                _coachUiState.value = CoachUiState.Error("Please wait a moment before sending another message.")
                return
            }
            while (onlineSendTimestamps.isNotEmpty() && now - onlineSendTimestamps.first() > COACH_WINDOW_MS) {
                onlineSendTimestamps.removeFirst()
            }
            if (onlineSendTimestamps.size >= COACH_MAX_PER_WINDOW) {
                _coachUiState.value = CoachUiState.Error("Rate limit reached (20 messages per 5 minutes). Try again shortly or switch to Offline Coach.")
                return
            }
            lastOnlineSendAtMillis = now
            onlineSendTimestamps.addLast(now)
        }

        val isAssistant = activeMode == CoachPersonaMode.ASSISTANT
        val appStateContext = if (isAssistant) {
            buildAssistantDeviceContext(state)
        } else {
            buildCoachAppContext(state)
        }

        viewModelScope.launch {
            val recentEntities = db.coachMessageDao().getRecentMessagesByPersonaOnce(activePersonaName, 8).reversed()
            val assistantLabel = if (isAssistant) "Assistant" else "Coach"
            val recentHistory = recentEntities.joinToString("\n") { m ->
                val role = if (m.isUser) "User" else assistantLabel
                "$role: ${m.text.take(300)}"
            }

            db.coachMessageDao().insertMessage(
                CoachMessageEntity(
                    isUser = true,
                    text = displayPrompt,
                    createdAtMillis = System.currentTimeMillis(),
                    personaMode = activePersonaName
                )
            )

            // Instant deterministic fast-path for Telegram-style /commands (works online & offline!)
            if (!isAssistant && imageUri == null && clean.startsWith("/")) {
                val parsedSlash = com.example.ai.parseDirectSlashCommand(clean, state.tasks)
                if (parsedSlash != null) {
                    val quickReply = handleDirectSlashCommand(parsedSlash, settings)
                    db.coachMessageDao().insertMessage(
                        CoachMessageEntity(
                            isUser = false,
                            text = quickReply,
                            createdAtMillis = System.currentTimeMillis(),
                            personaMode = activePersonaName
                        )
                    )
                    _coachUiState.value = CoachUiState.Success(quickReply)
                    if (speakReply) speakWithBestVoice(quickReply, settings, forceBypassCooldown = true)
                    return@launch
                }
            }

            val userName = resolveActiveUserName(settings)
            if (settings.offlineCoachOnly) {
                val reply = if (isAssistant) {
                    buildOfflineAssistantReply(settings.coachLanguage, userName)
                } else {
                    OfflineHeadmasterBank.buildOfflineDirective(
                        language = settings.coachLanguage,
                        tasks = state.tasks,
                        todayFocusMinutes = state.todayFocusMinutes,
                        socialMinutes = state.todaySocialMinutes,
                        focusScore = state.focusScore.totalScore,
                        userName = userName
                    )
                }
                db.coachMessageDao().insertMessage(
                    CoachMessageEntity(
                        isUser = false,
                        text = reply,
                        isOfflineFallback = true,
                        createdAtMillis = System.currentTimeMillis(),
                        personaMode = activePersonaName
                    )
                )
                _coachUiState.value = CoachUiState.Success(reply)
                if (speakReply) speakWithBestVoice(reply, settings, forceBypassCooldown = true)
                return@launch
            }

            _coachUiState.value = CoachUiState.Loading
            try {
                val imageBitmap = imageUri?.let { uri ->
                    withContext(Dispatchers.IO) {
                        runCatching {
                            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                                BitmapFactory.decodeStream(stream)
                            }
                        }.getOrNull()
                    }
                }
                val controlResult = aiRepo.executeControlCommand(
                    userMessage = effectivePrompt,
                    appStateContext = appStateContext,
                    primaryModelId = settings.primaryGeminiModel,
                    fallbackModelId = settings.fallbackGeminiModel,
                    language = settings.coachLanguage,
                    recentHistory = recentHistory,
                    personaMode = activeMode,
                    imageBitmap = imageBitmap,
                    userName = userName,
                    onPartialReply = { partial ->
                        _coachUiState.value = CoachUiState.Streaming(partial)
                    }
                )
                val beforePending = _pendingCoachActions.value.size
                val executed = if (controlResult.actions.isNotEmpty()) {
                    executeCoachActions(
                        actions = controlResult.actions,
                        userMessage = effectivePrompt,
                        confirmed = false,
                        personaMode = activeMode
                    )
                } else {
                    emptyList()
                }
                val addedPending = _pendingCoachActions.value.size > beforePending
                val cleanReply = controlResult.reply.trim().ifEmpty {
                    when {
                        executed.isNotEmpty() -> executed.joinToString("\n") { "• ${it.summary}" }
                        addedPending -> "Please confirm the pending action below before I execute it."
                        else -> OfflineHeadmasterBank.buildOfflineDirective(
                            language = settings.coachLanguage,
                            tasks = state.tasks,
                            todayFocusMinutes = state.todayFocusMinutes,
                            socialMinutes = state.todaySocialMinutes,
                            focusScore = state.focusScore.totalScore,
                            userName = userName
                        )
                    }
                }
                db.coachMessageDao().insertMessage(
                    CoachMessageEntity(
                        isUser = false,
                        text = cleanReply,
                        isOfflineFallback = false,
                        actionsJson = encodeCoachActions(executed),
                        createdAtMillis = System.currentTimeMillis(),
                        personaMode = activePersonaName
                    )
                )
                lastFailedPrompt = null
                _coachUiState.value = CoachUiState.Success(cleanReply)
                if (executed.isNotEmpty()) {
                    _toastMessage.value = executed.first().summary
                }
                val openedYouTube = executed.any { it.type == CoachActionType.PLAY_YOUTUBE }
                if (speakReply && !openedYouTube) {
                    speakWithBestVoice(cleanReply, uiState.value.settings, forceBypassCooldown = true)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "Coach request timed out", e)
                lastFailedPrompt = effectivePrompt
                val offline = if (isAssistant) {
                    buildOfflineAssistantReply(settings.coachLanguage, userName)
                } else {
                    OfflineHeadmasterBank.buildOfflineDirective(
                        language = settings.coachLanguage,
                        tasks = state.tasks,
                        todayFocusMinutes = state.todayFocusMinutes,
                        socialMinutes = state.todaySocialMinutes,
                        focusScore = state.focusScore.totalScore,
                        userName = userName
                    )
                }
                db.coachMessageDao().insertMessage(
                    CoachMessageEntity(
                        isUser = false,
                        text = offline,
                        isOfflineFallback = true,
                        createdAtMillis = System.currentTimeMillis(),
                        personaMode = activePersonaName
                    )
                )
                _coachUiState.value = CoachUiState.Error(
                    "Online AI timed out. Showing offline reply."
                )
                if (speakReply) ttsManager.speak(offline, settings, forceBypassCooldown = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val detail = AiHeadmasterRepository.formatAiErrorMessage(e)
                Log.e("MainViewModel", "Coach error: $detail", e)
                lastFailedPrompt = effectivePrompt
                val offline = if (isAssistant) {
                    buildOfflineAssistantReply(settings.coachLanguage, userName)
                } else {
                    OfflineHeadmasterBank.buildOfflineDirective(
                        language = settings.coachLanguage,
                        tasks = state.tasks,
                        todayFocusMinutes = state.todayFocusMinutes,
                        socialMinutes = state.todaySocialMinutes,
                        focusScore = state.focusScore.totalScore,
                        userName = userName
                    )
                }
                db.coachMessageDao().insertMessage(
                    CoachMessageEntity(
                        isUser = false,
                        text = offline,
                        isOfflineFallback = true,
                        createdAtMillis = System.currentTimeMillis(),
                        personaMode = activePersonaName
                    )
                )
                _coachUiState.value = CoachUiState.Error(
                    "Online AI unavailable ($detail). Showing offline reply."
                )
                if (speakReply) ttsManager.speak(offline, settings, forceBypassCooldown = true)
            }
        }
    }

    private fun buildCoachAppContext(state: MainUiState): String {
        val cal = java.util.Calendar.getInstance()
        val nowHour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val nowMin = cal.get(java.util.Calendar.MINUTE)
        val nowTotalMin = nowHour * 60 + nowMin
        val nowTime = "%02d:%02d".format(nowHour, nowMin)
        val todayKey = DateKeys.today()
        val settings = state.settings
        val pendingTasks = state.tasks.filter { it.status != TaskStatus.COMPLETED.name }.take(12)
        val completedTodayCount = state.tasks.count {
            it.status == TaskStatus.COMPLETED.name &&
                it.completedAtMillis != null &&
                DateKeys.fromMillis(it.completedAtMillis) == todayKey
        }
        val activeBlock = state.scheduleBlocks.firstOrNull { block ->
            val start = block.startHour * 60 + block.startMinute
            val end = block.endHour * 60 + block.endMinute
            nowTotalMin in start..end
        }
        val topDistraction = state.todayUsage
            .filter { it.isSocialOrEntertainment && it.foregroundMinutes >= 1 }
            .maxByOrNull { it.foregroundMinutes }
        val routines = state.scheduleBlocks.take(10)
        val apps = (state.blockedApps.map { "${it.appLabel}[${it.packageName}:${if (it.isBlocked) "BLOCKED" else "OPEN"}]" } +
            _installedApps.value.take(12).map { "${it.label}[${it.packageName}]" }).distinct().take(16)
        return buildString {
            appendLine("Date=$todayKey Time=$nowTime")
            val nowMs = System.currentTimeMillis()
            val ironcladActive = IroncladChallengeEngine.isIroncladActive(settings, nowMs)
            val lockRemaining = IroncladChallengeEngine.formatRemainingLock(settings.ironcladLockUntilMillis, nowMs)
            val overdueCount = state.tasks.count {
                it.status != TaskStatus.COMPLETED.name && it.deadlineMillis in 1L until nowMs
            }
            appendLine(
                "Settings: Mode=${settings.disciplineMode.name}, Theme=${settings.appThemeStyle.name}, " +
                    "UiLang=${settings.uiLanguage.name}, CoachLang=${settings.coachLanguage.name}, " +
                    "VoiceProfile=${settings.voiceProfile.name}, TTS=${settings.ttsEnabled}, AutoSpeak=${settings.autoSpeakCoachReplies}, " +
                    "DailyGoal=${settings.dailyFocusGoalMinutes}m, ShieldRunning=${state.isMonitorRunning}, " +
                    "DailySocialLimit=${settings.dailySocialLimitMinutes}m, IroncladActive=$ironcladActive" +
                    (if (lockRemaining.isNotEmpty()) ", IroncladLockLeft=$lockRemaining" else "") +
                    ", DriveAutoBackup=${settings.googleDriveAutoBackup}"
            )
            appendLine(
                "Stats: FocusToday=${state.todayFocusMinutes}m, SocialToday=${state.todaySocialMinutes}m, " +
                    "CompletedToday=$completedTodayCount, TopDistractionApp=${topDistraction?.let { "${it.appLabel}(${it.foregroundMinutes}m)" } ?: "None"}, " +
                    "ActiveRoutineBlock=${activeBlock?.title ?: "None"}, " +
                    "FocusScore=${state.focusScore.totalScore}/100, Streak=${state.streakDays}d, " +
                    "OverdueTasks=$overdueCount, " +
                    "TimerActive=${state.timer.isRunning}(${state.timer.remainingSeconds / 60}m left)"
            )
            appendLine(
                "PendingTasks: " + if (pendingTasks.isEmpty()) "None" else pendingTasks.joinToString("; ") {
                    val subCount = state.subtasksByTask[it.id]?.size ?: 0
                    "#${it.id}:${it.title}(${it.estimatedMinutes}m,${it.priority}${if (it.isMandatory) ",MANDATORY" else ""},subtasks=$subCount)"
                }
            )
            appendLine(
                "Routines: " + if (routines.isEmpty()) "None" else routines.joinToString("; ") {
                    "#${it.id}:${it.title}(%02d:%02d-%02d:%02d)".format(it.startHour, it.startMinute, it.endHour, it.endMinute)
                }
            )
            appendLine("Apps: ${apps.joinToString(", ")}")
        }
    }

    private fun buildAssistantDeviceContext(state: MainUiState): String {
        val cal = java.util.Calendar.getInstance()
        val nowTime = "%02d:%02d".format(cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
        val settings = state.settings
        val ironcladActive = IroncladChallengeEngine.isIroncladActive(settings)
        val blockedActive = if (state.isMonitorRunning || ironcladActive) {
            state.blockedApps.filter { it.isBlocked }.map { it.appLabel }.distinct().take(20)
        } else {
            emptyList()
        }
        val launchable = ExternalAssistantLauncher.listAllLaunchableApps(appContext)
            .map { it.label }
            .distinct()
            .take(50)
        return buildString {
            appendLine("Date=${DateKeys.today()} Time=$nowTime")
            appendLine("ShieldRunning=${state.isMonitorRunning}, IroncladActive=$ironcladActive")
            appendLine("BlockedApps=${if (blockedActive.isEmpty()) "None" else blockedActive.joinToString(", ")}")
            appendLine("InstalledApps=${if (launchable.isEmpty()) "Unknown" else launchable.joinToString(", ")}")
        }
    }

    private fun buildOfflineAssistantReply(language: CoachLanguage, userName: String = ""): String {
        val name = userName.trim()
        val prefix = if (name.isNotEmpty()) "$name, " else ""
        return when (language) {
            CoachLanguage.BENGALI -> "দুঃখিত${if (name.isNotEmpty()) " $name" else ""}, অ্যাসিস্ট্যান্ট মোড ব্যবহার করতে ইন্টারনেট সংযোগ ও Online মোড চালু থাকতে হবে। আবার চেষ্টা করুন।"
            CoachLanguage.BILINGUAL -> "Sorry ${if (name.isNotEmpty()) "$name, " else ""}Assistant mode use korte internet connection ar Online toggle ON thakte hobe. Ektu por abar bolun."
            CoachLanguage.ENGLISH -> "Sorry ${prefix}Assistant mode needs an internet connection and Online mode turned on. Please try again."
        }
    }

    private suspend fun handleDirectSlashCommand(
        cmd: com.example.ai.ParsedSlashCommand,
        settings: UserSettings
    ): String {
        val now = System.currentTimeMillis()
        return when (cmd) {
            is com.example.ai.ParsedSlashCommand.CreateTask -> {
                val action = CoachActionCommand(
                    type = CoachActionType.CREATE_TASK,
                    title = cmd.title,
                    estimatedMinutes = cmd.estimatedMinutes,
                    subtasks = cmd.subtasks
                )
                val executed = executeCoachActions(
                    actions = listOf(action),
                    userMessage = "",
                    confirmed = true,
                    personaMode = CoachPersonaMode.COACH
                )
                val summary = executed.firstOrNull()?.summary ?: "Task Added: ${cmd.title}"
                val subList = if (cmd.subtasks.isNotEmpty()) "\nSubtasks: ${cmd.subtasks.joinToString(", ")}" else ""
                "✅ $summary$subList"
            }
            is com.example.ai.ParsedSlashCommand.AddSubtasks -> {
                val existingSubs = db.taskDao().getSubtasksForTaskOnce(cmd.task.id)
                val existingLower = existingSubs.map { it.title.trim().lowercase() }.toHashSet()
                var nextOrder = (existingSubs.maxOfOrNull { it.sortOrder } ?: -1) + 1
                val added = mutableListOf<String>()
                cmd.subtasks.forEach { title ->
                    if (existingLower.add(title.lowercase())) {
                        db.taskDao().insertSubtask(
                            SubtaskEntity(taskId = cmd.task.id, title = title, sortOrder = nextOrder++)
                        )
                        added.add(title)
                    }
                }
                if (added.isNotEmpty()) {
                    "✅ Added ${added.size} subtask(s) to **${cmd.task.title}**: ${added.joinToString(", ")}"
                } else {
                    "Those subtasks already exist under **${cmd.task.title}**."
                }
            }
            is com.example.ai.ParsedSlashCommand.CompleteTask -> {
                db.taskDao().updateTask(
                    cmd.task.copy(
                        status = TaskStatus.COMPLETED.name,
                        completedAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                SmartReminderWorker.cancelTaskNotification(appContext, cmd.task.id)
                endFocusIfLinkedToTask(cmd.task)
                rewardEngine.evaluateAndGrantMandatoryDailyBonus(settings)
                "✅ Marked **${cmd.task.title}** as completed."
            }
            is com.example.ai.ParsedSlashCommand.StartFocus -> {
                val executed = executeCoachActions(
                    actions = listOf(
                        CoachActionCommand(type = CoachActionType.START_FOCUS, focusMinutes = cmd.minutes)
                    ),
                    confirmed = true,
                    personaMode = CoachPersonaMode.COACH
                )
                executed.firstOrNull()?.summary?.let { "▶ $it" } ?: "▶ Started ${cmd.minutes}m focus session."
            }
            is com.example.ai.ParsedSlashCommand.BlockOrLimitApp -> {
                val action = if (cmd.dailyLimitMinutes != null) {
                    CoachActionCommand(
                        type = CoachActionType.SET_APP_DAILY_LIMIT,
                        appNameOrPackage = cmd.appName,
                        dailyLimitMinutes = cmd.dailyLimitMinutes
                    )
                } else {
                    CoachActionCommand(
                        type = CoachActionType.BLOCK_APP,
                        appNameOrPackage = cmd.appName
                    )
                }
                val executed = executeCoachActions(
                    actions = listOf(action),
                    confirmed = true,
                    personaMode = CoachPersonaMode.COACH
                )
                executed.firstOrNull()?.summary?.let { "🛡 $it" } ?: "🛡 Updated blocker rule for ${cmd.appName}."
            }
            is com.example.ai.ParsedSlashCommand.AddExpense -> {
                personalHubStore.addFinanceEntry(
                    type = FinanceType.EXPENSE,
                    amount = cmd.amount,
                    categoryKey = cmd.categoryKey,
                    note = cmd.note,
                    personName = ""
                )
                schedulePersonalHubCloudPush()
                FocusMasterWidgetProvider.refreshAll(appContext)
                val isBn = settings.coachLanguage != CoachLanguage.ENGLISH
                val catLabel = resolveFinanceCategoryLabel(cmd.categoryKey, isBn)
                val noteSuffix = if (cmd.note.isNotBlank()) " — ${cmd.note}" else ""
                if (isBn) {
                    "💸 খরচ যোগ হয়েছে: **${formatMoneyAmount(cmd.amount)}** ($catLabel)$noteSuffix"
                } else {
                    "💸 Expense added: **${formatMoneyAmount(cmd.amount)}** ($catLabel)$noteSuffix"
                }
            }
            is com.example.ai.ParsedSlashCommand.AddIncome -> {
                personalHubStore.addFinanceEntry(
                    type = FinanceType.INCOME,
                    amount = cmd.amount,
                    categoryKey = cmd.categoryKey,
                    note = cmd.note,
                    personName = ""
                )
                schedulePersonalHubCloudPush()
                FocusMasterWidgetProvider.refreshAll(appContext)
                val isBn = settings.coachLanguage != CoachLanguage.ENGLISH
                val catLabel = resolveFinanceCategoryLabel(cmd.categoryKey, isBn)
                val noteSuffix = if (cmd.note.isNotBlank()) " — ${cmd.note}" else ""
                if (isBn) {
                    "💰 আয় যোগ হয়েছে: **${formatMoneyAmount(cmd.amount)}** ($catLabel)$noteSuffix"
                } else {
                    "💰 Income added: **${formatMoneyAmount(cmd.amount)}** ($catLabel)$noteSuffix"
                }
            }
            is com.example.ai.ParsedSlashCommand.AddNote -> {
                personalHubStore.saveNote(
                    existingId = null,
                    title = cmd.title,
                    content = cmd.content,
                    tag = "Quick"
                )
                schedulePersonalHubCloudPush()
                val isBn = settings.coachLanguage != CoachLanguage.ENGLISH
                if (isBn) {
                    "📝 নোট সেভ হয়েছে: **${cmd.title}**"
                } else {
                    "📝 Note saved: **${cmd.title}**"
                }
            }
            is com.example.ai.ParsedSlashCommand.AddEvent -> {
                personalHubStore.saveEvent(
                    existingId = null,
                    title = cmd.title,
                    dateMillis = cmd.dateMillis,
                    category = "Reminder",
                    note = cmd.note
                )
                EventAlarmScheduler.rescheduleAll(appContext, personalHubStore.state.value.events)
                schedulePersonalHubCloudPush()
                FocusMasterWidgetProvider.refreshAll(appContext)
                val formattedWhen = java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.US)
                    .format(java.util.Date(cmd.dateMillis))
                val isBn = settings.coachLanguage != CoachLanguage.ENGLISH
                if (isBn) {
                    "📅 ইভেন্ট সেভ হয়েছে: **${cmd.title}** ($formattedWhen) — ১ দিন, ১ ঘণ্টা ও ঠিক সময়ে রিমাইন্ডার চালু।"
                } else {
                    "📅 Event saved: **${cmd.title}** ($formattedWhen) — 1 day, 1 hour & exact-time reminders active."
                }
            }
            is com.example.ai.ParsedSlashCommand.WeeklySmartSummary -> {
                _coachUiState.value = CoachUiState.Loading
                generateWeeklySmartSummaryReply(settings)
            }
        }
    }

    private suspend fun generateWeeklySmartSummaryReply(settings: UserSettings): String {
        val now = System.currentTimeMillis()
        val weekStart = now - 7L * 86_400_000L
        val hub = personalHubStore.state.value

        val weekFinance = hub.financeEntries.filter { it.dateMillis >= weekStart }
        val weekIncome = weekFinance.filter { it.type == FinanceType.INCOME }.sumOf { it.amount }
        val weekExpense = weekFinance.filter { it.type == FinanceType.EXPENSE }.sumOf { it.amount }
        val topExpenseCats = weekFinance
            .filter { it.type == FinanceType.EXPENSE }
            .groupBy { it.categoryKey }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(5)

        val dueClients = hub.clients.filter { it.dueAmount > 0.0 }
        val upcomingEvents = hub.events
            .filter { it.dateMillis in now..(now + 7L * 86_400_000L) }
            .sortedBy { it.dateMillis }
            .take(5)

        val allTasks = runCatching { db.taskDao().getAllTasksOnce() }.getOrDefault(emptyList())
        val completedThisWeek = allTasks.count {
            it.status == TaskStatus.COMPLETED.name && (it.completedAtMillis ?: 0L) >= weekStart
        }
        val pendingTasks = allTasks.count { it.status != TaskStatus.COMPLETED.name }

        val weekLogs = runCatching { db.dailyLogAndScheduleDao().getAllDailyLogsOnce() }
            .getOrDefault(emptyList())
            .sortedByDescending { it.dateKey }
            .take(7)
        val avgFocusScore = if (weekLogs.isNotEmpty()) {
            weekLogs.map { it.focusScoreSnapshot }.average().toInt()
        } else {
            uiState.value.focusScore.totalScore
        }
        val weekFocusMins = weekLogs.sumOf { it.focusedWorkMinutes }
        val dateFmt = java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.US)

        val metricsSummary = buildString {
            appendLine("=== LAST 7 DAYS METRICS ===")
            appendLine("Wallet Income (7d): ${formatMoneyAmount(weekIncome)}")
            appendLine("Wallet Expense (7d): ${formatMoneyAmount(weekExpense)}")
            appendLine("Wallet Net Balance (7d): ${formatMoneyAmount(weekIncome - weekExpense)}")
            if (topExpenseCats.isEmpty()) {
                appendLine("Top Expense Categories: None recorded")
            } else {
                appendLine(
                    "Top Expense Categories: " + topExpenseCats.joinToString(", ") {
                        "${resolveFinanceCategoryLabel(it.key, false)}=${formatMoneyAmount(it.value)}"
                    }
                )
            }
            if (dueClients.isEmpty()) {
                appendLine("Unpaid/Due Clients: None (all paid!)")
            } else {
                appendLine(
                    "Unpaid/Due Clients (${dueClients.size}): " + dueClients.joinToString("; ") {
                        "${it.name} (due ${formatClientMoney(it.dueAmount, it.currency)})"
                    }
                )
            }
            appendLine("Focus Score (avg 7d): $avgFocusScore/100 (Today: ${uiState.value.focusScore.totalScore}/100)")
            appendLine("Focused Work (7d): ${weekFocusMins}m")
            appendLine("Tasks Completed (7d): $completedThisWeek, Pending Tasks: $pendingTasks")
            if (upcomingEvents.isEmpty()) {
                appendLine("Upcoming Events (next 7d): None")
            } else {
                appendLine(
                    "Upcoming Events (next 7d): " + upcomingEvents.joinToString("; ") {
                        "${it.title} at ${dateFmt.format(java.util.Date(it.dateMillis))}"
                    }
                )
            }
        }

        if (!settings.offlineCoachOnly) {
            val aiResult = aiRepo.generateWeeklySmartSummary(
                metricsSummary = metricsSummary,
                primaryModelId = settings.primaryGeminiModel,
                fallbackModelId = settings.fallbackGeminiModel,
                userName = resolveActiveUserName(settings)
            )
            aiResult.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        }

        return buildString {
            appendLine("📊 **সাপ্তাহিক স্মার্ট সারাংশ (গত ৭ দিন)**")
            appendLine()
            appendLine("**💰 খরচ ও আয় বিশ্লেষণ**")
            appendLine("• মোট আয়: ${formatMoneyAmount(weekIncome)} | মোট খরচ: ${formatMoneyAmount(weekExpense)}")
            if (topExpenseCats.isNotEmpty()) {
                val topLine = topExpenseCats.take(3).joinToString(", ") {
                    "${resolveFinanceCategoryLabel(it.key, true)} (${formatMoneyAmount(it.value)})"
                }
                appendLine("• সর্বোচ্চ খরচ: $topLine")
            } else {
                appendLine("• গত ৭ দিনে কোনো খরচের এন্ট্রি নেই।")
            }
            appendLine()
            appendLine("**🤝 ক্লায়েন্ট পেমেন্ট**")
            if (dueClients.isEmpty()) {
                appendLine("• সব ক্লায়েন্টের পেমেন্ট ক্লিয়ার আছে!")
            } else {
                dueClients.take(5).forEach { c ->
                    appendLine("• ${c.name}: বাকি ${formatClientMoney(c.dueAmount, c.currency)}")
                }
            }
            appendLine()
            appendLine("**🎯 ফোকাস ও টাস্ক**")
            appendLine("• গড় ফোকাস স্কোর: $avgFocusScore/100 (আজ: ${uiState.value.focusScore.totalScore}/100)")
            appendLine("• সম্পন্ন টাস্ক: $completedThisWeek টি | বাকি টাস্ক: $pendingTasks টি")
            if (upcomingEvents.isNotEmpty()) {
                val ev = upcomingEvents.first()
                appendLine("• পরবর্তী ইভেন্ট: ${ev.title} (${dateFmt.format(java.util.Date(ev.dateMillis))})")
            }
        }.trim()
    }

    private suspend fun executeCoachActions(
        actions: List<CoachActionCommand>,
        userMessage: String = "",
        confirmed: Boolean = false,
        personaMode: CoachPersonaMode = CoachPersonaMode.COACH
    ): List<ExecutedCoachAction> {
        val results = mutableListOf<ExecutedCoachAction>()
        var lastCreatedTask: TaskEntity? = null
        val allTasks = db.taskDao().getAllTasksOnce().toMutableList()
        val now = System.currentTimeMillis()
        val currentSettings = settingsStore.settingsFlow.first()
        val isStrictMode = currentSettings.disciplineMode != DisciplineMode.NORMAL ||
            IroncladChallengeEngine.isIroncladActive(currentSettings, now)
        val ironcladActive = IroncladChallengeEngine.isIroncladActive(currentSettings, now)
        val currentBlocked = uiState.value.blockedApps.filter { it.isBlocked }
        val shieldRunning = uiState.value.isMonitorRunning
        var externalDispatched = false

        for (cmd in actions) {
            if (personaMode == CoachPersonaMode.COACH && cmd.type.isExternalAssistantAction) {
                continue
            }
            if (personaMode == CoachPersonaMode.ASSISTANT && !cmd.type.isExternalAssistantAction) {
                continue
            }
            when (cmd.type) {
                CoachActionType.CREATE_TASK -> {
                    val rawTitle = cmd.title?.trim().orEmpty()
                    if (rawTitle.isNotEmpty()) {
                        val (title, effectiveSubtasks) = CoachControlParser.resolveTaskTitleAndSubtasks(
                            userMessage = userMessage,
                            rawTitle = rawTitle,
                            description = cmd.description.orEmpty(),
                            aiSubtasks = cmd.subtasks
                        )
                        val estMinutes = CoachControlParser.resolveEstimatedMinutes(userMessage, cmd)
                        val deadlineMillis = computeTaskDeadlineMillis(
                            nowMillis = now,
                            cmd = cmd,
                            userMessage = userMessage,
                            estimatedMinutes = estMinutes
                        )
                        val entity = TaskEntity(
                            title = title,
                            description = cmd.description?.trim().orEmpty(),
                            category = CoachControlParser.resolveTaskCategory(cmd.category).name,
                            priority = CoachControlParser.resolveTaskPriority(cmd.priority).name,
                            status = TaskStatus.PENDING.name,
                            startTimeMillis = now,
                            deadlineMillis = deadlineMillis,
                            estimatedMinutes = estMinutes,
                            recurrence = "NONE",
                            isMandatory = cmd.isMandatory ?: false,
                            requirePhotoProof = cmd.requirePhoto ?: false,
                            requireScreenshotProof = cmd.requireScreenshot ?: false,
                            requireWrittenReport = cmd.requireWritten ?: false,
                            requireFocusSession = cmd.requireFocusSession ?: false,
                            requireManualConfirm = cmd.requireManualConfirm ?: true,
                            reminderIntervalMinutes = 30,
                            createdAtMillis = now,
                            updatedAtMillis = now
                        )
                        val insertedId = db.taskDao().insertTask(entity)
                        val saved = entity.copy(id = insertedId)
                        lastCreatedTask = saved
                        allTasks.add(0, saved)
                        effectiveSubtasks.forEachIndexed { idx, sub ->
                            db.taskDao().insertSubtask(
                                SubtaskEntity(taskId = insertedId, title = sub.trim(), sortOrder = idx)
                            )
                        }
                        val dueStr = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.US).format(java.util.Date(deadlineMillis))
                        val subInfo = if (effectiveSubtasks.isNotEmpty()) " • ${effectiveSubtasks.size} subtasks" else ""
                        results += ExecutedCoachAction(
                            type = CoachActionType.CREATE_TASK,
                            summary = "Task Added: ${saved.title} • ${saved.estimatedMinutes}m (Due $dueStr)$subInfo",
                            targetScreen = AppScreenTarget.TASKS
                        )
                    }
                }
                CoachActionType.UPDATE_TASK -> {
                    val match = findMatchingTask(allTasks, cmd.taskId, cmd.title)
                    if (match != null) {
                        val explicitDur = CoachControlParser.extractExplicitDurationMinutes(userMessage)
                        val newEst = when {
                            explicitDur != null && (cmd.estimatedMinutes == null || cmd.estimatedMinutes == 30 && explicitDur != 30) ->
                                explicitDur.coerceIn(5, 480)
                            cmd.estimatedMinutes != null -> cmd.estimatedMinutes.coerceIn(5, 480)
                            cmd.deadlineMinutesFromNow != null -> cmd.deadlineMinutesFromNow.coerceIn(5, 480)
                            cmd.deadlineHoursFromNow != null -> (cmd.deadlineHoursFromNow * 60).coerceIn(5, 480)
                            else -> match.estimatedMinutes
                        }
                        val hasDeadlineChange = cmd.deadlineMinutesFromNow != null ||
                            cmd.deadlineHoursFromNow != null ||
                            cmd.deadlineHourOfDay != null ||
                            explicitDur != null
                        val newDeadline = if (hasDeadlineChange) {
                            computeTaskDeadlineMillis(now, cmd, userMessage, newEst)
                        } else {
                            match.deadlineMillis
                        }
                        val (cleanNewTitle, extractedSubtasks) = CoachControlParser.resolveTaskTitleAndSubtasks(
                            userMessage = userMessage,
                            rawTitle = cmd.title?.trim()?.takeIf { it.isNotEmpty() } ?: match.title,
                            description = cmd.description?.trim() ?: match.description,
                            aiSubtasks = cmd.subtasks
                        )
                        val updated = match.copy(
                            title = cleanNewTitle,
                            description = cmd.description?.trim() ?: match.description,
                            category = cmd.category?.let { CoachControlParser.resolveTaskCategory(it).name } ?: match.category,
                            priority = cmd.priority?.let { CoachControlParser.resolveTaskPriority(it).name } ?: match.priority,
                            estimatedMinutes = newEst,
                            deadlineMillis = newDeadline,
                            isMandatory = cmd.isMandatory ?: match.isMandatory,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                        db.taskDao().updateTask(updated)
                        if (extractedSubtasks.isNotEmpty()) {
                            val existingSubs = db.taskDao().observeSubtasksForTask(updated.id).first()
                            val existingLower = existingSubs.map { it.title.trim().lowercase() }.toHashSet()
                            var nextOrder = (existingSubs.maxOfOrNull { it.sortOrder } ?: -1) + 1
                            extractedSubtasks.forEach { raw ->
                                val cleanSub = raw.trim()
                                if (cleanSub.isNotEmpty() && existingLower.add(cleanSub.lowercase())) {
                                    db.taskDao().insertSubtask(
                                        SubtaskEntity(taskId = updated.id, title = cleanSub, sortOrder = nextOrder++)
                                    )
                                }
                            }
                        }
                        results += ExecutedCoachAction(
                            type = CoachActionType.UPDATE_TASK,
                            summary = "Task Updated: ${updated.title} • ${updated.estimatedMinutes}m",
                            targetScreen = AppScreenTarget.TASKS
                        )
                    }
                }
                CoachActionType.COMPLETE_TASK -> {
                    val match = findMatchingTask(allTasks, cmd.taskId, cmd.title)
                    if (match != null) {
                        attemptCompleteTask(match)
                        results += ExecutedCoachAction(
                            type = CoachActionType.COMPLETE_TASK,
                            summary = "Task Checked: ${match.title}",
                            targetScreen = AppScreenTarget.TASKS
                        )
                    }
                }
                CoachActionType.DELETE_TASK -> {
                    val match = findMatchingTask(allTasks, cmd.taskId, cmd.title)
                    if (match != null) {
                        if (!confirmed) {
                            _pendingCoachActions.value = _pendingCoachActions.value + PendingCoachAction(
                                id = nextPendingActionId(),
                                command = cmd.copy(taskId = match.id),
                                summary = "Delete task \"${match.title}\"",
                                userMessage = userMessage
                            )
                        } else {
                            db.taskDao().deleteTaskById(match.id)
                            allTasks.removeAll { it.id == match.id }
                            results += ExecutedCoachAction(
                                type = CoachActionType.DELETE_TASK,
                                summary = "Task Deleted: ${match.title}",
                                targetScreen = AppScreenTarget.TASKS
                            )
                        }
                    }
                }
                CoachActionType.ADD_ROUTINE_BLOCK -> {
                    val title = cmd.title?.trim().orEmpty()
                    if (title.isNotEmpty()) {
                        val sh = (cmd.startHour ?: 9).coerceIn(0, 23)
                        val sm = (cmd.startMinute ?: 0).coerceIn(0, 59)
                        val defaultEndTotal = (sh * 60 + sm + (cmd.estimatedMinutes ?: 60)).coerceAtMost(23 * 60 + 59)
                        val eh = (cmd.endHour ?: (defaultEndTotal / 60)).coerceIn(0, 23)
                        val em = (cmd.endMinute ?: (defaultEndTotal % 60)).coerceIn(0, 59)
                        val block = ScheduleBlockEntity(
                            startHour = sh,
                            startMinute = sm,
                            endHour = eh,
                            endMinute = em,
                            title = title,
                            description = cmd.description?.trim().orEmpty(),
                            blockType = cmd.blockType?.trim()?.uppercase()?.takeIf { it in setOf("WORK", "REST", "LEARNING", "HEALTH") } ?: "WORK",
                            specificDateKey = cmd.specificDateKey?.trim().orEmpty(),
                            daysOfWeekMask = (cmd.daysOfWeekMask ?: 127).coerceIn(1, 127),
                            alarmEnabled = cmd.alarmEnabled ?: true,
                            voiceEnabled = cmd.voiceEnabled ?: true
                        )
                        db.dailyLogAndScheduleDao().insertScheduleBlock(block)
                        val allBlocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                        RoutineAlarmScheduler.rescheduleAll(appContext, allBlocks)
                        results += ExecutedCoachAction(
                            type = CoachActionType.ADD_ROUTINE_BLOCK,
                            summary = "Routine Added: $title (%02d:%02d-%02d:%02d)".format(sh, sm, eh, em),
                            targetScreen = AppScreenTarget.ROUTINE
                        )
                    }
                }
                CoachActionType.DELETE_ROUTINE_BLOCK -> {
                    val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                    val match = cmd.routineId?.let { id -> blocks.firstOrNull { it.id == id } }
                        ?: cmd.title?.trim()?.takeIf { it.isNotEmpty() }?.let { query ->
                            blocks.firstOrNull { it.title.contains(query, ignoreCase = true) }
                        }
                    if (match != null) {
                        if (!confirmed) {
                            _pendingCoachActions.value = _pendingCoachActions.value + PendingCoachAction(
                                id = nextPendingActionId(),
                                command = cmd.copy(routineId = match.id),
                                summary = "Delete routine \"${match.title}\"",
                                userMessage = userMessage
                            )
                        } else {
                            RoutineAlarmScheduler.cancelBlockAlarm(appContext, match.id)
                            db.dailyLogAndScheduleDao().deleteScheduleBlock(match.id)
                            results += ExecutedCoachAction(
                                type = CoachActionType.DELETE_ROUTINE_BLOCK,
                                summary = "Routine Removed: ${match.title}",
                                targetScreen = AppScreenTarget.ROUTINE
                            )
                        }
                    }
                }
                CoachActionType.TOGGLE_ROUTINE_DONE -> {
                    val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                    val match = cmd.routineId?.let { id -> blocks.firstOrNull { it.id == id } }
                        ?: cmd.title?.trim()?.takeIf { it.isNotEmpty() }?.let { query ->
                            blocks.firstOrNull { it.title.contains(query, ignoreCase = true) }
                        }
                    if (match != null) {
                        toggleRoutineBlockCompletedToday(match)
                        results += ExecutedCoachAction(
                            type = CoachActionType.TOGGLE_ROUTINE_DONE,
                            summary = "Routine Toggled: ${match.title}",
                            targetScreen = AppScreenTarget.ROUTINE
                        )
                    }
                }
                CoachActionType.START_FOCUS -> {
                    val linkedTask = lastCreatedTask
                        ?: findMatchingTask(allTasks, cmd.taskId, cmd.title)
                    val mins = (cmd.focusMinutes ?: cmd.estimatedMinutes ?: linkedTask?.estimatedMinutes ?: 25).coerceIn(5, 180)
                    val brk = (cmd.breakMinutes ?: 5).coerceIn(1, 30)
                    FocusTimerService.start(
                        context = appContext,
                        taskId = linkedTask?.id,
                        taskTitle = linkedTask?.title ?: cmd.title?.trim()?.takeIf { it.isNotEmpty() } ?: "Deep Focus Work",
                        minutes = mins,
                        breakMinutes = brk
                    )
                    val curSettings = uiState.value.settings
                    if (curSettings.disciplineMode != DisciplineMode.NORMAL || curSettings.autoStartGuardOnFocus) {
                        AppMonitorService.start(appContext)
                    }
                    results += ExecutedCoachAction(
                        type = CoachActionType.START_FOCUS,
                        summary = "Focus Started: ${mins}m (${linkedTask?.title ?: cmd.title ?: "Deep Focus"})",
                        targetScreen = AppScreenTarget.FOCUS
                    )
                }
                CoachActionType.PAUSE_FOCUS -> {
                    pauseFocus()
                    results += ExecutedCoachAction(CoachActionType.PAUSE_FOCUS, "Focus Timer Paused", AppScreenTarget.FOCUS)
                }
                CoachActionType.RESUME_FOCUS -> {
                    resumeFocus()
                    results += ExecutedCoachAction(CoachActionType.RESUME_FOCUS, "Focus Timer Resumed", AppScreenTarget.FOCUS)
                }
                CoachActionType.END_FOCUS -> {
                    endFocus()
                    results += ExecutedCoachAction(CoachActionType.END_FOCUS, "Focus Session Ended", AppScreenTarget.FOCUS)
                }
                CoachActionType.SKIP_BREAK -> {
                    skipBreak()
                    results += ExecutedCoachAction(CoachActionType.SKIP_BREAK, "Break Skipped", AppScreenTarget.FOCUS)
                }
                CoachActionType.START_SHIELD -> {
                    val res = AppMonitorService.start(appContext)
                    refreshSystemState()
                    results += ExecutedCoachAction(
                        type = CoachActionType.START_SHIELD,
                        summary = if (res.isSuccess) "Shield Guard Started" else "Shield Requested (Grant permissions if needed)",
                        targetScreen = AppScreenTarget.SHIELD
                    )
                }
                CoachActionType.STOP_SHIELD -> {
                    if (isStrictMode) {
                        results += ExecutedCoachAction(
                            type = CoachActionType.STOP_SHIELD,
                            summary = "Blocked by Strict Mode. Unlock with PIN/Biometric in Shield.",
                            targetScreen = AppScreenTarget.SHIELD
                        )
                    } else if (!confirmed) {
                        _pendingCoachActions.value = _pendingCoachActions.value + PendingCoachAction(
                            id = nextPendingActionId(),
                            command = cmd,
                            summary = "Stop Shield app guard",
                            userMessage = userMessage
                        )
                    } else {
                        AppMonitorService.stop(appContext)
                        refreshSystemState()
                        results += ExecutedCoachAction(CoachActionType.STOP_SHIELD, "Shield Guard Stopped", AppScreenTarget.SHIELD)
                    }
                }
                CoachActionType.BLOCK_APP, CoachActionType.UNBLOCK_APP -> {
                    val query = cmd.appNameOrPackage?.trim().orEmpty()
                    if (query.isNotEmpty()) {
                        val shouldBlock = cmd.type == CoachActionType.BLOCK_APP
                        if (!shouldBlock && isStrictMode) {
                            results += ExecutedCoachAction(
                                type = cmd.type,
                                summary = "Blocked by Strict Mode. Unlock in Shield to unblock $query.",
                                targetScreen = AppScreenTarget.SHIELD
                            )
                        } else {
                            val matched = findMatchingApp(query)
                            if (matched != null) {
                                val (pkg, label) = matched
                                if (shouldBlock && UsageStatsHelper.isBankOrFinancialApp(appContext, pkg, label)) {
                                    results += ExecutedCoachAction(cmd.type, "$label protected (Banking app)", AppScreenTarget.SHIELD)
                                } else {
                                    val existing = db.blockedAppDao().getBlockedApp(pkg)
                                    db.blockedAppDao().upsertBlockedApp(
                                        existing?.copy(isBlocked = shouldBlock, appLabel = label)
                                            ?: BlockedAppEntity(packageName = pkg, appLabel = label, isBlocked = shouldBlock)
                                    )
                                    results += ExecutedCoachAction(
                                        type = cmd.type,
                                        summary = if (shouldBlock) "Blocked App: $label" else "Unblocked App: $label",
                                        targetScreen = AppScreenTarget.SHIELD
                                    )
                                }
                            }
                        }
                    }
                }
                CoachActionType.BLOCK_ALL_SOCIAL -> {
                    blockAllDefaultDistractions()
                    results += ExecutedCoachAction(CoachActionType.BLOCK_ALL_SOCIAL, "All Social & Shorts Apps Blocked", AppScreenTarget.SHIELD)
                }
                CoachActionType.CLEAR_ALL_BLOCKS -> {
                    if (isStrictMode) {
                        results += ExecutedCoachAction(
                            type = CoachActionType.CLEAR_ALL_BLOCKS,
                            summary = "Blocked by Strict Mode. Unlock with PIN/Biometric in Shield.",
                            targetScreen = AppScreenTarget.SHIELD
                        )
                    } else if (!confirmed) {
                        _pendingCoachActions.value = _pendingCoachActions.value + PendingCoachAction(
                            id = nextPendingActionId(),
                            command = cmd,
                            summary = "Clear all blocked apps",
                            userMessage = userMessage
                        )
                    } else {
                        clearAllBlockedApps()
                        results += ExecutedCoachAction(CoachActionType.CLEAR_ALL_BLOCKS, "Cleared All App Blocks", AppScreenTarget.SHIELD)
                    }
                }
                CoachActionType.SET_DISCIPLINE_MODE -> {
                    CoachControlParser.resolveDisciplineMode(cmd.disciplineMode)?.let { mode ->
                        val latest = settingsStore.settingsFlow.first()
                        val locked = latest.disciplineMode != DisciplineMode.NORMAL ||
                            IroncladChallengeEngine.isIroncladActive(latest, now)
                        if (locked && IroncladChallengeEngine.isDowngrade(latest.disciplineMode, mode)) {
                            results += ExecutedCoachAction(
                                type = CoachActionType.SET_DISCIPLINE_MODE,
                                summary = "Downgrade blocked (${latest.disciplineMode.title} → ${mode.title}). Complete the unlock challenge in Shield or Settings.",
                                targetScreen = AppScreenTarget.SHIELD
                            )
                        } else {
                            settingsStore.update { it.copy(disciplineMode = mode) }
                            if (mode == DisciplineMode.IRONCLAD) {
                                AppMonitorService.start(appContext)
                            }
                            results += ExecutedCoachAction(CoachActionType.SET_DISCIPLINE_MODE, "Mode: ${mode.title}", AppScreenTarget.SHIELD)
                        }
                    }
                }
                CoachActionType.SET_DAILY_SOCIAL_LIMIT -> {
                    val mins = (cmd.dailyLimitMinutes ?: CoachControlParser.extractExplicitDurationMinutes(userMessage))
                        ?.coerceIn(0, 720)
                    if (mins != null) {
                        val latest = settingsStore.settingsFlow.first()
                        val isRelaxing = latest.dailySocialLimitMinutes > 0 &&
                            (mins == 0 || mins > latest.dailySocialLimitMinutes)
                        if (isStrictMode && isRelaxing) {
                            results += ExecutedCoachAction(
                                type = CoachActionType.SET_DAILY_SOCIAL_LIMIT,
                                summary = "Cannot relax daily social limit via Coach while Strict/Ironclad is active. Unlock in Shield.",
                                targetScreen = AppScreenTarget.SHIELD
                            )
                        } else {
                            setGlobalDailySocialLimit(mins)
                            val label = if (mins > 0) "Daily Social Limit: ${mins}m" else "Daily Social Limit: Off"
                            results += ExecutedCoachAction(CoachActionType.SET_DAILY_SOCIAL_LIMIT, label, AppScreenTarget.SHIELD)
                        }
                    }
                }
                CoachActionType.SET_APP_DAILY_LIMIT -> {
                    val query = cmd.appNameOrPackage?.trim().orEmpty()
                    val mins = (cmd.dailyLimitMinutes ?: CoachControlParser.extractExplicitDurationMinutes(userMessage))
                        ?.coerceIn(0, 720)
                    if (query.isNotEmpty() && mins != null) {
                        val matched = findMatchingApp(query)
                        if (matched != null) {
                            val (pkg, label) = matched
                            if (mins > 0 && UsageStatsHelper.isBankOrFinancialApp(appContext, pkg, label)) {
                                results += ExecutedCoachAction(cmd.type, "$label protected (Banking app)", AppScreenTarget.SHIELD)
                            } else {
                                val existing = db.blockedAppDao().getBlockedApp(pkg)
                                val prevLimit = existing?.dailyLimitMinutes ?: 0
                                val isRelaxing = prevLimit > 0 && (mins == 0 || mins > prevLimit)
                                if (isStrictMode && isRelaxing) {
                                    results += ExecutedCoachAction(
                                        type = CoachActionType.SET_APP_DAILY_LIMIT,
                                        summary = "Cannot raise $label limit via Coach while Strict/Ironclad is active. Unlock in Shield.",
                                        targetScreen = AppScreenTarget.SHIELD
                                    )
                                } else {
                                    setAppDailyLimit(pkg, label, mins)
                                    val text = if (mins > 0) "$label Limit: ${mins}m/day" else "$label Limit: Off"
                                    results += ExecutedCoachAction(CoachActionType.SET_APP_DAILY_LIMIT, text, AppScreenTarget.SHIELD)
                                }
                            }
                        }
                    }
                }
                CoachActionType.ENABLE_IRONCLAD_LOCK -> {
                    if (cmd.lockUntilMidnight == true) {
                        startIroncladUntilMidnight()
                        results += ExecutedCoachAction(
                            type = CoachActionType.ENABLE_IRONCLAD_LOCK,
                            summary = "Ironclad Lock: Until Midnight",
                            targetScreen = AppScreenTarget.SHIELD
                        )
                    } else {
                        val hrs = (cmd.lockHours ?: 4).coerceIn(1, 24)
                        startIroncladLockout(hrs)
                        results += ExecutedCoachAction(
                            type = CoachActionType.ENABLE_IRONCLAD_LOCK,
                            summary = "Ironclad Lock: ${hrs}h",
                            targetScreen = AppScreenTarget.SHIELD
                        )
                    }
                }
                CoachActionType.SET_THEME -> {
                    CoachControlParser.resolveThemeStyle(cmd.themeStyle)?.let { theme ->
                        settingsStore.update { it.copy(appThemeStyle = theme) }
                        results += ExecutedCoachAction(CoachActionType.SET_THEME, "Theme: ${theme.label}", AppScreenTarget.SETTINGS)
                    }
                }
                CoachActionType.SET_UI_LANGUAGE -> {
                    CoachControlParser.resolveUiLanguage(cmd.uiLanguage)?.let { lang ->
                        settingsStore.update { it.copy(uiLanguage = lang) }
                        results += ExecutedCoachAction(CoachActionType.SET_UI_LANGUAGE, "App Language: ${lang.label}", AppScreenTarget.SETTINGS)
                    }
                }
                CoachActionType.SET_COACH_LANGUAGE -> {
                    CoachControlParser.resolveCoachLanguage(cmd.coachLanguage)?.let { lang ->
                        settingsStore.update { it.copy(coachLanguage = lang, ttsLanguage = lang) }
                        results += ExecutedCoachAction(CoachActionType.SET_COACH_LANGUAGE, "Coach Language: ${lang.label}", AppScreenTarget.COACH)
                    }
                }
                CoachActionType.SET_VOICE_SETTINGS -> {
                    settingsStore.update { cur ->
                        cur.copy(
                            ttsEnabled = cmd.ttsEnabled ?: cur.ttsEnabled,
                            autoSpeakCoachReplies = cmd.autoSpeakReplies ?: cur.autoSpeakCoachReplies,
                            quietHoursEnabled = cmd.quietHoursEnabled ?: cur.quietHoursEnabled,
                            ttsSpeechRate = cmd.ttsSpeechRate?.coerceIn(0.7f, 1.4f) ?: cur.ttsSpeechRate
                        )
                    }
                    results += ExecutedCoachAction(CoachActionType.SET_VOICE_SETTINGS, "Voice Settings Updated", AppScreenTarget.SETTINGS)
                }
                CoachActionType.SET_DAILY_FOCUS_GOAL -> {
                    val goal = cmd.dailyFocusGoalMinutes?.coerceIn(30, 720)
                    if (goal != null) {
                        settingsStore.update { it.copy(dailyFocusGoalMinutes = goal) }
                        results += ExecutedCoachAction(CoachActionType.SET_DAILY_FOCUS_GOAL, "Daily Focus Goal: ${goal}m", AppScreenTarget.HOME)
                    }
                }
                CoachActionType.SAVE_DAILY_LOG -> {
                    val state = uiState.value
                    saveDailyLog(
                        completedToday = cmd.completedTodayText ?: state.tasks.filter { it.status == TaskStatus.COMPLETED.name }.joinToString(", ") { it.title },
                        failedToComplete = cmd.failedToCompleteText ?: "",
                        socialMinutes = state.todaySocialMinutes,
                        focusedMinutes = state.todayFocusMinutes,
                        improveTomorrow = cmd.improveTomorrowText ?: ""
                    )
                    results += ExecutedCoachAction(CoachActionType.SAVE_DAILY_LOG, "Daily Log Saved", AppScreenTarget.DAILY_LOG)
                }
                CoachActionType.NAVIGATE -> {
                    CoachControlParser.resolveScreenTarget(cmd.targetScreen)?.let { target ->
                        _navigationRequest.value = target
                        results += ExecutedCoachAction(CoachActionType.NAVIGATE, "Opened ${target.name}", target)
                    }
                }
                CoachActionType.OPEN_APP -> {
                    if (!externalDispatched) {
                        val rawApp = cmd.appNameOrPackage?.trim().orEmpty()
                        if (rawApp.isNotEmpty()) {
                            val resolved = ExternalAssistantLauncher.resolveAppTarget(appContext, rawApp)
                            val targetPkg = resolved?.packageName
                            val displayLabel = resolved?.label ?: rawApp
                            val isBlockedNow = targetPkg != null && currentBlocked.any { it.packageName.equals(targetPkg, ignoreCase = true) }
                            when {
                                isBlockedNow && ironcladActive -> {
                                    results += ExecutedCoachAction(
                                        CoachActionType.OPEN_APP,
                                        "$displayLabel is locked by Ironclad",
                                        AppScreenTarget.SHIELD
                                    )
                                }
                                isBlockedNow && shieldRunning -> {
                                    results += ExecutedCoachAction(
                                        CoachActionType.OPEN_APP,
                                        "$displayLabel is blocked by Shield",
                                        AppScreenTarget.SHIELD
                                    )
                                }
                                resolved != null || ExternalAssistantLauncher.isSystemShortcutQuery(rawApp) -> {
                                    _externalActionRequest.value = ExternalActionRequest.OpenApp(
                                        query = rawApp,
                                        resolvedPackage = resolved?.packageName,
                                        resolvedLabel = displayLabel
                                    )
                                    externalDispatched = true
                                    results += ExecutedCoachAction(CoachActionType.OPEN_APP, "Opening $displayLabel")
                                }
                                else -> {
                                    results += ExecutedCoachAction(CoachActionType.OPEN_APP, "$rawApp not found on this phone")
                                }
                            }
                        }
                    }
                }
                CoachActionType.PLAY_YOUTUBE -> {
                    if (!externalDispatched) {
                        val query = cmd.query?.trim().orEmpty()
                        val ytBlocked = currentBlocked.any {
                            it.packageName.equals(ExternalAssistantLauncher.YOUTUBE_PACKAGE, ignoreCase = true)
                        }
                        when {
                            ytBlocked && ironcladActive -> {
                                results += ExecutedCoachAction(
                                    CoachActionType.PLAY_YOUTUBE,
                                    "YouTube is locked by Ironclad",
                                    AppScreenTarget.SHIELD
                                )
                            }
                            ytBlocked && shieldRunning -> {
                                results += ExecutedCoachAction(
                                    CoachActionType.PLAY_YOUTUBE,
                                    "YouTube is blocked by Shield",
                                    AppScreenTarget.SHIELD
                                )
                            }
                            else -> {
                                _externalActionRequest.value = ExternalActionRequest.PlayYouTube(query)
                                externalDispatched = true
                                val summary = if (query.isNotEmpty()) "YouTube: $query" else "Opening YouTube"
                                results += ExecutedCoachAction(CoachActionType.PLAY_YOUTUBE, summary)
                            }
                        }
                    }
                }
                CoachActionType.SEND_MESSAGE -> {
                    if (!externalDispatched) {
                        val body = cmd.messageBody?.trim().orEmpty()
                        if (body.isNotEmpty()) {
                            val channel = ExternalAssistantLauncher.normalizeChannel(cmd.channel)
                            _externalActionRequest.value = ExternalActionRequest.SendMessage(
                                channel = channel,
                                recipient = cmd.recipient?.trim(),
                                subject = cmd.subject?.trim(),
                                body = body
                            )
                            externalDispatched = true
                            val label = when (channel) {
                                "WHATSAPP" -> "WhatsApp"
                                "SMS" -> "SMS"
                                "EMAIL" -> "Email"
                                else -> "Share"
                            }
                            results += ExecutedCoachAction(CoachActionType.SEND_MESSAGE, "Draft opened in $label")
                        }
                    }
                }
                CoachActionType.WEB_SEARCH -> {
                    if (!externalDispatched) {
                        val query = cmd.query?.trim().orEmpty()
                        if (query.isNotEmpty()) {
                            _externalActionRequest.value = ExternalActionRequest.WebSearch(query)
                            externalDispatched = true
                            results += ExecutedCoachAction(CoachActionType.WEB_SEARCH, "Google Search: $query")
                        }
                    }
                }
                CoachActionType.SET_ALARM -> {
                    if (!externalDispatched) {
                        val hour = cmd.alarmHour ?: cmd.startHour
                        val minute = cmd.alarmMinute ?: cmd.startMinute ?: 0
                        if (hour != null) {
                            val label = cmd.alarmLabel ?: cmd.title
                            _externalActionRequest.value = ExternalActionRequest.SetAlarm(
                                hour = hour.coerceIn(0, 23),
                                minute = minute.coerceIn(0, 59),
                                label = label
                            )
                            externalDispatched = true
                            val timeStr = ExternalAssistantLauncher.formatClockTime(hour, minute)
                            results += ExecutedCoachAction(
                                CoachActionType.SET_ALARM,
                                "Alarm: $timeStr${label?.takeIf(String::isNotBlank)?.let { " ($it)" }.orEmpty()}"
                            )
                        }
                    }
                }
                CoachActionType.ADD_CALENDAR_EVENT -> {
                    if (!externalDispatched) {
                        val title = (cmd.eventTitle ?: cmd.title)?.trim().orEmpty()
                        if (title.isNotEmpty()) {
                            _externalActionRequest.value = ExternalActionRequest.AddCalendarEvent(
                                title = title,
                                startHour = cmd.startHour,
                                startMinute = cmd.startMinute,
                                durationMinutes = (cmd.eventDurationMinutes ?: 60).coerceIn(15, 720)
                            )
                            externalDispatched = true
                            results += ExecutedCoachAction(CoachActionType.ADD_CALENDAR_EVENT, "Calendar: $title")
                        }
                    }
                }
                CoachActionType.DIAL_CALL -> {
                    if (!externalDispatched) {
                        val phone = (cmd.phoneNumber ?: cmd.recipient)?.trim().orEmpty()
                        if (phone.isNotEmpty()) {
                            _externalActionRequest.value = ExternalActionRequest.DialCall(phone)
                            externalDispatched = true
                            results += ExecutedCoachAction(CoachActionType.DIAL_CALL, "Dialer: $phone")
                        }
                    }
                }
                CoachActionType.OPEN_MAPS -> {
                    if (!externalDispatched) {
                        val location = (cmd.locationQuery ?: cmd.query)?.trim().orEmpty()
                        if (location.isNotEmpty()) {
                            _externalActionRequest.value = ExternalActionRequest.OpenMaps(location)
                            externalDispatched = true
                            results += ExecutedCoachAction(CoachActionType.OPEN_MAPS, "Maps: $location")
                        }
                    }
                }
            }
        }
        return results
    }

    private fun computeTaskDeadlineMillis(
        nowMillis: Long,
        cmd: CoachActionCommand,
        userMessage: String,
        estimatedMinutes: Int
    ): Long {
        cmd.deadlineHourOfDay?.let { rawHour ->
            val cal = java.util.Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(java.util.Calendar.HOUR_OF_DAY, rawHour.coerceIn(0, 23))
                set(java.util.Calendar.MINUTE, (cmd.deadlineMinuteOfDay ?: 0).coerceIn(0, 59))
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis <= nowMillis - 5 * 60_000L) {
                cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
            return cal.timeInMillis
        }
        val explicitUserDuration = CoachControlParser.extractExplicitDurationMinutes(userMessage)
        cmd.deadlineMinutesFromNow?.let { mins ->
            val chosen = if (explicitUserDuration != null && mins == 30 && explicitUserDuration != 30 && !userMessage.contains("30")) {
                explicitUserDuration
            } else {
                mins
            }
            return nowMillis + chosen.coerceIn(5, 10_080) * 60_000L
        }
        cmd.deadlineHoursFromNow?.let { hrs ->
            return nowMillis + hrs.coerceIn(1, 168) * 3_600_000L
        }
        CoachControlParser.inferDeadlineMinutesIfMissing(userMessage, estimatedMinutes)?.let { inferred ->
            return nowMillis + inferred * 60_000L
        }
        return nowMillis + maxOf(estimatedMinutes, 60) * 60_000L
    }

    private fun findMatchingTask(tasks: List<TaskEntity>, taskId: Long?, titleQuery: String?): TaskEntity? {
        if (taskId != null && taskId > 0L) {
            tasks.firstOrNull { it.id == taskId }?.let { return it }
        }
        val query = titleQuery?.trim().orEmpty()
        if (query.isEmpty()) return null
        return tasks.firstOrNull { it.title.equals(query, ignoreCase = true) }
            ?: tasks.firstOrNull { it.title.contains(query, ignoreCase = true) }
            ?: tasks.firstOrNull { query.contains(it.title, ignoreCase = true) }
    }

    private fun findMatchingApp(query: String): Pair<String, String>? {
        val q = query.trim().lowercase()
        uiState.value.blockedApps.firstOrNull {
            it.appLabel.equals(query, ignoreCase = true) ||
                it.packageName.equals(query, ignoreCase = true) ||
                it.appLabel.lowercase().contains(q) ||
                it.packageName.lowercase().contains(q)
        }?.let { return it.packageName to it.appLabel }

        _installedApps.value.firstOrNull {
            it.label.equals(query, ignoreCase = true) ||
                it.packageName.equals(query, ignoreCase = true) ||
                it.label.lowercase().contains(q) ||
                it.packageName.lowercase().contains(q)
        }?.let { return it.packageName to it.label }

        FocusDatabase.defaultWatchlistApps().firstOrNull {
            it.appLabel.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }?.let { return it.packageName to it.appLabel }

        return null
    }

    fun hideCoachPrompt(promptKey: String) {
        updateSettings { it.copy(hiddenCoachPrompts = it.hiddenCoachPrompts + promptKey) }
    }

    fun restoreAllCoachPrompts() {
        updateSettings { it.copy(hiddenCoachPrompts = emptySet()) }
    }

    fun speakText(text: String) {
        speakWithBestVoice(
            text = text,
            settings = uiState.value.settings,
            forceBypassCooldown = true,
            showUnavailableToast = true
        )
    }

    fun testTtsVoice(language: CoachLanguage) {
        val isAssistant = uiState.value.settings.coachPersonaMode == CoachPersonaMode.ASSISTANT
        val sample = when (language) {
            CoachLanguage.BENGALI -> if (isAssistant) {
                "হ্যালো! আমি আপনার পার্সোনাল অ্যাসিস্ট্যান্ট। অ্যাপ ওপেন করা, ইউটিউবে গান চালানো বা মেসেজ লেখা—বলুন কী করে দেব?"
            } else {
                "মনোযোগ দাও! সময় নষ্ট করার কোনো সুযোগ নেই। আগে তোমার জরুরি কাজ শেষ করো, তারপর অন্য কথা।"
            }
            CoachLanguage.ENGLISH -> if (isAssistant) {
                "Hello! I am your personal assistant. Tell me which app to open, what song to play, or what message to write."
            } else {
                "Attention! No excuses and no wasted time. Finish your most important task right now, then earn your rest."
            }
            CoachLanguage.BILINGUAL -> if (isAssistant) {
                "হ্যালো! আমি আপনার personal assistant। কোন app open করবো, কী গান চালাবো বা কী message লিখবো—বলুন!"
            } else {
                "শোনো! কোনো অজুহাত চলবে না। আগে তোমার জরুরি কাজ শেষ করো — responsibility first, entertainment later!"
            }
        }
        val testSettings = uiState.value.settings.copy(ttsEnabled = true, ttsLanguage = language)
        speakWithBestVoice(
            text = sample,
            settings = testSettings,
            forceBypassCooldown = true,
            showUnavailableToast = true
        )
    }

    fun previewVoiceProfile(profile: VoiceProfile) {
        val sample = when (profile) {
            VoiceProfile.STRICT_HEADMASTER -> "মনোযোগ দাও! আর কোনো অজুহাত নয়। এখনই জরুরি কাজ শেষ করো।"
            VoiceProfile.WARM_TEACHER -> "ভালো চেষ্টা করছো! ধীরে ধীরে এগিয়ে যাও, আমি তোমার পাশে আছি।"
            VoiceProfile.FRIENDLY_ASSISTANT -> "হ্যালো! বলুন আজকে আপনার কোন কাজটা করে দেব?"
            VoiceProfile.CALM_MENTOR -> "একটা গভীর শ্বাস নাও। শান্ত মনে আজকের সবচেয়ে জরুরি কাজটা শুরু করো।"
            VoiceProfile.AUTO -> "হ্যালো! আপনার বর্তমান মোড অনুযায়ী ভয়েস সেট করা আছে।"
        }
        val testSettings = uiState.value.settings.copy(ttsEnabled = true, voiceProfile = profile)
        speakWithBestVoice(
            text = sample,
            settings = testSettings,
            forceBypassCooldown = true,
            showUnavailableToast = true
        )
    }

    private fun speakWithBestVoice(
        text: String,
        settings: UserSettings,
        forceBypassCooldown: Boolean,
        showUnavailableToast: Boolean = false
    ) {
        if (!settings.ttsEnabled && !forceBypassCooldown) return
        if (!ttsManager.isAudioSafeForSpeech(settings) && !forceBypassCooldown) return
        stopSpeaking()

        val shouldTryAiVoice = settings.aiNaturalVoiceEnabled

        if (shouldTryAiVoice) {
            activeSpeechJob = viewModelScope.launch {
                val playedAi = geminiVoice.synthesizeAndPlay(
                    rawText = text,
                    settings = settings,
                    personaMode = settings.coachPersonaMode,
                    context = appContext,
                    allowCacheOffline = true
                )
                if (!playedAi) {
                    val spokeLocal = ttsManager.speak(
                        text = text,
                        settings = settings,
                        forceBypassCooldown = forceBypassCooldown,
                        personaMode = settings.coachPersonaMode
                    )
                    if (!spokeLocal && showUnavailableToast) {
                        _toastMessage.value = "Speech engine unavailable or blocked by quiet hours / phone call."
                    }
                }
            }
        } else {
            val spokeLocal = ttsManager.speak(
                text = text,
                settings = settings,
                forceBypassCooldown = forceBypassCooldown,
                personaMode = settings.coachPersonaMode
            )
            if (!spokeLocal && showUnavailableToast) {
                _toastMessage.value = "Speech engine unavailable or blocked by quiet hours / phone call."
            }
        }
    }

    fun stopSpeaking() {
        activeSpeechJob?.cancel()
        activeSpeechJob = null
        geminiVoice.stop()
        ttsManager.stop()
    }

    override fun onCleared() {
        stopSpeaking()
        WebPairManager.stopBridge()
        super.onCleared()
    }

    fun testGeminiModel(modelId: String) {
        viewModelScope.launch {
            _modelProbeResult.value = "Testing AI Coach connection..."
            val res = aiRepo.probeModelAvailability(modelId)
            _modelProbeResult.value = res.fold(
                onSuccess = { it },
                onFailure = { "Unavailable: ${AiHeadmasterRepository.formatAiErrorMessage(it)}" }
            )
        }
    }

    fun saveDailyLog(
        completedToday: String,
        failedToComplete: String,
        socialMinutes: Int,
        focusedMinutes: Int,
        improveTomorrow: String
    ) {
        viewModelScope.launch {
            val log = DailyLogEntity(
                dateKey = DateKeys.today(),
                completedToday = completedToday.trim(),
                failedToComplete = failedToComplete.trim(),
                socialMediaWastedMinutes = socialMinutes.coerceAtLeast(0),
                focusedWorkMinutes = focusedMinutes.coerceAtLeast(0),
                improveTomorrow = improveTomorrow.trim(),
                focusScoreSnapshot = uiState.value.focusScore.totalScore
            )
            db.dailyLogAndScheduleDao().upsertDailyLog(log)
            if (cloudSync.currentUser() != null && uiState.value.settings.cloudSyncEnabled) {
                cloudSync.backupDailyLogToCloud(log)
            }
            _toastMessage.value = "Daily Progress Log saved."
        }
    }

    fun saveScheduleBlock(block: ScheduleBlockEntity, allowOverwriteConflict: Boolean): Boolean {
        val startTotal = block.startHour * 60 + block.startMinute
        val endTotal = block.endHour * 60 + block.endMinute
        val conflict = ScheduleFallbackAdvisor.hasScheduleConflict(
            existingBlocks = uiState.value.scheduleBlocks,
            startMinutesOfDay = startTotal,
            endMinutesOfDay = endTotal,
            specificDateKey = block.specificDateKey,
            daysOfWeekMask = block.daysOfWeekMask,
            ignoreBlockId = block.id.takeIf { it > 0L }
        )
        if (conflict != null && !allowOverwriteConflict) {
            _toastMessage.value = "Conflicts with '${conflict.title}'. Confirm to overwrite."
            return false
        }
        viewModelScope.launch {
            db.dailyLogAndScheduleDao().insertScheduleBlock(block)
            val allBlocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
            RoutineAlarmScheduler.rescheduleAll(appContext, allBlocks)
            _toastMessage.value = if (block.alarmEnabled || block.voiceEnabled) {
                "Routine saved & alert scheduled for %02d:%02d.".format(block.startHour, block.startMinute)
            } else {
                "Routine block saved."
            }
        }
        return true
    }

    fun updateRoutineBlockFlags(
        block: ScheduleBlockEntity,
        alarmEnabled: Boolean = block.alarmEnabled,
        voiceEnabled: Boolean = block.voiceEnabled
    ) {
        viewModelScope.launch {
            val updated = block.copy(alarmEnabled = alarmEnabled, voiceEnabled = voiceEnabled)
            db.dailyLogAndScheduleDao().updateScheduleBlock(updated)
            val allBlocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
            RoutineAlarmScheduler.rescheduleAll(appContext, allBlocks)
        }
    }

    fun toggleRoutineBlockCompletedToday(block: ScheduleBlockEntity) {
        viewModelScope.launch {
            val today = DateKeys.today()
            val nextDate = if (block.completedDateKey == today) "" else today
            db.dailyLogAndScheduleDao().updateScheduleBlock(block.copy(completedDateKey = nextDate))
        }
    }

    fun testRoutineVoiceAlarm(block: ScheduleBlockEntity) {
        val settings = uiState.value.settings
        val callout = OfflineHeadmasterBank.routineAlarmCallout(
            title = block.title,
            description = block.description,
            hour = block.startHour,
            minute = block.startMinute,
            language = settings.ttsLanguage,
            userName = resolveActiveUserName(settings)
        )
        val spoke = ttsManager.speak(callout, settings.copy(ttsEnabled = true), forceBypassCooldown = true)
        _toastMessage.value = if (spoke) {
            "Speaking routine prompt for '${block.title}'..."
        } else {
            callout
        }
    }

    fun deleteScheduleBlock(id: Long) {
        viewModelScope.launch {
            val snapshot = db.dailyLogAndScheduleDao().getScheduleBlockById(id) ?: return@launch
            RoutineAlarmScheduler.cancelBlockAlarm(appContext, id)
            db.dailyLogAndScheduleDao().deleteScheduleBlock(id)
            _snackbarEvent.value = SnackbarEvent(
                message = "Removed \"${snapshot.title}\"",
                actionLabel = "Undo",
                onAction = {
                    viewModelScope.launch {
                        db.dailyLogAndScheduleDao().insertScheduleBlock(snapshot)
                        val all = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                        RoutineAlarmScheduler.rescheduleAll(appContext, all)
                    }
                }
            )
        }
    }

    fun dismissNotification(id: Long) {
        viewModelScope.launch {
            db.dailyLogAndScheduleDao().dismissNotification(id)
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            settingsStore.update(transform)
            val updated = settingsStore.settingsFlow.first()
            ReminderScheduler.scheduleAll(appContext, updated.repeatReminderIntervalMinutes)
        }
    }

    fun attemptSilentSignIn(context: Context) {
        if (cloudSync.currentUser() != null || _isSyncing.value) return
        viewModelScope.launch {
            val user = cloudSync.attemptSilentSignIn(context)
            if (user != null) {
                val cur = settingsStore.settingsFlow.first()
                if (cur.lastSyncedOwnerUid.isBlank()) {
                    settingsStore.update { it.copy(cloudSyncEnabled = true, lastSyncedOwnerUid = user.uid) }
                } else {
                    settingsStore.update { it.copy(cloudSyncEnabled = true) }
                }
            }
        }
    }

    fun signInForCloudSync(context: Context) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = "Signing in with Google..."
            try {
                cloudSync.interactiveSignIn(context).fold(
                    onSuccess = { user ->
                        val prevUid = settingsStore.settingsFlow.first().lastSyncedOwnerUid
                        val hasLocalData = withContext(Dispatchers.IO) {
                            db.taskDao().getAllTasksOnce().isNotEmpty() ||
                                db.dailyLogAndScheduleDao().getAllDailyLogsOnce().isNotEmpty()
                        }
                        if (prevUid.isNotBlank() && prevUid != user.uid && hasLocalData) {
                            _pendingAccountSwitchUid.value = user.uid
                            settingsStore.update { it.copy(cloudSyncEnabled = true) }
                            _syncMessage.value = "Signed in as ${user.email ?: "Google User"}. Choose how to handle existing device data."
                        } else {
                            settingsStore.update { it.copy(cloudSyncEnabled = true, lastSyncedOwnerUid = user.uid) }
                            _syncMessage.value = "Signed in as ${user.email ?: "Google User"}"
                        }
                    },
                    onFailure = { e ->
                        _syncMessage.value = e.localizedMessage ?: "Sign-in cancelled or failed."
                    }
                )
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun resolveAccountSwitch(clearLocalData: Boolean) {
        val uid = _pendingAccountSwitchUid.value ?: return
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                if (clearLocalData) {
                    db.clearAllUserData()
                    val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                    RoutineAlarmScheduler.rescheduleAll(appContext, blocks)
                }
                settingsStore.update { it.copy(lastSyncedOwnerUid = uid, lastCloudSyncAtMillis = 0L) }
                _pendingAccountSwitchUid.value = null
                _syncMessage.value = if (clearLocalData) {
                    "Local data cleared for this account. You can now restore from cloud."
                } else {
                    "Keeping existing local data with this account."
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun signOutCloudSync(context: Context, clearLocalData: Boolean = false) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                WebPairManager.stopBridge()
                cloudSync.signOut(context)
                if (clearLocalData) {
                    db.clearAllUserData()
                    val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                    RoutineAlarmScheduler.rescheduleAll(appContext, blocks)
                    settingsStore.update {
                        it.copy(cloudSyncEnabled = false, lastSyncedOwnerUid = "", lastCloudSyncAtMillis = 0L)
                    }
                    _syncMessage.value = "Signed out and cleared local data."
                } else {
                    settingsStore.update { it.copy(cloudSyncEnabled = false) }
                    _syncMessage.value = "Signed out. Local data kept on this device."
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun backupToCloud() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = "Backing up your data to cloud..."
            try {
                val settings = settingsStore.settingsFlow.first()
                val hubJson = personalHubStore.exportJson()
                cloudSync.backupLocalDataToCloud(db, settings, personalHubJson = hubJson).fold(
                    onSuccess = { summary ->
                        val uid = cloudSync.currentUser()?.uid.orEmpty()
                        val now = System.currentTimeMillis()
                        hubSyncPrefs.edit().putLong("hub_updated_at", now).apply()
                        settingsStore.update {
                            it.copy(
                                lastCloudSyncAtMillis = now,
                                lastSyncedOwnerUid = uid.ifBlank { it.lastSyncedOwnerUid }
                            )
                        }
                        _syncMessage.value = summary.formatSummary("Backed up")
                    },
                    onFailure = { e ->
                        _syncMessage.value = "Backup failed: ${e.localizedMessage ?: "Unknown error"}"
                    }
                )
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun restoreFromCloud() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = "Restoring your data from cloud..."
            try {
                cloudSync.restoreAllFromCloud(db, settingsStore, personalHubStore).fold(
                    onSuccess = { summary ->
                        val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                        RoutineAlarmScheduler.rescheduleAll(appContext, blocks)
                        EventAlarmScheduler.rescheduleAll(appContext, personalHubStore.state.value.events)
                        val now = System.currentTimeMillis()
                        hubSyncPrefs.edit().putLong("hub_updated_at", now).apply()
                        settingsStore.update { it.copy(lastCloudSyncAtMillis = now) }
                        _syncMessage.value = summary.formatSummary("Restored")
                    },
                    onFailure = { e ->
                        _syncMessage.value = "Restore failed: ${e.localizedMessage ?: "Unknown error"}"
                    }
                )
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun deleteAccountAndCloudData(context: Context) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = "Deleting account and cloud data..."
            try {
                cloudSync.reauthenticateAndDeleteAccount(context).fold(
                    onSuccess = {
                        settingsStore.update {
                            it.copy(cloudSyncEnabled = false, lastSyncedOwnerUid = "", lastCloudSyncAtMillis = 0L)
                        }
                        _pendingAccountSwitchUid.value = null
                        _syncMessage.value = "Account and cloud data permanently deleted."
                    },
                    onFailure = { e ->
                        _syncMessage.value = e.localizedMessage ?: "Unable to delete account right now."
                    }
                )
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun safelyDeactivateDeviceOwner() {
        DeviceOwnerController.safelyClearDeviceOwner(appContext).fold(
            onSuccess = {
                viewModelScope.launch { settingsStore.update { it.copy(deviceOwnerConfirmed = false) } }
                _toastMessage.value = "Device Owner privilege safely cleared."
                refreshSystemState()
            },
            onFailure = { e ->
                _toastMessage.value = e.localizedMessage ?: "Not currently Device Owner."
            }
        )
    }

    suspend fun exportBackupFileUri(): Result<Uri> = runCatching {
        val settings = settingsStore.settingsFlow.first()
        val json = BackupJsonCodec.exportToJson(db, settings, personalHubJson = personalHubStore.exportJson())
        BackupJsonCodec.writeBackupToCacheFile(appContext, json)
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            BackupJsonCodec.importFromUri(appContext, uri, db).fold(
                onSuccess = { summary ->
                    val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                    RoutineAlarmScheduler.rescheduleAll(appContext, blocks)
                    if (!summary.personalHubJson.isNullOrBlank()) {
                        personalHubStore.importJson(summary.personalHubJson)
                        EventAlarmScheduler.rescheduleAll(appContext, personalHubStore.state.value.events)
                        schedulePersonalHubCloudPush()
                    }
                    _toastMessage.value = summary.format()
                },
                onFailure = { e ->
                    _toastMessage.value = "Import failed: ${e.localizedMessage ?: "Invalid backup file."}"
                }
            )
        }
    }

    fun consumePendingDriveAuthIntent() {
        _pendingDriveAuthIntent.value = null
    }

    fun clearDriveBackupList() {
        _driveBackups.value = emptyList()
    }

    fun setDriveAutoBackup(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.update { it.copy(googleDriveAutoBackup = enabled) }
            DriveAutoBackupWorker.syncSchedule(appContext, enabled)
            _driveMessage.value = if (enabled) {
                "Daily Google Drive auto-backup enabled."
            } else {
                "Daily Google Drive auto-backup turned off."
            }
        }
    }

    fun requestDriveBackup() {
        authorizeAndRunDrive(PendingDriveAction.BACKUP)
    }

    fun requestDriveRestoreList() {
        authorizeAndRunDrive(PendingDriveAction.LIST_RESTORE)
    }

    fun restoreFromDriveFile(file: DriveBackupFile) {
        _driveBackups.value = emptyList()
        pendingDownloadFile = file
        authorizeAndRunDrive(PendingDriveAction.DOWNLOAD)
    }

    fun onDriveAuthResult(data: Intent?) {
        val action = pendingDriveAction ?: return
        pendingDriveAction = null
        driveManager.extractTokenFromActivityResult(appContext, data).fold(
            onSuccess = { token ->
                viewModelScope.launch {
                    executeDriveAction(action, token)
                }
            },
            onFailure = { e ->
                pendingDownloadFile = null
                _isDriveBusy.value = false
                _driveMessage.value = e.localizedMessage ?: "Google Drive authorization cancelled."
            }
        )
    }

    private fun authorizeAndRunDrive(action: PendingDriveAction) {
        if (_isDriveBusy.value) return
        viewModelScope.launch {
            _isDriveBusy.value = true
            _driveMessage.value = "Connecting to Google Drive..."
            when (val auth = driveManager.requestAuthorization(appContext)) {
                is DriveAuthResult.Authorized -> {
                    executeDriveAction(action, auth.accessToken)
                }
                is DriveAuthResult.NeedsResolution -> {
                    pendingDriveAction = action
                    _isDriveBusy.value = false
                    _pendingDriveAuthIntent.value = auth.intentSender
                }
                is DriveAuthResult.Error -> {
                    pendingDownloadFile = null
                    _isDriveBusy.value = false
                    _driveMessage.value = auth.message
                }
            }
        }
    }

    private suspend fun executeDriveAction(action: PendingDriveAction, accessToken: String) {
        _isDriveBusy.value = true
        try {
            when (action) {
                PendingDriveAction.BACKUP -> {
                    _driveMessage.value = "Uploading backup to Google Drive..."
                    val settings = settingsStore.settingsFlow.first()
                    val json = BackupJsonCodec.exportToJson(db, settings, personalHubJson = personalHubStore.exportJson())
                    driveManager.uploadBackup(accessToken, json).fold(
                        onSuccess = { uploaded ->
                            settingsStore.update {
                                it.copy(
                                    googleDriveConnected = true,
                                    lastDriveBackupAtMillis = System.currentTimeMillis(),
                                    lastDriveBackupFileName = uploaded.name
                                )
                            }
                            _driveMessage.value = "Backed up to Drive: ${uploaded.name}"
                            _toastMessage.value = "Google Drive backup saved."
                        },
                        onFailure = { e ->
                            _driveMessage.value = "Drive backup failed: ${e.localizedMessage ?: "Unknown error"}"
                        }
                    )
                }
                PendingDriveAction.LIST_RESTORE -> {
                    _driveMessage.value = "Loading backups from Google Drive..."
                    driveManager.listBackups(accessToken).fold(
                        onSuccess = { files ->
                            settingsStore.update { it.copy(googleDriveConnected = true) }
                            if (files.isEmpty()) {
                                _driveBackups.value = emptyList()
                                _driveMessage.value = "No backups found in 'Focus Master Backups'."
                            } else {
                                _driveBackups.value = files
                                _driveMessage.value = "Select a backup snapshot to restore."
                            }
                        },
                        onFailure = { e ->
                            _driveMessage.value = "Unable to list Drive backups: ${e.localizedMessage ?: "Unknown error"}"
                        }
                    )
                }
                PendingDriveAction.DOWNLOAD -> {
                    val target = pendingDownloadFile
                    pendingDownloadFile = null
                    if (target == null) {
                        _driveMessage.value = "No backup file selected."
                        return
                    }
                    _driveMessage.value = "Restoring ${target.name}..."
                    driveManager.downloadBackupJson(accessToken, target.id).fold(
                        onSuccess = { json ->
                            BackupJsonCodec.importFromJson(json, db).fold(
                                onSuccess = { summary ->
                                    val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                                    RoutineAlarmScheduler.rescheduleAll(appContext, blocks)
                                    if (!summary.personalHubJson.isNullOrBlank()) {
                                        personalHubStore.importJson(summary.personalHubJson)
                                        EventAlarmScheduler.rescheduleAll(appContext, personalHubStore.state.value.events)
                                        schedulePersonalHubCloudPush()
                                    }
                                    val msg = summary.format()
                                    _driveMessage.value = "Restored from Drive: $msg"
                                    _toastMessage.value = msg
                                },
                                onFailure = { e ->
                                    _driveMessage.value = "Restore failed: ${e.localizedMessage ?: "Invalid backup file."}"
                                }
                            )
                        },
                        onFailure = { e ->
                            _driveMessage.value = "Download failed: ${e.localizedMessage ?: "Unknown error"}"
                        }
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            _isDriveBusy.value = false
        }
    }

    private fun encodeCoachActions(actions: List<ExecutedCoachAction>): String {
        if (actions.isEmpty()) return ""
        val arr = JSONArray()
        actions.forEach { a ->
            arr.put(JSONObject().apply {
                put("type", a.type.name)
                put("summary", a.summary)
                a.targetScreen?.let { put("targetScreen", it.name) }
            })
        }
        return arr.toString()
    }

    private fun decodeCoachActions(raw: String): List<ExecutedCoachAction> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val type = CoachActionType.entries.firstOrNull { it.name == o.optString("type") } ?: continue
                    val summary = o.optString("summary").takeIf { it.isNotBlank() } ?: continue
                    val target = o.optString("targetScreen").takeIf { it.isNotBlank() }
                        ?.let { t -> AppScreenTarget.entries.firstOrNull { it.name == t } }
                    add(ExecutedCoachAction(type = type, summary = summary, targetScreen = target))
                }
            }
        }.getOrDefault(emptyList())
    }

    private data class CoreBundleA(
        val settings: UserSettings,
        val tasks: List<TaskEntity>,
        val subtasks: List<SubtaskEntity>,
        val sessions: List<FocusSessionEntity>,
        val blockedApps: List<BlockedAppEntity>
    )

    private data class CoreBundleB(
        val todayUsage: List<AppUsageRecordEntity>,
        val allUsage: List<AppUsageRecordEntity>,
        val proofs: List<ProofRecordEntity>,
        val ledger: List<RewardLedgerEntity>,
        val logs: List<DailyLogEntity>
    )

    private data class CoreBundleC(
        val schedule: List<ScheduleBlockEntity>,
        val overrides: List<EmergencyOverrideEntity>,
        val notifications: List<DisciplineNotificationEntity>,
        val timer: FocusTimerSnapshot,
        val monitorRunning: Boolean
    )

    // ==================== Personal Hub (Habits, Money, Clients, Notes, Events) ====================
    private fun startPersonalHubCloudSync() {
        viewModelScope.launch {
            cloudSync.authStateFlow().collect { profile ->
                hubListenJob?.cancel()
                if (profile == null) return@collect
                hubListenJob = viewModelScope.launch {
                    cloudSync.observePersonalHubFromCloud().collect { (remoteJson, remoteUpdatedAt) ->
                        val localUpdatedAt = hubSyncPrefs.getLong("hub_updated_at", 0L)
                        if (suppressNextRemoteApply) {
                            suppressNextRemoteApply = false
                            return@collect
                        }
                        if (remoteUpdatedAt > localUpdatedAt && remoteJson != personalHubStore.exportJson()) {
                            val imported = personalHubStore.importJson(remoteJson)
                            if (imported) {
                                hubSyncPrefs.edit().putLong("hub_updated_at", remoteUpdatedAt).apply()
                                EventAlarmScheduler.rescheduleAll(appContext, personalHubStore.state.value.events)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun schedulePersonalHubCloudPush() {
        val now = System.currentTimeMillis()
        hubSyncPrefs.edit().putLong("hub_updated_at", now).apply()
        if (cloudSync.currentUser() == null) return
        hubPushJob?.cancel()
        hubPushJob = viewModelScope.launch {
            delay(1_200L)
            val json = personalHubStore.exportJson()
            suppressNextRemoteApply = true
            val res = cloudSync.syncPersonalHubToCloud(json, now)
            if (res.isFailure) suppressNextRemoteApply = false
        }
    }

    fun addFinanceEntry(
        type: FinanceType,
        amount: Double,
        categoryKey: String,
        note: String,
        personName: String,
        dateMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            personalHubStore.addFinanceEntry(type, amount, categoryKey, note, personName, dateMillis)
            schedulePersonalHubCloudPush()
            FocusMasterWidgetProvider.refreshAll(appContext)
        }
    }

    fun toggleFinanceSettled(id: Long) {
        viewModelScope.launch {
            val moved = personalHubStore.toggleFinanceSettled(id)
            if (moved != null && moved.isSettled) {
                val msg = if (moved.type == FinanceType.EXPENSE) {
                    "পরিশোধিত — খরচে যুক্ত হয়েছে"
                } else {
                    "গৃহীত — আয়ে যুক্ত হয়েছে"
                }
                _toastMessage.value = msg
            }
            schedulePersonalHubCloudPush()
        }
    }

    fun deleteFinanceEntry(id: Long) {
        viewModelScope.launch {
            personalHubStore.deleteFinanceEntry(id)
            schedulePersonalHubCloudPush()
        }
    }

    fun saveClient(
        existingId: Long?,
        name: String,
        countryCode: String,
        contact: String,
        notes: String,
        totalBill: Double,
        currency: String = "USD",
        markPaid: Boolean? = null
    ) {
        viewModelScope.launch {
            personalHubStore.saveClient(existingId, name, countryCode, contact, notes, totalBill, currency, markPaid)
            schedulePersonalHubCloudPush()
        }
    }

    fun toggleClientPaidStatus(clientId: Long) {
        viewModelScope.launch {
            val updated = personalHubStore.toggleClientPaidStatus(clientId)
            if (updated != null && updated.totalBill > 0.0) {
                val isPaid = updated.dueAmount <= 0.0
                _toastMessage.value = if (isPaid) "Paid হিসেবে চিহ্নিত হয়েছে" else "Unpaid হিসেবে চিহ্নিত হয়েছে"
            }
            schedulePersonalHubCloudPush()
        }
    }

    fun addClientPayment(clientId: Long, amount: Double, note: String) {
        viewModelScope.launch {
            personalHubStore.addClientPayment(clientId, amount, note)
            schedulePersonalHubCloudPush()
        }
    }

    fun deleteClient(id: Long) {
        viewModelScope.launch {
            personalHubStore.deleteClient(id)
            schedulePersonalHubCloudPush()
        }
    }

    fun savePersonalNote(existingId: Long?, title: String, content: String, tag: String) {
        viewModelScope.launch {
            personalHubStore.saveNote(existingId, title, content, tag)
            schedulePersonalHubCloudPush()
        }
    }

    fun togglePersonalNotePin(id: Long) {
        viewModelScope.launch {
            personalHubStore.toggleNotePin(id)
            schedulePersonalHubCloudPush()
        }
    }

    fun deletePersonalNote(id: Long) {
        viewModelScope.launch {
            personalHubStore.deleteNote(id)
            schedulePersonalHubCloudPush()
        }
    }

    fun convertNoteToTask(note: PersonalNote) {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 59)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        saveTask(
            existingId = null,
            title = note.title,
            description = note.content,
            category = TaskCategory.PERSONAL_DEVELOPMENT,
            priority = TaskPriority.MEDIUM,
            deadlineMillis = cal.timeInMillis,
            estimatedMinutes = 30,
            recurrenceName = "NONE",
            isMandatory = false,
            requirePhoto = false,
            requireScreenshot = false,
            requireWritten = false,
            requireFocusSession = false,
            requireManualConfirm = true,
            reminderIntervalMinutes = 0
        )
        _toastMessage.value = "নোটটি টাস্কে যোগ করা হয়েছে।"
    }

    fun addHabit(title: String) {
        viewModelScope.launch { personalHubStore.addHabit(title) }
    }

    fun toggleHabitToday(id: Long) {
        viewModelScope.launch { personalHubStore.toggleHabitToday(id) }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch { personalHubStore.deleteHabit(id) }
    }

    fun saveEvent(existingId: Long?, title: String, dateMillis: Long, category: String, note: String) {
        viewModelScope.launch {
            personalHubStore.saveEvent(existingId, title, dateMillis, category, note)
            EventAlarmScheduler.rescheduleAll(appContext, personalHubStore.state.value.events)
            schedulePersonalHubCloudPush()
            FocusMasterWidgetProvider.refreshAll(appContext)
            if (dateMillis > System.currentTimeMillis() + 5_000L) {
                _toastMessage.value = "ইভেন্ট সেভ হয়েছে — রিমাইন্ডার চালু"
            }
        }
    }

    fun deleteEvent(id: Long) {
        viewModelScope.launch {
            EventAlarmScheduler.cancelEventAlarms(appContext, id)
            personalHubStore.deleteEvent(id)
            EventAlarmScheduler.rescheduleAll(appContext, personalHubStore.state.value.events)
            schedulePersonalHubCloudPush()
            FocusMasterWidgetProvider.refreshAll(appContext)
        }
    }

    companion object {
        private const val COACH_MIN_INTERVAL_MS = 2_500L
        private const val COACH_WINDOW_MS = 5 * 60_000L
        private const val COACH_MAX_PER_WINDOW = 20

        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val ctx = application.applicationContext
                val db = FocusDatabase.getInstance(ctx)
                MainViewModel(
                    appContext = ctx,
                    db = db,
                    settingsStore = UserSettingsStore(ctx),
                    rewardEngine = RewardIntegrityEngine(db),
                    aiRepo = AiHeadmasterRepository(),
                    cloudSync = CloudSyncRepository(ctx),
                    ttsManager = HeadmasterTtsManager.getInstance(ctx)
                )
            }
        }
    }
}
