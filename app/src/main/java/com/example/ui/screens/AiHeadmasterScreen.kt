package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.ai.COACH_SLASH_COMMANDS
import com.example.ai.MentionMode
import com.example.ai.extractAtMentionQuery
import com.example.ai.extractSlashQuery
import com.example.model.TaskStatus
import androidx.compose.ui.unit.sp
import com.example.ai.AppScreenTarget
import com.example.data.local.UserSettings
import com.example.model.CoachLanguage
import com.example.model.CoachPersonaMode
import com.example.model.UiLanguage
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.FixedSegmentedTabBar
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.CoachMessage
import com.example.viewmodel.CoachUiState
import com.example.viewmodel.MainUiState
import com.example.viewmodel.PendingCoachAction

internal data class CoachQuickPrompt(
    val key: String,
    val label: String,
    val prompt: String,
    val usageCount: Int = 0
)

internal fun buildFrequentQuickPrompts(
    messages: List<CoachMessage>,
    defaults: List<CoachQuickPrompt>,
    hiddenKeys: Set<String>,
    maxItems: Int = 6
): List<CoachQuickPrompt> {
    data class Stat(val prompt: String, var count: Int, var lastIndex: Int)
    val stats = LinkedHashMap<String, Stat>()
    messages.forEachIndexed { idx, msg ->
        if (!msg.isUser) return@forEachIndexed
        val cleaned = msg.text
            .removePrefix("📎 ")
            .removePrefix("📎")
            .trim()
        if (cleaned.length < 2) return@forEachIndexed
        if (cleaned.equals("Attached photo/screenshot", ignoreCase = true)) return@forEachIndexed
        val normalized = cleaned.lowercase().replace(Regex("\\s+"), " ")
        val existing = stats[normalized]
        if (existing == null) {
            stats[normalized] = Stat(prompt = cleaned, count = 1, lastIndex = idx)
        } else {
            existing.count += 1
            existing.lastIndex = idx
        }
    }

    val seenNormalized = HashSet<String>()
    val merged = mutableListOf<CoachQuickPrompt>()

    val ranked = stats.entries.sortedWith(
        compareByDescending<Map.Entry<String, Stat>> { it.value.count }
            .thenByDescending { it.value.lastIndex }
    )
    for ((normKey, stat) in ranked) {
        if (merged.size >= maxItems) break
        val promptKey = "freq:${normKey.hashCode()}"
        if (promptKey in hiddenKeys) continue
        seenNormalized.add(normKey)
        val shortLabel = if (stat.prompt.length > 22) {
            stat.prompt.take(20).trimEnd() + "…"
        } else {
            stat.prompt
        }
        merged.add(
            CoachQuickPrompt(
                key = promptKey,
                label = shortLabel,
                prompt = stat.prompt,
                usageCount = stat.count
            )
        )
    }

    for (item in defaults) {
        if (merged.size >= maxItems) break
        if (item.key in hiddenKeys) continue
        val normPrompt = item.prompt.trim().lowercase().replace(Regex("\\s+"), " ")
        val normLabel = item.label.trim().lowercase().replace(Regex("\\s+"), " ")
        if (normPrompt in seenNormalized || normLabel in seenNormalized) continue
        seenNormalized.add(normPrompt)
        merged.add(item)
    }
    return merged
}

private data class CoachStarterCard(
    val title: String,
    val subtitle: String,
    val prompt: String
)

