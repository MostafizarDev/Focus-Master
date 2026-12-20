package com.example.ui.components

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import kotlinx.coroutines.delay

tailrec fun Context?.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

fun canAuthenticateWithDevice(context: Context): Boolean {
    val keyguardSecure = runCatching {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        km?.isDeviceSecure == true
    }.getOrDefault(false)
    if (keyguardSecure) return true
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val status = runCatching {
            BiometricManager.from(context).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        }.getOrDefault(BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE)
        return status == BiometricManager.BIOMETRIC_SUCCESS
    }
    return false
}

/**
 * Launches a BiometricPrompt accepting biometrics or device PIN/pattern/password.
 * Returns true if the prompt was dispatched, or false if the caller should fall back.
 */
fun launchDeviceBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
): Boolean {
    return runCatching {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        onError(errString.toString().ifBlank { "Authentication failed." })
                    }
                }

                override fun onAuthenticationFailed() {
                    onError("Not recognized. Please try again.")
                }
            }
        )
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        prompt.authenticate(builder.build())
        true
    }.getOrDefault(false)
}

/**
 * Friction guard for Strict / Hard discipline mode:
 * - When a device screen lock (biometric/PIN/pattern) exists, verification is required
 *   with no timer bypass.
 * - When no screen lock is configured on the device, requires a deliberate 15-second cooldown.
 */
@Composable
fun StrictGuardUnlockDialog(
    visible: Boolean,
    actionLabel: String,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current

    val keyguard = remember(context) {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    val hasDeviceCredential = remember(context, visible) {
        canAuthenticateWithDevice(context)
    }
    var authError by remember(visible, actionLabel) { mutableStateOf<String?>(null) }

    var secondsLeft by remember(visible, actionLabel) { mutableIntStateOf(15) }
    LaunchedEffect(visible, actionLabel, hasDeviceCredential) {
        if (!hasDeviceCredential) {
            secondsLeft = 15
            while (secondsLeft > 0) {
                delay(1_000L)
                secondsLeft--
            }
        }
    }

    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onUnlocked()
        } else {
            authError = "Verification required to continue."
        }
    }

    val triggerVerification: () -> Unit = {
        authError = null
        val fragmentActivity = context.findFragmentActivity()
        val launched = if (fragmentActivity != null) {
            launchDeviceBiometricPrompt(
                activity = fragmentActivity,
                title = strings.strictLockTitle,
                subtitle = actionLabel,
                onSuccess = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onUnlocked()
                },
                onError = { authError = it }
            )
        } else {
            false
        }
        if (!launched) {
            @Suppress("DEPRECATION")
            val intent = keyguard?.createConfirmDeviceCredentialIntent(
                strings.strictLockTitle,
                actionLabel
            )
            if (intent != null) {
                runCatching { credentialLauncher.launch(intent) }
                    .onFailure { authError = "Unable to open device lock screen." }
            } else {
                authError = "Unable to open device lock screen."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = palette.crimsonError)
                Text(strings.strictLockTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasDeviceCredential) {
                        "Verify your fingerprint, face, or device PIN to continue ($actionLabel)."
                    } else {
                        "${strings.strictLockDesc} ($actionLabel)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                if (!hasDeviceCredential) {
                    LinearProgressIndicator(
                        progress = { ((15 - secondsLeft) / 15f).coerceIn(0f, 1f) },
                        color = if (secondsLeft == 0) palette.emeraldSuccess else palette.amberWarning,
                        trackColor = palette.outline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = if (secondsLeft > 0) {
                            strings.strictLockCooldownFormat.format(secondsLeft)
                        } else {
                            strings.strictLockReady
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (secondsLeft == 0) palette.emeraldSuccess else palette.amberWarning,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Tip: Set a phone screen lock in Android Settings for PIN/biometric protection.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                if (!authError.isNullOrBlank()) {
                    Text(
                        text = authError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.crimsonError
                    )
                }
            }
        },
        confirmButton = {
            if (hasDeviceCredential) {
                CommandPrimaryButton(
                    text = strings.strictLockUsePinBtn,
                    icon = Icons.Default.Fingerprint,
                    onClick = triggerVerification,
                    modifier = Modifier.testTag("strict_guard_verify_btn")
                )
            } else {
                CommandPrimaryButton(
                    text = if (secondsLeft > 0) "${secondsLeft}s" else strings.strictLockConfirmBtn,
                    enabled = secondsLeft == 0,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUnlocked()
                    },
                    modifier = Modifier.testTag("strict_guard_confirm_btn")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.proofCancelBtn)
            }
        }
    )
}

/**
 * Full-screen optional biometric/PIN app lock gate shown when App Lock is enabled.
 */
@Composable
fun AppLockOverlay(
    visible: Boolean,
    onUnlocked: () -> Unit
) {
    if (!visible) return

    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val haptic = LocalHapticFeedback.current
    val hasCredential = remember(context, visible) { canAuthenticateWithDevice(context) }
    var errorText by remember(visible) { mutableStateOf<String?>(null) }

    val keyguard = remember(context) {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onUnlocked()
        }
    }

    val promptUnlock: () -> Unit = {
        errorText = null
        val fragmentActivity = context.findFragmentActivity()
        val launched = if (fragmentActivity != null) {
            launchDeviceBiometricPrompt(
                activity = fragmentActivity,
                title = "Unlock Focus Master",
                subtitle = "Confirm your identity to access your tasks and controls",
                onSuccess = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onUnlocked()
                },
                onError = { errorText = it }
            )
        } else {
            false
        }
        if (!launched) {
            @Suppress("DEPRECATION")
            val intent = keyguard?.createConfirmDeviceCredentialIntent(
                "Unlock Focus Master",
                "Confirm your device lock to continue"
            )
            if (intent != null) {
                runCatching { credentialLauncher.launch(intent) }
                    .onFailure { errorText = "Unable to open lock screen." }
            }
        }
    }

    LaunchedEffect(visible, hasCredential) {
        if (!visible) return@LaunchedEffect
        if (!hasCredential) {
            onUnlocked()
        } else {
            delay(180L)
            promptUnlock()
        }
    }

    BackHandler(enabled = visible) {
        // Keep lock overlay active until authenticated.
    }

    Surface(
        color = palette.canvas,
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_lock_overlay")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.tealPrimary.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            CommandGlassCard(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactIconBadge(
                        icon = Icons.Default.Shield,
                        accent = palette.tealPrimary,
                        sizeDp = 56,
                        iconSizeDp = 28
                    )
                    Text(
                        text = "Focus Master",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Locked for your privacy. Verify with fingerprint, face, or PIN to continue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    if (!errorText.isNullOrBlank()) {
                        Text(
                            text = errorText!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.crimsonError,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    CommandPrimaryButton(
                        text = "Unlock with Biometric / PIN",
                        icon = Icons.Default.Fingerprint,
                        onClick = promptUnlock,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_lock_unlock_btn")
                    )
                }
            }
        }
    }
}
