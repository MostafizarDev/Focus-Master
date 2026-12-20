package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.blocker.IroncladChallengeEngine
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.TaskEntity
import com.example.domain.EntertainmentUnlockState
import com.example.domain.ScheduleFallbackAdvisor
import com.example.model.AppThemeStyle
import com.example.model.DisciplineMode
import com.example.model.EnforcementHealthState
import com.example.model.TaskStatus
import com.example.model.UiLanguage
import com.example.sync.SyncUserProfile
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.GoogleProfileAvatar
import com.example.ui.components.ProfileQuickDialog
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    state: MainUiState,
    onStartFocusClick: () -> Unit,
    onOpenTasksClick: () -> Unit,
    onOpenBlockerClick: () -> Unit,
    onOpenRewardsClick: () -> Unit,
    onOpenHeadmasterClick: () -> Unit,
    onOpenReportsClick: () -> Unit,
    onOpenSettingsClick: () -> Unit = {},
    onOpenHelpClick: () -> Unit = {},
    onOpenRoutineClick: () -> Unit = onOpenReportsClick,
    onToggleRoutineDoneToday: (ScheduleBlockEntity) -> Unit = {},
    onPlayDailyMotivation: () -> Unit = {},
    onQuickStartTaskFocus: (TaskEntity) -> Unit = { onStartFocusClick() },
    onDismissAlert: (Long) -> Unit = {},
    syncUserProfile: SyncUserProfile? = null,
    isSyncing: Boolean = false,
    onSignInGoogle: () -> Unit = {},
    onBackupToCloud: () -> Unit = {},
    onSignOutGoogle: () -> Unit = {}
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val lang = state.settings.uiLanguage
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var showProfileDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val (greeting, dateOnly) = remember(nowMillis, lang) {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        val greet = unifiedTimeGreeting(hour, lang)
        val formatted = SimpleDateFormat("EEE, MMM dd", Locale.US).format(Date(nowMillis))
        greet to formatted
    }

    val todayBlocks = remember(nowMillis, state.scheduleBlocks) {
        state.scheduleBlocks.filter { ScheduleFallbackAdvisor.isBlockScheduledToday(it, nowMillis) }
    }
    val activeScheduleBlock = remember(nowMillis, todayBlocks) {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val minsOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        todayBlocks.firstOrNull { blk ->
            val start = blk.startHour * 60 + blk.startMinute
            val end = blk.endHour * 60 + blk.endMinute
            minsOfDay in start until end
        }
    }

    val totalTasks = state.tasks.size
    val completedTasks = remember(state.tasks) {
        state.tasks.count { it.status == TaskStatus.COMPLETED.name }
    }
    val remainingTasks = totalTasks - completedTasks
    val completionPct = if (totalTasks == 0) 0 else ((completedTasks * 100f) / totalTasks).toInt()
    val nextTask = remember(state.tasks) {
        state.tasks.firstOrNull { it.status != TaskStatus.COMPLETED.name }
    }
    val latestAlert = remember(state.notifications) {
        state.notifications.firstOrNull { !it.dismissed }
    }
    val deadlineFormatter = remember { SimpleDateFormat("hh:mm a", Locale.US) }

    val modeShort = state.settings.disciplineMode.shortLabel

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = "Focus Master",
            subtitle = "$greeting • $dateOnly",
            leadingDrawableRes = R.drawable.ic_focus_master_icon_1797180881458,
            titleBlockBox = true,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onOpenSettingsClick,
                        modifier = Modifier.testTag("dashboard_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = strings.hubSettings,
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(
                        onClick = { showProfileDialog = true },
                        modifier = Modifier.testTag("dashboard_profile_btn")
                    ) {
                        GoogleProfileAvatar(
                            photoUrl = syncUserProfile?.photoUrl,
                            displayName = syncUserProfile?.displayName,
                            email = syncUserProfile?.email,
                            sizeDp = 32,
                            isSignedIn = syncUserProfile != null,
                            showVerifiedDot = true,
                            dotRingColor = palette.canvas
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Active Focus Live Pill
            if (state.timer.isRunning || state.timer.isBreakPhase) {
                item {
                    val rem = if (state.timer.isBreakPhase) state.timer.breakRemainingSeconds else state.timer.remainingSeconds
                    val clock = "%02d:%02d".format(rem / 60, rem % 60)
                    CommandGlassCard(
                        borderColor = palette.tealPrimary,
                        onClick = onStartFocusClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
                                PulsingStatusDot(color = palette.tealPrimary, sizeDp = 8)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (state.timer.isBreakPhase) "BREAK" else "FOCUSING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.tealPrimary,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = state.timer.taskTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = clock,
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                color = palette.tealPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Shield & Discipline Health Banner
            item {
                val healthState = state.enforcementHealth?.state ?: EnforcementHealthState.PROTECTION_DISABLED
                val fg = when (healthState) {
                    EnforcementHealthState.PROTECTION_ACTIVE -> palette.emeraldSuccess
                    EnforcementHealthState.PROTECTION_DEGRADED -> palette.amberWarning
                    EnforcementHealthState.PROTECTION_DISABLED -> palette.crimsonError
                }
                val shortLabel = when (healthState) {
                    EnforcementHealthState.PROTECTION_ACTIVE -> "ACTIVE"
                    EnforcementHealthState.PROTECTION_DEGRADED -> "DEGRADED"
                    EnforcementHealthState.PROTECTION_DISABLED -> if (state.isMonitorRunning) "SETUP" else "OFF"
                }
                val isIronclad = state.settings.disciplineMode == DisciplineMode.IRONCLAD
                val isShieldLive = healthState == EnforcementHealthState.PROTECTION_ACTIVE || isIronclad
                val stripAccent = if (isIronclad) palette.crimsonError else fg
                val lockRemaining = IroncladChallengeEngine.formatRemainingLock(
                    state.settings.ironcladLockUntilMillis,
                    nowMillis,
                    lang
                )
                val socialLimit = state.settings.dailySocialLimitMinutes
                val showQuotaSubRow = socialLimit > 0 || lockRemaining.isNotBlank()

                CommandGlassCard(
                    borderColor = fg.copy(alpha = 0.38f),
                    cornerRadius = 15.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = onOpenBlockerClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_health_banner")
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
                                icon = when {
                                    isIronclad -> Icons.Default.Lock
                                    healthState == EnforcementHealthState.PROTECTION_ACTIVE -> Icons.Default.VerifiedUser
                                    else -> Icons.Default.WarningAmber
                                },
                                accent = stripAccent,
                                sizeDp = 34,
                                iconSizeDp = 18
                            )
                            Text(
                                text = "${strings.navBlocker} • $modeShort",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isShieldLive) {
                                PulsingStatusDot(color = stripAccent, sizeDp = 6)
                            }
                            StatusPill(text = shortLabel, accent = fg)
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (showQuotaSubRow) {
                        val ratio = if (socialLimit > 0) {
                            (state.todaySocialMinutes.toFloat() / socialLimit.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val barColor = when {
                            ratio >= 1f -> palette.crimsonError
                            ratio >= 0.8f -> palette.amberWarning
                            else -> palette.tealPrimary
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (socialLimit > 0) {
                                Text(
                                    text = "${strings.socialUsage}: ${state.todaySocialMinutes}/${socialLimit}m",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = barColor
                                )
                            } else {
                                Spacer(Modifier.size(1.dp))
                            }
                            if (lockRemaining.isNotBlank()) {
                                Text(
                                    text = "Ironclad • $lockRemaining",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = palette.crimsonError
                                )
                            }
                        }
                        if (socialLimit > 0) {
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = barColor,
                                trackColor = palette.outline.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
            }

            // Hero Execution Card with Background Banner Image
            item {
                val heroShape = RoundedCornerShape(18.dp)
                val animatedSweep by animateFloatAsState(
                    targetValue = (completionPct / 100f) * 360f,
                    animationSpec = tween(durationMillis = 550),
                    label = "dash_completion_sweep"
                )
                val goalRatio = (state.todayFocusMinutes.toFloat() / state.settings.dailyFocusGoalMinutes.coerceAtLeast(30).toFloat()).coerceIn(0f, 1f)
                val animatedGoalBar by animateFloatAsState(
                    targetValue = goalRatio,
                    animationSpec = tween(durationMillis = 550),
                    label = "dash_goal_bar"
                )
                val isLavenderHero = state.settings.appThemeStyle == AppThemeStyle.LAVENDER_BLOOM
                val heroPrimaryText = if (isLavenderHero) Color.White else palette.textPrimary
                val heroSecondaryText = if (isLavenderHero) Color.White.copy(alpha = 0.84f) else palette.textSecondary
                val heroTrackColor = if (isLavenderHero) Color.White.copy(alpha = 0.28f) else palette.outline.copy(alpha = 0.5f)
                Card(
                    shape = heroShape,
                    colors = CardDefaults.cardColors(containerColor = if (isLavenderHero) palette.tealPrimary else palette.card),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isLavenderHero) 4.dp else if (palette.isDark) 2.dp else 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            0.9.dp,
                            if (isLavenderHero) Color.White.copy(alpha = 0.22f) else palette.tealPrimary.copy(alpha = 0.35f),
                            heroShape
                        )
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (isLavenderHero) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(palette.tealPrimary, palette.blueSecondary)
                                        )
                                    )
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_natural_focus_banner_1797160570264),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                palette.card.copy(alpha = if (palette.isDark) 0.88f else 0.88f),
                                                palette.card.copy(alpha = if (palette.isDark) 0.96f else 0.97f)
                                            )
                                        )
                                    )
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(modifier = Modifier.size(90.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 8.5.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(heroTrackColor, 0f, 360f, false, style = stroke)
                                    if (isLavenderHero) {
                                        drawArc(
                                            color = Color.White,
                                            startAngle = -90f,
                                            sweepAngle = animatedSweep,
                                            useCenter = false,
                                            style = stroke
                                        )
                                    } else {
                                        drawArc(
                                            brush = Brush.sweepGradient(listOf(palette.tealPrimary, palette.blueSecondary, palette.tealPrimary)),
                                            startAngle = -90f,
                                            sweepAngle = animatedSweep,
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                }
                                Text(
                                    text = "$completionPct%",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = heroPrimaryText
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.dailyExecution,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = heroPrimaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isLavenderHero) {
                                        Surface(
                                            color = Color.White,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Bolt,
                                                    contentDescription = null,
                                                    tint = palette.tealPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "${state.focusScore.totalScore}/100",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.tealPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            color = palette.card.copy(alpha = if (palette.isDark) 0.86f else 0.92f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(0.75.dp, palette.tealPrimary.copy(alpha = 0.55f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Bolt,
                                                    contentDescription = null,
                                                    tint = palette.tealPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "${state.focusScore.totalScore}/100",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.tealPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = "$completedTasks ${strings.doneLabel} • $remainingTasks ${strings.pendingLabel}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = heroSecondaryText
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.focusToday,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = heroSecondaryText
                                    )
                                    Text(
                                        text = "${state.todayFocusMinutes} / ${state.settings.dailyFocusGoalMinutes}m",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (isLavenderHero) Color.White else palette.tealPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animatedGoalBar },
                                    color = if (isLavenderHero) Color.White else palette.tealPrimary,
                                    trackColor = if (isLavenderHero) Color.White.copy(alpha = 0.28f) else palette.outline.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                }
            }

            // 4-Tile Quick Shortcut Strip
            item {
                val isUnlocked = state.entertainmentUnlockState is EntertainmentUnlockState.Unlocked
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShortcutTile(
                        label = strings.tabRoutine,
                        icon = Icons.Default.Alarm,
                        accent = palette.tealPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenRoutineClick
                    )
                    ShortcutTile(
                        label = strings.hubRewards,
                        icon = if (isUnlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                        accent = palette.amberWarning,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenRewardsClick
                    )
                    ShortcutTile(
                        label = strings.hubReportsShort,
                        icon = Icons.Default.BarChart,
                        accent = palette.blueSecondary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReportsClick
                    )
                    ShortcutTile(
                        label = strings.coachShort,
                        icon = Icons.Default.Psychology,
                        accent = palette.emeraldSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenHeadmasterClick
                    )
                }
            }

            // 4-Metric Bento Grid
            item {
                val isUnlocked = state.entertainmentUnlockState is EntertainmentUnlockState.Unlocked
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricBentoCard(
                            label = strings.focusToday,
                            value = "${state.todayFocusMinutes}m",
                            icon = Icons.Default.Timer,
                            accent = palette.tealPrimary,
                            modifier = Modifier.weight(1f),
                            onClick = onStartFocusClick
                        )
                        MetricBentoCard(
                            label = strings.socialUsage,
                            value = "${state.todaySocialMinutes}m",
                            icon = Icons.Default.PhoneAndroid,
                            accent = palette.crimsonError,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenBlockerClick
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricBentoCard(
                            label = strings.currentStreak,
                            value = "${state.streakDays}d",
                            icon = Icons.Default.LocalFireDepartment,
                            accent = palette.amberWarning,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReportsClick
                        )
                        MetricBentoCard(
                            label = strings.entertainment,
                            value = "${state.availableEntertainmentMinutes}m",
                            icon = if (isUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            accent = palette.emeraldSuccess,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenRewardsClick
                        )
                    }
                }
            }

            // Alert (only when present)
            if (latestAlert != null) {
                item {
                    CommandGlassCard(
                        borderColor = palette.amberWarning,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = palette.amberWarning, modifier = Modifier.size(18.dp))
                            Text(
                                text = latestAlert.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.amberWarning,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDismissAlert(latestAlert.id) }) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss alert", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Next Priority Task Card
            item {
                CommandGlassCard(
                    onClick = onOpenTasksClick,
                    borderColor = if (nextTask?.isMandatory == true) palette.crimsonError else palette.outline.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("next_task_card")
                ) {
                    if (nextTask != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = strings.nextPriorityTask.uppercase(Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = if (nextTask.isMandatory) palette.crimsonError else palette.tealPrimary,
                                    maxLines = 1
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = nextTask.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (nextTask.isMandatory) {
                                        StatusPill(text = strings.mandatoryBadge, accent = palette.crimsonError)
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "${nextTask.estimatedMinutes}m • ${deadlineFormatter.format(Date(nextTask.deadlineMillis))}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = palette.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(palette.tealPrimary, palette.blueSecondary)))
                                    .clickable { onQuickStartTaskFocus(nextTask) }
                                    .testTag("start_focus_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = strings.startTaskFocus,
                                    tint = Color.White
                                )
                            }
                        }
                    } else if (totalTasks == 0) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompactIconBadge(icon = Icons.Default.AddCircleOutline, accent = palette.tealPrimary)
                            Text(
                                text = when (lang) {
                                    UiLanguage.BANGLA -> "এখনো কোনো কাজ নেই — যোগ করতে ট্যাপ করুন"
                                    UiLanguage.BANGLISH -> "এখনো কোনো Task নেই — add করতে tap করুন"
                                    UiLanguage.ENGLISH -> "No tasks yet — tap to add"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompactIconBadge(icon = Icons.Default.CheckCircle, accent = palette.emeraldSuccess)
                            Text(strings.allTasksDone, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Live Routine "Now Happening" Card
            item {
                DailyRoutineProgressCard(
                    blocks = todayBlocks,
                    activeBlock = activeScheduleBlock,
                    nowMillis = nowMillis,
                    uiLang = lang,
                    onToggleRoutineDoneToday = onToggleRoutineDoneToday,
                    onOpenRoutineClick = onOpenRoutineClick
                )
            }

            // Morning Motivation Card
            item {
                MorningMotivationCard(
                    state = state,
                    nowMillis = nowMillis,
                    onPlayMotivation = onPlayDailyMotivation
                )
            }
        }

    }

    if (showProfileDialog) {
        ProfileQuickDialog(
            profile = syncUserProfile,
            focusScore = state.focusScore.totalScore,
            streakDays = state.streakDays,
            todayFocusMinutes = state.todayFocusMinutes,
            lastCloudSyncAtMillis = state.settings.lastCloudSyncAtMillis,
            isSyncing = isSyncing,
            onDismiss = { showProfileDialog = false },
            onSignInGoogle = onSignInGoogle,
            onBackupNow = onBackupToCloud,
            onOpenSettings = onOpenSettingsClick,
            onSignOut = onSignOutGoogle
        )
    }
}

@Composable
private fun ShortcutTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val shape = RoundedCornerShape(14.dp)
    Surface(
        color = palette.card,
        shape = shape,
        border = BorderStroke(0.75.dp, palette.outline.copy(alpha = 0.48f)),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.cardElevated.copy(alpha = if (palette.isDark) 0.34f else 0.45f),
                            palette.card
                        )
                    )
                )
                .padding(vertical = 9.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CompactIconBadge(icon = icon, accent = accent, sizeDp = 32, iconSizeDp = 17)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetricBentoCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    CommandGlassCard(
        borderColor = accent.copy(alpha = 0.32f),
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactIconBadge(icon = icon, accent = accent, sizeDp = 34, iconSizeDp = 17)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
