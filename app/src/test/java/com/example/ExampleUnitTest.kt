package com.example

import com.example.data.local.FocusDatabase
import com.example.data.local.ScheduleBlockEntity
import com.example.domain.ScheduleFallbackAdvisor
import com.example.model.AppThemeStyle
import com.example.model.UiLanguage
import com.example.reminders.RoutineAlarmScheduler
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.formatTime12h
import com.example.ui.screens.localizedRoutineDescription
import com.example.ui.screens.localizedRoutineTitle
import com.example.ui.theme.paletteFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun formatTime12h_formatsMorningNoonAndNightAccurately() {
        assertEquals("12:05 AM", formatTime12h(0, 5))
        assertEquals("7:00 AM", formatTime12h(7, 0))
        assertEquals("12:00 PM", formatTime12h(12, 0))
        assertEquals("1:30 PM", formatTime12h(13, 30))
        assertEquals("11:15 PM", formatTime12h(23, 15))
    }

    @Test
    fun defaultScheduleBlocks_localizeIntoBanglaAndBanglish() {
        val blocks = FocusDatabase.defaultScheduleBlocks()
        assertEquals(6, blocks.size)
        val first = blocks.first()
        val bnTitle = localizedRoutineTitle(first, UiLanguage.BANGLA)
        val banglishTitle = localizedRoutineTitle(first, UiLanguage.BANGLISH)
        val bnDesc = localizedRoutineDescription(first, UiLanguage.BANGLA)
        assertTrue(bnTitle.any { it in '\u0980'..'\u09FF' })
        assertTrue(banglishTitle.any { it in '\u0980'..'\u09FF' } && banglishTitle.any { it in 'A'..'Z' || it in 'a'..'z' })
        assertTrue(bnDesc.any { it in '\u0980'..'\u09FF' })
        assertFalse(bnTitle == first.title)
    }

    @Test
    fun redesignStrings_presentInAllThreeLanguages() {
        UiLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertTrue(s.nowHappeningLabel.isNotBlank())
            assertTrue(s.taskMoreOptionsLabel.isNotBlank())
            assertTrue(s.settingsAdvancedAiLabel.isNotBlank())
            assertTrue(s.coachQuickFocusBtn.isNotBlank())
            assertTrue(s.rewardsRulesTitle.isNotBlank())
            assertTrue(s.coachOnlineLabel.isNotBlank())
            assertTrue(s.coachStopVoiceLabel.isNotBlank())
            assertTrue(s.coachRestorePromptsLabel.isNotBlank())
            assertTrue(s.coachAutoSpeakSetting.isNotBlank())
            assertTrue(s.routineEverydayLabel.isNotBlank())
            assertTrue(s.routineWeeklyDaysLabel.isNotBlank())
            assertTrue(s.routineSpecificDateLabel.isNotBlank())
            assertTrue(s.routineAlarmSwitchLabel.isNotBlank())
            assertTrue(s.routineVoiceSwitchLabel.isNotBlank())
            assertTrue(s.dailyLogSavedBadge.isNotBlank())
            assertTrue(s.taskQuickDoneBtn.isNotBlank())
        }
        assertEquals("Shield", stringsFor(UiLanguage.ENGLISH).navBlocker)
        assertEquals("শিল্ড", stringsFor(UiLanguage.BANGLA).navBlocker)
    }

    @Test
    fun allSevenThemes_haveDistinctPalettes() {
        assertEquals(7, AppThemeStyle.entries.size)
        val palettes = AppThemeStyle.entries.map { paletteFor(it) }
        val canvases = palettes.map { it.canvas }.toSet()
        assertEquals(7, canvases.size)
        assertTrue(paletteFor(AppThemeStyle.AMOLED_NOIR).isDark)
        assertFalse(paletteFor(AppThemeStyle.NATURAL_DAYLIGHT).isDark)
        assertFalse(paletteFor(AppThemeStyle.WARM_SUNRISE).isDark)
        assertFalse(paletteFor(AppThemeStyle.LAVENDER_BLOOM).isDark)
    }

    @Test
    fun routineDateAndWeekdayFiltering_conflictsAndAlarmsWorkAccurately() {
        val sundayBit = ScheduleFallbackAdvisor.dayBitForCalendarDay(Calendar.SUNDAY)
        val mondayBit = ScheduleFallbackAdvisor.dayBitForCalendarDay(Calendar.MONDAY)

        val sundayBlock = ScheduleBlockEntity(
            id = 10L,
            startHour = 9,
            startMinute = 0,
            endHour = 10,
            endMinute = 0,
            title = "Sunday Sprint",
            description = "Weekly review",
            blockType = "WORK",
            daysOfWeekMask = sundayBit
        )
        // 2026-12-13 is a Sunday, 2026-12-14 is a Monday
        assertTrue(ScheduleFallbackAdvisor.isBlockScheduledForDate(sundayBlock, "2026-12-13"))
        assertFalse(ScheduleFallbackAdvisor.isBlockScheduledForDate(sundayBlock, "2026-12-14"))

        // Monday block at same hour should NOT conflict with Sunday block
        val noConflict = ScheduleFallbackAdvisor.hasScheduleConflict(
            existingBlocks = listOf(sundayBlock),
            startMinutesOfDay = 9 * 60,
            endMinutesOfDay = 10 * 60,
            specificDateKey = "",
            daysOfWeekMask = mondayBit
        )
        assertNull(noConflict)

        // Same day overlap DOES conflict
        val hasConflict = ScheduleFallbackAdvisor.hasScheduleConflict(
            existingBlocks = listOf(sundayBlock),
            startMinutesOfDay = 9 * 60 + 30,
            endMinutesOfDay = 10 * 60 + 30,
            specificDateKey = "2026-12-13",
            daysOfWeekMask = 127
        )
        assertNotNull(hasConflict)

        // Specific date trigger returns future timestamp and null once passed
        val futureDatedBlock = sundayBlock.copy(specificDateKey = "2030-01-15", startHour = 10, startMinute = 0)
        assertNotNull(RoutineAlarmScheduler.nextTriggerMillisForBlock(futureDatedBlock, nowMillis = 1_700_000_000_000L))
        val pastDatedBlock = sundayBlock.copy(specificDateKey = "2020-01-15", startHour = 10, startMinute = 0)
        assertNull(RoutineAlarmScheduler.nextTriggerMillisForBlock(pastDatedBlock, nowMillis = 1_700_000_000_000L))
    }

    @Test
    fun aiRepositoryModelSanitizationAndErrorFormatting_workCorrectly() {
        assertEquals(4, com.example.ai.VerifiedGeminiModels.supported.size)
        assertEquals(3, com.example.ai.VerifiedGeminiModels.freeSupported.size)
        assertEquals("gemini-4-hydrogen", com.example.ai.VerifiedGeminiModels.sanitizeModelId("gemini-2.0-flash"))
        assertEquals("gemini-3.5-flash-lite", com.example.ai.VerifiedGeminiModels.sanitizeModelId("gemini-3.5-flash-lite"))
        assertEquals("gemini-3.8-flash", com.example.ai.VerifiedGeminiModels.sanitizeModelId("gemini-3.8-flash"))
        assertEquals("gemini-4-argon", com.example.ai.VerifiedGeminiModels.sanitizeModelId("gemini-4-argon"))
        assertEquals(
            com.google.firebase.ai.type.ThinkingLevel.LOW,
            com.example.ai.VerifiedGeminiModels.thinkingLevelFor("gemini-4-hydrogen")
        )
        assertEquals(
            com.google.firebase.ai.type.ThinkingLevel.MINIMAL,
            com.example.ai.VerifiedGeminiModels.thinkingLevelFor("gemini-3.5-flash-lite")
        )
        assertEquals(
            com.google.firebase.ai.type.ThinkingLevel.LOW,
            com.example.ai.VerifiedGeminiModels.thinkingLevelFor("gemini-3.8-flash")
        )
        assertEquals(
            com.google.firebase.ai.type.ThinkingLevel.LOW,
            com.example.ai.VerifiedGeminiModels.thinkingLevelFor("gemini-4-argon")
        )
        val defaultChain = com.example.ai.VerifiedGeminiModels.buildFailoverChain("gemini-4-hydrogen", "gemini-3.8-flash")
        assertEquals(listOf("gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.5-flash-lite"), defaultChain)
        assertFalse(defaultChain.contains("gemini-4-argon"))
        val proChain = com.example.ai.VerifiedGeminiModels.buildFailoverChain("gemini-4-argon", "gemini-3.5-flash-lite")
        assertEquals("gemini-4-argon", proChain.first())
        assertTrue(proChain.contains("gemini-3.5-flash-lite"))

        assertEquals(
            listOf("Normal", "Strict", "Hard", "Ironclad"),
            com.example.model.DisciplineMode.entries.map { it.shortLabel }
        )
        assertEquals(2, com.example.model.CoachPersonaMode.entries.size)
        assertEquals(
            "https://lh3.googleusercontent.com/a/abc=s256-c",
            com.example.ui.components.upgradeGooglePhotoUrl("https://lh3.googleusercontent.com/a/abc=s96-c")
        )
        assertEquals("Grandmaster", com.example.ui.components.focusRankForScore(90))
        assertEquals("Starter", com.example.ui.components.focusRankForScore(10))

        val sanitized = com.example.coach.HeadmasterTtsManager.sanitizeForNaturalSpeech(
            "শাবাশ! 🎉 2h 30m কাজ শেষ • https://example.com",
            preferBengali = true
        )
        assertTrue(sanitized.contains("শাবাশ"))
        assertTrue(sanitized.contains("2 ঘণ্টা"))
        assertTrue(sanitized.contains("30 মিনিট"))
        assertFalse(sanitized.contains("https://"))

        val timeoutFormatted = com.example.ai.AiHeadmasterRepository.formatAiErrorMessage(
            IllegalStateException("Network unreachable")
        )
        assertTrue(timeoutFormatted.contains("Network unreachable"))
    }

    @Test
    fun coachControlParser_andStreamingReplyExtractor_workAccurately() {
        val sampleJson = """
            {
              "reply": "তোমার ৩০ মিনিটের অফিস টাস্ক যোগ করা হয়েছে।",
              "actions": [
                {
                  "type": "CREATE_TASK",
                  "title": "Office er 3 ta style er nest pattern",
                  "category": "OFFICE_WORK",
                  "priority": "HIGH",
                  "estimatedMinutes": 30,
                  "deadlineHoursFromNow": 6,
                  "subtasks": ["Style 1", "Style 2", "Style 3"]
                },
                {
                  "type": "BLOCK_APP",
                  "appNameOrPackage": "YouTube"
                },
                {
                  "type": "SET_THEME",
                  "themeStyle": "AMOLED_NOIR"
                },
                {
                  "type": "NAVIGATE",
                  "targetScreen": "TASKS"
                }
              ]
            }
        """.trimIndent()
        val parsed = com.example.ai.CoachControlParser.parse(sampleJson)
        assertEquals("তোমার ৩০ মিনিটের অফিস টাস্ক যোগ করা হয়েছে।", parsed.reply)
        assertEquals(4, parsed.actions.size)
        assertEquals(com.example.ai.CoachActionType.CREATE_TASK, parsed.actions[0].type)
        assertEquals(30, parsed.actions[0].estimatedMinutes)
        assertEquals(listOf("Style 1", "Style 2", "Style 3"), parsed.actions[0].subtasks)
        assertEquals("YouTube", parsed.actions[1].appNameOrPackage)
        assertEquals(AppThemeStyle.AMOLED_NOIR, com.example.ai.CoachControlParser.resolveThemeStyle("amoled"))
        assertEquals(AppThemeStyle.LAVENDER_BLOOM, com.example.ai.CoachControlParser.resolveThemeStyle("lavender"))
        assertEquals(com.example.ai.AppScreenTarget.TASKS, com.example.ai.CoachControlParser.resolveScreenTarget("task screen"))

        val partial = """{"reply":"Line 1\n\"Style 1\" added","actions":[{"type":"CREATE_TASK"""
        assertEquals("Line 1\n\"Style 1\" added", com.example.ai.AiHeadmasterRepository.extractStreamingJsonReply(partial))
    }

    @Test
    fun coachDeadlineAndSubtaskFallbacks_handleBanglishAndBengaliPrompts() {
        val banglishPrompt = "ajke 30 munit time a amake office er 3 ta style er nest pattern korte hobe"
        val subtasks = com.example.ai.CoachControlParser.inferFallbackSubtasksIfMentioned(
            userMessage = banglishPrompt,
            title = "Office Work",
            description = ""
        )
        assertEquals(
            listOf("Style 1: Nest Pattern", "Style 2: Nest Pattern", "Style 3: Nest Pattern"),
            subtasks
        )
        assertEquals(
            "3 Style Nest Pattern",
            com.example.ai.CoachControlParser.enrichTaskTitleIfGeneric("Office Work", banglishPrompt)
        )
        assertEquals(
            30,
            com.example.ai.CoachControlParser.inferDeadlineMinutesIfMissing(banglishPrompt, estimatedMinutes = 30)
        )

        val namedPrompt = "3 ta style: Classic, Cargo, Slim"
        assertEquals(
            listOf("Classic", "Cargo", "Slim"),
            com.example.ai.CoachControlParser.inferFallbackSubtasksIfMentioned(namedPrompt, "Nest Pattern", "")
        )

        val bnPrompt = "আজকে ৩০ মিনিট সময়ের মধ্যে ৩ টা স্টাইল নেস্ট প্যাটার্ন করতে হবে"
        assertEquals(
            30,
            com.example.ai.CoachControlParser.inferDeadlineMinutesIfMissing(bnPrompt, estimatedMinutes = 30)
        )

        val jsonWithExactMinutes = """
            {
              "reply": "Added",
              "actions": [
                {
                  "type": "CREATE_TASK",
                  "title": "3 Style Nest Pattern",
                  "estimatedMinutes": 30,
                  "deadlineMinutesFromNow": 30,
                  "deadlineHourOfDay": 21,
                  "deadlineMinuteOfDay": 15,
                  "subtasks": ["Style 1: Nest Pattern", "Style 2: Nest Pattern", "Style 3: Nest Pattern"]
                }
              ]
            }
        """.trimIndent()
        val parsed = com.example.ai.CoachControlParser.parse(jsonWithExactMinutes)
        assertEquals(30, parsed.actions[0].deadlineMinutesFromNow)
        assertEquals(21, parsed.actions[0].deadlineHourOfDay)
        assertEquals(15, parsed.actions[0].deadlineMinuteOfDay)
    }

    @Test
    fun coachHourDurationAndTitleStyleSplitting_preventDefault30MinAndMissingSubtasks() {
        val twoHourMsg = "ajke 2 hours e office er Adanola, Zara, Nike style er nest pattern korte hobe"
        val (cleanTitle, extractedSubs) = com.example.ai.CoachControlParser.resolveTaskTitleAndSubtasks(
            userMessage = twoHourMsg,
            rawTitle = "Office Nest Pattern (Adanola, Zara, Nike)",
            description = "",
            aiSubtasks = emptyList()
        )
        assertEquals("3 Style Nest Pattern", cleanTitle)
        assertEquals(listOf("Adanola", "Zara", "Nike"), extractedSubs)

        val lazyAiCmd = com.example.ai.CoachActionCommand(
            type = com.example.ai.CoachActionType.CREATE_TASK,
            title = "Office Nest Pattern",
            estimatedMinutes = 30,
            deadlineHoursFromNow = 2
        )
        assertEquals(120, com.example.ai.CoachControlParser.resolveEstimatedMinutes(twoHourMsg, lazyAiCmd))

        val nullEstCmd = com.example.ai.CoachActionCommand(
            type = com.example.ai.CoachActionType.CREATE_TASK,
            title = "Office Nest Pattern",
            estimatedMinutes = null,
            deadlineHoursFromNow = 2
        )
        assertEquals(120, com.example.ai.CoachControlParser.resolveEstimatedMinutes("2 hours er kaj", nullEstCmd))
        assertEquals(120, com.example.ai.CoachControlParser.inferDeadlineMinutesIfMissing("2 ghontay 3 ta style", 120))

        val inlineMsg = "Adanola, Nike & Classic style er nest pattern 1.5 hours e"
        val (inlineTitle, inlineSubs) = com.example.ai.CoachControlParser.resolveTaskTitleAndSubtasks(
            userMessage = inlineMsg,
            rawTitle = "Nest Pattern",
            description = "",
            aiSubtasks = emptyList()
        )
        assertEquals("3 Style Nest Pattern", inlineTitle)
        assertEquals(listOf("Adanola", "Nike", "Classic"), inlineSubs)
        assertEquals(90, com.example.ai.CoachControlParser.extractExplicitDurationMinutes(inlineMsg))
    }

    @Test
    fun externalAssistantActions_parseAndNormalizeCorrectly() {
        assertTrue(com.example.ai.CoachActionType.OPEN_APP.isExternalAssistantAction)
        assertTrue(com.example.ai.CoachActionType.PLAY_YOUTUBE.isExternalAssistantAction)
        assertTrue(com.example.ai.CoachActionType.SEND_MESSAGE.isExternalAssistantAction)
        assertTrue(com.example.ai.CoachActionType.WEB_SEARCH.isExternalAssistantAction)
        assertFalse(com.example.ai.CoachActionType.CREATE_TASK.isExternalAssistantAction)
        assertFalse(com.example.ai.CoachActionType.START_FOCUS.isExternalAssistantAction)
        assertFalse(com.example.ai.CoachActionType.BLOCK_APP.isExternalAssistantAction)

        assertEquals("youtube", com.example.coach.ExternalAssistantLauncher.normalizeAppQuery("ইউটিউব"))
        assertEquals("whatsapp", com.example.coach.ExternalAssistantLauncher.normalizeAppQuery("WA app"))
        assertEquals("chrome", com.example.coach.ExternalAssistantLauncher.normalizeAppQuery("Chrome অ্যাপ"))
        assertEquals("settings", com.example.coach.ExternalAssistantLauncher.normalizeAppQuery("সেটিংস"))
        assertTrue(com.example.coach.ExternalAssistantLauncher.isSystemShortcutQuery("সেটিংস"))
        assertFalse(com.example.coach.ExternalAssistantLauncher.isSystemShortcutQuery("Spotify"))

        assertEquals("WHATSAPP", com.example.coach.ExternalAssistantLauncher.normalizeChannel("wa"))
        assertEquals("SMS", com.example.coach.ExternalAssistantLauncher.normalizeChannel("sms"))
        assertEquals("EMAIL", com.example.coach.ExternalAssistantLauncher.normalizeChannel("gmail"))
        assertEquals("SHARE", com.example.coach.ExternalAssistantLauncher.normalizeChannel(null))

        val json = """
            {
              "reply": "YouTube e gaan chalacchi!",
              "actions": [
                { "type": "PLAY_YOUTUBE", "query": "relaxing bangla song" },
                { "type": "OPEN_APP", "appNameOrPackage": "Chrome" },
                { "type": "SEND_MESSAGE", "channel": "WHATSAPP", "recipient": "01711000000", "messageBody": "Ami 10 min late hobo." },
                { "type": "WEB_SEARCH", "query": "Dhaka weather" }
              ]
            }
        """.trimIndent()
        val parsed = com.example.ai.CoachControlParser.parse(json)
        assertEquals(4, parsed.actions.size)
        assertEquals(com.example.ai.CoachActionType.PLAY_YOUTUBE, parsed.actions[0].type)
        assertEquals("relaxing bangla song", parsed.actions[0].query)
        assertEquals(com.example.ai.CoachActionType.OPEN_APP, parsed.actions[1].type)
        assertEquals("Chrome", parsed.actions[1].appNameOrPackage)
        assertEquals(com.example.ai.CoachActionType.SEND_MESSAGE, parsed.actions[2].type)
        assertEquals("WHATSAPP", parsed.actions[2].channel)
        assertEquals("01711000000", parsed.actions[2].recipient)
        assertEquals("Ami 10 min late hobo.", parsed.actions[2].messageBody)
        assertEquals(com.example.ai.CoachActionType.WEB_SEARCH, parsed.actions[3].type)
        assertEquals("Dhaka weather", parsed.actions[3].query)
    }

    @Test
    fun voiceChunking_voiceProfiles_andExtendedAssistantActions_workCorrectly() {
        // VoiceProfile entries
        assertEquals(5, com.example.model.VoiceProfile.entries.size)
        assertTrue(com.example.model.VoiceProfile.entries.all { it.shortLabel.isNotBlank() && it.subtitle.isNotBlank() })

        // Short reply stays in one chunk
        val shortChunks = com.example.coach.GeminiVoiceSynthesizer.splitIntoChunks("Shabash! Kaj shesh hoyeche.")
        assertEquals(1, shortChunks.size)

        // Long multi-sentence reply splits cleanly across bounded chunks
        val longText = (1..12).joinToString(" ") {
            "Sentence number $it reminds you to stay sharply focused and finish your primary task first."
        }
        val chunks = com.example.coach.GeminiVoiceSynthesizer.splitIntoChunks(longText, maxChunkChars = 220, maxChunks = 4)
        assertTrue(chunks.size in 2..4)
        assertTrue(chunks.all { it.length <= 220 })

        // Blank input produces no chunks
        assertTrue(com.example.coach.GeminiVoiceSynthesizer.splitIntoChunks("   ").isEmpty())

        // Extended Assistant actions
        assertTrue(com.example.ai.CoachActionType.SET_ALARM.isExternalAssistantAction)
        assertTrue(com.example.ai.CoachActionType.ADD_CALENDAR_EVENT.isExternalAssistantAction)
        assertTrue(com.example.ai.CoachActionType.DIAL_CALL.isExternalAssistantAction)
        assertTrue(com.example.ai.CoachActionType.OPEN_MAPS.isExternalAssistantAction)

        assertEquals("6:30 AM", com.example.coach.ExternalAssistantLauncher.formatClockTime(6, 30))
        assertEquals("12:00 AM", com.example.coach.ExternalAssistantLauncher.formatClockTime(0, 0))
        assertEquals("12:15 PM", com.example.coach.ExternalAssistantLauncher.formatClockTime(12, 15))
        assertEquals("10:05 PM", com.example.coach.ExternalAssistantLauncher.formatClockTime(22, 5))

        val extJson = """
            {
              "reply": "Sob kaj ready korechi!",
              "actions": [
                { "type": "SET_ALARM", "alarmHour": 6, "alarmMinute": 30, "alarmLabel": "Morning Study" },
                { "type": "ADD_CALENDAR_EVENT", "eventTitle": "Team Meeting", "startHour": 16, "startMinute": 0, "eventDurationMinutes": 45 },
                { "type": "DIAL_CALL", "phoneNumber": "01711223344" },
                { "type": "OPEN_MAPS", "locationQuery": "nearest pharmacy" }
              ]
            }
        """.trimIndent()
        val parsed = com.example.ai.CoachControlParser.parse(extJson)
        assertEquals(4, parsed.actions.size)
        assertEquals(com.example.ai.CoachActionType.SET_ALARM, parsed.actions[0].type)
        assertEquals(6, parsed.actions[0].alarmHour)
        assertEquals(30, parsed.actions[0].alarmMinute)
        assertEquals("Morning Study", parsed.actions[0].alarmLabel)
        assertEquals(com.example.ai.CoachActionType.ADD_CALENDAR_EVENT, parsed.actions[1].type)
        assertEquals("Team Meeting", parsed.actions[1].eventTitle)
        assertEquals(45, parsed.actions[1].eventDurationMinutes)
        assertEquals(com.example.ai.CoachActionType.DIAL_CALL, parsed.actions[2].type)
        assertEquals("01711223344", parsed.actions[2].phoneNumber)
        assertEquals(com.example.ai.CoachActionType.OPEN_MAPS, parsed.actions[3].type)
        assertEquals("nearest pharmacy", parsed.actions[3].locationQuery)
    }

    @Test
    fun frequentQuickPrompts_ranksByUsageAndPreservesDefaults() {
        val history = listOf(
            com.example.viewmodel.CoachMessage(id = 1, isUser = true, text = "YouTube open koro"),
            com.example.viewmodel.CoachMessage(id = 2, isUser = false, text = "Opening YouTube"),
            com.example.viewmodel.CoachMessage(id = 3, isUser = true, text = "📎 office shuru"),
            com.example.viewmodel.CoachMessage(id = 4, isUser = true, text = "youtube open koro"),
            com.example.viewmodel.CoachMessage(id = 5, isUser = true, text = "office shuru"),
            com.example.viewmodel.CoachMessage(id = 6, isUser = true, text = "office shuru"),
            com.example.viewmodel.CoachMessage(id = 7, isUser = true, text = "📎 Attached photo/screenshot"),
            com.example.viewmodel.CoachMessage(id = 8, isUser = true, text = "FB 30m limit dao")
        )
        val defaults = listOf(
            com.example.ui.screens.CoachQuickPrompt("d1", "Morning", "Give me morning plan"),
            com.example.ui.screens.CoachQuickPrompt("d2", "Review", "Review my day"),
            com.example.ui.screens.CoachQuickPrompt("d3", "Hidden", "Should not appear")
        )
        val result = com.example.ui.screens.buildFrequentQuickPrompts(
            messages = history,
            defaults = defaults,
            hiddenKeys = setOf("d3"),
            maxItems = 5
        )
        assertEquals(5, result.size)
        // Most used first: "office shuru" (3x), then "youtube open koro" (2x), then "FB 30m limit dao" (1x)
        assertEquals("office shuru", result[0].prompt)
        assertEquals(3, result[0].usageCount)
        assertEquals(2, result[1].usageCount)
        assertTrue(result[1].prompt.equals("YouTube open koro", ignoreCase = true))
        assertEquals("FB 30m limit dao", result[2].prompt)
        assertEquals(1, result[2].usageCount)
        // Remaining slots filled with visible defaults
        assertEquals("Morning", result[3].label)
        assertEquals("Review", result[4].label)
        // Hidden & photo-only placeholders excluded
        assertTrue(result.none { it.key == "d3" || it.prompt.contains("Attached photo/screenshot") })
    }
}