@Composable
fun AiHeadmasterScreen(
    state: MainUiState,
    messages: List<CoachMessage>,
    coachUiState: CoachUiState,
    onBack: (() -> Unit)? = null,
    onStartFocusAction: () -> Unit = {},
    onOpenTasksAction: () -> Unit = {},
    onOpenBlockerAction: () -> Unit = {},
    onSendMessage: (String, Boolean) -> Unit,
    onSendMessageWithImage: (String, Boolean, Uri?) -> Unit = { prompt, speak, _ -> onSendMessage(prompt, speak) },
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onDeleteQuickPrompt: (String) -> Unit = {},
    onRestoreQuickPrompts: () -> Unit = {},
    onNavigateToTarget: (AppScreenTarget) -> Unit = {},
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    pendingActions: List<PendingCoachAction> = emptyList(),
    onConfirmPendingAction: (Long) -> Unit = {},
    onDismissPendingAction: (Long) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onRetryLastMessage: () -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var inputText by remember { mutableStateOf("") }
    var isInputFocused by remember { mutableStateOf(false) }
    var forceSlashMenu by remember { mutableStateOf(false) }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var isLiveListening by remember { mutableStateOf(false) }
    var livePartialTranscript by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val autoSpeakEnabled = state.settings.ttsEnabled && state.settings.autoSpeakCoachReplies
    val isOffline = state.settings.offlineCoachOnly
    val isBusy = coachUiState is CoachUiState.Loading || coachUiState is CoachUiState.Streaming
    val personaMode = state.settings.coachPersonaMode
    val isAssistant = personaMode == CoachPersonaMode.ASSISTANT
    val uiLang = state.settings.uiLanguage
    val headerTitle = if (isAssistant) {
        when (uiLang) {
            UiLanguage.BANGLA -> "অ্যাসিস্ট্যান্ট"
            UiLanguage.BANGLISH, UiLanguage.ENGLISH -> "Assistant"
        }
    } else {
        strings.hubCoach
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedImageUri = uri
        }
    }

    val voiceInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    val fallbackToRecognizerIntent = {
        runCatching {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, state.settings.coachLanguage.bcp47Tag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, strings.coachPlaceholder)
            }
            voiceInputLauncher.launch(intent)
        }
    }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else {
            null
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isLiveListening = true
                livePartialTranscript = ""
            }
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onError(error: Int) {
                isLiveListening = false
                livePartialTranscript = ""
                if (error == SpeechRecognizer.ERROR_AUDIO || error == SpeechRecognizer.ERROR_CLIENT) {
                    fallbackToRecognizerIntent()
                }
            }
            override fun onResults(results: Bundle?) {
                isLiveListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                livePartialTranscript = ""
                if (spoken.isNotEmpty()) {
                    inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    livePartialTranscript = partial
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    val startInAppListening: () -> Unit = {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            fallbackToRecognizerIntent()
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, state.settings.coachLanguage.bcp47Tag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            runCatching {
                isLiveListening = true
                livePartialTranscript = ""
                recognizer.startListening(intent)
            }.onFailure {
                isLiveListening = false
                fallbackToRecognizerIntent()
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startInAppListening()
        } else {
            fallbackToRecognizerIntent()
        }
    }

    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    LaunchedEffect(messages.size, coachUiState, isImeVisible) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val allQuickPrompts = remember(state.settings.coachLanguage, isAssistant) {
        if (isAssistant) {
            when (state.settings.coachLanguage) {
                CoachLanguage.BENGALI -> listOf(
                    CoachQuickPrompt("ast_yt", "YouTube গান", "আমার ইউটিউব ওপেন করে একটি সুন্দর রিল্যাক্সিং বাংলা গান চালাও।"),
                    CoachQuickPrompt("ast_alarm", "অ্যালার্ম", "আগামীকাল সকাল ৬:৩০ এ পড়াশোনার জন্য অ্যালার্ম সেট করো।"),
                    CoachQuickPrompt("ast_maps", "ম্যাপস", "গুগল ম্যাপে আমার কাছের ফার্মেসি খুঁজে দাও।"),
                    CoachQuickPrompt("ast_msg", "মেসেজ লিখো", "অফিসের বসকে আজকের কাজের আপডেট জানিয়ে একটি ভদ্র ও সংক্ষিপ্ত মেসেজ লিখে দাও।"),
                    CoachQuickPrompt("ast_app", "অ্যাপ খুলো", "আমার মোবাইলের ক্রোম অ্যাপটা ওপেন করে দাও।")
                )
                CoachLanguage.BILINGUAL -> listOf(
                    CoachQuickPrompt("ast_yt", "Play Song", "Amar YouTube open kore ekta valo relaxing Bangla song play koro."),
                    CoachQuickPrompt("ast_alarm", "Set Alarm", "Shokal 6:30 e porashonar jonno ekta alarm set koro."),
                    CoachQuickPrompt("ast_maps", "Open Maps", "Google Maps e nearest pharmacy khujo."),
                    CoachQuickPrompt("ast_msg", "Write Message", "Boss ke ajker work update diye ekta polite short message likhe dao."),
                    CoachQuickPrompt("ast_app", "Open App", "Amar mobile er Chrome app ta open koro.")
                )
                CoachLanguage.ENGLISH -> listOf(
                    CoachQuickPrompt("ast_yt", "Play YouTube", "Open YouTube and play a relaxing instrumental song."),
                    CoachQuickPrompt("ast_alarm", "Set Alarm", "Set an alarm for 6:30 AM labeled Morning Study."),
                    CoachQuickPrompt("ast_maps", "Find Place", "Open Maps and search for the nearest pharmacy."),
                    CoachQuickPrompt("ast_msg", "Write Message", "Write a polite, short work update message I can send to my manager."),
                    CoachQuickPrompt("ast_app", "Open App", "Open Chrome on my phone.")
                )
            }
        } else {
            when (state.settings.coachLanguage) {
                CoachLanguage.BENGALI -> listOf(
                    CoachQuickPrompt("weekly_summary", "সাপ্তাহিক রিপোর্ট", "/summary"),
                    CoachQuickPrompt("workmode", "অফিস শুরু", "অফিস শুরু! ফোকাস সেশন, শিল্ড ও সোশ্যাল ব্লক চালু করো।"),
                    CoachQuickPrompt("morning", "সকালের ব্রিফিং", "আজকের কাজের জন্য আমাকে একটি কঠোর সকালের ডিসিপ্লিন ব্রিফিং দাও।"),
                    CoachQuickPrompt("distraction", "মনোযোগ ফেরাও", "আমার এখন রিলস বা ইউটিউব শর্টস দেখতে ইচ্ছে করছে। আমাকে শক্তভাবে থামাও।"),
                    CoachQuickPrompt("evening", "সন্ধ্যার প্ল্যান", "রাত ১১টার আগে আমার বাকি সন্ধ্যার কাজগুলো সুন্দরভাবে ভাগ করে দাও।"),
                    CoachQuickPrompt("review", "দৈনিক রিভিউ", "আমার আজকের ফোকাস স্কোর বিশ্লেষণ করো এবং কাল কী ঠিক করতে হবে বলো।")
                )
                CoachLanguage.BILINGUAL -> listOf(
                    CoachQuickPrompt("weekly_summary", "Weekly Summary", "/summary"),
                    CoachQuickPrompt("workmode", "Office Shuru", "Office shuru! Focus session, Shield ar social block chalu koro."),
                    CoachQuickPrompt("morning", "Morning Briefing", "আজকের সব task দেখে আমাকে একটা sharp morning focus plan দাও।"),
                    CoachQuickPrompt("distraction", "Stop Scrolling", "এখন Facebook বা Reels দেখার ইচ্ছা করছে, আমাকে শক্তভাবে থামাও আর কাজে ফেরাও।"),
                    CoachQuickPrompt("evening", "Evening Plan", "রাত 11টার আগে বাকি important কাজগুলো সুন্দর করে ভাগ করে দাও।"),
                    CoachQuickPrompt("review", "Daily Review", "আমার আজকের focus score আর social usage review করে কাল কী ঠিক করবো বলো।")
                )
                CoachLanguage.ENGLISH -> listOf(
                    CoachQuickPrompt("weekly_summary", "Weekly Summary", "/summary"),
                    CoachQuickPrompt("workmode", "Start Work Mode", "Start work mode now: focus timer, shield, and block all social apps."),
                    CoachQuickPrompt("morning", "Morning Briefing", "Give me a strict morning discipline briefing for my tasks today."),
                    CoachQuickPrompt("distraction", "Stop Distraction", "I feel like scrolling Reels or YouTube Shorts right now. Stop me firmly."),
                    CoachQuickPrompt("evening", "Evening Plan", "Help me structure my remaining evening work blocks before 11 PM."),
                    CoachQuickPrompt("review", "Daily Review", "Evaluate my focus score and tell me what to fix tomorrow.")
                )
            }
        }
    }
    val visibleQuickPrompts = remember(messages, allQuickPrompts, state.settings.hiddenCoachPrompts) {
        buildFrequentQuickPrompts(
            messages = messages,
            defaults = allQuickPrompts,
            hiddenKeys = state.settings.hiddenCoachPrompts,
            maxItems = 6
        )
    }

    val selectedPersonaIdx = if (isAssistant) 1 else 0

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = headerTitle,
            subtitle = if (isAssistant) {
                when (uiLang) {
                    UiLanguage.BANGLA -> "অ্যাপ ওপেন, YouTube ও মেসেজ"
                    UiLanguage.BANGLISH -> "App open, YouTube & message"
                    UiLanguage.ENGLISH -> "Open apps, YouTube & messages"
                }
            } else {
                when (uiLang) {
                    UiLanguage.BANGLA -> "কড়া হেডমাস্টার • Focus Master"
                    UiLanguage.BANGLISH -> "Strict Headmaster • Focus Master"
                    UiLanguage.ENGLISH -> "Strict Headmaster • Focus Master"
                }
            },
            leadingIcon = if (isAssistant) Icons.Default.AutoAwesome else Icons.Default.Psychology,
            titleBlockBox = true,
            onBack = onBack,
            backContentDescription = strings.backToMore,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    // Compact Online / Offline status pill so title stays fully readable
                    Surface(
                        color = if (isOffline) palette.amberContainer else palette.emeraldContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            0.75.dp,
                            if (isOffline) palette.amberWarning.copy(alpha = 0.5f) else palette.emeraldSuccess.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onUpdateSettings { it.copy(offlineCoachOnly = !it.offlineCoachOnly) } }
                            .testTag("coach_online_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isOffline) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = if (isOffline) palette.amberWarning else palette.emeraldSuccess,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isOffline) strings.coachOfflineLabel else strings.coachOnlineLabel,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isOffline) palette.amberWarning else palette.emeraldSuccess
                            )
                        }
                    }
                    IconButton(
                        onClick = onStopSpeaking,
                        modifier = Modifier.testTag("stop_tts_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = strings.coachStopVoiceLabel,
                            tint = palette.crimsonError,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = { showClearConfirm = true },
                        enabled = messages.isNotEmpty() && !isBusy,
                        modifier = Modifier.testTag("coach_clear_history_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear chat history",
                            tint = if (messages.isNotEmpty() && !isBusy) palette.textSecondary else palette.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            },
            bottomContent = {
                FixedSegmentedTabBar(
                    tabs = if (uiLang == UiLanguage.BANGLA) {
                        listOf("কোচ", "অ্যাসিস্ট্যান্ট")
                    } else {
                        listOf("Coach", "Assistant")
                    },
                    selectedIndex = selectedPersonaIdx,
                    onSelect = { idx ->
                        val chosen = if (idx == 1) CoachPersonaMode.ASSISTANT else CoachPersonaMode.COACH
                        onUpdateSettings { it.copy(coachPersonaMode = chosen) }
                    }
                )
            }
        )

        // Conversation Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }
            val lastCoachMsgId = messages.lastOrNull { !it.isUser }?.id
            items(messages, key = { it.id }) { msg ->
                val displayMsg = msg
                Box(modifier = Modifier.animateItem()) {
                    HeadmasterMessageBubble(
                        message = displayMsg,
                        speakLabel = strings.coachSpeakBtn,
                        isAssistantMode = isAssistant,
                        showQuickActions = !msg.isUser && msg.id == lastCoachMsgId && msg.id > 0L,
                        onSpeak = { onSpeakText(displayMsg.text) },
                        onStartFocusAction = onStartFocusAction,
                        onOpenTasksAction = onOpenTasksAction,
                        onOpenBlockerAction = onOpenBlockerAction,
                        onNavigateToTarget = onNavigateToTarget
                    )
                }
            }

            if (messages.size <= 1 && (messages.isEmpty() || messages.first().id < 0L) && !isBusy) {
                item(key = "coach_starter_grid") {
                    val starters = remember(state.settings.coachLanguage, isAssistant) {
                        if (isAssistant) {
                            when (state.settings.coachLanguage) {
                                CoachLanguage.BENGALI -> listOf(
                                    CoachStarterCard("ইউটিউবে গান", "খুলে পছন্দের গান চালান", "আমার ইউটিউব ওপেন করে একটি সুন্দর রিল্যাক্সিং বাংলা গান চালাও।"),
                                    CoachStarterCard("অ্যালার্ম সেট", "দ্রুত সকালের অ্যালার্ম দিন", "আগামীকাল সকাল ৬:৩০ এ পড়াশোনার জন্য অ্যালার্ম সেট করো।"),
                                    CoachStarterCard("ম্যাপস ও কল", "জায়গা খুঁজুন বা ডায়াল করুন", "গুগল ম্যাপে আমার কাছের ফার্মেসি খুঁজে দাও।"),
                                    CoachStarterCard("মেসেজ লিখুন", "WhatsApp/SMS ও ছবি পড়ুন", "অফিসের বসকে আজকের কাজের অগ্রগতি জানিয়ে একটি সুন্দর সংক্ষিপ্ত মেসেজ লিখে দাও।")
                                )
                                CoachLanguage.BILINGUAL -> listOf(
                                    CoachStarterCard("Play YouTube", "Open kore song play koro", "Amar YouTube open kore ekta valo relaxing Bangla song play koro."),
                                    CoachStarterCard("Set Alarm", "Ghori te alarm set koro", "Shokal 6:30 e porashonar jonno ekta alarm set koro."),
                                    CoachStarterCard("Maps & Call", "Place khojo ba call dao", "Google Maps e nearest pharmacy khujo."),
                                    CoachStarterCard("Write Message", "Draft ba photo read koro", "Boss ke ajker work update diye ekta polite short message likhe dao.")
                                )
                                CoachLanguage.ENGLISH -> listOf(
                                    CoachStarterCard("Play YouTube", "Open & play a song", "Open YouTube and play a relaxing instrumental song."),
                                    CoachStarterCard("Set Alarm", "Quick alarm in Clock app", "Set an alarm for 6:30 AM labeled Morning Study."),
                                    CoachStarterCard("Maps & Call", "Directions or quick dial", "Open Maps and search for the nearest pharmacy."),
                                    CoachStarterCard("Draft & Read", "Messages or attach a photo", "Write a short, polite work progress update I can send to my manager.")
                                )
                            }
                        } else {
                            when (state.settings.coachLanguage) {
                                CoachLanguage.BENGALI -> listOf(
                                    CoachStarterCard("টাস্ক ও সাবটাস্ক", "সময়সহ নতুন কাজ যোগ করুন", "আজকে ২ ঘণ্টা সময়ে অফিসের ২টা স্টাইলের নেস্ট প্যাটার্ন করতে হবে, সাবটাস্কসহ যোগ করো।"),
                                    CoachStarterCard("FB ৩০মি লিমিট", "দৈনিক ফেসবুক সীমা বসান", "ফেসবুকের দৈনিক লিমিট ৩০ মিনিট করে দাও।"),
                                    CoachStarterCard("আয়রনক্ল্যাড লক", "৪ ঘণ্টার কঠোর লক", "এখন ৪ ঘণ্টার জন্য আয়রনক্ল্যাড লক চালু করো।"),
                                    CoachStarterCard("দিনের রিভিউ", "স্কোর ও পরামর্শ জানুন", "আমার আজকের কাজের অগ্রগতি ও ফোকাস স্কোর বিশ্লেষণ করো।")
                                )
                                CoachLanguage.BILINGUAL -> listOf(
                                    CoachStarterCard("Add Task + Subtasks", "Time সহ দ্রুত কাজ লিখো", "আজকে 2 hours সময়ে office এর 2টা style এর nest pattern করতে হবে, subtask সহ add করে দাও।"),
                                    CoachStarterCard("FB 30m Limit", "Daily Facebook limit set", "Facebook এর daily limit 30 minutes set করে দাও।"),
                                    CoachStarterCard("Ironclad Lock", "4 ঘণ্টার hard lock", "এখন 4 hours এর জন্য Ironclad lock চালু করে দাও।"),
                                    CoachStarterCard("Review My Day", "Score আর next step দেখো", "আমার আজকের focus score আর বাকি কাজগুলো review করে বলো।")
                                )
                                CoachLanguage.ENGLISH -> listOf(
                                    CoachStarterCard("Add Task + Subtasks", "Create timed work with steps", "Add a 2 hour task for 2 office nest pattern styles with subtasks for each style."),
                                    CoachStarterCard("FB 30m Limit", "Cap daily Facebook usage", "Set a daily 30 minute limit for Facebook."),
                                    CoachStarterCard("Ironclad Lock", "Strict 4-hour lockout", "Enable Ironclad lock for 4 hours right now."),
                                    CoachStarterCard("Review My Day", "Check score & next step", "Review my tasks, social usage, and focus score for today.")
                                )
                            }
                        }
                    }
                    val icons = if (isAssistant) {
                        listOf(
                            Icons.Default.PlayCircle,
                            Icons.Default.Alarm,
                            Icons.Default.LocationOn,
                            Icons.AutoMirrored.Filled.Chat
                        )
                    } else {
                        listOf(Icons.Default.Checklist, Icons.Default.Timer, Icons.Default.Lock, Icons.Default.AutoAwesome)
                    }
                    val accents = listOf(palette.tealPrimary, palette.amberWarning, palette.crimsonError, palette.blueSecondary)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        for (rowIdx in 0..1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (colIdx in 0..1) {
                                    val i = rowIdx * 2 + colIdx
                                    val card = starters[i]
                                    CommandGlassCard(
                                        borderColor = accents[i].copy(alpha = 0.35f),
                                        onClick = { onSendMessage(card.prompt, autoSpeakEnabled) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("coach_starter_card_$i")
                                    ) {
                                        CompactIconBadge(icon = icons[i], accent = accents[i], sizeDp = 32, iconSizeDp = 17)
                                        Text(
                                            text = card.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = card.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (coachUiState) {
                is CoachUiState.Loading -> {
                    item {
                        val loadingShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
                        Surface(
                            color = palette.card,
                            shape = loadingShape,
                            border = BorderStroke(0.75.dp, palette.tealPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.padding(end = 64.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.tealPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                com.example.ui.components.TypingDotsIndicator(color = palette.tealPrimary)
                            }
                        }
                    }
                }
                is CoachUiState.Streaming -> {
                    item {
                        val streamShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
                        Card(
                            shape = streamShape,
                            colors = CardDefaults.cardColors(containerColor = palette.card),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 12.dp)
                                .border(0.75.dp, palette.tealPrimary.copy(alpha = 0.45f), streamShape)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(15.dp))
                                    Text(headerTitle, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.tealPrimary)
                                }
                                Text(
                                    text = formatCoachMarkdown(coachUiState.text),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
                is CoachUiState.Error -> {
                    item {
                        val errShape = RoundedCornerShape(14.dp)
                        Card(
                            shape = errShape,
                            colors = CardDefaults.cardColors(containerColor = palette.crimsonContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, palette.crimsonError.copy(alpha = 0.5f), errShape)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = palette.crimsonError, modifier = Modifier.size(18.dp))
                                Text(
                                    text = coachUiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onRetryLastMessage,
                                    modifier = Modifier.testTag("coach_retry_btn")
                                ) {
                                    Text("Retry", color = palette.crimsonError, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
            item { Spacer(Modifier.height(6.dp)) }
        }

        // Fixed Bottom Composer Dock (Deletable 1-tap question starters + Text Input; Voice control moved to Settings)
        PinnedBottomActionDock {
            if (pendingActions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pendingActions.forEach { pending ->
                        Surface(
                            color = palette.amberContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.amberWarning.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pending_coach_action_${pending.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = palette.amberWarning,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = pending.summary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CommandPrimaryButton(
                                        text = "Confirm",
                                        accentStart = palette.amberWarning,
                                        accentEnd = palette.crimsonError,
                                        onClick = { onConfirmPendingAction(pending.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("confirm_pending_action_${pending.id}")
                                    )
                                    CommandTonalButton(
                                        text = "Cancel",
                                        accent = palette.textSecondary,
                                        onClick = { onDismissPendingAction(pending.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dismiss_pending_action_${pending.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (!isImeVisible && (visibleQuickPrompts.isNotEmpty() || state.settings.hiddenCoachPrompts.isNotEmpty())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleQuickPrompts.forEach { item ->
                        val isFrequent = item.usageCount > 0
                        Surface(
                            color = if (isFrequent) palette.tealPrimary.copy(alpha = 0.14f) else palette.card,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                0.75.dp,
                                if (isFrequent) palette.tealPrimary.copy(alpha = 0.55f) else palette.outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSendMessage(item.prompt, autoSpeakEnabled) }
                                .testTag("quick_prompt_${item.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isFrequent) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = palette.tealPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.usageCount >= 2) {
                                    Text(
                                        text = "×${item.usageCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.tealPrimary,
                                        maxLines = 1
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .clickable { onDeleteQuickPrompt(item.key) }
                                        .testTag("delete_prompt_${item.key}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Delete ${item.label}",
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (state.settings.hiddenCoachPrompts.isNotEmpty()) {
                        Surface(
                            color = palette.card,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.75.dp, palette.outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onRestoreQuickPrompts)
                                .testTag("restore_prompts_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = palette.tealPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (uiLang == UiLanguage.BANGLA) "রিস্টোর" else "Restore",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            if (isLiveListening) {
                Surface(
                    color = palette.tealPrimary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.tealPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = palette.tealPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = livePartialTranscript.ifBlank {
                                if (uiLang == UiLanguage.BANGLA) "শুনছি... এখন বলুন" else "Listening..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )
                        TextButton(
                            onClick = {
                                runCatching { speechRecognizer?.stopListening() }
                                isLiveListening = false
                            },
                            modifier = Modifier.testTag("ai_stop_listening_button")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop listening", tint = palette.crimsonError, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Stop", color = palette.crimsonError)
                        }
                    }
                }
            }
            attachedImageUri?.let { previewUri ->
                Surface(
                    color = palette.card,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, palette.tealPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = previewUri,
                            contentDescription = "Attached image preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiLang == UiLanguage.BANGLA) "ছবি যুক্ত করা হয়েছে" else "Photo attached",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (uiLang == UiLanguage.BANGLA) "পড়তে বা অনুবাদ করতে সেন্ড করুন" else "Send to read, translate, or summarize",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = { attachedImageUri = null },
                            modifier = Modifier.testTag("ai_remove_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove attached photo",
                                tint = palette.textSecondary
                            )
                        }
                    }
                }
            }
            val canSend = (inputText.isNotBlank() || attachedImageUri != null) && !isBusy
            val sendCurrentMessage: () -> Unit = {
                val prompt = inputText.trim()
                val uri = attachedImageUri
                if (canSend && (prompt.isNotEmpty() || uri != null)) {
                    onSendMessageWithImage(prompt, autoSpeakEnabled, uri)
                    inputText = ""
                    forceSlashMenu = false
                    attachedImageUri = null
                }
            }

            // Telegram-style / command menu & @ task/app mention picker
            val slashQuery = if (!isAssistant) {
                extractSlashQuery(inputText) ?: if (forceSlashMenu) "/" else null
            } else null
            val atMention = if (!isAssistant && slashQuery == null) extractAtMentionQuery(inputText) else null
            val filteredSlashCommands = remember(slashQuery) {
                if (slashQuery == null) emptyList()
                else COACH_SLASH_COMMANDS.filter { cmd ->
                    slashQuery == "/" || cmd.command.startsWith(slashQuery) || cmd.title.contains(slashQuery.removePrefix("/"), ignoreCase = true)
                }
            }
            val isBlockMention = inputText.trimStart().startsWith("/block", ignoreCase = true)
            val mentionSuggestions = remember(atMention, isBlockMention, state.tasks, state.blockedApps) {
                if (atMention == null) emptyList()
                else {
                    val q = atMention.second.trim().lowercase()
                    if (isBlockMention) {
                        val apps = state.blockedApps.map { it.appLabel.ifBlank { it.packageName } }
                            .ifEmpty { listOf("Facebook", "Instagram", "YouTube", "TikTok") }
                            .distinctBy { it.lowercase() }
                        apps.filter { q.isEmpty() || it.lowercase().contains(q) }
                            .take(6)
                            .map { Triple(it, "App", "$it ") }
                    } else {
                        state.tasks
                            .filter { it.status != TaskStatus.COMPLETED.name }
                            .filter { q.isEmpty() || it.title.lowercase().contains(q) }
                            .take(6)
                            .map { tk ->
                                val tag = if (inputText.trimStart().startsWith("/done", ignoreCase = true)) {
                                    "${tk.estimatedMinutes}m"
                                } else {
                                    "${tk.estimatedMinutes}m • tap to select"
                                }
                                Triple(tk.title, tag, "${tk.title} ")
                            }
                    }
                }
            }

            if (filteredSlashCommands.isNotEmpty() || mentionSuggestions.isNotEmpty()) {
                Surface(
                    color = palette.card,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.tealPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .testTag("coach_command_popup")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        if (filteredSlashCommands.isNotEmpty()) {
                            filteredSlashCommands.forEach { cmd ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            inputText = cmd.insertText
                                            forceSlashMenu = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                        .testTag("slash_cmd_${cmd.command.removePrefix("/")}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = cmd.command,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.tealPrimary
                                            )
                                            Text(
                                                text = cmd.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.textPrimary
                                            )
                                        }
                                        Text(
                                            text = cmd.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (cmd.mentionHint != MentionMode.NONE) {
                                        Text(
                                            text = "@",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.blueSecondary
                                        )
                                    }
                                }
                            }
                        } else if (atMention != null) {
                            mentionSuggestions.forEach { (label, meta, insertVal) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            inputText = inputText.substring(0, atMention.first + 1) + insertVal
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.tealPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val compactPlaceholder = if (isAssistant) {
                when (uiLang) {
                    UiLanguage.BANGLA -> "অ্যাপ, গান বা ছবি..."
                    UiLanguage.BANGLISH -> "App, song ba photo..."
                    UiLanguage.ENGLISH -> "Ask Assistant..."
                }
            } else {
                when (uiLang) {
                    UiLanguage.BANGLA -> "কমান্ড লিখুন বা / দিন..."
                    UiLanguage.BANGLISH -> "Command ba / likhun..."
                    UiLanguage.ENGLISH -> "Command or type /..."
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!isAssistant) {
                    Surface(
                        color = if (forceSlashMenu || slashQuery != null) palette.tealContainer else palette.card,
                        shape = CircleShape,
                        border = BorderStroke(
                            0.9.dp,
                            if (forceSlashMenu || slashQuery != null) palette.tealPrimary else palette.outline.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isBusy) {
                                forceSlashMenu = !forceSlashMenu
                            }
                            .testTag("ai_slash_menu_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "/",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.tealPrimary
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("ai_attach_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = "Attach photo or screenshot",
                        tint = if (attachedImageUri != null) palette.tealPrimary else palette.textSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Surface(
                    color = palette.card.copy(alpha = if (palette.isDark) 0.72f else 1f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(
                        width = if (isInputFocused) 1.35.dp else 0.9.dp,
                        color = if (isInputFocused) palette.tealPrimary else palette.tealPrimary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp, max = 96.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = compactPlaceholder,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = palette.textPrimary,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(palette.tealPrimary),
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { sendCurrentMessage() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isInputFocused = it.isFocused }
                                .testTag("ai_prompt_input")
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (isLiveListening) {
                            runCatching { speechRecognizer?.stopListening() }
                            isLiveListening = false
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                startInAppListening()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("ai_voice_input_button")
                ) {
                    Icon(
                        imageVector = if (isLiveListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (isLiveListening) "Stop voice input" else "Voice input",
                        tint = when {
                            isLiveListening -> palette.crimsonError
                            !isBusy -> palette.tealPrimary
                            else -> palette.textMuted
                        },
                        modifier = Modifier.size(21.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (canSend) Brush.linearGradient(listOf(palette.tealPrimary, palette.blueSecondary))
                            else Brush.linearGradient(listOf(palette.cardElevated, palette.cardElevated))
                        )
                        .clickable(enabled = canSend, onClick = sendCurrentMessage)
                        .testTag("ai_send_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send prompt to AI Coach",
                        tint = if (canSend) Color.White else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        val modeLabel = if (isAssistant) "Assistant" else "Coach"
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = palette.card,
            title = { Text("Clear $modeLabel chat history?", fontWeight = FontWeight.Bold) },
            text = { Text("This deletes saved $modeLabel messages on this device. Your other mode history, tasks, and routines stay safe.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearHistory()
                    },
                    modifier = Modifier.testTag("confirm_clear_coach_btn")
                ) {
                    Text("Clear", color = palette.crimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HeadmasterMessageBubble(
    message: CoachMessage,
    speakLabel: String,
    isAssistantMode: Boolean = false,
    showQuickActions: Boolean = true,
    onSpeak: () -> Unit,
    onStartFocusAction: () -> Unit,
    onOpenTasksAction: () -> Unit,
    onOpenBlockerAction: () -> Unit,
    onNavigateToTarget: (AppScreenTarget) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val bubbleShape = if (message.isUser) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }
    val bubbleBgBrush = if (message.isUser) {
        Brush.linearGradient(
            listOf(
                palette.tealPrimary.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
                palette.blueSecondary.copy(alpha = if (palette.isDark) 0.18f else 0.12f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                palette.cardElevated.copy(alpha = if (palette.isDark) 0.45f else 0.3f),
                palette.card
            )
        )
    }
    val borderBrush = Brush.verticalGradient(
        listOf(
            if (message.isUser) palette.tealPrimary.copy(alpha = 0.45f)
            else if (palette.isDark) Color.White.copy(alpha = 0.12f) else palette.outline.copy(alpha = 0.6f),
            if (message.isUser) palette.blueSecondary.copy(alpha = 0.2f) else palette.outline.copy(alpha = 0.2f)
        )
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.card),
        shape = bubbleShape,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (message.isUser) 40.dp else 0.dp,
                end = if (message.isUser) 0.dp else 12.dp
            )
            .border(0.75.dp, borderBrush, bubbleShape)
    ) {
        Column(
            modifier = Modifier
                .background(bubbleBgBrush)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (message.isUser) Icons.Default.Person else Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (message.isUser) palette.blueSecondary else palette.tealPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            message.isUser -> "YOU"
                            message.isOfflineFallback -> if (isAssistantMode) "ASSISTANT (OFFLINE)" else "COACH (OFFLINE)"
                            else -> if (isAssistantMode) "ASSISTANT (ONLINE)" else "AI COACH (ONLINE)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (message.isUser) palette.blueSecondary else if (message.isOfflineFallback) palette.amberWarning else palette.tealPrimary
                    )
                }
                if (!message.isUser) {
                    TextButton(
                        onClick = onSpeak,
                        modifier = Modifier.testTag("speak_msg_${message.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = speakLabel, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(speakLabel)
                    }
                }
            }
            if (message.isUser) {
                Text(message.text, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            } else {
                Text(
                    text = remember(message.text) { formatCoachMarkdown(message.text) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }
            if (!message.isUser && message.executedActions.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    message.executedActions.forEachIndexed { idx, action ->
                        val target = action.targetScreen
                        Surface(
                            color = palette.emeraldContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.75.dp, palette.emeraldSuccess.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .let { mod ->
                                    if (target != null) mod.clickable { onNavigateToTarget(target) } else mod
                                }
                                .testTag("executed_action_${message.id}_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.emeraldSuccess,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = action.summary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (target != null) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open ${target.name}",
                                        tint = palette.emeraldSuccess,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (showQuickActions) {
                val bubbleContext = LocalContext.current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isAssistantMode) {
                        AssistChip(
                            onClick = {
                                val cm = bubbleContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Assistant reply", message.text))
                                Toast.makeText(bubbleContext, "Copied", Toast.LENGTH_SHORT).show()
                            },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(15.dp)) },
                            label = { Text("Copy") },
                            modifier = Modifier.testTag("assistant_copy_${message.id}")
                        )
                        AssistChip(
                            onClick = {
                                runCatching {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, message.text)
                                    }
                                    bubbleContext.startActivity(Intent.createChooser(share, "Share message"))
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(15.dp)) },
                            label = { Text("Share") },
                            modifier = Modifier.testTag("assistant_share_${message.id}")
                        )
                        AssistChip(
                            onClick = {
                                val waIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, message.text)
                                    setPackage("com.whatsapp")
                                }
                                runCatching { bubbleContext.startActivity(waIntent) }
                                    .onFailure {
                                        val fallback = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, message.text)
                                        }
                                        runCatching {
                                            bubbleContext.startActivity(Intent.createChooser(fallback, "Send via"))
                                        }
                                    }
                            },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = palette.emeraldSuccess, modifier = Modifier.size(15.dp)) },
                            label = { Text("WhatsApp") },
                            modifier = Modifier.testTag("assistant_whatsapp_${message.id}")
                        )
                    } else {
                        AssistChip(
                            onClick = onStartFocusAction,
                            leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(15.dp)) },
                            label = { Text(strings.coachQuickFocusBtn) }
                        )
                        AssistChip(
                            onClick = onOpenTasksAction,
                            leadingIcon = { Icon(Icons.Default.Checklist, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(15.dp)) },
                            label = { Text(strings.coachQuickTasksBtn) }
                        )
                        AssistChip(
                            onClick = onOpenBlockerAction,
                            leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, tint = palette.amberWarning, modifier = Modifier.size(15.dp)) },
                            label = { Text(strings.coachQuickBlockerBtn) }
                        )
                    }
                }
            }
        }
    }
}

private fun formatCoachMarkdown(raw: String): AnnotatedString = buildAnnotatedString {
    val lines = raw.replace("\r\n", "\n").lines()
    lines.forEachIndexed { lineIdx, rawLine ->
        val trimmedStart = rawLine.trimStart()
        val (prefix, content, isHeading) = when {
            trimmedStart.startsWith("### ") -> Triple("", trimmedStart.removePrefix("### "), true)
            trimmedStart.startsWith("## ") -> Triple("", trimmedStart.removePrefix("## "), true)
            trimmedStart.startsWith("# ") -> Triple("", trimmedStart.removePrefix("# "), true)
            trimmedStart.startsWith("* ") -> Triple("• ", trimmedStart.removePrefix("* "), false)
            trimmedStart.startsWith("- ") -> Triple("• ", trimmedStart.removePrefix("- "), false)
            else -> Triple("", rawLine, false)
        }
        if (prefix.isNotEmpty()) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(prefix)
            }
        }
        if (isHeading) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                appendInlineMarkdown(content.replace("**", ""))
            }
        } else {
            appendInlineMarkdown(content)
        }
        if (lineIdx < lines.lastIndex) {
            append('\n')
        }
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(text: String) {
    var i = 0
    while (i < text.length) {
        if (text.startsWith("**", i)) {
            val end = text.indexOf("**", i + 2)
            if (end != -1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(text.substring(i + 2, end))
                }
                i = end + 2
                continue
            }
        }
        if (text[i] == '*' && (i + 1 < text.length && text[i + 1] != ' ')) {
            val end = text.indexOf('*', i + 1)
            if (end != -1) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(text.substring(i + 1, end))
                }
                i = end + 1
                continue
            }
        }
        append(text[i])
        i++
    }
}
