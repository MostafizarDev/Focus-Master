package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.coach.OfflineHeadmasterBank
import com.example.data.local.ScheduleBlockEntity
import com.example.domain.DateKeys
import com.example.model.UiLanguage
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.IconTagChip
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import java.util.Calendar

@Composable
fun MorningMotivationCard(
    state: MainUiState,
    nowMillis: Long,
    onPlayMotivation: () -> Unit,
    userName: String = ""
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val cal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
    val (bnQuote, enQuote) = remember(dayOfYear) { OfflineHeadmasterBank.dailyMotivationPair(dayOfYear) }

    val greeting = remember(hour, state.settings.uiLanguage, userName) {
        unifiedTimeGreeting(hour, state.settings.uiLanguage, userName)
    }

    val rankLabel = when {
        state.focusScore.totalScore >= 85 && state.streakDays >= 7 -> "Grandmaster"
        state.focusScore.totalScore >= 70 -> "Commander"
        state.focusScore.totalScore >= 45 -> "Disciplined"
        else -> "Recruit"
    }

    CommandGlassCard(
        borderColor = palette.amberWarning.copy(alpha = 0.35f),
        cornerRadius = 15.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("morning_motivation_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompactIconBadge(
                icon = Icons.Default.AutoAwesome,
                accent = palette.amberWarning,
                sizeDp = 42,
                iconSizeDp = 22
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusPill(
                        text = rankLabel,
                        accent = palette.tealPrimary,
                        icon = Icons.Default.MilitaryTech
                    )
                }
                Text(
                    text = if (state.settings.uiLanguage == UiLanguage.ENGLISH) enQuote else bnQuote,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = palette.tealContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("play_motivation_btn")
            ) {
                IconButton(
                    onClick = onPlayMotivation,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = strings.listenMotivation,
                        tint = palette.tealPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun DailyRoutineProgressCard(
    blocks: List<ScheduleBlockEntity>,
    activeBlock: ScheduleBlockEntity?,
    nowMillis: Long = System.currentTimeMillis(),
    uiLang: UiLanguage = UiLanguage.ENGLISH,
    onToggleRoutineDoneToday: (ScheduleBlockEntity) -> Unit = {},
    onOpenRoutineClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val todayKey = DateKeys.today()
    val totalCount = blocks.size
    val doneCount = blocks.count { it.completedDateKey == todayKey }
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
    val accent = if (doneCount == totalCount && totalCount > 0) palette.emeraldSuccess else palette.tealPrimary

    val cal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }
    val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val displayBlock = activeBlock ?: blocks.firstOrNull { (it.startHour * 60 + it.startMinute) > nowMins } ?: blocks.firstOrNull()
    val isLiveNow = activeBlock != null
    val minsLeft = if (activeBlock != null) ((activeBlock.endHour * 60 + activeBlock.endMinute) - nowMins).coerceAtLeast(1) else 0

    CommandGlassCard(
        onClick = onOpenRoutineClick,
        borderColor = if (isLiveNow) accent else palette.outline.copy(alpha = 0.55f),
        cornerRadius = 15.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_routine_progress_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactIconBadge(
                icon = if (displayBlock != null) routineBlockIcon(displayBlock.blockType) else Icons.Default.Alarm,
                accent = accent,
                sizeDp = 40,
                iconSizeDp = 21
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.tabRoutine,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isLiveNow) {
                            StatusPill(
                                text = "${strings.nowHappeningLabel} • ${strings.minLeftFormat.format(minsLeft)}",
                                accent = palette.tealPrimary
                            )
                        }
                        StatusPill(text = "$doneCount/$totalCount", accent = accent)
                    }
                }
                if (displayBlock != null) {
                    Text(
                        text = localizedRoutineTitle(displayBlock, uiLang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconTagChip(
                            icon = Icons.Default.Schedule,
                            label = "${formatTime12h(displayBlock.startHour, displayBlock.startMinute)} – ${formatTime12h(displayBlock.endHour, displayBlock.endMinute)}",
                            accent = palette.blueSecondary
                        )
                        Text(
                            text = "${strings.fullTimelineBtn} ▸",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.tealPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = accent,
                    trackColor = palette.outline.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
            if (displayBlock != null) {
                androidx.compose.material3.Checkbox(
                    checked = displayBlock.completedDateKey == todayKey,
                    onCheckedChange = { onToggleRoutineDoneToday(displayBlock) },
                    modifier = Modifier.testTag("dashboard_routine_quick_check")
                )
            }
        }
    }
}

internal fun unifiedTimeGreeting(
    hourOfDay: Int,
    lang: UiLanguage,
    userName: String = ""
): String {
    val base = when (lang) {
        UiLanguage.BANGLA -> when (hourOfDay) {
            in 5..11 -> "শুভ সকাল"
            in 12..16 -> "শুভ দুপুর"
            in 17..20 -> "শুভ সন্ধ্যা"
            else -> "শুভ রাত্রি"
        }
        UiLanguage.BANGLISH -> when (hourOfDay) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..20 -> "Good Evening"
            else -> "Good Night"
        }
        UiLanguage.ENGLISH -> when (hourOfDay) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..20 -> "Good Evening"
            else -> "Good Night"
        }
    }
    val cleanName = userName.trim()
    return if (cleanName.isNotEmpty()) "$base, $cleanName" else base
}
