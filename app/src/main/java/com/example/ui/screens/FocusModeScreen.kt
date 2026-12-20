package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.TaskEntity
import com.example.focus.FocusAmbientSoundPlayer
import com.example.focus.FocusSoundMode
import com.example.model.TaskStatus
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.IconTagChip
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FocusModeScreen(
    state: MainUiState,
    onStartFocus: (TaskEntity?, Int, Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEnd: () -> Unit,
    onSkipBreak: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val isRainPlaying by FocusAmbientSoundPlayer.isPlaying.collectAsStateWithLifecycle()
    val soundMode by FocusAmbientSoundPlayer.soundMode.collectAsStateWithLifecycle()
    var showEndConfirm by remember { mutableStateOf(false) }

    val presetMinutes = listOf(25, 45, 60, 90)
    var selectedMinutes by remember { mutableStateOf(25) }
    var customMinutesText by remember { mutableStateOf("") }
    var breakMinutesText by remember { mutableStateOf("5") }
    val pendingTasks = remember(state.tasks) { state.tasks.filter { it.status != TaskStatus.COMPLETED.name } }
    var selectedTaskId by remember(pendingTasks) {
        mutableStateOf(
            pendingTasks.firstOrNull { it.requireFocusSession }?.id ?: pendingTasks.firstOrNull()?.id
        )
    }

    val timer = state.timer
    val totalSec = if (timer.isBreakPhase) {
        (timer.breakRemainingSeconds.coerceAtLeast(1))
    } else {
        (timer.plannedMinutes * 60).coerceAtLeast(1)
    }
    val remaining = if (timer.isBreakPhase) timer.breakRemainingSeconds else timer.remainingSeconds
    val targetProgress = if (timer.isRunning || timer.isBreakPhase) {
        (remaining.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    } else 1f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 350),
        label = "focus_arc_progress"
    )

    val displaySec = if (timer.isRunning || timer.isBreakPhase) remaining else (customMinutesText.toIntOrNull() ?: selectedMinutes) * 60
    val formattedClock = "%02d:%02d".format(displaySec / 60, displaySec % 60)
    val isSessionActive = timer.isRunning || timer.isBreakPhase
    val isActivelyTicking = (timer.isRunning && !timer.isPaused) || timer.isBreakPhase
    val currentView = LocalView.current
    DisposableEffect(currentView, isActivelyTicking, state.settings.keepScreenOnDuringFocus) {
        currentView.keepScreenOn = isActivelyTicking && state.settings.keepScreenOnDuringFocus
        onDispose { currentView.keepScreenOn = false }
    }
    val ringSize by animateDpAsState(
        targetValue = if (isSessionActive) 254.dp else 208.dp,
        animationSpec = tween(durationMillis = 360),
        label = "zen_ring_size"
    )
    val zenGlowTarget = when {
        timer.isBreakPhase -> palette.emeraldSuccess
        timer.isPaused -> palette.amberWarning
        isSessionActive && isRainPlaying -> when (soundMode) {
            FocusSoundMode.RAIN -> palette.blueSecondary
            FocusSoundMode.WHITE_NOISE -> palette.tealBright
            FocusSoundMode.BROWN_NOISE -> palette.amberWarning
        }
        isSessionActive -> palette.tealPrimary
        else -> palette.tealPrimary
    }
    val zenGlowColor by animateColorAsState(
        targetValue = zenGlowTarget,
        animationSpec = tween(durationMillis = 500),
        label = "zen_glow_color"
    )
    val breathTransition = rememberInfiniteTransition(label = "zen_breath")
    val breathScale by breathTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "zen_breath_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .let { mod ->
                if (isSessionActive) {
                    mod.background(
                        Brush.verticalGradient(
                            listOf(
                                zenGlowColor.copy(alpha = if (palette.isDark) 0.08f else 0.05f),
                                Color.Transparent,
                                zenGlowColor.copy(alpha = if (palette.isDark) 0.05f else 0.02f)
                            )
                        )
                    )
                } else mod
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.focusTitle,
            leadingIcon = Icons.Default.Timer,
            titleBlockBox = true,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = isRainPlaying,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            FocusAmbientSoundPlayer.toggle()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isRainPlaying) Icons.Default.GraphicEq else Icons.Default.MusicOff,
                                contentDescription = strings.focusRainOff,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (isRainPlaying) soundMode.label else strings.focusRainOff,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("focus_ambient_sound_toggle")
                    )
                    if (isRainPlaying) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                FocusAmbientSoundPlayer.cycleMode()
                            },
                            label = {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Switch ambient sound mode",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("focus_ambient_sound_cycle")
                        )
                    }
                    StatusPill(
                        text = when {
                            timer.isBreakPhase -> "BREAK"
                            timer.isPaused -> "PAUSED"
                            timer.isRunning -> "ACTIVE"
                            else -> "READY"
                        },
                        accent = when {
                            timer.isBreakPhase -> palette.emeraldSuccess
                            timer.isPaused -> palette.amberWarning
                            timer.isRunning -> palette.tealPrimary
                            else -> palette.blueSecondary
                        }
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            item {
                if (isSessionActive) Spacer(Modifier.height(22.dp))
                CommandGlassCard(
                    borderColor = if (isSessionActive) zenGlowColor.copy(alpha = 0.5f) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (isSessionActive) 18.dp else 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (timer.isRunning && timer.taskTitle.isNotBlank()) {
                            IconTagChip(
                                icon = Icons.Default.Bolt,
                                label = timer.taskTitle.take(30),
                                accent = zenGlowColor
                            )
                        }

                        Box(modifier = Modifier.size(ringSize), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = (if (isSessionActive) 15.dp else 14.dp).toPx()
                                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                val pad = strokeWidth / 2f + 4.dp.toPx()
                                val arcSize = androidx.compose.ui.geometry.Size(
                                    size.width - pad * 2f,
                                    size.height - pad * 2f
                                )
                                val topLeft = androidx.compose.ui.geometry.Offset(pad, pad)
                                if (isSessionActive) {
                                    val pulse = if (isActivelyTicking) breathScale else 0.96f
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            listOf(
                                                zenGlowColor.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                                                zenGlowColor.copy(alpha = if (palette.isDark) 0.06f else 0.03f),
                                                Color.Transparent
                                            )
                                        ),
                                        radius = (size.minDimension * 0.50f) * pulse
                                    )
                                }
                                drawArc(
                                    color = palette.outline.copy(alpha = 0.42f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = stroke
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        if (timer.isBreakPhase) listOf(palette.emeraldSuccess, palette.tealPrimary, palette.emeraldSuccess)
                                        else if (timer.isPaused) listOf(palette.amberWarning, palette.crimsonError, palette.amberWarning)
                                        else listOf(zenGlowColor, palette.blueSecondary, zenGlowColor)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = animatedProgress * 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = stroke
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = formattedClock,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                if (timer.isRunning) {
                                    StatusPill(
                                        text = if (timer.isPaused) "Paused" else "${timer.actualFocusedSeconds / 60}m ${timer.actualFocusedSeconds % 60}s focused",
                                        accent = if (timer.isPaused) palette.amberWarning else palette.tealBright
                                    )
                                } else if (timer.isBreakPhase) {
                                    Text(
                                        text = "Take a calm breath",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.emeraldSuccess,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        if (timer.lastRewardEarnedMinutes != null && timer.isBreakPhase) {
                            IconTagChip(
                                icon = Icons.Default.EmojiEvents,
                                label = "+${timer.lastRewardEarnedMinutes}m",
                                accent = palette.emeraldSuccess
                            )
                        }

                        if (isActivelyTicking) {
                            Text(
                                text = if (timer.isBreakPhase) {
                                    "Relax your eyes before the next block"
                                } else if (isRainPlaying) {
                                    "Zen Focus • ${soundMode.label} ambience"
                                } else {
                                    "Stay with this single task"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary
                            )
                        }

                        AnimatedVisibility(
                            visible = !isSessionActive,
                            enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                            exit = fadeOut(tween(180)) + shrinkVertically(tween(220))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("25/5", Icons.Default.Timer, 25 to "5"),
                                    Triple("50/10", Icons.Default.Bolt, 50 to "10"),
                                    Triple("90/15", Icons.Default.LocalFireDepartment, 90 to "15")
                                ).forEach { (label, icon, minsPair) ->
                                    val (fMin, bMin) = minsPair
                                    FilterChip(
                                        selected = customMinutesText.isBlank() && selectedMinutes == fMin && breakMinutesText == bMin,
                                        onClick = {
                                            selectedMinutes = fMin
                                            breakMinutesText = bMin
                                            customMinutesText = ""
                                        },
                                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(label) }
                                    )
                                }
                                presetMinutes.forEach { mins ->
                                    FilterChip(
                                        selected = customMinutesText.isBlank() && selectedMinutes == mins,
                                        onClick = {
                                            selectedMinutes = mins
                                            customMinutesText = ""
                                        },
                                        label = { Text("${mins}m") }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = customMinutesText,
                                    onValueChange = { customMinutesText = it.filter(Char::isDigit).take(3) },
                                    label = { Text(strings.focusMinutesLabel) },
                                    singleLine = true,
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = breakMinutesText,
                                    onValueChange = { breakMinutesText = it.filter(Char::isDigit).take(2) },
                                    label = { Text(strings.breakMinutesLabel) },
                                    singleLine = true,
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (pendingTasks.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pendingTasks.forEach { t ->
                                        FilterChip(
                                            selected = selectedTaskId == t.id,
                                            onClick = { selectedTaskId = t.id },
                                            leadingIcon = if (t.requireFocusSession) {
                                                { Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                            } else null,
                                            label = { Text(t.title.take(22), maxLines = 1) }
                                        )
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            }

            if (!isActivelyTicking && state.sessions.isNotEmpty()) {
                val visibleSessions = state.sessions.filter { it.completed || it.actualFocusedSeconds >= 60 }
                    .ifEmpty { state.sessions }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(strings.focusHistoryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusPill(text = "${visibleSessions.size}", accent = palette.blueSecondary)
                        }
                    }
                }

                items(visibleSessions.take(15), key = { it.id }) { session ->
                    val timeStr = remember(session.startedAtMillis) {
                        SimpleDateFormat("hh:mm a", Locale.US).format(Date(session.startedAtMillis))
                    }
                    val accent = if (session.completed) palette.emeraldSuccess else palette.crimsonError
                    val mins = session.actualFocusedSeconds / 60
                    val secs = session.actualFocusedSeconds % 60
                    val durationBadge = if (mins > 0) "${mins}m" else "${secs}s"
                    CommandGlassCard(
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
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
                                CompactIconBadge(
                                    icon = if (session.completed) Icons.Default.CheckCircle else Icons.Default.Close,
                                    accent = accent,
                                    sizeDp = 34,
                                    iconSizeDp = 18
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(session.taskTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(timeStr, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                            }
                            StatusPill(
                                text = durationBadge,
                                accent = accent
                            )
                        }
                    }
                }
            } else if (!isSessionActive) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Timer,
                        title = "No focus sessions yet",
                        subtitle = "Pick a preset above and start your first distraction-free block to earn reward minutes.",
                        accent = palette.tealPrimary
                    )
                }
            }

            item { Spacer(Modifier.height(4.dp)) }
        }

        PinnedBottomActionDock {
            if (!timer.isRunning && !timer.isBreakPhase) {
                CommandPrimaryButton(
                    text = strings.startSessionBtn,
                    icon = Icons.Default.PlayArrow,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val chosen = (customMinutesText.toIntOrNull() ?: selectedMinutes).coerceIn(1, 240)
                        val brk = (breakMinutesText.toIntOrNull() ?: 5).coerceIn(1, 30)
                        val task = pendingTasks.firstOrNull { it.id == selectedTaskId }
                        onStartFocus(task, chosen, brk)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("focus_timer_start_button")
                )
            } else if (timer.isBreakPhase) {
                CommandTonalButton(
                    text = strings.skipBreakBtn,
                    accent = palette.emeraldSuccess,
                    onClick = onSkipBreak,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CommandTonalButton(
                        text = if (timer.isPaused) strings.resumeBtn else strings.pauseBtn,
                        icon = if (timer.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        accent = palette.amberWarning,
                        onClick = if (timer.isPaused) onResume else onPause,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("focus_timer_pause_resume_button")
                    )
                    CommandTonalButton(
                        text = strings.endBtn,
                        icon = Icons.Default.Stop,
                        accent = palette.crimsonError,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (timer.actualFocusedSeconds >= 60) {
                                showEndConfirm = true
                            } else {
                                FocusAmbientSoundPlayer.stop()
                                onEnd()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("focus_timer_end_button")
                    )
                }
            }
        }
    }

    if (showEndConfirm) {
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            containerColor = palette.card,
            title = { Text("End focus session early?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "You've already focused for ${timer.actualFocusedSeconds / 60}m ${timer.actualFocusedSeconds % 60}s. Ending now will stop the timer and mark this session interrupted."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEndConfirm = false
                        FocusAmbientSoundPlayer.stop()
                        onEnd()
                    },
                    modifier = Modifier.testTag("confirm_end_focus_btn")
                ) {
                    Text("End Session", color = palette.crimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) {
                    Text("Keep Focusing")
                }
            }
        )
    }
}
