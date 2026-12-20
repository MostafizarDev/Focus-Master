package com.example.blocker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.Log
import android.util.TypedValue
import android.view.ActionMode
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.ai.AiHeadmasterRepository
import com.example.coach.HeadmasterTtsManager
import com.example.coach.OfflineHeadmasterBank
import com.example.data.local.BlockedAppEntity
import com.example.data.local.EmergencyOverrideEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.UserSettings
import com.example.data.local.UserSettingsStore
import com.example.domain.DateKeys
import com.example.domain.EntertainmentUnlockState
import com.example.domain.RewardIntegrityEngine
import com.example.focus.FocusTimerService
import com.example.model.DisciplineMode
import com.example.model.TaskStatus
import com.example.model.UiLanguage
import com.example.reminders.DisciplineWatchdogWorker
import com.example.reminders.SmartReminderWorker
import com.example.ui.theme.paletteFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class AppMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private var cacheJob: Job? = null
    private var overlayCountdownJob: Job? = null
    private var overlayView: View? = null
    private var windowManager: WindowManager? = null
    private var lastBlockedLaunchTime = 0L
    private var lastObservedForegroundPkg: String? = null
    private var activeRewardPkg: String? = null
    private var activeRewardLastTickMs: Long = 0L
    private var activeRewardAccumulatedMs: Long = 0L
    private var cachedUsageByPkg: Map<String, Int> = emptyMap()
    private var cachedSocialMinutes: Int = 0
    private var cachedUsageUpdatedAt: Long = 0L
    @Volatile private var cachedSettings: UserSettings = UserSettings()
    @Volatile private var cachedAllApps: List<BlockedAppEntity> = emptyList()
    @Volatile private var cachedHasPendingMandatory: Boolean = false
    private var lastPermissionMissingNotif: Boolean = false
    private val aiRepo by lazy { AiHeadmasterRepository() }

    private sealed interface BlockTrigger {
        data object None : BlockTrigger
        data object Standard : BlockTrigger
        data object Ironclad : BlockTrigger
        data object AntiTamper : BlockTrigger
        data class PerAppLimit(val usedMin: Int, val limitMin: Int) : BlockTrigger
        data class GlobalSocialLimit(val usedMin: Int, val limitMin: Int) : BlockTrigger
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createChannels()
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMonitoringAndSelf()
            return START_NOT_STICKY
        }

        val notification = buildMonitorNotification("Strict Discipline Guard Active", "Monitoring distracting apps against your task and schedule rules.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        ensureWatchdogScheduled(this)
        startMonitoringLoop()
        return START_STICKY
    }

    private fun startMonitoringLoop() {
        if (monitorJob?.isActive == true) return
        val db = FocusDatabase.getInstance(this)
        val settingsStore = UserSettingsStore(this)
        val rewardEngine = RewardIntegrityEngine(db)
        val ttsManager = HeadmasterTtsManager.getInstance(this)

        cacheJob?.cancel()
        cacheJob = scope.launch {
            launch { settingsStore.settingsFlow.collect { cachedSettings = it } }
            launch { db.blockedAppDao().observeBlockedApps().collect { cachedAllApps = it } }
            launch {
                db.taskDao().observeAllTasks().collect { list ->
                    cachedHasPendingMandatory = list.any { it.isMandatory && it.status != TaskStatus.COMPLETED.name }
                }
            }
        }

        monitorJob = scope.launch {
            cachedSettings = settingsStore.settingsFlow.first()
            cachedAllApps = db.blockedAppDao().getAllBlockedAppsOnce()
            cachedHasPendingMandatory = db.taskDao().getAllTasksOnce()
                .any { it.isMandatory && it.status != TaskStatus.COMPLETED.name }

            while (isActive) {
                val settings = cachedSettings
                val hasUsage = EnforcementHealthEvaluator.hasUsageStatsPermission(this@AppMonitorService)
                val hasOverlay = Settings.canDrawOverlays(this@AppMonitorService)

                if (!hasUsage || !hasOverlay) {
                    if (!lastPermissionMissingNotif) {
                        lastPermissionMissingNotif = true
                        updateNotification(
                            "Protection Disabled — Permission Missing",
                            "Grant Usage Access and Overlay permission in Focus Master to restore app blocking."
                        )
                    }
                    withContext(Dispatchers.Main) { removeOverlay() }
                    delay(4_000L)
                    continue
                } else if (lastPermissionMissingNotif) {
                    lastPermissionMissingNotif = false
                    updateNotification(
                        "Strict Discipline Guard Active",
                        "Monitoring distracting apps against your task and schedule rules."
                    )
                }

                val allApps = cachedAllApps
                val allAppsMap = allApps.associateBy { it.packageName }
                val activeBlocked = allApps.filter { it.isBlocked }
                val blockedMap = activeBlocked.associateBy { it.packageName }

                val nowLoop = System.currentTimeMillis()
                val needsUsageStats = settings.dailySocialLimitMinutes > 0 ||
                    settings.perAppLimitEnabledPackages.isNotEmpty() ||
                    IroncladChallengeEngine.isIroncladActive(settings, nowLoop)
                if (needsUsageStats && nowLoop - cachedUsageUpdatedAt >= 15_000L) {
                    val usage = UsageStatsHelper.queryTodayAppUsage(this@AppMonitorService, blockedMap.keys)
                    cachedUsageByPkg = usage.associate { it.packageName to it.foregroundMinutes }
                    cachedSocialMinutes = usage.filter { it.isSocialOrEntertainment }.sumOf { it.foregroundMinutes }
                    cachedUsageUpdatedAt = nowLoop
                    maybeSendQuotaWarning(settings, settingsStore, cachedSocialMinutes)
                }

                val foregroundPkg = UsageStatsHelper.detectCurrentForegroundPackage(
                    this@AppMonitorService,
                    fallbackPkg = lastObservedForegroundPkg
                )
                lastObservedForegroundPkg = foregroundPkg
                val timerActive = FocusTimerService.timerState.value.isRunning

                val pendingMandatoryActive = settings.ironcladUntilMandatoryDone && cachedHasPendingMandatory
                val trigger = evaluateBlockTrigger(
                    settings = settings,
                    foregroundPkg = foregroundPkg,
                    timerActive = timerActive,
                    blockedMap = blockedMap,
                    allAppsMap = allAppsMap,
                    nowMillis = nowLoop,
                    hasPendingMandatory = pendingMandatoryActive
                )

                if (trigger !is BlockTrigger.None && foregroundPkg != null) {
                    val isTempOverridden = isOverrideGraceActive(foregroundPkg)
                    if (!isTempOverridden) {
                        val tasks = db.taskDao().getAllTasksOnce()
                        val hasPendingMandatory = tasks.any { it.isMandatory && it.status != TaskStatus.COMPLETED.name }
                        val effectiveIronclad = IroncladChallengeEngine.isIroncladActive(settings, nowLoop) ||
                            (settings.ironcladUntilMandatoryDone && hasPendingMandatory)
                        val isHardIroncladOverlay = effectiveIronclad ||
                            trigger is BlockTrigger.PerAppLimit ||
                            trigger is BlockTrigger.GlobalSocialLimit ||
                            trigger is BlockTrigger.AntiTamper ||
                            trigger is BlockTrigger.Ironclad

                        val netMinutes = db.proofAndRewardDao().getNetMinutesForDate(DateKeys.today())
                        val unlockState = rewardEngine.evaluateEntertainmentUnlock(tasks, netMinutes, settings)
                        val blockedItem = allAppsMap[foregroundPkg]
                        val appLabel = when (trigger) {
                            is BlockTrigger.AntiTamper -> "Device Settings"
                            else -> blockedItem?.appLabel ?: resolveInstalledLabel(foregroundPkg)
                        }

                        val canSpendReward = !timerActive &&
                            !isHardIroncladOverlay &&
                            settings.disciplineMode != DisciplineMode.DEEP_FOCUS &&
                            (blockedItem?.qualifiesForRewardUnlock == true) &&
                            unlockState is EntertainmentUnlockState.Unlocked

                        if (!canSpendReward) {
                            resetRewardTimer()
                            val reason = buildBlockReason(trigger, timerActive, settings, unlockState)
                            val pendingCount = tasks.count { it.status != TaskStatus.COMPLETED.name }
                            val now = System.currentTimeMillis()
                            if (now - lastBlockedLaunchTime > 4_000L) {
                                lastBlockedLaunchTime = now
                                if (blockedItem != null) {
                                    db.blockedAppDao().incrementBlockCount(foregroundPkg, now)
                                }
                                val googleName = runCatching {
                                    com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.displayName
                                }.getOrNull()
                                val userName = OfflineHeadmasterBank.resolveUserFirstName(
                                    preferredName = settings.preferredUserName,
                                    googleDisplayName = googleName
                                )
                                val spoken = when (trigger) {
                                    is BlockTrigger.PerAppLimit -> OfflineHeadmasterBank.dailyLimitWarning(
                                        appLabel, trigger.usedMin, trigger.limitMin, settings.ttsLanguage, userName
                                    )
                                    is BlockTrigger.GlobalSocialLimit -> OfflineHeadmasterBank.dailyLimitWarning(
                                        appLabel, trigger.usedMin, trigger.limitMin, settings.ttsLanguage, userName
                                    )
                                    is BlockTrigger.Ironclad, is BlockTrigger.AntiTamper ->
                                        OfflineHeadmasterBank.ironcladBlockingWarning(appLabel, settings.ttsLanguage, userName)
                                    else -> OfflineHeadmasterBank.blockingWarning(
                                        appLabel = appLabel,
                                        language = settings.ttsLanguage,
                                        pendingCount = pendingCount,
                                        totalTaskCount = tasks.size,
                                        timerActive = timerActive,
                                        userName = userName
                                    )
                                }
                                ttsManager.speak(spoken, settings)
                            }
                            withContext(Dispatchers.Main) {
                                showOverlayIfNeeded(
                                    packageName = foregroundPkg,
                                    appLabel = appLabel,
                                    reason = reason,
                                    pendingCount = pendingCount,
                                    totalTaskCount = tasks.size,
                                    timerActive = timerActive,
                                    isHardIronclad = isHardIroncladOverlay,
                                    socialUsedMin = cachedSocialMinutes,
                                    socialLimitMin = settings.dailySocialLimitMinutes,
                                    settings = settings
                                )
                            }
                        } else {
                            trackAndDeductRewardUsage(foregroundPkg, appLabel, rewardEngine)
                            withContext(Dispatchers.Main) { removeOverlay() }
                        }
                    } else {
                        resetRewardTimer()
                        withContext(Dispatchers.Main) { removeOverlay() }
                    }
                } else {
                    resetRewardTimer()
                    withContext(Dispatchers.Main) { removeOverlay() }
                }

                val intervalMs = when {
                    IroncladChallengeEngine.isIroncladActive(settings, nowLoop) -> 600L
                    settings.disciplineMode == DisciplineMode.DEEP_FOCUS -> 700L
                    settings.disciplineMode == DisciplineMode.STRICT -> 900L
                    else -> 1_400L
                }
                delay(intervalMs)
            }
        }
    }

    private suspend fun maybeSendQuotaWarning(
        settings: UserSettings,
        settingsStore: UserSettingsStore,
        usedMin: Int
    ) {
        val limit = settings.dailySocialLimitMinutes
        if (limit < 10 || usedMin >= limit) return
        if (usedMin * 100 < limit * 80) return
        val today = DateKeys.today()
        if (settings.lastQuotaWarningDateKey == today) return
        settingsStore.update { it.copy(lastQuotaWarningDateKey = today) }
        val left = (limit - usedMin).coerceAtLeast(1)
        val (title, body) = when (settings.uiLanguage) {
            UiLanguage.BANGLA ->
                "সোশ্যাল লিমিটের ৮০% শেষ" to "আজকের $limit মিনিটের মধ্যে $usedMin মিনিট ব্যবহার হয়ে গেছে। আর মাত্র $left মিনিট বাকি!"
            UiLanguage.BANGLISH ->
                "Social Limit 80% Shesh" to "Ajker $limit min er moddhe $usedMin min use hoyeche. Ar matro $left min baki!"
            UiLanguage.ENGLISH ->
                "80% of Daily Social Limit Used" to "You have used $usedMin of $limit minutes today. Only $left min remaining before lock."
        }
        SmartReminderWorker.sendReminderNotification(this, 5301, title, body)
    }

    private fun resolveInstalledLabel(packageName: String): String = runCatching {
        val ai = packageManager.getApplicationInfo(packageName, 0)
        packageManager.getApplicationLabel(ai).toString()
    }.getOrDefault(packageName)

    private fun resetRewardTimer() {
        activeRewardPkg = null
        activeRewardLastTickMs = 0L
        activeRewardAccumulatedMs = 0L
    }

    private suspend fun trackAndDeductRewardUsage(
        packageName: String,
        appLabel: String,
        rewardEngine: RewardIntegrityEngine
    ) {
        val now = System.currentTimeMillis()
        if (activeRewardPkg != packageName) {
            activeRewardPkg = packageName
            activeRewardLastTickMs = now
            activeRewardAccumulatedMs = 0L
            return
        }
        val delta = (now - activeRewardLastTickMs).coerceIn(0L, 5_000L)
        activeRewardLastTickMs = now
        activeRewardAccumulatedMs += delta
        if (activeRewardAccumulatedMs >= 60_000L) {
            val minsToDeduct = (activeRewardAccumulatedMs / 60_000L).toInt()
            activeRewardAccumulatedMs %= 60_000L
            rewardEngine.consumeEntertainmentMinutes(minsToDeduct, appLabel)
        }
    }

    private fun evaluateBlockTrigger(
        settings: UserSettings,
        foregroundPkg: String?,
        timerActive: Boolean,
        blockedMap: Map<String, BlockedAppEntity>,
        allAppsMap: Map<String, BlockedAppEntity>,
        nowMillis: Long,
        hasPendingMandatory: Boolean = false
    ): BlockTrigger {
        if (foregroundPkg == null || foregroundPkg == packageName) return BlockTrigger.None
        val ironcladActive = IroncladChallengeEngine.isIroncladActive(settings, nowMillis) ||
            (settings.ironcladUntilMandatoryDone && hasPendingMandatory)

        // Anti-tamper guard runs before generic "settings" keyword allowlist, while never locking Focus Master itself.
        if (ironcladActive && settings.ironcladAntiTamperSettings && IroncladChallengeEngine.isAntiTamperTarget(foregroundPkg)) {
            return BlockTrigger.AntiTamper
        }

        if (UsageStatsHelper.isEssentialProtectedPackage(this, foregroundPkg)) return BlockTrigger.None
        if (UsageStatsHelper.isBankOrFinancialApp(this, foregroundPkg)) return BlockTrigger.None
        if (settings.allowEssentialCommunicationApps && UsageStatsHelper.isEssentialCommunicationPackage(foregroundPkg)) {
            return BlockTrigger.None
        }

        // Per-app daily limit check (enforced even during free hours or when app is not permanently blocked)
        if (foregroundPkg in settings.perAppLimitEnabledPackages) {
            val limit = allAppsMap[foregroundPkg]?.dailyLimitMinutes ?: 0
            val used = cachedUsageByPkg[foregroundPkg] ?: 0
            if (limit > 0 && used >= limit) {
                return BlockTrigger.PerAppLimit(used, limit)
            }
        }

        // Global daily social limit check
        if (settings.dailySocialLimitMinutes > 0) {
            val isSocialTarget = foregroundPkg in blockedMap ||
                UsageStatsHelper.isKnownDistractionPackage(foregroundPkg)
            if (isSocialTarget && cachedSocialMinutes >= settings.dailySocialLimitMinutes) {
                return BlockTrigger.GlobalSocialLimit(cachedSocialMinutes, settings.dailySocialLimitMinutes)
            }
        }

        // Standard/Strict/Hard/Ironclad block for explicitly selected apps
        if (foregroundPkg !in blockedMap) return BlockTrigger.None
        if (ironcladActive) return BlockTrigger.Ironclad
        if (timerActive) return BlockTrigger.Standard
        if (settings.disciplineMode == DisciplineMode.DEEP_FOCUS) return BlockTrigger.Standard
        if (!settings.blockingScheduleEnabled) {
            return if (settings.disciplineMode == DisciplineMode.STRICT) BlockTrigger.Standard else BlockTrigger.None
        }
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return if (RewardIntegrityEngine.isHourInWindow(hour, settings.blockingStartHour, settings.blockingEndHour)) {
            BlockTrigger.Standard
        } else {
            BlockTrigger.None
        }
    }

    private fun buildBlockReason(
        trigger: BlockTrigger,
        timerActive: Boolean,
        settings: UserSettings,
        unlockState: EntertainmentUnlockState
    ): String = when (trigger) {
        is BlockTrigger.PerAppLimit ->
            "DAILY APP LIMIT REACHED — Used ${trigger.usedMin}m / ${trigger.limitMin}m today. Locked until tomorrow."
        is BlockTrigger.GlobalSocialLimit ->
            "DAILY SOCIAL LIMIT REACHED — Total ${trigger.usedMin}m / ${trigger.limitMin}m today. Locked until tomorrow."
        is BlockTrigger.AntiTamper ->
            "IRONCLAD ANTI-TAMPER — Device Settings & Package Installer require Ironclad verification while locked."
        is BlockTrigger.Ironclad -> {
            val rem = IroncladChallengeEngine.formatRemainingLock(settings.ironcladLockUntilMillis, lang = settings.uiLanguage)
            if (rem.isNotBlank()) "IRONCLAD LOCK ACTIVE ($rem) — Strictly locked."
            else "IRONCLAD MODE ACTIVE — Multi-step verification required to override."
        }
        else -> when {
            timerActive && settings.disciplineMode == DisciplineMode.DEEP_FOCUS ->
                "HARD MODE FOCUS ACTIVE — Selected distracting apps stay strictly locked."
            timerActive ->
                "FOCUS TIMER ACTIVE — Selected distracting app blocked until session ends."
            unlockState is EntertainmentUnlockState.Locked ->
                "LOCKED (${settings.disciplineMode.title}): ${unlockState.reason}"
            else ->
                "Blocked by ${settings.disciplineMode.title} policy."
        }
    }

    private fun showOverlayIfNeeded(
        packageName: String,
        appLabel: String,
        reason: String,
        pendingCount: Int,
        totalTaskCount: Int,
        timerActive: Boolean,
        isHardIronclad: Boolean,
        socialUsedMin: Int,
        socialLimitMin: Int,
        settings: UserSettings
    ) {
        if (!Settings.canDrawOverlays(this)) return
        if (overlayView != null) return

        val palette = paletteFor(settings.appThemeStyle)
        val canvasColor = palette.canvas.toArgb()
        val cardColor = palette.card.toArgb()
        val outlineColor = palette.outline.toArgb()
        val textPrimaryColor = palette.textPrimary.toArgb()
        val textSecondaryColor = palette.textSecondary.toArgb()
        val tealColor = palette.tealPrimary.toArgb()
        val crimsonColor = palette.crimsonError.toArgb()
        val crimsonBgColor = palette.crimsonContainer.toArgb()
        val onAccentColor = palette.onPrimaryAccent.toArgb()

        val rootFrame = FrameLayout(this).apply {
            setBackgroundColor(canvasColor)
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == android.view.KeyEvent.KEYCODE_BACK && event.action == android.view.KeyEvent.ACTION_UP) {
                    navigateToHomeScreen()
                    true
                } else {
                    false
                }
            }
        }

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val pad = dp(24)
            setPadding(pad, pad, pad, pad)
        }

        val mainPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                setColor(cardColor)
                cornerRadius = dp(22).toFloat()
                setStroke(2, outlineColor)
            }
            val p = dp(22)
            setPadding(p, p, p, p)
        }

        val overridePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
            background = GradientDrawable().apply {
                setColor(cardColor)
                cornerRadius = dp(22).toFloat()
                setStroke(2, crimsonColor)
            }
            val p = dp(22)
            setPadding(p, p, p, p)
        }

        val badge = TextView(this).apply {
            text = if (isHardIronclad) "FOCUS MASTER • IRONCLAD GUARD" else "FOCUS MASTER • DISCIPLINE GUARD"
            setTextColor(crimsonColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val blockedTitle = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "$appLabel এখন ব্লক করা আছে"
            UiLanguage.BANGLISH -> "$appLabel Ekhon Block Kora Ache"
            UiLanguage.ENGLISH -> "$appLabel is Blocked"
        }

        val title = TextView(this).apply {
            text = blockedTitle
            setTextColor(textPrimaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(8))
        }

        val messageBody = when (settings.uiLanguage) {
            UiLanguage.ENGLISH -> when {
                timerActive -> "Focus Session is running! $appLabel stays locked until your timer finishes."
                pendingCount > 0 -> "Stay on mission! You still have $pendingCount pending task(s). Complete your task first."
                totalTaskCount == 0 -> "No tasks added or focus minutes earned today. Start a Focus Session or add a task first."
                else -> "Daily tasks complete, but entertainment minutes or permitted window rules currently lock $appLabel."
            }
            UiLanguage.BANGLISH -> when {
                timerActive -> "Ekhon Focus Session cholche! Timer shesh na howa porjonto $appLabel lock thakbe."
                pendingCount > 0 -> "Abar ki $appLabel khulcho? Tomar ekhono $pendingCount ti kaj baki ache. Age kaj shesh koro!"
                totalTaskCount == 0 -> "Aj ekhono kono kaj add kora hoyni o Focus minute joma hoyni. Age Focus shuru koro!"
                else -> "Kaj shesh, kintu binodon somoy ba minute shesh hoyeche. Focus Master-e check koro."
            }
            UiLanguage.BANGLA -> when {
                timerActive -> "এখন Focus Session চলছে! টাইমার শেষ না হওয়া পর্যন্ত $appLabel বন্ধ থাকবে।"
                pendingCount > 0 -> "আবার কি $appLabel দেখতে এসেছ? তোমার $pendingCount টি কাজ এখনো বাকি। ফিরে যাও এবং কাজ শুরু করো।"
                totalTaskCount == 0 -> "আজ এখনো কোনো কাজ যোগ করা হয়নি এবং Focus মিনিট জমা হয়নি। আগে কাজ শেষ করো অথবা Focus Session চালাও।"
                else -> "সব কাজ শেষ, তবে এখন বিনোদন ব্যবহারের সময় বা অর্জিত মিনিট পূর্ণ হয়নি। Focus Master-এ অবস্থা দেখো।"
            }
        }

        val motivationText = TextView(this).apply {
            text = messageBody
            setTextColor(tealColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(10))
        }

        val reasonText = TextView(this).apply {
            text = reason
            setTextColor(textSecondaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(20))
        }

        val returnBtnLabel = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "কাজে ফিরে যান (FOCUS MASTER)"
            UiLanguage.BANGLISH -> "KAJE FIRE JAN (FOCUS MASTER)"
            UiLanguage.ENGLISH -> "RETURN TO ASSIGNED TASK"
        }

        val returnButton = Button(this).apply {
            text = returnBtnLabel
            setTextColor(onAccentColor)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(tealColor)
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(20), dp(14), dp(20), dp(14))
            setOnClickListener {
                removeOverlay()
                val homeIntent = Intent(this@AppMonitorService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_RETURN_TO_TASKS, true)
                }
                val pi = PendingIntent.getActivity(
                    this@AppMonitorService,
                    202,
                    homeIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                runCatching { pi.send() }.onFailure { runCatching { startActivity(homeIntent) } }
            }
        }

        val overrideBtnLabel = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "জরুরি আনলক (৫ মিনিট • লগ হবে)"
            UiLanguage.BANGLISH -> "Emergency Override (5 Min • Logged)"
            UiLanguage.ENGLISH -> "Emergency Override (Logged)"
        }

        val overrideButton = Button(this).apply {
            text = overrideBtnLabel
            setTextColor(crimsonColor)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(crimsonBgColor)
                cornerRadius = dp(12).toFloat()
                setStroke(2, crimsonColor)
            }
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener {
                mainPanel.visibility = View.GONE
                overridePanel.visibility = View.VISIBLE
            }
        }

        val homeBtnLabel = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "হোম স্ক্রিনে বের হয়ে যান"
            UiLanguage.BANGLISH -> "Phone Home Screen-e Jan"
            UiLanguage.ENGLISH -> "Exit to Phone Home Screen"
        }

        val homeButton = Button(this).apply {
            text = homeBtnLabel
            setTextColor(textSecondaryColor)
            background = GradientDrawable().apply {
                setColor(canvasColor)
                cornerRadius = dp(12).toFloat()
                setStroke(1, outlineColor)
            }
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { navigateToHomeScreen() }
        }

        mainPanel.addView(badge)
        mainPanel.addView(title)
        mainPanel.addView(motivationText)
        mainPanel.addView(reasonText)
        mainPanel.addView(returnButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        mainPanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(12)) })
        mainPanel.addView(overrideButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        mainPanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(10)) })
        mainPanel.addView(homeButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Hardened Embedded Emergency Override Panel (works even on OEMs blocking BAL)
        val lang = settings.uiLanguage
        val maxDailyCap = if (isHardIronclad) IroncladChallengeEngine.IRONCLAD_DAILY_OVERRIDE_CAP else IroncladChallengeEngine.STANDARD_DAILY_OVERRIDE_CAP
        val cooldownMs = if (isHardIronclad) IroncladChallengeEngine.IRONCLAD_COOLDOWN_MILLIS else IroncladChallengeEngine.STANDARD_COOLDOWN_MILLIS
        val waitTotalSec = if (isHardIronclad) IroncladChallengeEngine.IRONCLAD_WAIT_SECONDS else IroncladChallengeEngine.STANDARD_WAIT_SECONDS

        val mathProblems = if (isHardIronclad) IroncladChallengeEngine.generateMathProblems(3) else emptyList()
        val securityCode = if (isHardIronclad) IroncladChallengeEngine.generateSecurityCode() else ""
        val requiresPartnerPin = isHardIronclad && IroncladChallengeEngine.hasPartnerPin(settings)

        fun styledInput(hintText: String, numeric: Boolean = false, password: Boolean = false, lines: Int = 1): EditText =
            EditText(this).apply {
                hint = hintText
                setTextColor(textPrimaryColor)
                setHintTextColor(textSecondaryColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                minLines = lines
                inputType = when {
                    password -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                    numeric -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED
                    lines > 1 -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    else -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                }
                background = GradientDrawable().apply {
                    setColor(canvasColor)
                    cornerRadius = dp(10).toFloat()
                    setStroke(2, outlineColor)
                }
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }

        val overrideTitle = TextView(this).apply {
            text = when {
                isHardIronclad && lang == UiLanguage.BANGLA -> "আয়রনক্ল্যাড জরুরি আনলক (৫ মিনিট)"
                isHardIronclad -> "Ironclad Emergency Unlock (5 Min)"
                lang == UiLanguage.BANGLA -> "জরুরি আনলক (৫ মিনিট)"
                lang == UiLanguage.BANGLISH -> "Emergency Override (5 Min)"
                else -> "Emergency Override (5-Min Unlock)"
            }
            setTextColor(crimsonColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(6))
        }

        val quotaStatusView = TextView(this).apply {
            text = when (lang) {
                UiLanguage.BANGLA -> "আজকের সীমা ও অপেক্ষার সময় যাচাই হচ্ছে..."
                UiLanguage.BANGLISH -> "Ajker limit ar cooldown check hocche..."
                UiLanguage.ENGLISH -> "Checking daily override quota..."
            }
            setTextColor(textSecondaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        }

        val mathInputs = mathProblems.map { styledInput("Ans", numeric = true) }
        var previousCodeText = ""
        val codeInput = if (isHardIronclad) {
            styledInput(
                when (lang) {
                    UiLanguage.BANGLA -> "কোডটি হাতে টাইপ করুন (পেস্ট হবে না)"
                    UiLanguage.BANGLISH -> "Code ta hate type koro (no paste)"
                    UiLanguage.ENGLISH -> "Type exact code above (no paste)"
                }
            ).apply {
                isLongClickable = false
                setTextIsSelectable(false)
                customSelectionActionModeCallback = object : ActionMode.Callback {
                    override fun onCreateActionMode(mode: ActionMode?, menu: Menu?) = false
                    override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?) = false
                    override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?) = false
                    override fun onDestroyActionMode(mode: ActionMode?) = Unit
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    customInsertionActionModeCallback = customSelectionActionModeCallback
                }
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        val cur = s?.toString().orEmpty()
                        if (cur.length - previousCodeText.length > 1) {
                            removeTextChangedListener(this)
                            setText(previousCodeText)
                            setSelection(previousCodeText.length)
                            addTextChangedListener(this)
                        } else {
                            previousCodeText = cur
                        }
                    }
                })
            }
        } else null

        val partnerPinInput = if (requiresPartnerPin) {
            styledInput(
                when (lang) {
                    UiLanguage.BANGLA -> "পার্টনার পিন দিন"
                    UiLanguage.BANGLISH -> "Partner PIN dao"
                    UiLanguage.ENGLISH -> "Accountability Partner PIN"
                },
                password = true
            )
        } else null

        val reasonInput = styledInput(
            hintText = when {
                isHardIronclad && lang == UiLanguage.BANGLA -> "আসল জরুরি কারণ লিখুন (কমপক্ষে ৩৫ অক্ষর, ৬ শব্দ)..."
                isHardIronclad && lang == UiLanguage.BANGLISH -> "Asol joruri karon likho (35+ okkhor, 6 shobdo)..."
                isHardIronclad -> "Write genuine urgent reason (min 35 chars, 6+ words)..."
                lang == UiLanguage.BANGLA -> "জরুরি কারণ লিখুন (কমপক্ষে ১০ অক্ষর, ২ শব্দ)..."
                lang == UiLanguage.BANGLISH -> "Joruri karon likho (10+ okkhor, 2 shobdo)..."
                else -> "Enter honest reason (min 10 chars, 2+ words)..."
            },
            lines = 3
        )

        val errorNotice = TextView(this).apply {
            setTextColor(crimsonColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            visibility = View.GONE
            setPadding(0, dp(6), 0, dp(6))
        }

        val readyBtnLabel = when (lang) {
            UiLanguage.BANGLA -> "যাচাই করে ৫ মিনিট আনলক"
            UiLanguage.BANGLISH -> "Verify Kore 5 Min Unlock"
            UiLanguage.ENGLISH -> "Verify & Unlock 5 Min"
        }

        var isBlockedByCapOrCooldown = true
        var lastOverrideReasonText: String? = null
        var isVerifying = false

        val confirmOverrideBtn = Button(this).apply {
            text = "Wait ${waitTotalSec}s..."
            isEnabled = false
            alpha = 0.55f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(crimsonColor)
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }

        confirmOverrideBtn.setOnClickListener {
            if (isVerifying || isBlockedByCapOrCooldown) return@setOnClickListener
            val input = reasonInput.text?.toString()?.trim().orEmpty()
            if (isHardIronclad) {
                val mathOk = mathProblems.indices.all { idx ->
                    mathInputs[idx].text?.toString()?.trim()?.toIntOrNull() == mathProblems[idx].answer
                }
                if (!mathOk) {
                    errorNotice.text = when (lang) {
                        UiLanguage.BANGLA -> "সবগুলো অঙ্কের উত্তর ঠিক দিন।"
                        UiLanguage.BANGLISH -> "Sob math answer thik kore dao."
                        UiLanguage.ENGLISH -> "Please solve all 3 math problems correctly."
                    }
                    errorNotice.visibility = View.VISIBLE
                    return@setOnClickListener
                }
                val typedCode = IroncladChallengeEngine.normalizeCode(codeInput?.text?.toString().orEmpty())
                if (typedCode != securityCode) {
                    errorNotice.text = when (lang) {
                        UiLanguage.BANGLA -> "সিকিউরিটি কোড হুবহু মেলেনি।"
                        UiLanguage.BANGLISH -> "Security code ta hubohu mele ni."
                        UiLanguage.ENGLISH -> "Security code does not match exactly."
                    }
                    errorNotice.visibility = View.VISIBLE
                    return@setOnClickListener
                }
                val strictCheck = IroncladChallengeEngine.validateStrictReason(input, lastOverrideReasonText, lang)
                if (!strictCheck.isValid) {
                    errorNotice.text = strictCheck.errorMessage
                    errorNotice.visibility = View.VISIBLE
                    return@setOnClickListener
                }
                if (requiresPartnerPin) {
                    val pin = partnerPinInput?.text?.toString()?.trim().orEmpty()
                    if (!IroncladChallengeEngine.verifyPartnerPin(pin, settings.partnerPinSalt, settings.partnerPinHash)) {
                        errorNotice.text = when (lang) {
                            UiLanguage.BANGLA -> "পার্টনার পিন ভুল হয়েছে।"
                            UiLanguage.BANGLISH -> "Partner PIN bhul hoyeche."
                            UiLanguage.ENGLISH -> "Incorrect Accountability Partner PIN."
                        }
                        errorNotice.visibility = View.VISIBLE
                        return@setOnClickListener
                    }
                }
            } else if (!BlockedInterstitialActivity.isValidOverrideReason(input)) {
                errorNotice.text = when (lang) {
                    UiLanguage.BANGLA -> "কমপক্ষে ১০ অক্ষর ও ২ শব্দের পরিষ্কার কারণ লিখুন।"
                    UiLanguage.BANGLISH -> "Kompokkhe 10 okkhor o 2 shobder karon likho."
                    UiLanguage.ENGLISH -> "Enter a meaningful reason (min 10 chars, 2+ words)."
                }
                errorNotice.visibility = View.VISIBLE
                return@setOnClickListener
            }

            isVerifying = true
            confirmOverrideBtn.isEnabled = false
            confirmOverrideBtn.text = when (lang) {
                UiLanguage.BANGLA -> "যাচাই হচ্ছে..."
                UiLanguage.BANGLISH -> "Check hocche..."
                UiLanguage.ENGLISH -> "Verifying..."
            }
            errorNotice.visibility = View.GONE

            scope.launch {
                val dao = FocusDatabase.getInstance(this@AppMonitorService).proofAndRewardDao()
                val startOfDay = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                val countToday = dao.countOverridesSince(startOfDay)
                val lastTs = dao.getLastOverrideOnce()?.createdAtMillis ?: 0L
                val stillCooling = System.currentTimeMillis() - lastTs < cooldownMs
                if (countToday >= maxDailyCap || stillCooling) {
                    withContext(Dispatchers.Main) {
                        isVerifying = false
                        isBlockedByCapOrCooldown = true
                        confirmOverrideBtn.text = "Limit / Cooldown Active"
                        errorNotice.text = "Daily override limit or cooldown is active."
                        errorNotice.visibility = View.VISIBLE
                    }
                    return@launch
                }

                if (isHardIronclad && !settings.offlineCoachOnly) {
                    val verdict = aiRepo.evaluateOverrideReason(
                        appLabel = appLabel,
                        reason = input,
                        pendingTasksCount = pendingCount,
                        socialUsedMin = socialUsedMin,
                        limitMin = socialLimitMin,
                        language = settings.coachLanguage
                    ).getOrNull()
                    if (verdict != null && !verdict.approved) {
                        withContext(Dispatchers.Main) {
                            isVerifying = false
                            confirmOverrideBtn.isEnabled = true
                            confirmOverrideBtn.alpha = 1f
                            confirmOverrideBtn.text = readyBtnLabel
                            errorNotice.text = "AI Coach: ${verdict.feedback}"
                            errorNotice.visibility = View.VISIBLE
                        }
                        return@launch
                    }
                }

                dao.insertEmergencyOverride(
                    EmergencyOverrideEntity(
                        targetPackageName = packageName,
                        targetAppLabel = appLabel,
                        reason = input,
                        grantedMinutes = 5
                    )
                )
                grantTemporaryOverride(packageName, 5)
                withContext(Dispatchers.Main) {
                    removeOverlay()
                }
            }
        }

        val backOverrideBtn = Button(this).apply {
            text = when (lang) {
                UiLanguage.BANGLA -> "পেছনে যান"
                UiLanguage.BANGLISH -> "Back Koro"
                UiLanguage.ENGLISH -> "Back"
            }
            setTextColor(textSecondaryColor)
            background = GradientDrawable().apply {
                setColor(canvasColor)
                cornerRadius = dp(12).toFloat()
                setStroke(1, outlineColor)
            }
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener {
                overlayCountdownJob?.cancel()
                errorNotice.visibility = View.GONE
                overridePanel.visibility = View.GONE
                mainPanel.visibility = View.VISIBLE
            }
        }

        // Start quota check & countdown ONLY when user enters the override panel
        overrideButton.setOnClickListener {
            mainPanel.visibility = View.GONE
            overridePanel.visibility = View.VISIBLE
            overlayCountdownJob?.cancel()
            overlayCountdownJob = scope.launch {
                val dao = FocusDatabase.getInstance(this@AppMonitorService).proofAndRewardDao()
                val startOfDay = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                val countToday = dao.countOverridesSince(startOfDay)
                val lastEntry = dao.getLastOverrideOnce()
                lastOverrideReasonText = lastEntry?.reason
                val lastTs = lastEntry?.createdAtMillis ?: 0L
                val remainingToday = (maxDailyCap - countToday).coerceAtLeast(0)
                var waitLeft = waitTotalSec

                while (isActive) {
                    val elapsed = if (lastTs > 0L) System.currentTimeMillis() - lastTs else cooldownMs
                    val cooldownLeftSec = if (elapsed < cooldownMs) ((cooldownMs - elapsed) / 1000L).toInt() + 1 else 0
                    val capHit = remainingToday <= 0
                    val cooling = cooldownLeftSec > 0
                    withContext(Dispatchers.Main) {
                        quotaStatusView.text = when {
                            capHit -> "Daily override cap reached (0/$maxDailyCap left today)."
                            cooling -> "Cooldown active: ~${(cooldownLeftSec + 59) / 60}m left ($remainingToday/$maxDailyCap left today)."
                            else -> "$remainingToday/$maxDailyCap overrides left today • Wait: ${waitLeft}s"
                        }
                        if (!isVerifying) {
                            when {
                                capHit -> {
                                    isBlockedByCapOrCooldown = true
                                    confirmOverrideBtn.isEnabled = false
                                    confirmOverrideBtn.alpha = 0.45f
                                    confirmOverrideBtn.text = "Daily Limit Reached"
                                }
                                cooling -> {
                                    isBlockedByCapOrCooldown = true
                                    confirmOverrideBtn.isEnabled = false
                                    confirmOverrideBtn.alpha = 0.45f
                                    confirmOverrideBtn.text = "Cooldown (${(cooldownLeftSec + 59) / 60}m)"
                                }
                                waitLeft > 0 -> {
                                    isBlockedByCapOrCooldown = false
                                    confirmOverrideBtn.isEnabled = false
                                    confirmOverrideBtn.alpha = 0.55f
                                    confirmOverrideBtn.text = "Wait ${waitLeft}s..."
                                }
                                else -> {
                                    isBlockedByCapOrCooldown = false
                                    confirmOverrideBtn.isEnabled = true
                                    confirmOverrideBtn.alpha = 1f
                                    confirmOverrideBtn.text = readyBtnLabel
                                }
                            }
                        }
                    }
                    if (capHit || (!cooling && waitLeft == 0)) break
                    delay(1_000L)
                    if (!cooling && waitLeft > 0) waitLeft--
                }
            }
        }

        overridePanel.addView(overrideTitle)
        overridePanel.addView(quotaStatusView)
        if (isHardIronclad) {
            mathProblems.forEachIndexed { idx, prob ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(3), 0, dp(3))
                }
                val labelView = TextView(this).apply {
                    text = prob.prompt
                    setTextColor(textPrimaryColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    typeface = Typeface.MONOSPACE
                }
                row.addView(labelView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(mathInputs[idx], LinearLayout.LayoutParams(dp(96), LinearLayout.LayoutParams.WRAP_CONTENT))
                overridePanel.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            }
            val codeBanner = TextView(this).apply {
                text = securityCode
                setTextColor(tealColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(canvasColor)
                    cornerRadius = dp(10).toFloat()
                    setStroke(1, outlineColor)
                }
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            overridePanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(8)) })
            overridePanel.addView(codeBanner, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            overridePanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(6)) })
            codeInput?.let {
                overridePanel.addView(it, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                overridePanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(8)) })
            }
        }
        overridePanel.addView(reasonInput, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        partnerPinInput?.let {
            overridePanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(8)) })
            overridePanel.addView(it, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        overridePanel.addView(errorNotice)
        overridePanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(12)) })
        overridePanel.addView(confirmOverrideBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        overridePanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(10)) })
        overridePanel.addView(backOverrideBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        container.addView(mainPanel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        container.addView(overridePanel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        scrollView.addView(container, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        rootFrame.addView(scrollView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        runCatching {
            windowManager?.addView(rootFrame, params)
            overlayView = rootFrame
        }.onFailure {
            Log.e(TAG, "Failed to attach overlay window", it)
        }
    }

    private fun navigateToHomeScreen() {
        removeOverlay()
        lastObservedForegroundPkg = null
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { startActivity(homeIntent) }
    }

    private fun removeOverlay() {
        overlayCountdownJob?.cancel()
        overlayCountdownJob = null
        val current = overlayView ?: return
        runCatching { windowManager?.removeViewImmediate(current) }
        overlayView = null
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.channel_monitor_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.channel_monitor_desc)
                }
            )
        }
    }

    private fun buildMonitorNotification(title: String, body: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_focus_master)
            .setColor(0xFF10B19F.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .build()
    }

    private fun updateNotification(title: String, body: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildMonitorNotification(title, body))
    }

    private fun stopMonitoringAndSelf() {
        monitorJob?.cancel()
        cacheJob?.cancel()
        removeOverlay()
        _isRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        WorkManager.getInstance(this).enqueue(
            OneTimeWorkRequestBuilder<DisciplineWatchdogWorker>()
                .setInitialDelay(15, TimeUnit.SECONDS)
                .build()
        )
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        cacheJob?.cancel()
        removeOverlay()
        _isRunning.value = false
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AppMonitorService"
        const val CHANNEL_ID = "focus_commander_monitor"
        const val NOTIFICATION_ID = 4001
        const val ACTION_STOP = "com.example.blocker.STOP_MONITOR"
        const val EXTRA_RETURN_TO_TASKS = "extra_return_to_tasks"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val overrideGraceUntil = ConcurrentHashMap<String, Long>()

        fun grantTemporaryOverride(packageName: String, durationMinutes: Int = 5) {
            overrideGraceUntil[packageName] = System.currentTimeMillis() + durationMinutes * 60_000L
        }

        fun isOverrideGraceActive(packageName: String): Boolean {
            val until = overrideGraceUntil[packageName] ?: return false
            if (System.currentTimeMillis() > until) {
                overrideGraceUntil.remove(packageName)
                return false
            }
            return true
        }

        fun start(context: Context): Result<Unit> = runCatching {
            val intent = Intent(context, AppMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(Intent(context, AppMonitorService::class.java).apply { action = ACTION_STOP })
            }
        }

        fun ensureWatchdogScheduled(context: Context) {
            val request = PeriodicWorkRequestBuilder<DisciplineWatchdogWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "discipline_watchdog",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
