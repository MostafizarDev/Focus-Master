package com.example.blocker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import com.example.MainActivity
import com.example.data.local.EmergencyOverrideEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.UserSettings
import com.example.data.local.UserSettingsStore
import com.example.model.UiLanguage
import com.example.ui.theme.FocusCommanderTheme
import com.example.ui.theme.LocalFocusPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.ceil

class BlockedInterstitialActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val pkg = intent.getStringExtra(EXTRA_PKG).orEmpty()
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Restricted App"
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "Restricted under Discipline Mode"
        val isIronclad = intent.getBooleanExtra(EXTRA_IS_IRONCLAD, false)
        val maxDaily = if (isIronclad) IroncladChallengeEngine.IRONCLAD_DAILY_OVERRIDE_CAP else MAX_DAILY_OVERRIDES
        val cooldownMs = if (isIronclad) IroncladChallengeEngine.IRONCLAD_COOLDOWN_MILLIS else COOLDOWN_MS
        val initialWait = if (isIronclad) IroncladChallengeEngine.IRONCLAD_WAIT_SECONDS else WAIT_SECONDS

        val settingsStore = UserSettingsStore(this)
        setContent {
            val userSettings by settingsStore.settingsFlow.collectAsState(initial = UserSettings())
            val lang = userSettings.uiLanguage
            FocusCommanderTheme(
                themeStyle = userSettings.appThemeStyle,
                uiLanguage = lang
            ) {
                val palette = LocalFocusPalette.current
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val scope = rememberCoroutineScope()
                    var overrideReason by remember { mutableStateOf("") }
                    var confirmed by remember { mutableStateOf(false) }
                    var errorText by remember { mutableStateOf<String?>(null) }
                    var todayCount by remember { mutableIntStateOf(0) }
                    var lastOverrideAt by remember { mutableLongStateOf(0L) }
                    var lastOverrideReason by remember { mutableStateOf<String?>(null) }
                    var waitSecondsLeft by remember { mutableIntStateOf(initialWait) }
                    var cooldownSecondsLeft by remember { mutableIntStateOf(0) }
                    var statsLoaded by remember { mutableStateOf(false) }

                    LaunchedEffect(Unit) {
                        val (count, lastEntry) = withContext(Dispatchers.IO) {
                            val dao = FocusDatabase.getInstance(this@BlockedInterstitialActivity).proofAndRewardDao()
                            val c = dao.countOverridesSince(startOfTodayMillis())
                            val last = dao.getLastOverrideOnce()
                            c to last
                        }
                        todayCount = count
                        lastOverrideAt = lastEntry?.createdAtMillis ?: 0L
                        lastOverrideReason = lastEntry?.reason
                        statsLoaded = true
                    }

                    LaunchedEffect(statsLoaded, lastOverrideAt) {
                        if (!statsLoaded) return@LaunchedEffect
                        while (true) {
                            val now = System.currentTimeMillis()
                            val elapsed = if (lastOverrideAt > 0L) now - lastOverrideAt else cooldownMs
                            cooldownSecondsLeft = if (elapsed < cooldownMs) {
                                ceil((cooldownMs - elapsed) / 1000.0).toInt().coerceAtLeast(0)
                            } else {
                                0
                            }
                            if (cooldownSecondsLeft == 0 && waitSecondsLeft == 0) break
                            delay(1_000L)
                            if (waitSecondsLeft > 0) {
                                waitSecondsLeft--
                            }
                        }
                    }

                    val remainingToday = (maxDaily - todayCount).coerceAtLeast(0)
                    val limitReached = statsLoaded && remainingToday <= 0
                    val inCooldown = statsLoaded && cooldownSecondsLeft > 0
                    val canSubmitOverride = statsLoaded && !limitReached && !inCooldown && waitSecondsLeft == 0

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = when {
                                isIronclad && lang == UiLanguage.BANGLA -> "আয়রনক্ল্যাড জরুরি অডিট"
                                isIronclad -> "IRONCLAD EMERGENCY AUDIT"
                                lang == UiLanguage.BANGLA -> "জরুরি আনলক অডিট"
                                lang == UiLanguage.BANGLISH -> "EMERGENCY OVERRIDE AUDIT"
                                else -> "EMERGENCY OVERRIDE AUDIT"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.crimsonError
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "App: $label",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = when {
                                !statsLoaded -> "Checking daily override quota..."
                                limitReached -> "Daily override limit reached (0 of $maxDaily remaining today)."
                                inCooldown -> {
                                    val mins = ceil(cooldownSecondsLeft / 60.0).toInt().coerceAtLeast(1)
                                    "Cooldown active: wait ~${mins}m before next override ($remainingToday of $maxDaily left today)."
                                }
                                else -> "$remainingToday of $maxDaily overrides remaining today."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (limitReached || inCooldown) palette.crimsonError else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (waitSecondsLeft > 0 && !limitReached && !inCooldown) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { ((initialWait - waitSecondsLeft) / initialWait.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Pause and reconsider (${waitSecondsLeft}s)...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = overrideReason,
                            onValueChange = {
                                overrideReason = it.take(300)
                                errorText = null
                            },
                            enabled = !limitReached && !inCooldown,
                            label = {
                                Text(
                                    if (isIronclad) "Valid urgent reason (min 35 chars, 6+ words)"
                                    else "Required reason (min 10 chars, 2+ words)"
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("override_reason_input"),
                            minLines = 2
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = confirmed,
                                enabled = !limitReached && !inCooldown,
                                onCheckedChange = { confirmed = it },
                                modifier = Modifier.testTag("override_confirm_checkbox")
                            )
                            Text(
                                text = "I confirm this override will be permanently logged and reduce today's Focus Score.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (errorText != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(text = errorText!!, color = palette.crimsonError, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = {
                                startActivity(
                                    Intent(this@BlockedInterstitialActivity, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    }
                                )
                                finish()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("return_to_assigned_task_button")
                        ) {
                            Text(
                                when (lang) {
                                    UiLanguage.BANGLA -> "কাজে ফিরে যান"
                                    UiLanguage.BANGLISH -> "Kaje Fire Jan"
                                    UiLanguage.ENGLISH -> "Return to Assigned Task"
                                }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            enabled = canSubmitOverride,
                            onClick = {
                                val trimmed = overrideReason.trim()
                                if (isIronclad) {
                                    val strict = IroncladChallengeEngine.validateStrictReason(trimmed, lastOverrideReason, lang)
                                    if (!strict.isValid || !confirmed) {
                                        errorText = strict.errorMessage ?: "Please check the confirmation box."
                                        return@OutlinedButton
                                    }
                                } else if (!isValidOverrideReason(trimmed) || !confirmed) {
                                    errorText = "Enter a meaningful reason (10+ characters, at least 2 words) and check confirmation."
                                    return@OutlinedButton
                                }
                                scope.launch {
                                    val allowed = withContext(Dispatchers.IO) {
                                        val dao = FocusDatabase.getInstance(this@BlockedInterstitialActivity).proofAndRewardDao()
                                        val currentCount = dao.countOverridesSince(startOfTodayMillis())
                                        val lastTs = dao.getLastOverrideOnce()?.createdAtMillis ?: 0L
                                        val stillCooling = System.currentTimeMillis() - lastTs < cooldownMs
                                        if (currentCount >= maxDaily || stillCooling) {
                                            false
                                        } else {
                                            dao.insertEmergencyOverride(
                                                EmergencyOverrideEntity(
                                                    targetPackageName = pkg,
                                                    targetAppLabel = label,
                                                    reason = trimmed,
                                                    grantedMinutes = 5
                                                )
                                            )
                                            true
                                        }
                                    }
                                    if (!allowed) {
                                        errorText = "Override limit or cooldown active."
                                        return@launch
                                    }
                                    if (pkg.isNotBlank()) {
                                        AppMonitorService.grantTemporaryOverride(pkg, durationMinutes = 5)
                                        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
                                        if (launchIntent != null) {
                                            startActivity(launchIntent)
                                        }
                                    }
                                    finish()
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.crimsonError),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_emergency_override_button")
                        ) {
                            val btnText = when {
                                limitReached -> "Daily Limit Reached"
                                inCooldown -> "Cooldown Active"
                                waitSecondsLeft > 0 -> "Wait ${waitSecondsLeft}s to Override"
                                else -> "Log Override & Grant 5 Min"
                            }
                            Text(btnText)
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_PKG = "extra_pkg"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_REASON = "extra_reason"
        const val EXTRA_IS_IRONCLAD = "extra_is_ironclad"
        const val MAX_DAILY_OVERRIDES = 3
        const val COOLDOWN_MS = 15 * 60_000L
        const val WAIT_SECONDS = 10

        fun isValidOverrideReason(raw: String): Boolean {
            val trimmed = raw.trim()
            if (trimmed.length < 10) return false
            val distinctChars = trimmed.filterNot { it.isWhitespace() }.lowercase().toSet().size
            if (distinctChars < 4) return false
            val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
            return words.size >= 2
        }

        private fun startOfTodayMillis(): Long {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }
    }
}
