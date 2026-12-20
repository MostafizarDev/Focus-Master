package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.BlockedAppEntity
import com.example.data.local.UserSettings
import com.example.domain.EntertainmentUnlockState
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.InstalledAppIconBadge
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProofRewardsScreen(
    state: MainUiState,
    onBack: (() -> Unit)? = null,
    embedded: Boolean = false,
    onUseEntertainment: (Int, String) -> Unit,
    onToggleRewardQualifying: (BlockedAppEntity) -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showRulesDialog by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.US) }
    val unlockState = state.entertainmentUnlockState
    val dailyCap = state.settings.maxDailyEntertainmentMinutes.coerceAtLeast(1)
    val bankProgress = (state.availableEntertainmentMinutes.toFloat() / dailyCap.toFloat()).coerceIn(0f, 1f)
    val rewardCandidateApps = remember(state.blockedApps) {
        state.blockedApps.filterNot {
            com.example.blocker.UsageStatsHelper.isSystemUtilityApp(it.packageName, it.appLabel)
        }
    }
    val qualifyingApps = remember(rewardCandidateApps) { rewardCandidateApps.filter { it.qualifiesForRewardUnlock } }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!embedded) {
            FixedScreenHeader(
                title = strings.hubRewards,
                leadingIcon = Icons.Default.EmojiEvents,
                titleBlockBox = true,
                onBack = onBack,
                backContentDescription = strings.backToMore,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showRulesDialog = true }) {
                            Icon(Icons.Default.Tune, contentDescription = strings.rewardsRulesTitle, tint = palette.tealPrimary)
                        }
                        StatusPill(
                            text = if (unlockState is EntertainmentUnlockState.Unlocked) "OPEN" else "LOCKED",
                            accent = if (unlockState is EntertainmentUnlockState.Unlocked) palette.emeraldSuccess else palette.crimsonError,
                            icon = if (unlockState is EntertainmentUnlockState.Unlocked) Icons.Default.LockOpen else Icons.Default.Lock
                        )
                    }
                }
            )
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = if (embedded) 0.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!embedded) {
                item { Spacer(Modifier.height(4.dp)) }
            }

            // Clean Entertainment Bank & Unlock Gate Card + Rules Gear Button
            item {
                val (cardBg, accent) = when (unlockState) {
                    is EntertainmentUnlockState.Unlocked -> palette.emeraldContainer to palette.emeraldSuccess
                    is EntertainmentUnlockState.Locked -> palette.crimsonContainer to palette.crimsonError
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                        .testTag("entertainment_bank_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (unlockState is EntertainmentUnlockState.Unlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                    contentDescription = "Entertainment lock status",
                                    tint = accent
                                )
                                Text(
                                    text = if (unlockState is EntertainmentUnlockState.Unlocked) "UNLOCKED" else "LOCKED",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${state.availableEntertainmentMinutes}m / ${state.settings.maxDailyEntertainmentMinutes}m",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { showRulesDialog = true },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("rewards_rules_settings_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = strings.rewardsRulesTitle,
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { bankProgress },
                            color = accent,
                            trackColor = palette.outline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        Text(
                            text = "${state.settings.focusMinutesPerRewardBlock}→${state.settings.rewardMinutesPerBlock}m • " +
                                if (state.settings.enforceEntertainmentTimeWindow) {
                                    "${state.settings.permittedEntertainmentStartHour}–${state.settings.permittedEntertainmentEndHour}h"
                                } else {
                                    "Anytime"
                                },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )

                        when (unlockState) {
                            is EntertainmentUnlockState.Locked -> {
                                Text(
                                    text = unlockState.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary
                                )
                            }
                            is EntertainmentUnlockState.Unlocked -> {
                                if (qualifyingApps.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        qualifyingApps.forEach { app ->
                                            val spendMin = minOf(10, unlockState.sessionCapMinutes).coerceAtLeast(1)
                                            CommandPrimaryButton(
                                                text = "${app.appLabel} (${spendMin}m)",
                                                onClick = { onUseEntertainment(spendMin, app.appLabel) },
                                                modifier = Modifier.testTag("spend_ent_${app.packageName}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Qualifying Reward Apps
            if (rewardCandidateApps.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = palette.card),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.75.dp, palette.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Reward Apps", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            rewardCandidateApps.take(6).forEach { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        InstalledAppIconBadge(
                                            packageName = app.packageName,
                                            contentDescription = app.appLabel,
                                            fallbackIcon = Icons.Default.EmojiEvents,
                                            accent = palette.tealPrimary,
                                            sizeDp = 30
                                        )
                                        Text(app.appLabel, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Switch(
                                        checked = app.qualifiesForRewardUnlock,
                                        onCheckedChange = { onToggleRewardQualifying(app) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sub-tab switcher: Proof History | Reward Ledger | Override Audit
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Proofs (${state.proofRecords.size})") },
                        modifier = Modifier.testTag("tab_proof_history")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Ledger (${state.rewardLedger.size})") },
                        modifier = Modifier.testTag("tab_reward_ledger")
                    )
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        label = { Text("Overrides (${state.emergencyOverrides.size})") },
                        modifier = Modifier.testTag("tab_override_audit")
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    if (state.proofRecords.isEmpty()) {
                        item {
                            EmptyAuditCard("0 proof records yet.")
                        }
                    } else {
                        items(state.proofRecords, key = { it.id }) { proof ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.card),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, palette.outline, RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.Verified, contentDescription = null, tint = palette.emeraldSuccess, modifier = Modifier.size(18.dp))
                                            Text(proof.taskTitle, style = MaterialTheme.typography.titleSmall)
                                        }
                                        Text(
                                            text = dateFormat.format(Date(proof.submittedAtMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    if (proof.writtenReport.isNotBlank()) {
                                        Text(proof.writtenReport, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (!proof.mediaUriString.isNullOrBlank()) {
                                        AsyncImage(
                                            model = proof.mediaUriString,
                                            contentDescription = "Proof evidence thumbnail for ${proof.taskTitle}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (state.rewardLedger.isEmpty()) {
                        item {
                            EmptyAuditCard("0 reward transactions yet.")
                        }
                    } else {
                        items(state.rewardLedger, key = { it.id }) { entry ->
                            val isCredit = entry.minutesDelta >= 0
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.card),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, palette.outline, RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.reason, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${entry.sourceType} • ${dateFormat.format(Date(entry.createdAtMillis))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Text(
                                        text = if (isCredit) "+${entry.minutesDelta}m" else "${entry.minutesDelta}m",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCredit) palette.emeraldSuccess else palette.crimsonError,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.emergencyOverrides.isEmpty()) {
                        item {
                            EmptyAuditCard("0 emergency overrides.")
                        }
                    } else {
                        items(state.emergencyOverrides, key = { it.id }) { ov ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.amberContainer.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, palette.crimsonError.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = palette.crimsonError, modifier = Modifier.size(18.dp))
                                        Text("${ov.targetAppLabel} (+${ov.grantedMinutes}m)", style = MaterialTheme.typography.titleSmall, color = palette.crimsonError)
                                    }
                                    Text(ov.reason, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "${dateFormat.format(Date(ov.createdAtMillis))} • -7 pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showRulesDialog) {
        RewardRulesDialog(
            settings = state.settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showRulesDialog = false }
        )
    }
}

@Composable
private fun RewardRulesDialog(
    settings: UserSettings,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Security, contentDescription = null, tint = palette.tealPrimary)
                Text(strings.rewardsRulesTitle)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Reward Ratio", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("60→10m", 60, 10),
                        Triple("45→10m", 45, 10),
                        Triple("30→5m", 30, 5)
                    ).forEach { (label, focusM, rewM) ->
                        FilterChip(
                            selected = settings.focusMinutesPerRewardBlock == focusM && settings.rewardMinutesPerBlock == rewM,
                            onClick = {
                                onUpdateSettings {
                                    it.copy(
                                        focusMinutesPerRewardBlock = focusM,
                                        rewardMinutesPerBlock = rewM
                                    )
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Daily Cap", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 45, 60).forEach { cap ->
                        FilterChip(
                            selected = settings.maxDailyEntertainmentMinutes == cap,
                            onClick = { onUpdateSettings { it.copy(maxDailyEntertainmentMinutes = cap) } },
                            label = { Text("${cap}m") }
                        )
                    }
                }
                Text("Window", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = !settings.enforceEntertainmentTimeWindow,
                        onClick = {
                            onUpdateSettings { it.copy(enforceEntertainmentTimeWindow = false) }
                        },
                        label = { Text("Anytime") }
                    )
                    listOf(
                        "19–22h" to (19 to 22),
                        "20–22h" to (20 to 22),
                        "18–21h" to (18 to 21)
                    ).forEach { (lbl, hrs) ->
                        FilterChip(
                            selected = settings.enforceEntertainmentTimeWindow &&
                                settings.permittedEntertainmentStartHour == hrs.first &&
                                settings.permittedEntertainmentEndHour == hrs.second,
                            onClick = {
                                onUpdateSettings {
                                    it.copy(
                                        enforceEntertainmentTimeWindow = true,
                                        permittedEntertainmentStartHour = hrs.first,
                                        permittedEntertainmentEndHour = hrs.second
                                    )
                                }
                            },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.permOk) }
        }
    )
}

@Composable
private fun EmptyAuditCard(text: String) {
    val palette = LocalFocusPalette.current
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.card),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.outline, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = palette.blueSecondary)
            Text(text, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}
