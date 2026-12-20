package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleBlockEntity
import com.example.domain.DateKeys
import com.example.model.TaskStatus
import com.example.reports.ScoreCardGenerator
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.FixedSegmentedTabBar
import com.example.ui.components.InstalledAppIconBadge
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.launch

@Composable
fun ReportsAndLogsScreen(
    state: MainUiState,
    initialTab: Int = 0,
    onBack: (() -> Unit)? = null,
    onSaveDailyLog: (String, String, Int, Int, String) -> Unit,
    onSaveScheduleBlock: (ScheduleBlockEntity, Boolean) -> Boolean,
    onToggleRoutineDoneToday: (ScheduleBlockEntity) -> Unit,
    onTestRoutineVoice: (ScheduleBlockEntity) -> Unit,
    onUpdateRoutineFlags: (ScheduleBlockEntity, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onDeleteScheduleBlock: (Long) -> Unit,
    onRefreshUsage: () -> Unit
) {
    val strings = LocalAppStrings.current
    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    LaunchedEffect(initialTab) {
        activeTab = initialTab.coerceIn(0, 2)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.reportsTitle,
            leadingIcon = Icons.Default.BarChart,
            titleBlockBox = true,
            onBack = onBack,
            backContentDescription = strings.backToMore,
            bottomContent = {
                // Ordered: Routine -> Analytics -> Daily Log
                FixedSegmentedTabBar(
                    tabs = listOf(strings.tabRoutine, strings.tabAnalytics, strings.tabDailyLog),
                    icons = listOf(Icons.Default.Alarm, Icons.Default.BarChart, Icons.Default.Edit),
                    selectedIndex = activeTab,
                    onSelect = { activeTab = it },
                    testTags = listOf("reports_tab_schedule", "reports_tab_analytics", "reports_tab_daily_log")
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            when (activeTab) {
                0 -> RoutineScheduleSubView(
                    state = state,
                    onSaveScheduleBlock = onSaveScheduleBlock,
                    onToggleRoutineDoneToday = onToggleRoutineDoneToday,
                    onTestRoutineVoice = onTestRoutineVoice,
                    onUpdateRoutineFlags = onUpdateRoutineFlags,
                    onDeleteScheduleBlock = onDeleteScheduleBlock
                )
                1 -> AnalyticsSubView(
                    state = state,
                    onRefreshUsage = onRefreshUsage,
                    onOpenDailyLog = { activeTab = 2 }
                )
                else -> DailyLogSubView(state = state, onSaveDailyLog = onSaveDailyLog)
            }
        }
    }
}

@Composable
private fun AnalyticsSubView(
    state: MainUiState,
    onRefreshUsage: () -> Unit,
    onOpenDailyLog: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var periodDays by remember { mutableIntStateOf(7) }
    val dayKeys = remember(periodDays) { DateKeys.lastNDays(periodDays) }

    val chartPoints = remember(dayKeys, state.sessions, state.allUsage, state.dailyLogs) {
        dayKeys.map { key ->
            val sessionMin = (state.sessions.filter { DateKeys.fromMillis(it.startedAtMillis) == key }
                .sumOf { it.actualFocusedSeconds } / 60L).toInt()
            val logFocus = state.dailyLogs.firstOrNull { it.dateKey == key }?.focusedWorkMinutes ?: 0
            val focusMin = maxOf(sessionMin, logFocus)

            val usageSocial = state.allUsage.filter { it.dateKey == key && it.isSocialOrEntertainment }
                .sumOf { it.foregroundMinutes }
            val logSocial = state.dailyLogs.firstOrNull { it.dateKey == key }?.socialMediaWastedMinutes ?: 0
            val socialMin = maxOf(usageSocial, logSocial)
            Triple(key.takeLast(5), focusMin, socialMin)
        }
    }

    val totalCompletedTasks = state.tasks.count { it.status == TaskStatus.COMPLETED.name }
    val score = state.focusScore
    val hasTodayLog = remember(state.dailyLogs) { state.dailyLogs.any { it.dateKey == DateKeys.today() } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "Daily", 7 to "Weekly", 30 to "Monthly").forEach { (days, label) ->
                    FilterChip(
                        selected = periodDays == days,
                        onClick = { periodDays = days },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Upgraded Focus Score Breakdown Card
        item {
            val grade = when {
                score.totalScore >= 85 -> "S" to strings.scoreGradeExcellent
                score.totalScore >= 65 -> "A" to strings.scoreGradeGood
                score.totalScore >= 40 -> "B" to strings.scoreGradeBuilding
                else -> "C" to strings.scoreGradeBuilding
            }
            val scoreAccent = when {
                score.totalScore >= 80 -> palette.emeraldSuccess
                score.totalScore >= 50 -> palette.tealPrimary
                else -> palette.amberWarning
            }
            val animatedSweep by animateFloatAsState(
                targetValue = (score.totalScore / 100f) * 360f,
                animationSpec = tween(650),
                label = "score_ring"
            )
            val nextTip = when {
                !hasTodayLog -> strings.dailyLogNotSavedBadge
                score.taskCompletionPoints < 45 -> "${strings.doneLabel}: ${totalCompletedTasks}/${state.tasks.size}"
                score.focusTimePoints < 35 -> "${strings.focusToday}: ${state.todayFocusMinutes}/${state.settings.dailyFocusGoalMinutes}m"
                else -> "${strings.currentStreak}: ${state.streakDays}d"
            }

            CommandGlassCard(
                borderColor = scoreAccent.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactIconBadge(icon = Icons.Default.Bolt, accent = scoreAccent, sizeDp = 34, iconSizeDp = 19)
                        Text(strings.scoreBreakdownTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    StatusPill(text = "${grade.first} • ${grade.second}", accent = scoreAccent)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(palette.outline, 0f, 360f, false, style = stroke)
                            drawArc(
                                brush = Brush.sweepGradient(listOf(scoreAccent, palette.blueSecondary, scoreAccent)),
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                style = stroke
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${score.totalScore}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = scoreAccent
                            )
                            Text(
                                text = "/ 100",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        ScoreMetricRow(
                            icon = Icons.Default.Checklist,
                            label = strings.tasksShort,
                            points = score.taskCompletionPoints,
                            maxPoints = 45,
                            color = palette.tealPrimary
                        )
                        ScoreMetricRow(
                            icon = Icons.Default.Timer,
                            label = strings.focusToday,
                            points = score.focusTimePoints,
                            maxPoints = 35,
                            color = palette.blueSecondary
                        )
                        ScoreMetricRow(
                            icon = Icons.Default.Shield,
                            label = "Discipline",
                            points = score.disciplinePoints,
                            maxPoints = 20,
                            color = palette.emeraldSuccess
                        )
                    }
                }

                if (score.overridePenalty > 0 || score.socialPenalty > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (score.overridePenalty > 0) {
                            StatusPill(text = "Override -${score.overridePenalty}", accent = palette.crimsonError)
                        }
                        if (score.socialPenalty > 0) {
                            StatusPill(text = "Social -${score.socialPenalty}", accent = palette.amberWarning)
                        }
                    }
                }

                Surface(
                    color = palette.canvas.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { if (!hasTodayLog) onOpenDailyLog() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${strings.scoreTipLabel}: $nextTip",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary
                        )
                    }
                }

                CommandTonalButton(
                    text = strings.shareScoreCardBtn,
                    icon = Icons.Default.Share,
                    accent = palette.tealPrimary,
                    onClick = {
                        scope.launch {
                            ScoreCardGenerator.generateAndShareScoreCard(context, state, strings)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_score_card_btn")
                )
            }
        }

        // Compose Canvas Chart: Focus vs Social Minutes
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.card),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, palette.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${strings.focusToday} vs ${strings.socialUsage}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(palette.tealPrimary))
                                Text(strings.focusToday, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(palette.crimsonError))
                                Text(strings.socialUsage, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }
                    val displayBars = chartPoints.takeLast(7)
                    val totalFocusPeriod = chartPoints.sumOf { it.second }
                    val totalSocialPeriod = chartPoints.sumOf { it.third }
                    val hasAnyData = totalFocusPeriod > 0 || totalSocialPeriod > 0
                    val maxVal = displayBars.maxOfOrNull { maxOf(it.second, it.third) }?.coerceAtLeast(30) ?: 60
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val chartBottom = size.height - 4f
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                                val y = chartBottom * frac
                                drawLine(
                                    color = palette.outline.copy(alpha = 0.4f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = dashEffect
                                )
                            }
                            drawLine(
                                color = palette.outline.copy(alpha = 0.7f),
                                start = Offset(0f, chartBottom),
                                end = Offset(size.width, chartBottom),
                                strokeWidth = 1.dp.toPx()
                            )

                            val slotWidth = size.width / displayBars.size.coerceAtLeast(1)
                            val barWidth = (slotWidth * 0.26f).coerceIn(8f, 22f)
                            displayBars.forEachIndexed { idx, (_, focusM, socialM) ->
                                val xCenter = idx * slotWidth + slotWidth / 2f
                                if (focusM > 0) {
                                    val focusH = ((focusM.toFloat() / maxVal.toFloat()) * (chartBottom - 12f)).coerceAtLeast(6f)
                                    drawRoundRect(
                                        color = palette.tealPrimary,
                                        topLeft = Offset(xCenter - barWidth - 2f, chartBottom - focusH),
                                        size = Size(barWidth, focusH),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                }
                                if (socialM > 0) {
                                    val socialH = ((socialM.toFloat() / maxVal.toFloat()) * (chartBottom - 12f)).coerceAtLeast(6f)
                                    drawRoundRect(
                                        color = palette.crimsonError,
                                        topLeft = Offset(xCenter + 2f, chartBottom - socialH),
                                        size = Size(barWidth, socialH),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                }
                            }
                        }
                        if (!hasAnyData) {
                            Surface(
                                color = palette.surface.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.75.dp, palette.outline.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "0m tracked yet — start a Focus session",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        displayBars.forEach { (lbl, _, _) ->
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                    Text(
                        text = "${totalFocusPeriod}m ${strings.focusToday} • ${totalSocialPeriod}m ${strings.socialUsage} • ${state.streakDays}d ${strings.currentStreak}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        // Compact 2x2 Daily Summary Icon Grid
        item {
            val routineTotal = state.scheduleBlocks.size
            val routineDone = state.scheduleBlocks.count { it.completedDateKey == DateKeys.today() }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryStatMiniCard(
                        icon = Icons.Default.CheckCircle,
                        label = strings.doneLabel,
                        value = "$totalCompletedTasks/${state.tasks.size}",
                        accent = palette.tealPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatMiniCard(
                        icon = Icons.Default.Alarm,
                        label = strings.tabRoutine,
                        value = "$routineDone/$routineTotal",
                        accent = palette.blueSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryStatMiniCard(
                        icon = Icons.Default.Timer,
                        label = strings.focusToday,
                        value = "${state.todayFocusMinutes}m",
                        accent = palette.emeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatMiniCard(
                        icon = Icons.Default.Shield,
                        label = strings.socialUsage,
                        value = "${state.todaySocialMinutes}m (${state.emergencyOverrides.size}x)",
                        accent = if (state.todaySocialMinutes > 15 || state.emergencyOverrides.isNotEmpty()) palette.crimsonError else palette.emeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Per-App Phone Usage & Time Wasted Breakdown
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.card),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, palette.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.phoneAppUsageTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = strings.phoneAppUsageSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        IconButton(onClick = onRefreshUsage) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh app usage", tint = palette.tealPrimary)
                        }
                    }

                    if (state.todayUsage.isEmpty()) {
                        com.example.ui.components.EmptyStateCard(
                            icon = Icons.Default.Refresh,
                            title = strings.phoneAppUsageTitle,
                            subtitle = strings.phoneAppUsageEmpty,
                            accent = palette.blueSecondary
                        )
                    } else {
                        val maxUsageMin = state.todayUsage.maxOfOrNull { it.foregroundMinutes }?.coerceAtLeast(1) ?: 1
                        state.todayUsage.take(15).forEach { app ->
                            val barColor = if (app.isSocialOrEntertainment) palette.crimsonError else palette.blueSecondary
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        InstalledAppIconBadge(
                                            packageName = app.packageName,
                                            contentDescription = app.appLabel,
                                            fallbackIcon = Icons.Default.Apps,
                                            accent = barColor,
                                            sizeDp = 30
                                        )
                                        Text(
                                            text = app.appLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(
                                            text = if (app.isSocialOrEntertainment) "SOCIAL" else "APP",
                                            accent = barColor
                                        )
                                        Text(
                                            text = "${app.foregroundMinutes}m",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = barColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { (app.foregroundMinutes.toFloat() / maxUsageMin.toFloat()).coerceIn(0.05f, 1f) },
                                    color = barColor,
                                    trackColor = palette.outline,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun ScoreMetricRow(
    icon: ImageVector,
    label: String,
    points: Int,
    maxPoints: Int,
    color: Color
) {
    val palette = LocalFocusPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
            }
            Text("$points/$maxPoints", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
        }
        LinearProgressIndicator(
            progress = { (points.toFloat() / maxPoints.toFloat()).coerceIn(0f, 1f) },
            color = color,
            trackColor = palette.outline,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyLogSubView(
    state: MainUiState,
    onSaveDailyLog: (String, String, Int, Int, String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val todayKey = DateKeys.today()
    val todayLog = remember(state.dailyLogs) { state.dailyLogs.firstOrNull { it.dateKey == todayKey } }
    var completed by remember(todayLog) { mutableStateOf(todayLog?.completedToday.orEmpty()) }
    var failed by remember(todayLog) { mutableStateOf(todayLog?.failedToComplete.orEmpty()) }
    var socialMin by remember(todayLog, state.todaySocialMinutes) {
        mutableStateOf((todayLog?.socialMediaWastedMinutes ?: state.todaySocialMinutes).toString())
    }
    var focusedMin by remember(todayLog, state.todayFocusMinutes) {
        mutableStateOf((todayLog?.focusedWorkMinutes ?: state.todayFocusMinutes).toString())
    }
    var improve by remember(todayLog) { mutableStateOf(todayLog?.improveTomorrow.orEmpty()) }
    var voiceTargetField by remember { mutableIntStateOf(0) }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                when (voiceTargetField) {
                    0 -> completed = listOf(completed, spoken).filter { it.isNotBlank() }.joinToString(" ")
                    1 -> failed = listOf(failed, spoken).filter { it.isNotBlank() }.joinToString(" ")
                    else -> improve = listOf(improve, spoken).filter { it.isNotBlank() }.joinToString(" ")
                }
            }
        }
    }

    fun launchVoiceFor(target: Int) {
        voiceTargetField = target
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            runCatching { speechLauncher.launch(intent) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Today Status + Quick Sync Banner
            item {
                val isSaved = todayLog != null
                CommandGlassCard(
                    borderColor = if (isSaved) palette.emeraldSuccess.copy(alpha = 0.55f) else palette.amberWarning.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactIconBadge(
                                icon = if (isSaved) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                                accent = if (isSaved) palette.emeraldSuccess else palette.amberWarning,
                                sizeDp = 36,
                                iconSizeDp = 19
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(todayKey, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusPill(
                                    text = if (isSaved) strings.dailyLogSavedBadge else strings.dailyLogNotSavedBadge,
                                    accent = if (isSaved) palette.emeraldSuccess else palette.amberWarning
                                )
                            }
                        }
                        Surface(
                            color = palette.tealContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    focusedMin = state.todayFocusMinutes.toString()
                                    socialMin = state.todaySocialMinutes.toString()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(15.dp))
                                Text(
                                    text = strings.dailyLogUseTrackedBtn,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.tealPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            item {
                val moodOptions = listOf("🔥 Locked In", "✅ Productive", "📱 Distracted", "😴 Tired")
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.card),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, palette.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.dailyLogQuickCheckLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            moodOptions.forEach { mood ->
                                FilterChip(
                                    selected = completed.startsWith(mood),
                                    onClick = {
                                        val rest = moodOptions.fold(completed) { acc, m -> acc.removePrefix(m).removePrefix(" •").trim() }
                                        completed = if (rest.isBlank()) mood else "$mood • $rest"
                                    },
                                    label = { Text(mood) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = completed,
                            onValueChange = { completed = it },
                            label = { Text(strings.dailyLogDoneLabel) },
                            shape = RoundedCornerShape(14.dp),
                            trailingIcon = {
                                IconButton(onClick = { launchVoiceFor(0) }) {
                                    Icon(Icons.Default.Mic, contentDescription = "Dictate completed work")
                                }
                            },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("log_completed_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = focusedMin,
                                onValueChange = { focusedMin = it.filter(Char::isDigit).take(4) },
                                label = { Text("${strings.focusToday} (m)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = socialMin,
                                onValueChange = { socialMin = it.filter(Char::isDigit).take(4) },
                                label = { Text("${strings.socialUsage} (m)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = improve,
                            onValueChange = { improve = it },
                            label = { Text(strings.dailyLogImproveLabel) },
                            shape = RoundedCornerShape(14.dp),
                            trailingIcon = {
                                IconButton(onClick = { launchVoiceFor(2) }) {
                                    Icon(Icons.Default.Mic, contentDescription = "Dictate tomorrow improvement")
                                }
                            },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("log_improve_input")
                        )
                        OutlinedTextField(
                            value = failed,
                            onValueChange = { failed = it },
                            label = { Text("Missed / Blocker (Optional)") },
                            shape = RoundedCornerShape(14.dp),
                            trailingIcon = {
                                IconButton(onClick = { launchVoiceFor(1) }) {
                                    Icon(Icons.Default.Mic, contentDescription = "Dictate failed items")
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (state.dailyLogs.isNotEmpty()) {
                item { Text(strings.dailyLogPastTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(state.dailyLogs, key = { it.dateKey }) { log ->
                    val logAccent = if (log.focusScoreSnapshot >= 70) palette.emeraldSuccess else if (log.focusScoreSnapshot >= 40) palette.tealPrimary else palette.amberWarning
                    CommandGlassCard(
                        borderColor = logAccent.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(log.dateKey, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.tealPrimary)
                            StatusPill(text = "${log.focusScoreSnapshot}/100", accent = logAccent)
                        }
                        if (log.completedToday.isNotBlank()) {
                            Text(log.completedToday, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        }
                        if (log.improveTomorrow.isNotBlank()) {
                            Text("↳ ${log.improveTomorrow}", style = MaterialTheme.typography.bodySmall, color = palette.amberWarning)
                        }
                        val totalTracked = (log.focusedWorkMinutes + log.socialMediaWastedMinutes).coerceAtLeast(1)
                        LinearProgressIndicator(
                            progress = { (log.focusedWorkMinutes.toFloat() / totalTracked.toFloat()).coerceIn(0f, 1f) },
                            color = palette.tealPrimary,
                            trackColor = palette.crimsonError.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = "${strings.focusToday} ${log.focusedWorkMinutes}m • ${strings.socialUsage} ${log.socialMediaWastedMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
        }

        PinnedBottomActionDock {
            CommandPrimaryButton(
                text = strings.saveDailyLogBtn,
                onClick = {
                    onSaveDailyLog(
                        completed,
                        failed,
                        socialMin.toIntOrNull() ?: 0,
                        focusedMin.toIntOrNull() ?: 0,
                        improve
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .testTag("save_daily_log_btn")
            )
        }
    }
}

@Composable
private fun SummaryStatMiniCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusPalette.current
    CommandGlassCard(
        borderColor = accent.copy(alpha = 0.28f),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactIconBadge(icon = icon, accent = accent, sizeDp = 34, iconSizeDp = 18)
            Column(modifier = Modifier.weight(1f)) {
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
                Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
