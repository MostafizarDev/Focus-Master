package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.blocker.IroncladChallengeEngine
import com.example.data.local.UserSettings
import com.example.model.UiLanguage
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFocusPalette

private fun formatLimitLabel(minutes: Int, lang: UiLanguage): String = when {
    minutes <= 0 -> when (lang) {
        UiLanguage.BANGLA -> "বন্ধ"
        else -> "Off"
    }
    minutes == 60 -> "1h"
    minutes == 90 -> "1.5h"
    minutes == 120 -> "2h"
    else -> "${minutes}m"
}

@Composable
fun DailySocialQuotaBar(
    usedMinutes: Int,
    limitMinutes: Int,
    lang: UiLanguage,
    modifier: Modifier = Modifier
) {
    if (limitMinutes <= 0) return
    val palette = LocalFocusPalette.current
    val ratio = (usedMinutes.toFloat() / limitMinutes.toFloat()).coerceIn(0f, 1f)
    val accent = when {
        ratio >= 1f -> palette.crimsonError
        ratio >= 0.8f -> palette.amberWarning
        else -> palette.tealPrimary
    }
    val remaining = (limitMinutes - usedMinutes).coerceAtLeast(0)
    Surface(
        color = accent.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                    Text(
                        text = when (lang) {
                            UiLanguage.BANGLA -> "দৈনিক সোশ্যাল লিমিট"
                            UiLanguage.BANGLISH -> "Daily Social Limit"
                            UiLanguage.ENGLISH -> "Daily Social Limit"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = if (remaining == 0) {
                        when (lang) {
                            UiLanguage.BANGLA -> "${usedMinutes}/${limitMinutes}মি • লকড"
                            UiLanguage.BANGLISH -> "${usedMinutes}/${limitMinutes}m • Locked"
                            UiLanguage.ENGLISH -> "${usedMinutes}/${limitMinutes}m • Locked"
                        }
                    } else {
                        "${usedMinutes}/${limitMinutes}m (${remaining}m)"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            LinearProgressIndicator(
                progress = { ratio },
                color = accent,
                trackColor = palette.outline.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
fun IroncladVaultCard(
    settings: UserSettings,
    todaySocialMinutes: Int,
    onSelectGlobalLimit: (Int) -> Unit,
    onStartTimedLockHours: (Int) -> Unit,
    onStartLockUntilMidnight: () -> Unit,
    onToggleUntilMandatoryDone: (Boolean) -> Unit,
    onToggleAntiTamper: (Boolean) -> Unit,
    onOpenPartnerPinDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusPalette.current
    val lang = settings.uiLanguage
    val now = System.currentTimeMillis()
    val lockRemaining = IroncladChallengeEngine.formatRemainingLock(settings.ironcladLockUntilMillis, now, lang)
    val hasPin = IroncladChallengeEngine.hasPartnerPin(settings)
    val isIronclad = IroncladChallengeEngine.isIroncladActive(settings, now)

    CommandGlassCard(
        borderColor = if (isIronclad) palette.crimsonError.copy(alpha = 0.55f) else palette.amberWarning.copy(alpha = 0.35f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ironclad_vault_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                CompactIconBadge(
                    icon = Icons.Default.GppGood,
                    accent = palette.crimsonError,
                    sizeDp = 36,
                    iconSizeDp = 20
                )
                Column {
                    Text(
                        text = when (lang) {
                            UiLanguage.BANGLA -> "আয়রনক্ল্যাড ভল্ট ও দৈনিক সীমা"
                            UiLanguage.BANGLISH -> "Ironclad Vault & Daily Limit"
                            UiLanguage.ENGLISH -> "Ironclad Vault & Daily Limits"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = when (lang) {
                            UiLanguage.BANGLA -> "সময় শেষ হলে ৪-ধাপের কঠোর যাচাই ছাড়া খোলা যাবে না"
                            UiLanguage.BANGLISH -> "Limit শেষ হলে 4-step কঠোর lock পার হতে হবে"
                            UiLanguage.ENGLISH -> "Enforces 4-step friction when limits or locks are active"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
            if (lockRemaining.isNotBlank()) {
                StatusPill(text = lockRemaining, accent = palette.crimsonError, icon = Icons.Default.Lock)
            }
        }

        // Global Daily Social Limit
        Text(
            text = when (lang) {
                UiLanguage.BANGLA -> "দৈনিক মোট সোশ্যাল মিডিয়া লিমিট"
                UiLanguage.BANGLISH -> "Daily মোট Social Limit"
                UiLanguage.ENGLISH -> "Global Daily Social Limit"
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0, 15, 30, 45, 60, 90, 120).forEach { mins ->
                val selected = settings.dailySocialLimitMinutes == mins
                FilterChip(
                    selected = selected,
                    onClick = { onSelectGlobalLimit(mins) },
                    label = { Text(formatLimitLabel(mins, lang)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (mins == 0) palette.tealContainer else palette.crimsonContainer,
                        selectedLabelColor = if (mins == 0) palette.tealPrimary else palette.crimsonError
                    ),
                    modifier = Modifier.testTag("global_social_limit_$mins")
                )
            }
        }
        if (settings.dailySocialLimitMinutes > 0) {
            DailySocialQuotaBar(
                usedMinutes = todaySocialMinutes,
                limitMinutes = settings.dailySocialLimitMinutes,
                lang = lang
            )
        }

        HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))

        // Timed Ironclad Lockout
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.LockClock, contentDescription = null, tint = palette.crimsonError, modifier = Modifier.size(16.dp))
            Text(
                text = when (lang) {
                    UiLanguage.BANGLA -> "সময়ভিত্তিক আয়রনক্ল্যাড লক চালু করুন"
                    UiLanguage.BANGLISH -> "Timed Ironclad Lock চালু করো"
                    UiLanguage.ENGLISH -> "Start Timed Ironclad Lockout"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(2, 4, 8).forEach { hrs ->
                CommandTonalButton(
                    text = "${hrs}h",
                    accent = palette.crimsonError,
                    onClick = { onStartTimedLockHours(hrs) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ironclad_lock_${hrs}h")
                )
            }
            CommandTonalButton(
                text = when (lang) {
                    UiLanguage.BANGLA -> "রাত ১২টা"
                    else -> "Midnight"
                },
                accent = palette.crimsonError,
                onClick = onStartLockUntilMidnight,
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("ironclad_lock_midnight")
            )
        }

        HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))

        // Lock until mandatory tasks done
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.TaskAlt, contentDescription = null, tint = palette.amberWarning, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = when (lang) {
                            UiLanguage.BANGLA -> "জরুরি কাজ শেষ না হওয়া পর্যন্ত লক"
                            UiLanguage.BANGLISH -> "Mandatory কাজ শেষ না হওয়া পর্যন্ত Lock"
                            UiLanguage.ENGLISH -> "Lock until mandatory tasks done"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = when (lang) {
                            UiLanguage.BANGLA -> "সব ম্যান্ডেটরি টাস্ক বাকি থাকলে আয়রনক্ল্যাড চালু থাকবে"
                            UiLanguage.BANGLISH -> "কোনো mandatory task বাকি থাকলে Ironclad active থাকবে"
                            UiLanguage.ENGLISH -> "Keeps Ironclad active while any mandatory task is pending"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
            Switch(
                checked = settings.ironcladUntilMandatoryDone,
                onCheckedChange = onToggleUntilMandatoryDone,
                modifier = Modifier.testTag("ironclad_until_mandatory_switch")
            )
        }

        // Anti-Tamper Settings Guard
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = palette.crimsonError, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = when (lang) {
                            UiLanguage.BANGLA -> "অ্যান্টি-ট্যাম্পার সেটিংস গার্ড"
                            UiLanguage.BANGLISH -> "Anti-Tamper Settings Guard"
                            UiLanguage.ENGLISH -> "Anti-Tamper Settings Guard"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = when (lang) {
                            UiLanguage.BANGLA -> "লক অবস্থায় ফোন Settings ও Installer খুলতে যাচাই লাগবে (সিস্টেম লেভেলে ফোর্স-স্টপ আটকানো Android-এ সীমাবদ্ধ)"
                            UiLanguage.BANGLISH -> "Lock থাকা অবস্থায় Settings/Installer খুলতে verify লাগবে (Android সিস্টেমের OS-level force-stop ছাড়া)"
                            UiLanguage.ENGLISH -> "Guards Settings & Package Installer while locked. Standard Android may still allow OS-level recovery."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
            Switch(
                checked = settings.ironcladAntiTamperSettings,
                onCheckedChange = onToggleAntiTamper,
                modifier = Modifier.testTag("ironclad_antitamper_switch")
            )
        }

        // Accountability Partner PIN
        CommandTonalButton(
            text = if (hasPin) {
                when (lang) {
                    UiLanguage.BANGLA -> "পার্টনার পিন সেট আছে — মুছুন / বদলান"
                    UiLanguage.BANGLISH -> "Partner PIN Set আছে — Clear করো"
                    UiLanguage.ENGLISH -> "Partner PIN Active — Manage / Clear"
                }
            } else {
                when (lang) {
                    UiLanguage.BANGLA -> "অ্যাকাউন্টেবিলিটি পার্টনার পিন সেট করুন"
                    UiLanguage.BANGLISH -> "Accountability Partner PIN Set করো"
                    UiLanguage.ENGLISH -> "Set Accountability Partner PIN"
                }
            },
            icon = Icons.Default.Key,
            accent = if (hasPin) palette.emeraldSuccess else palette.blueSecondary,
            onClick = onOpenPartnerPinDialog,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("partner_pin_btn")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDailyLimitPickerDialog(
    appLabel: String,
    currentLimitMinutes: Int,
    lang: UiLanguage,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val options = listOf(0, 10, 15, 30, 45, 60, 90, 120)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Text(
                text = when (lang) {
                    UiLanguage.BANGLA -> "$appLabel — দৈনিক লিমিট"
                    UiLanguage.BANGLISH -> "$appLabel — Daily Limit"
                    UiLanguage.ENGLISH -> "$appLabel — Daily Limit"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when (lang) {
                        UiLanguage.BANGLA -> "এই সময় পার হলে আগামীকাল পর্যন্ত অ্যাপটি লক থাকবে।"
                        UiLanguage.BANGLISH -> "এই সময় পার হলে কাল পর্যন্ত app টা lock হয়ে যাবে।"
                        UiLanguage.ENGLISH -> "Once this daily limit is reached, the app stays locked until tomorrow."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { mins ->
                        FilterChip(
                            selected = currentLimitMinutes == mins,
                            onClick = { onSelect(mins) },
                            label = { Text(formatLimitLabel(mins, lang)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (lang == UiLanguage.BANGLA) "বন্ধ করুন" else "Close")
            }
        }
    )
}

@Composable
fun PartnerPinDialog(
    hasExistingPin: Boolean,
    lang: UiLanguage,
    onSetPin: (String) -> Unit,
    onClearPin: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val palette = LocalFocusPalette.current
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Text(
                text = if (hasExistingPin) {
                    if (lang == UiLanguage.BANGLA) "পার্টনার পিন মুছুন" else "Clear Partner PIN"
                } else {
                    if (lang == UiLanguage.BANGLA) "পার্টনার পিন সেট করুন" else "Set Partner PIN"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasExistingPin) {
                        when (lang) {
                            UiLanguage.BANGLA -> "পার্টনার পিন মুছতে বর্তমান পিনটি দিন।"
                            UiLanguage.BANGLISH -> "PIN clear করতে বর্তমান Partner PIN টা দাও।"
                            UiLanguage.ENGLISH -> "Enter the current Partner PIN to remove it."
                        }
                    } else {
                        when (lang) {
                            UiLanguage.BANGLA -> "বিশ্বস্ত বন্ধু বা পরিবারের কাউকে ৪–৮ সংখ্যার পিন দিতে বলুন। পিনটি শুধু আপনার ফোনে এনক্রিপ্টেড হ্যাশ হিসেবে থাকবে।"
                            UiLanguage.BANGLISH -> "বিশ্বস্ত কাউকে 4–8 digit এর একটা PIN দিতে বলো। এটা শুধু এই ফোনে safely hashed থাকবে।"
                            UiLanguage.ENGLISH -> "Ask a trusted friend or family member to set a 4–8 digit PIN. It stays strictly on this device as a salted hash."
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { pin1 = it.filter { ch -> ch.isDigit() }.take(8); error = null },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    label = {
                        Text(
                            if (hasExistingPin) "Current PIN" else "New PIN (4–8 digits)"
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("partner_pin_field_1")
                )
                if (!hasExistingPin) {
                    OutlinedTextField(
                        value = pin2,
                        onValueChange = { pin2 = it.filter { ch -> ch.isDigit() }.take(8); error = null },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text("Confirm PIN") },
                        modifier = Modifier.fillMaxWidth().testTag("partner_pin_field_2")
                    )
                }
                if (!error.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.crimsonError.copy(alpha = 0.12f))
                            .padding(8.dp)
                    ) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = palette.crimsonError)
                    }
                }
            }
        },
        confirmButton = {
            CommandPrimaryButton(
                text = if (hasExistingPin) "Remove" else "Save PIN",
                onClick = {
                    if (hasExistingPin) {
                        if (onClearPin(pin1)) {
                            onDismiss()
                        } else {
                            error = if (lang == UiLanguage.BANGLA) "পিন সঠিক নয়।" else "Incorrect PIN."
                        }
                    } else {
                        when {
                            pin1.length < 4 -> error = if (lang == UiLanguage.BANGLA) "কমপক্ষে ৪ সংখ্যার পিন দিন।" else "PIN must be 4–8 digits."
                            pin1 != pin2 -> error = if (lang == UiLanguage.BANGLA) "দুটি পিন মেলেনি।" else "PINs do not match."
                            else -> {
                                onSetPin(pin1)
                                onDismiss()
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("partner_pin_confirm_btn")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (lang == UiLanguage.BANGLA) "বাতিল" else "Cancel")
            }
        }
    )
}
