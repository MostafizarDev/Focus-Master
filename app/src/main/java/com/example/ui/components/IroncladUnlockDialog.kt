package com.example.ui.components

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ai.OverrideJudgeVerdict
import com.example.blocker.IroncladChallengeEngine
import com.example.data.local.UserSettings
import com.example.model.UiLanguage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFocusPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private object NoPasteTextToolbar : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden
    override fun hide() = Unit
    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) = Unit
}

/**
 * Heavy 4-step friction dialog for Ironclad Mode:
 * 1. 45-second pause countdown (pauses if app moves to background).
 * 2. 3 math problems + 14-char random security code typed manually (paste blocked).
 * 3. Valid reason (strict local anti-gibberish/vague check + optional AI Excuse Judge).
 * 4. Accountability Partner PIN (if set) + Device Biometric/PIN verification.
 */
@Composable
fun IroncladUnlockDialog(
    visible: Boolean,
    actionLabel: String,
    settings: UserSettings,
    previousReason: String? = null,
    onJudgeReason: (suspend (String) -> OverrideJudgeVerdict?)? = null,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val lang = settings.uiLanguage

    var step by remember(visible, actionLabel) { mutableIntStateOf(1) }
    var isResumed by remember(visible) { mutableStateOf(true) }
    var secondsLeft by remember(visible, actionLabel) { mutableIntStateOf(IroncladChallengeEngine.IRONCLAD_WAIT_SECONDS) }

    val mathProblems = remember(visible, actionLabel) { IroncladChallengeEngine.generateMathProblems(3) }
    var mathAns0 by remember(visible, actionLabel) { mutableStateOf("") }
    var mathAns1 by remember(visible, actionLabel) { mutableStateOf("") }
    var mathAns2 by remember(visible, actionLabel) { mutableStateOf("") }

    val securityCode = remember(visible, actionLabel) { IroncladChallengeEngine.generateSecurityCode() }
    var typedCode by remember(visible, actionLabel) { mutableStateOf("") }

    var reasonText by remember(visible, actionLabel) { mutableStateOf("") }
    var isJudgingAi by remember(visible, actionLabel) { mutableStateOf(false) }

    var partnerPinInput by remember(visible, actionLabel) { mutableStateOf("") }
    val requiresPartnerPin = remember(settings) { IroncladChallengeEngine.hasPartnerPin(settings) }
    val hasDeviceCredential = remember(context, visible) { canAuthenticateWithDevice(context) }

    var errorText by remember(visible, actionLabel, step) { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner, visible) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) isResumed = false
            if (event == Lifecycle.Event.ON_RESUME) isResumed = true
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(visible, step, isResumed) {
        if (visible && step == 1 && isResumed && secondsLeft > 0) {
            while (secondsLeft > 0 && isResumed) {
                delay(1_000L)
                if (isResumed) secondsLeft--
            }
        }
    }

    val keyguard = remember(context) { context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }
    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onUnlocked()
        } else {
            errorText = when (lang) {
                UiLanguage.BANGLA -> "চালিয়ে যেতে ডিভাইস লক ভেরিফাই করতে হবে।"
                UiLanguage.BANGLISH -> "Continue korte device lock verify korte hobe."
                UiLanguage.ENGLISH -> "Device verification is required to continue."
            }
        }
    }

    fun triggerFinalUnlock() {
        errorText = null
        if (requiresPartnerPin) {
            val ok = IroncladChallengeEngine.verifyPartnerPin(
                partnerPinInput.trim(),
                settings.partnerPinSalt,
                settings.partnerPinHash
            )
            if (!ok) {
                errorText = when (lang) {
                    UiLanguage.BANGLA -> "পার্টনার পিন ভুল হয়েছে।"
                    UiLanguage.BANGLISH -> "Partner PIN bhul hoyeche."
                    UiLanguage.ENGLISH -> "Incorrect Accountability Partner PIN."
                }
                return
            }
        }
        if (!hasDeviceCredential) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onUnlocked()
            return
        }
        val activity = context.findFragmentActivity()
        val launched = if (activity != null) {
            launchDeviceBiometricPrompt(
                activity = activity,
                title = "Ironclad Verification",
                subtitle = actionLabel,
                onSuccess = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onUnlocked()
                },
                onError = { errorText = it }
            )
        } else false

        if (!launched) {
            @Suppress("DEPRECATION")
            val intent = keyguard?.createConfirmDeviceCredentialIntent("Ironclad Verification", actionLabel)
            if (intent != null) {
                runCatching { credentialLauncher.launch(intent) }
                    .onFailure { errorText = "Unable to open device lock screen." }
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onUnlocked()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.card,
            tonalElevation = 6.dp,
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .border(1.5.dp, palette.crimsonError.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                .testTag("ironclad_unlock_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .animateContentSize(animationSpec = tween(durationMillis = 220))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompactIconBadge(
                        icon = Icons.Default.GppGood,
                        accent = palette.crimsonError,
                        sizeDp = 38,
                        iconSizeDp = 20
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (lang) {
                                UiLanguage.BANGLA -> "আয়রনক্ল্যাড ভেরিফিকেশন"
                                UiLanguage.BANGLISH -> "Ironclad Security Lock"
                                UiLanguage.ENGLISH -> "Ironclad Security Lock"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Surface(
                        color = palette.crimsonError.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$step / 4",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.crimsonError,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                val animatedStepProgress by animateFloatAsState(
                    targetValue = step / 4f,
                    animationSpec = tween(durationMillis = 280),
                    label = "ironclad_step_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedStepProgress },
                    color = palette.crimsonError,
                    trackColor = palette.outline.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(220)))
                            .togetherWith(slideOutHorizontally(tween(180)) { -it / 6 } + fadeOut(tween(160)))
                    },
                    label = "ironclad_step_content"
                ) { activeStep ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (activeStep) {
                    1 -> {
                        Text(
                            text = when (lang) {
                                UiLanguage.BANGLA -> "ধাপ ১: এক মুহূর্ত থামুন ও ভাবুন"
                                UiLanguage.BANGLISH -> "Step 1: Ektu Thamo ar Bhabo"
                                UiLanguage.ENGLISH -> "Step 1: Pause & Reconsider"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = when (lang) {
                                UiLanguage.BANGLA -> "আয়রনক্ল্যাড সুরক্ষা বদলানোর আগে ৪৫ সেকেন্ড অপেক্ষা করতে হবে। অ্যাপ থেকে বের হলে কাউন্টডাউন থেমে থাকবে।"
                                UiLanguage.BANGLISH -> "Ironclad lock khulte age 45 second wait korte hobe. App theke ber hole countdown theme thakbe."
                                UiLanguage.ENGLISH -> "Wait 45 seconds before changing Ironclad protection. Leaving this screen pauses the timer."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.canvas)
                                .padding(vertical = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (secondsLeft > 0) "${secondsLeft}s" else "0s",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (secondsLeft > 0) palette.amberWarning else palette.emeraldSuccess
                            )
                        }
                        LinearProgressIndicator(
                            progress = {
                                ((IroncladChallengeEngine.IRONCLAD_WAIT_SECONDS - secondsLeft) /
                                    IroncladChallengeEngine.IRONCLAD_WAIT_SECONDS.toFloat()).coerceIn(0f, 1f)
                            },
                            color = if (secondsLeft == 0) palette.emeraldSuccess else palette.amberWarning,
                            trackColor = palette.outline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        CommandPrimaryButton(
                            text = if (secondsLeft > 0) "${secondsLeft}s" else when (lang) {
                                UiLanguage.BANGLA -> "পরবর্তী ধাপে যান"
                                UiLanguage.BANGLISH -> "Poroborti Dhap-e Jao"
                                UiLanguage.ENGLISH -> "Continue to Step 2"
                            },
                            enabled = secondsLeft == 0,
                            onClick = { step = 2 },
                            modifier = Modifier.fillMaxWidth().testTag("ironclad_step1_next")
                        )
                    }

                    2 -> {
                        Text(
                            text = when (lang) {
                                UiLanguage.BANGLA -> "ধাপ ২: অঙ্ক সমাধান ও কোড টাইপ"
                                UiLanguage.BANGLISH -> "Step 2: Math Solve ar Code Type"
                                UiLanguage.ENGLISH -> "Step 2: Solve Math & Type Code"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        val answers = listOf(mathAns0, mathAns1, mathAns2)
                        val setters: List<(String) -> Unit> = listOf(
                            { mathAns0 = it },
                            { mathAns1 = it },
                            { mathAns2 = it }
                        )
                        mathProblems.forEachIndexed { idx, problem ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = problem.prompt,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = answers[idx],
                                    onValueChange = { raw ->
                                        setters[idx](raw.filter { it.isDigit() || it == '-' }.take(5))
                                        errorText = null
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(104.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(2.dp))
                        Surface(
                            color = palette.canvas,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.outline, RoundedCornerShape(12.dp))
                        ) {
                            Text(
                                text = securityCode,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.tealPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                        CompositionLocalProvider(LocalTextToolbar provides NoPasteTextToolbar) {
                            OutlinedTextField(
                                value = typedCode,
                                onValueChange = { next ->
                                    // Reject pasted multi-character bursts
                                    if (next.length - typedCode.length > 1) {
                                        errorText = when (lang) {
                                            UiLanguage.BANGLA -> "কপি-পেস্ট কাজ করবে না, হাতে টাইপ করুন।"
                                            UiLanguage.BANGLISH -> "Copy-paste cholbe na, hate type koro."
                                            UiLanguage.ENGLISH -> "Paste is disabled. Type the code manually."
                                        }
                                        return@OutlinedTextField
                                    }
                                    typedCode = IroncladChallengeEngine.normalizeCode(next).take(securityCode.length)
                                    errorText = null
                                },
                                singleLine = true,
                                label = {
                                    Text(
                                        when (lang) {
                                            UiLanguage.BANGLA -> "উপরের কোডটি হাতে টাইপ করুন"
                                            UiLanguage.BANGLISH -> "Uporer code ta hate type koro"
                                            UiLanguage.ENGLISH -> "Type the exact code above (no paste)"
                                        }
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                    autoCorrectEnabled = false
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("ironclad_code_input")
                            )
                        }
                        CommandPrimaryButton(
                            text = when (lang) {
                                UiLanguage.BANGLA -> "যাচাই করে এগিয়ে যান"
                                UiLanguage.BANGLISH -> "Verify Kore Egie Jao"
                                UiLanguage.ENGLISH -> "Verify & Continue"
                            },
                            onClick = {
                                val parsed = listOf(mathAns0, mathAns1, mathAns2).map { it.toIntOrNull() }
                                val mathOk = mathProblems.indices.all { parsed[it] == mathProblems[it].answer }
                                val codeOk = IroncladChallengeEngine.normalizeCode(typedCode) == securityCode
                                when {
                                    !mathOk -> errorText = when (lang) {
                                        UiLanguage.BANGLA -> "সবগুলো অঙ্কের উত্তর ঠিক করে দিন।"
                                        UiLanguage.BANGLISH -> "Sob math answer thik kore dao."
                                        UiLanguage.ENGLISH -> "One or more math answers are incorrect."
                                    }
                                    !codeOk -> errorText = when (lang) {
                                        UiLanguage.BANGLA -> "সিকিউরিটি কোড হুবহু মেলেনি।"
                                        UiLanguage.BANGLISH -> "Security code ta hubohu mele ni."
                                        UiLanguage.ENGLISH -> "Security code does not match exactly."
                                    }
                                    else -> {
                                        errorText = null
                                        step = 3
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("ironclad_step2_next")
                        )
                    }

                    3 -> {
                        Text(
                            text = when (lang) {
                                UiLanguage.BANGLA -> "ধাপ ৩: আসল ও বৈধ কারণ লিখুন"
                                UiLanguage.BANGLISH -> "Step 3: Valid o Asol Karon Likho"
                                UiLanguage.ENGLISH -> "Step 3: Explain Your Real Reason"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = when (lang) {
                                UiLanguage.BANGLA -> "কাজ, পড়াশোনা/রেজাল্ট বা পরিবারের আসল কারণ (বাংলা/বাংলিশেও) গ্রহণ হবে। ভুয়া বা সাধারণ অজুহাত ('এমনি', 'বোর লাগছে', 'asdf') বাতিল হবে।"
                                UiLanguage.BANGLISH -> "Kaj, porashona/result ba family er asol karon (Banglish eo) accept hobe. Fake ba durbol ojuhat ('emni', 'bore lagche', 'asdf') reject hobe."
                                UiLanguage.ENGLISH -> "Genuine work, exam/study, or family reasons are accepted (Banglish typos are fine). Vague, fake, or gibberish excuses are rejected."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        OutlinedTextField(
                            value = reasonText,
                            onValueChange = {
                                reasonText = it.take(320)
                                errorText = null
                            },
                            minLines = 3,
                            label = {
                                Text(
                                    when (lang) {
                                        UiLanguage.BANGLA -> "কমপক্ষে ৩৫ অক্ষর ও ৬ শব্দে লিখুন"
                                        UiLanguage.BANGLISH -> "Kompokkhe 35 okkhor o 6 shobde likho"
                                        UiLanguage.ENGLISH -> "Specific reason (min 35 chars, 6+ words)"
                                    }
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("ironclad_reason_input")
                        )
                        Text(
                            text = "${reasonText.trim().length} / 35",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (reasonText.trim().length >= 35) palette.emeraldSuccess else palette.textSecondary
                        )
                        if (isJudgingAi) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = when (lang) {
                                        UiLanguage.BANGLA -> "AI কোচ আপনার কারণ যাচাই করছে..."
                                        UiLanguage.BANGLISH -> "AI Coach tomar karon verify korche..."
                                        UiLanguage.ENGLISH -> "AI Coach is evaluating your reason..."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.tealPrimary
                                )
                            }
                        }
                        CommandPrimaryButton(
                            text = when (lang) {
                                UiLanguage.BANGLA -> "কারণ যাচাই করুন"
                                UiLanguage.BANGLISH -> "Karon Verify Koro"
                                UiLanguage.ENGLISH -> "Validate Reason"
                            },
                            enabled = !isJudgingAi,
                            onClick = {
                                val localCheck = IroncladChallengeEngine.validateStrictReason(
                                    raw = reasonText,
                                    previousReason = previousReason,
                                    lang = lang
                                )
                                if (!localCheck.isValid) {
                                    errorText = localCheck.errorMessage
                                    return@CommandPrimaryButton
                                }
                                if (onJudgeReason == null || settings.offlineCoachOnly) {
                                    errorText = null
                                    step = 4
                                } else {
                                    scope.launch {
                                        isJudgingAi = true
                                        errorText = null
                                        val verdict = runCatching { onJudgeReason(reasonText.trim()) }.getOrNull()
                                        isJudgingAi = false
                                        if (verdict != null && !verdict.approved) {
                                            errorText = verdict.feedback
                                        } else {
                                            step = 4
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("ironclad_step3_next")
                        )
                    }

                    else -> {
                        Text(
                            text = when (lang) {
                                UiLanguage.BANGLA -> "ধাপ ৪: চূড়ান্ত নিশ্চিতকরণ"
                                UiLanguage.BANGLISH -> "Step 4: Final Verification"
                                UiLanguage.ENGLISH -> "Step 4: Final Verification"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        if (requiresPartnerPin) {
                            OutlinedTextField(
                                value = partnerPinInput,
                                onValueChange = { raw ->
                                    partnerPinInput = raw.filter { it.isDigit() }.take(8)
                                    errorText = null
                                },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                label = {
                                    Text(
                                        when (lang) {
                                            UiLanguage.BANGLA -> "অ্যাকাউন্টেবিলিটি পার্টনার পিন"
                                            UiLanguage.BANGLISH -> "Accountability Partner PIN"
                                            UiLanguage.ENGLISH -> "Accountability Partner PIN"
                                        }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("ironclad_partner_pin_input")
                            )
                        }
                        Text(
                            text = if (hasDeviceCredential) {
                                when (lang) {
                                    UiLanguage.BANGLA -> "শেষ ধাপ হিসেবে আপনার ফোনের ফিঙ্গারপ্রিন্ট বা পিন দিন।"
                                    UiLanguage.BANGLISH -> "Shesh dhap hishebe phone er fingerprint ba PIN dao."
                                    UiLanguage.ENGLISH -> "Confirm with your phone's fingerprint, face, or screen lock PIN."
                                }
                            } else {
                                when (lang) {
                                    UiLanguage.BANGLA -> "চূড়ান্ত বাটনে চাপলে পরিবর্তনটি কার্যকর হবে।"
                                    UiLanguage.BANGLISH -> "Confirm korle change ta apply hobe."
                                    UiLanguage.ENGLISH -> "Confirm below to apply this change."
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        CommandPrimaryButton(
                            text = if (hasDeviceCredential) {
                                when (lang) {
                                    UiLanguage.BANGLA -> "বায়োমেট্রিক / পিন দিয়ে আনলক"
                                    UiLanguage.BANGLISH -> "Biometric / PIN diye Unlock"
                                    UiLanguage.ENGLISH -> "Verify & Unlock"
                                }
                            } else {
                                when (lang) {
                                    UiLanguage.BANGLA -> "আনলক নিশ্চিত করুন"
                                    UiLanguage.BANGLISH -> "Unlock Confirm Koro"
                                    UiLanguage.ENGLISH -> "Confirm Unlock"
                                }
                            },
                            icon = if (hasDeviceCredential) Icons.Default.Fingerprint else Icons.Default.VerifiedUser,
                            onClick = ::triggerFinalUnlock,
                            modifier = Modifier.fillMaxWidth().testTag("ironclad_step4_confirm")
                        )
                    }
                }
                }
                }

                AnimatedVisibility(
                    visible = !errorText.isNullOrBlank(),
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                ) {
                    val msg = errorText ?: ""
                    if (msg.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.crimsonError.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = palette.crimsonError,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.crimsonError
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("ironclad_cancel_btn")
                    ) {
                        Text(
                            when (lang) {
                                UiLanguage.BANGLA -> "বাতিল করুন (লক থাকুক)"
                                UiLanguage.BANGLISH -> "Cancel (Lock Thakuk)"
                                UiLanguage.ENGLISH -> "Cancel (Stay Locked)"
                            },
                            color = palette.tealPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
