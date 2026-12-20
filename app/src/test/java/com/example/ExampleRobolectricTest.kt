package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.blocker.BlockedInterstitialActivity
import com.example.blocker.EnforcementHealthEvaluator
import com.example.blocker.IroncladChallengeEngine
import com.example.blocker.PermissionSnapshot
import com.example.blocker.UsageStatsHelper
import com.example.coach.HeadmasterTtsManager
import com.example.coach.OfflineHeadmasterBank
import com.example.focus.FocusAmbientSoundPlayer
import com.example.data.local.CoachMessageEntity
import com.example.data.local.EmergencyOverrideEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.FocusSessionEntity
import com.example.data.local.ProofRecordEntity
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserSettings
import com.example.data.local.UserSettingsStore
import com.example.sync.BackupJsonCodec
import com.example.domain.DateKeys
import com.example.domain.EntertainmentUnlockState
import com.example.domain.FocusScoreEngine
import com.example.domain.RewardIntegrityEngine
import com.example.domain.TaskCompletionCheck
import com.example.reminders.RoutineAlarmScheduler
import com.example.model.AppThemeStyle
import com.example.model.BlockingLevel
import com.example.model.CoachLanguage
import com.example.model.DisciplineMode
import com.example.model.EnforcementHealthState
import com.example.model.ProofSystemMode
import com.example.model.ProofType
import com.example.model.TaskStatus
import com.example.model.UiLanguage
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.paletteFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: FocusDatabase
    private lateinit var rewardEngine: RewardIntegrityEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, FocusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        rewardEngine = RewardIntegrityEngine(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches Focus Master`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Focus Master", appName)
    }

    @Test
    fun `default user settings use STRICT mode and Bengali coach`() = runTest {
        val store = UserSettingsStore(context)
        val defaults = store.settingsFlow.first()
        assertEquals(DisciplineMode.STRICT, defaults.disciplineMode)
        assertEquals(CoachLanguage.BENGALI, defaults.coachLanguage)
        assertEquals(CoachLanguage.BENGALI, defaults.ttsLanguage)
        assertEquals(BlockingLevel.MAXIMUM_SUPPORTED, defaults.blockingLevel)
        assertEquals(ProofSystemMode.MIXED, defaults.proofSystemMode)
    }

    @Test
    fun `mandatory task cannot complete without proof and completes after proof`() = runTest {
        val task = TaskEntity(
            title = "Ship Website Landing Page",
            deadlineMillis = System.currentTimeMillis() + 3_600_000L,
            isMandatory = true,
            requireScreenshotProof = true,
            requireWrittenReport = true,
            requireManualConfirm = true
        )
        val taskId = db.taskDao().insertTask(task)
        val savedTask = db.taskDao().getTaskById(taskId)!!

        val beforeCheck = rewardEngine.validateTaskCompletion(savedTask)
        assertTrue(beforeCheck is TaskCompletionCheck.MissingRequirements)

        val proof = ProofRecordEntity(
            taskId = taskId,
            taskTitle = savedTask.title,
            proofTypesSubmitted = "${ProofType.SCREENSHOT.name},${ProofType.WRITTEN_REPORT.name},${ProofType.MANUAL_CONFIRMATION.name}",
            writtenReport = "Deployed responsive landing page and verified links.",
            mediaUriString = "content://media/picker/screenshot_1.png",
            manualConfirmed = true
        )
        val submitResult = rewardEngine.submitProofAndAttemptCompletion(proof, savedTask)
        assertTrue(submitResult.getOrDefault(false))

        val completedTask = db.taskDao().getTaskById(taskId)!!
        assertEquals(TaskStatus.COMPLETED.name, completedTask.status)
    }

    @Test
    fun `focus session reward cannot be credited twice`() = runTest {
        val sessionId = db.focusSessionDao().insertSession(
            FocusSessionEntity(
                taskTitle = "Kotlin Architecture Study",
                plannedMinutes = 60,
                actualFocusedSeconds = 3600L,
                completed = true,
                interrupted = false,
                rewardGranted = false
            )
        )
        val settings = UserSettings(focusMinutesPerRewardBlock = 60, rewardMinutesPerBlock = 10, maxDailyEntertainmentMinutes = 45)
        val firstCredit = rewardEngine.creditFocusSessionReward(sessionId, settings)
        val secondCredit = rewardEngine.creditFocusSessionReward(sessionId, settings)

        assertEquals(10, firstCredit.getOrNull())
        assertEquals(0, secondCredit.getOrNull())
    }

    @Test
    fun `entertainment remains locked when mandatory task incomplete`() {
        val incompleteMandatory = TaskEntity(
            id = 1L,
            title = "Mandatory Office Report",
            deadlineMillis = System.currentTimeMillis() + 3_600_000L,
            isMandatory = true,
            status = TaskStatus.PENDING.name
        )
        val state = rewardEngine.evaluateEntertainmentUnlock(
            tasks = listOf(incompleteMandatory),
            netMinutesToday = 20,
            settings = UserSettings(permittedEntertainmentStartHour = 19, permittedEntertainmentEndHour = 22),
            currentHour = 20
        )
        assertTrue(state is EntertainmentUnlockState.Locked)
    }

    @Test
    fun `enforcement health reports 3 distinct states honestly`() {
        val disabled = EnforcementHealthEvaluator.evaluate(
            PermissionSnapshot(
                hasUsageAccess = false,
                hasOverlayPermission = false,
                hasNotificationPermission = true,
                isBatteryOptimizationExempt = true,
                isMonitorServiceRunning = false,
                isDeviceOwner = false,
                manufacturer = "Google",
                isAggressiveOem = false,
                oemGuidance = ""
            ),
            protectionExpected = true
        )
        assertEquals(EnforcementHealthState.PROTECTION_DISABLED, disabled.state)

        val degraded = EnforcementHealthEvaluator.evaluate(
            PermissionSnapshot(
                hasUsageAccess = true,
                hasOverlayPermission = true,
                hasNotificationPermission = true,
                isBatteryOptimizationExempt = false,
                isMonitorServiceRunning = true,
                isDeviceOwner = false,
                manufacturer = "Xiaomi",
                isAggressiveOem = true,
                oemGuidance = "Enable Autostart"
            ),
            protectionExpected = true
        )
        assertEquals(EnforcementHealthState.PROTECTION_DEGRADED, degraded.state)

        val active = EnforcementHealthEvaluator.evaluate(
            PermissionSnapshot(
                hasUsageAccess = true,
                hasOverlayPermission = true,
                hasNotificationPermission = true,
                isBatteryOptimizationExempt = true,
                isMonitorServiceRunning = true,
                isDeviceOwner = false,
                manufacturer = "Google",
                isAggressiveOem = false,
                oemGuidance = ""
            ),
            protectionExpected = true
        )
        assertEquals(EnforcementHealthState.PROTECTION_ACTIVE, active.state)
    }

    @Test
    fun `focus score penalizes emergency overrides and excessive social usage`() {
        val breakdown = FocusScoreEngine.compute(
            tasks = listOf(
                TaskEntity(title = "Task 1", deadlineMillis = 1L, status = TaskStatus.COMPLETED.name, isMandatory = true)
            ),
            todayFocusMinutes = 180,
            dailyFocusGoalMinutes = 180,
            socialMediaMinutes = 45,
            todayOverridesCount = 2,
            hasTodayDailyLog = true
        )
        assertEquals(45, breakdown.taskCompletionPoints)
        assertEquals(35, breakdown.focusTimePoints)
        assertTrue(breakdown.overridePenalty > 0)
        assertTrue(breakdown.socialPenalty > 0)
        assertFalse(breakdown.totalScore == 100)
    }

    @Test
    fun `MainActivity launches cleanly without runtime crash`() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertFalse(activity.isFinishing)
        controller.pause().stop().destroy()
    }

    @Test
    fun `WhatsApp is protected as essential communication and 0-task warning is clear`() {
        assertTrue(UsageStatsHelper.isEssentialCommunicationPackage("com.whatsapp"))
        assertTrue(UsageStatsHelper.isEssentialCommunicationPackage("com.whatsapp.w4b"))
        assertFalse(UsageStatsHelper.isEssentialCommunicationPackage("com.facebook.katana"))

        val warningNoTasks = OfflineHeadmasterBank.blockingWarning(
            appLabel = "Facebook",
            language = CoachLanguage.BENGALI,
            pendingCount = 0,
            totalTaskCount = 0
        )
        assertFalse(warningNoTasks.contains("0 টি কাজ"))
    }

    @Test
    fun `completing all tasks grants completion bonus and unlocks entertainment`() = runTest {
        val task = TaskEntity(
            title = "Daily Work",
            deadlineMillis = System.currentTimeMillis() + 3_600_000L,
            status = TaskStatus.COMPLETED.name,
            isMandatory = false
        )
        db.taskDao().insertTask(task)
        val settings = UserSettings(mandatoryTasksBonusMinutes = 15, enforceEntertainmentTimeWindow = false)
        val bonus = rewardEngine.evaluateAndGrantMandatoryDailyBonus(settings)
        assertEquals(15, bonus)

        val unlock = rewardEngine.evaluateEntertainmentUnlock(
            tasks = listOf(task),
            netMinutesToday = bonus,
            settings = settings,
            currentHour = 14
        )
        assertTrue(unlock is EntertainmentUnlockState.Unlocked)
    }

    @Test
    fun `bank and financial apps are excluded and ChatGPT or Gmail are recognized as work tools`() {
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("com.bKash.customerapp"))
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("com.konasl.nagad"))
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("com.dbbl.nexus.pay"))
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("com.bracbank.astha"))
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("com.paypal.android.p2pmobile"))
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("bd.com.ucb.mobile", "UCB Unet"))
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("com.custom.bdapp", "UCB Mobile Banking"))
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("bd.com.cbl.citytouch", "City Bank"))
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("com.custom.finance", "Dutch-Bangla Bank"))
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("com.custom.app", "Dach Bangla"))
        assertTrue(UsageStatsHelper.isBankOrFinancialPackage("com.ebl.skybanking", "EBL Skybanking"))
        assertFalse(UsageStatsHelper.isBankOrFinancialPackage("com.facebook.katana", "Facebook"))
        assertFalse(UsageStatsHelper.isBankOrFinancialPackage("com.zhiliaoapp.musically", "TikTok"))

        assertTrue(UsageStatsHelper.isProductiveWorkToolPackage("com.openai.chatgpt"))
        assertTrue(UsageStatsHelper.isProductiveWorkToolPackage("com.google.android.gm"))
        assertFalse(UsageStatsHelper.isProductiveWorkToolPackage("com.zhiliaoapp.musically"))

        // Verify default watchlist does NOT auto-block apps before user selects them
        assertTrue(FocusDatabase.defaultWatchlistApps().none { it.isBlocked })
    }

    @Test
    fun `routine alarm callout, daily motivation, and nextTriggerMillis behave accurately`() {
        val callout = OfflineHeadmasterBank.routineAlarmCallout(
            title = "Office Work",
            description = "Start deep project sprint",
            hour = 9,
            minute = 30,
            language = CoachLanguage.BENGALI
        )
        assertTrue(callout.contains("সকাল 9 টা 30 মিনিট"))
        assertTrue(callout.contains("Office Work"))

        val (bnQuote, enQuote) = OfflineHeadmasterBank.dailyMotivationPair(3)
        assertTrue(bnQuote.isNotBlank())
        assertTrue(enQuote.isNotBlank())

        val morningSpeech = OfflineHeadmasterBank.buildMorningGreetingSpeech(
            language = CoachLanguage.BENGALI,
            pendingTasks = 2,
            streakDays = 5,
            dayIndex = 1,
            hour = 8
        )
        assertTrue(morningSpeech.contains("শুভ সকাল"))

        val now = 1_700_000_000_000L
        val next = RoutineAlarmScheduler.nextTriggerMillis(hour = 9, minute = 15, nowMillis = now)
        assertTrue(next > now)
    }

    @Test
    fun `schedule block persists alarmEnabled and completedDateKey in Room v2`() = runTest {
        val today = DateKeys.today()
        val id = db.dailyLogAndScheduleDao().insertScheduleBlock(
            ScheduleBlockEntity(
                startHour = 9,
                startMinute = 0,
                endHour = 11,
                endMinute = 0,
                title = "Morning Deep Work",
                description = "No phone",
                blockType = "DEEP_WORK",
                alarmEnabled = true,
                completedDateKey = today
            )
        )
        val loaded = db.dailyLogAndScheduleDao().getScheduleBlocksOnce().first { it.id == id }
        assertTrue(loaded.alarmEnabled)
        assertEquals(today, loaded.completedDateKey)
    }

    @Test
    fun `stringsFor provides distinct English Bangla and Banglish labels`() {
        val en = stringsFor(UiLanguage.ENGLISH)
        val bn = stringsFor(UiLanguage.BANGLA)
        val banglish = stringsFor(UiLanguage.BANGLISH)

        assertEquals("Home", en.navHome)
        assertEquals("হোম", bn.navHome)
        assertEquals("Home", banglish.navHome)

        assertFalse(en.startFocus == bn.startFocus)
        assertFalse(en.startFocus == banglish.startFocus)
        assertFalse(bn.startFocus == banglish.startFocus)
        assertTrue(bn.myTasksTitle.isNotBlank())
        assertTrue(banglish.proofSubmitBtn.isNotBlank())
    }

    @Test
    fun `paletteFor provides 7 distinct themes starting with dark Midnight Commander`() {
        val midnight = paletteFor(AppThemeStyle.MIDNIGHT_COMMANDER)
        val ocean = paletteFor(AppThemeStyle.OCEAN_SLATE)
        val forest = paletteFor(AppThemeStyle.FOREST_NIGHT)
        val amoled = paletteFor(AppThemeStyle.AMOLED_NOIR)
        val daylight = paletteFor(AppThemeStyle.NATURAL_DAYLIGHT)
        val sunrise = paletteFor(AppThemeStyle.WARM_SUNRISE)
        val lavender = paletteFor(AppThemeStyle.LAVENDER_BLOOM)

        assertTrue(midnight.isDark)
        assertTrue(ocean.isDark)
        assertTrue(forest.isDark)
        assertTrue(amoled.isDark)
        assertFalse(daylight.isDark)
        assertFalse(sunrise.isDark)
        assertFalse(lavender.isDark)

        val canvases = setOf(midnight.canvas, ocean.canvas, forest.canvas, amoled.canvas, daylight.canvas, sunrise.canvas, lavender.canvas)
        assertEquals(7, canvases.size)
    }

    @Test
    fun `task requiring screenshot and focus session completes when matching session and proof file exist`() = runTest {
        val now = System.currentTimeMillis()
        val task = TaskEntity(
            title = "Write Monthly Report",
            deadlineMillis = now + 3_600_000L,
            isMandatory = true,
            requireScreenshotProof = true,
            requirePhotoProof = false,
            requireWrittenReport = true,
            requireFocusSession = true,
            requireManualConfirm = true,
            createdAtMillis = now
        )
        val taskId = db.taskDao().insertTask(task)
        val savedTask = db.taskDao().getTaskById(taskId)!!

        // Completed focus session matching by taskTitle even if taskId was null
        db.focusSessionDao().insertSession(
            FocusSessionEntity(
                taskId = null,
                taskTitle = "write monthly report",
                plannedMinutes = 25,
                actualFocusedSeconds = 1500L,
                startedAtMillis = now + 1000L,
                endedAtMillis = now + 1_501_000L,
                completed = true,
                interrupted = false,
                rewardGranted = false
            )
        )

        val proof = ProofRecordEntity(
            taskId = taskId,
            taskTitle = savedTask.title,
            proofTypesSubmitted = "${ProofType.SCREENSHOT.name},${ProofType.WRITTEN_REPORT.name},${ProofType.MANUAL_CONFIRMATION.name}",
            writtenReport = "Completed and reviewed all sections of the report.",
            mediaUriString = "file:///data/user/0/com.example/files/proofs/proof_1.jpg",
            manualConfirmed = true
        )
        val result = rewardEngine.submitProofAndAttemptCompletion(proof, savedTask)
        assertTrue(result.getOrDefault(false))

        val reloaded = db.taskDao().getTaskById(taskId)!!
        assertEquals(TaskStatus.COMPLETED.name, reloaded.status)
    }

    @Test
    fun `bangla help is fully bangla, banglish blends english keywords with bangla, and tts sanitizes naturally`() {
        val bn = stringsFor(UiLanguage.BANGLA)
        val banglish = stringsFor(UiLanguage.BANGLISH)

        assertTrue(bn.helpGuideSteps.size == 5)
        assertTrue(bn.helpGuideSteps.all { step -> step.body.any { it in '\u0980'..'\u09FF' } })
        assertTrue(bn.proofFocusSessionExplain.any { it in '\u0980'..'\u09FF' })

        // Banglish mixes English main keywords with Bangla helping words
        assertTrue(banglish.startFocus.contains("Focus") && banglish.startFocus.any { it in '\u0980'..'\u09FF' })
        assertTrue(banglish.proofDialogTitle.contains("Proof") && banglish.proofDialogTitle.any { it in '\u0980'..'\u09FF' })
        assertTrue(banglish.helpGuideSteps.all { step ->
            step.body.any { it in '\u0980'..'\u09FF' } &&
                step.body.any { it in 'A'..'Z' || it in 'a'..'z' }
        })

        // TTS speech sanitization expands shorthand & removes symbols
        val bnSpeech = HeadmasterTtsManager.sanitizeForNaturalSpeech("• আজ 25m ফোকাস — স্কোর 85/100", preferBengali = true)
        assertFalse(bnSpeech.contains("•"))
        assertFalse(bnSpeech.contains("—"))
        assertTrue(bnSpeech.contains("25 মিনিট"))
        assertTrue(bnSpeech.contains("100 এর মধ্যে 85"))

        val enSpeech = HeadmasterTtsManager.sanitizeForNaturalSpeech("• Focus 30m — Score 90/100", preferBengali = false)
        assertTrue(enSpeech.contains("30 minutes"))
        assertTrue(enSpeech.contains("90 out of 100"))

        FocusAmbientSoundPlayer.stop()
        assertFalse(FocusAmbientSoundPlayer.isPlaying.value)
    }

    @Test
    fun `coach messages persist in order and clear in Room v4`() = runTest {
        val t0 = System.currentTimeMillis()
        db.coachMessageDao().insertMessage(
            CoachMessageEntity(isUser = true, text = "Add 2 styles nest pattern", createdAtMillis = t0)
        )
        db.coachMessageDao().insertMessage(
            CoachMessageEntity(isUser = false, text = "Added task with 2 subtasks.", actionsJson = "[]", createdAtMillis = t0 + 10)
        )
        val loaded = db.coachMessageDao().observeAllMessages().first()
        assertEquals(2, loaded.size)
        assertTrue(loaded[0].isUser)
        assertEquals("Added task with 2 subtasks.", loaded[1].text)

        val recent = db.coachMessageDao().getRecentMessagesOnce(1)
        assertEquals(1, recent.size)
        assertEquals("Added task with 2 subtasks.", recent[0].text)

        db.coachMessageDao().clearAllMessages()
        assertTrue(db.coachMessageDao().observeAllMessages().first().isEmpty())
    }

    @Test
    fun `emergency override count, latest query, and reason validator work accurately`() = runTest {
        assertFalse(BlockedInterstitialActivity.isValidOverrideReason("short"))
        assertFalse(BlockedInterstitialActivity.isValidOverrideReason("aaaaaaaaaaaa"))
        assertFalse(BlockedInterstitialActivity.isValidOverrideReason("onewordonlyhere"))
        assertTrue(BlockedInterstitialActivity.isValidOverrideReason("Reply to urgent client message"))

        val now = System.currentTimeMillis()
        db.proofAndRewardDao().insertEmergencyOverride(
            EmergencyOverrideEntity(
                targetPackageName = "com.facebook.katana",
                targetAppLabel = "Facebook",
                reason = "Old override from yesterday",
                createdAtMillis = now - 25 * 3_600_000L
            )
        )
        db.proofAndRewardDao().insertEmergencyOverride(
            EmergencyOverrideEntity(
                targetPackageName = "com.facebook.katana",
                targetAppLabel = "Facebook",
                reason = "Checking urgent client order",
                createdAtMillis = now - 60_000L
            )
        )
        val countToday = db.proofAndRewardDao().countOverridesSince(now - 3_600_000L)
        assertEquals(1, countToday)
        val latest = db.proofAndRewardDao().getLastOverrideOnce()
        assertEquals("Checking urgent client order", latest?.reason)
    }

    @Test
    fun `backup JSON export and import round-trips tasks and subtasks without duplicating or deleting`() = runTest {
        val now = System.currentTimeMillis()
        val taskId = db.taskDao().insertTask(
            TaskEntity(
                title = "2 Style Nest Pattern",
                description = "Office grading batch",
                deadlineMillis = now + 7_200_000L,
                estimatedMinutes = 120,
                createdAtMillis = now
            )
        )
        db.taskDao().insertSubtasks(
            listOf(
                SubtaskEntity(taskId = taskId, title = "Style A", isDone = false, sortOrder = 0),
                SubtaskEntity(taskId = taskId, title = "Style B", isDone = true, sortOrder = 1)
            )
        )

        val json = BackupJsonCodec.exportToJson(db, UserSettings())
        assertTrue(json.contains("2 Style Nest Pattern"))
        assertTrue(json.contains("Style A"))

        // Re-importing over the same DB must NOT cascade-delete existing subtasks or duplicate tasks
        val secondImport = BackupJsonCodec.importFromJson(json, db)
        assertTrue(secondImport.isSuccess)
        val tasksAfter = db.taskDao().getAllTasksOnce()
        val subsAfter = db.taskDao().getSubtasksForTaskOnce(taskId)
        assertEquals(1, tasksAfter.size)
        assertEquals(2, subsAfter.size)
        assertEquals(120, tasksAfter[0].estimatedMinutes)

        // Importing into a fresh DB restores both task and subtasks cleanly
        val freshDb = Room.inMemoryDatabaseBuilder(context, FocusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val restored = BackupJsonCodec.importFromJson(json, freshDb)
            assertTrue(restored.isSuccess)
            val restoredTasks = freshDb.taskDao().getAllTasksOnce()
            val restoredSubs = freshDb.taskDao().getAllSubtasksOnce()
            assertEquals(1, restoredTasks.size)
            assertEquals("2 Style Nest Pattern", restoredTasks[0].title)
            assertEquals(2, restoredSubs.size)
        } finally {
            freshDb.close()
        }
    }

    @Test
    fun `ironclad challenge engine validates reasons, math, security code, partner pin, and downgrades`() {
        // Mode ordering & downgrade check
        assertTrue(IroncladChallengeEngine.isDowngrade(DisciplineMode.IRONCLAD, DisciplineMode.DEEP_FOCUS))
        assertTrue(IroncladChallengeEngine.isDowngrade(DisciplineMode.IRONCLAD, DisciplineMode.NORMAL))
        assertTrue(IroncladChallengeEngine.isDowngrade(DisciplineMode.DEEP_FOCUS, DisciplineMode.STRICT))
        assertFalse(IroncladChallengeEngine.isDowngrade(DisciplineMode.STRICT, DisciplineMode.IRONCLAD))
        assertFalse(IroncladChallengeEngine.isDowngrade(DisciplineMode.IRONCLAD, DisciplineMode.IRONCLAD))

        // Math problems & security code
        val problems = IroncladChallengeEngine.generateMathProblems(3)
        assertEquals(3, problems.size)
        assertTrue(problems.all { it.prompt.isNotBlank() && it.answer > 0 })

        val code = IroncladChallengeEngine.generateSecurityCode()
        assertEquals(14, code.length)
        assertTrue(Regex("^[A-Z2-9]{4}-[A-Z2-9]{4}-[A-Z2-9]{4}$").matches(code))
        assertEquals(code, IroncladChallengeEngine.normalizeCode(code.lowercase()))

        // Strict reason rejections
        assertFalse(IroncladChallengeEngine.validateStrictReason("too short").isValid)
        assertFalse(IroncladChallengeEngine.validateStrictReason("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa").isValid)
        assertFalse(IroncladChallengeEngine.validateStrictReason("need to check asdf qwer zxcv message right now please").isValid)
        assertFalse(IroncladChallengeEngine.validateStrictReason("bcdfghjklmnp qrstvwxyz bcdfghjklmnp qrstvwxyz bcdfgh").isValid)
        assertFalse(IroncladChallengeEngine.validateStrictReason("work work work work work work work work work").isValid)
        assertFalse(IroncladChallengeEngine.validateStrictReason("ami emni ektu dekhbo karon amar boro lagche ajke").isValid)
        assertFalse(IroncladChallengeEngine.validateStrictReason("আমি শুধু একটু দেখবো কোনো কারণ নেই আমার খুব ভালো লাগছে না").isValid)
        assertFalse(IroncladChallengeEngine.validateStrictReason("I am just checking reels for fun right now please open").isValid)

        // Strict reason acceptance
        val validEn = "Need to download urgent updated buyer pattern spec sent by Rahim sir."
        assertTrue(IroncladChallengeEngine.validateStrictReason(validEn, lang = UiLanguage.ENGLISH).isValid)

        val validBn = "অফিসের বস জরুরি মিটিংয়ের ফাইল পাঠিয়েছেন তাই এখনই ডাউনলোড করে রিপ্লাই দিতে হবে।"
        assertTrue(IroncladChallengeEngine.validateStrictReason(validBn, lang = UiLanguage.BANGLA).isValid)

        val validBanglishResult = "amamr facebbok a ektu dukte hobe amamr ek frien ammaake facebook ta tag korche reasult sheet amake dekhte hobe . amar friend busy ase tai facebook thake dekhe nite bolche."
        assertTrue(IroncladChallengeEngine.validateStrictReason(validBanglishResult, lang = UiLanguage.BANGLISH).isValid)

        val validLongWithSingleFiller = "Amar friend exam result sheet tag koreche ajke form fillup er jonno khub dorkar."
        assertTrue(IroncladChallengeEngine.validateStrictReason(validLongWithSingleFiller, lang = UiLanguage.BANGLISH).isValid)

        // Short or stacked vague filler stays rejected
        assertFalse(IroncladChallengeEngine.validateStrictReason("khub dorkar facebook akhon amar jonno please").isValid)
        assertFalse(IroncladChallengeEngine.validateStrictReason("please khule dao amar facebook khub dorkar ektu dekhbo shudhu ek minute jonno").isValid)

        // Duplicate previous reason rejection
        assertFalse(IroncladChallengeEngine.validateStrictReason(validEn, previousReason = validEn).isValid)

        // Partner PIN salted PBKDF2 hash & verify
        val (salt, hash) = IroncladChallengeEngine.hashPartnerPin("482910")
        assertTrue(salt.isNotBlank())
        assertTrue(hash.isNotBlank())
        assertTrue(IroncladChallengeEngine.verifyPartnerPin("482910", salt, hash))
        assertFalse(IroncladChallengeEngine.verifyPartnerPin("000000", salt, hash))
        assertFalse(IroncladChallengeEngine.verifyPartnerPin("", salt, hash))

        // AMOLED_NOIR near-black canvas
        assertEquals(0xFF06080DL, (paletteFor(AppThemeStyle.AMOLED_NOIR).canvas.value shr 32).toLong())
    }
}
