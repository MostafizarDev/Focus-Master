package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleBlockEntity
import com.example.domain.DateKeys
import com.example.domain.ScheduleFallbackAdvisor
import com.example.model.UiLanguage
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatTime12h(hour24: Int, minute: Int): String {
    val h = hour24.coerceIn(0, 23)
    val m = minute.coerceIn(0, 59)
    val period = if (h < 12) "AM" else "PM"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return "%d:%02d %s".format(h12, m, period)
}

fun localizedRoutineTitle(block: ScheduleBlockEntity, lang: UiLanguage): String {
    if (lang == UiLanguage.ENGLISH) return block.title
    return when (block.title) {
        "Wake Up & Morning Discipline" -> if (lang == UiLanguage.BANGLA) "ঘুম থেকে ওঠা ও সকালের প্রস্তুতি" else "ঘুম থেকে ওঠা ও Morning Setup"
        "Office Hours & English Practice" -> if (lang == UiLanguage.BANGLA) "অফিস ও ইংরেজি চর্চা" else "Office ও English Practice"
        "Travel, Rest, Dinner & Family" -> if (lang == UiLanguage.BANGLA) "যাতায়াত, বিশ্রাম ও পরিবার" else "বিশ্রাম, Dinner ও Family"
        "Evening Planning Window" -> if (lang == UiLanguage.BANGLA) "সন্ধ্যার পরিকল্পনা সময়" else "Evening Planning Window"
        "Freelancing or Personal Development" -> if (lang == UiLanguage.BANGLA) "ফ্রিল্যান্সিং বা স্কিল উন্নয়ন" else "Freelancing বা Skill Build"
        "Daily Progress Review (Before Sleep)" -> if (lang == UiLanguage.BANGLA) "ঘুমানোর আগে দৈনিক হিসাব" else "ঘুমের আগে Daily Review"
        else -> block.title
    }
}

fun localizedRoutineDescription(block: ScheduleBlockEntity, lang: UiLanguage): String {
    if (lang == UiLanguage.ENGLISH) return block.description
    return when (block.description) {
        "Hydrate, plan top priorities, zero social media scrolling." ->
            if (lang == UiLanguage.BANGLA) "পানি পান, আজকের মূল কাজ ঠিক করা এবং সোশ্যাল মিডিয়া থেকে দূরে থাকা।"
            else "পানি পান, আজকের Priority ঠিক করা ও Social Media দূরে রাখা।"
        "Primary office deliverables plus focused English practice breaks." ->
            if (lang == UiLanguage.BANGLA) "মূল অফিসের কাজ শেষ করা এবং বিরতিতে ইংরেজি অনুশীলন।"
            else "মূল Office কাজ শেষ করা ও মাঝে English Practice।"
        "Commute, recovery, dinner, and present time with family." ->
            if (lang == UiLanguage.BANGLA) "বাসায় ফেরা, রাতের খাবার এবং পরিবারের সাথে মনোযোগী সময়।"
            else "যাতায়াত, বিশ্রাম, Dinner এবং Family-কে সময় দেওয়া।"
        "Lock tomorrow's priorities and prepare deep-work environment." ->
            if (lang == UiLanguage.BANGLA) "আগামীকালের জরুরি কাজ ঠিক করে কাজের পরিবেশ গোছানো।"
            else "কালকের Priority Lock করা ও কাজের জায়গা গুছিয়ে রাখা।"
        "Client projects, or Website / Portfolio / English / Skill Development." ->
            if (lang == UiLanguage.BANGLA) "ক্লায়েন্ট প্রজেক্ট অথবা ওয়েবসাইট, পোর্টফোলিও ও স্কিলের কাজ।"
            else "Client কাজ অথবা Website / Portfolio / Skill Development।"
        "Complete the mandatory 5-question Daily Progress Log." ->
            if (lang == UiLanguage.BANGLA) "দিনের কাজের সংক্ষিপ্ত হিসাব ও কালকের পরিকল্পনা সংরক্ষণ।"
            else "আজকের Daily Progress Log লিখে রাখা।"
        else -> block.description
    }
}

fun routineBlockIcon(blockType: String): ImageVector = when (blockType.uppercase()) {
    "ROUTINE" -> Icons.Default.WbSunny
    "WORK" -> Icons.Default.Work
    "FAMILY" -> Icons.Default.Home
    "PLANNING" -> Icons.Default.MenuBook
    "GROWTH", "DEEP_WORK" -> Icons.Default.AutoAwesome
    "REVIEW" -> Icons.Default.RateReview
    "FITNESS" -> Icons.Default.FitnessCenter
    "PRAYER" -> Icons.Default.SelfImprovement
    "SLEEP" -> Icons.Default.Bedtime
    else -> Icons.Default.Schedule
}

private data class RoutinePreset(
    val labelEn: String,
    val labelBn: String,
    val titleEn: String,
    val titleBn: String,
    val blockType: String,
    val icon: ImageVector,
    val durationMin: Int
)

private val routinePresets = listOf(
    RoutinePreset("Work", "কাজ", "Deep Work Sprint", "গভীর কাজের সময়", "WORK", Icons.Default.Work, 120),
    RoutinePreset("Study", "পড়াশোনা", "Focused Study / English", "মনোযোগী পড়াশোনা", "PLANNING", Icons.Default.MenuBook, 60),
    RoutinePreset("Prayer", "নামাজ/ধ্যান", "Prayer & Quiet Reflection", "নামাজ ও মানসিক প্রশান্তি", "PRAYER", Icons.Default.SelfImprovement, 25),
    RoutinePreset("Exercise", "ব্যায়াম", "Workout / Walk", "ব্যায়াম ও হাঁটা", "FITNESS", Icons.Default.FitnessCenter, 45),
    RoutinePreset("Freelance", "ফ্রিল্যান্সিং", "Freelancing / Portfolio", "ফ্রিল্যান্সিং ও পোর্টফোলিও", "GROWTH", Icons.Default.AutoAwesome, 90),
    RoutinePreset("Sleep", "ঘুম", "Wind Down & Sleep", "ঘুমের প্রস্তুতি", "SLEEP", Icons.Default.Bedtime, 45)
)

private data class WeekDayOption(
    val bitIndex: Int,
    val shortEn: String,
    val shortBn: String
)

private val weekDayOptions = listOf(
    WeekDayOption(0, "Sun", "রবি"),
    WeekDayOption(1, "Mon", "সোম"),
    WeekDayOption(2, "Tue", "মঙ্গল"),
    WeekDayOption(3, "Wed", "বুধ"),
    WeekDayOption(4, "Thu", "বৃহ"),
    WeekDayOption(5, "Fri", "শুক্র"),
    WeekDayOption(6, "Sat", "শনি")
)

private data class DateStripChip(
    val dateKey: String,
    val dayShort: String,
    val dayNum: String
)

@Composable
fun RoutineScheduleSubView(
    state: MainUiState,
    onSaveScheduleBlock: (ScheduleBlockEntity, Boolean) -> Boolean,
    onToggleRoutineDoneToday: (ScheduleBlockEntity) -> Unit,
    onTestRoutineVoice: (ScheduleBlockEntity) -> Unit,
    onUpdateRoutineFlags: (ScheduleBlockEntity, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onDeleteScheduleBlock: (Long) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val uiLang = state.settings.uiLanguage
    var editingBlock by remember { mutableStateOf<ScheduleBlockEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var expandedBlockId by remember { mutableStateOf<Long?>(null) }

    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val nowMinutesOfDay = remember(nowMillis) {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    val todayKey = DateKeys.today()
    // Null means show "All"; otherwise filter blocks scheduled on that specific dateKey
    var selectedDateKey by remember { mutableStateOf<String?>(todayKey) }

    val weekStrip = remember(todayKey) {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayShortFmt = SimpleDateFormat("EEE", Locale.US)
        val dayNumFmt = SimpleDateFormat("dd", Locale.US)
        val cal = Calendar.getInstance()
        (0..6).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            DateStripChip(
                dateKey = keyFmt.format(c.time),
                dayShort = dayShortFmt.format(c.time),
                dayNum = dayNumFmt.format(c.time)
            )
        }
    }

    val displayedBlocks = remember(state.scheduleBlocks, selectedDateKey) {
        val key = selectedDateKey
        if (key == null) {
            state.scheduleBlocks
        } else {
            state.scheduleBlocks.filter { ScheduleFallbackAdvisor.isBlockScheduledForDate(it, key) }
        }
    }

    val totalCount = displayedBlocks.size
    val doneCount = displayedBlocks.count { it.completedDateKey == todayKey }
    val remainingCount = (totalCount - doneCount).coerceAtLeast(0)
    val progressRatio = if (totalCount == 0) 0f else (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    val progressPct = (progressRatio * 100).toInt()

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Compact Routine Progress Summary
            item {
                CommandGlassCard(
                    borderColor = if (doneCount == totalCount && totalCount > 0) palette.emeraldSuccess.copy(alpha = 0.6f) else palette.tealPrimary.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactIconBadge(icon = Icons.Default.Alarm, accent = palette.tealPrimary, sizeDp = 38, iconSizeDp = 20)
                            Column {
                                Text(strings.tabRoutine, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "$doneCount/$totalCount • $remainingCount ${strings.pendingLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        StatusPill(
                            text = "$progressPct%",
                            accent = if (progressPct == 100 && totalCount > 0) palette.emeraldSuccess else palette.tealPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        color = if (progressPct == 100 && totalCount > 0) palette.emeraldSuccess else palette.tealPrimary,
                        trackColor = palette.outline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            // 7-Day Date & Week Selector Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val allSelected = selectedDateKey == null
                    Surface(
                        color = if (allSelected) palette.tealContainer else palette.card,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (allSelected) 1.5.dp else 1.dp,
                            color = if (allSelected) palette.tealPrimary else palette.outline
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedDateKey = null }
                            .testTag("routine_day_filter_all")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Repeat,
                                contentDescription = null,
                                tint = if (allSelected) palette.tealPrimary else palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.routineAllDaysTab,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (allSelected) palette.tealPrimary else palette.textPrimary
                            )
                        }
                    }

                    weekStrip.forEach { chip ->
                        val selected = selectedDateKey == chip.dateKey
                        val isToday = chip.dateKey == todayKey
                        Surface(
                            color = if (selected) palette.tealContainer else palette.card,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.tealPrimary else palette.outline
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedDateKey = chip.dateKey }
                                .testTag("routine_day_filter_${chip.dateKey}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = chip.dayShort.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.tealPrimary else palette.textSecondary
                                )
                                Text(
                                    text = chip.dayNum,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) palette.tealPrimary else palette.textPrimary
                                )
                                if (isToday) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(palette.tealPrimary)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (displayedBlocks.isEmpty()) {
                item {
                    CommandGlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactIconBadge(icon = Icons.Default.CalendarMonth, accent = palette.blueSecondary, sizeDp = 44, iconSizeDp = 24)
                            Text(
                                text = strings.addRoutineBlockBtn,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(displayedBlocks, key = { _, b -> b.id }) { idx, block ->
                    val isViewingToday = selectedDateKey == null || selectedDateKey == todayKey
                    val isDoneToday = block.completedDateKey == todayKey
                    val startMins = block.startHour * 60 + block.startMinute
                    val endMins = block.endHour * 60 + block.endMinute
                    val isNowActive = isViewingToday && nowMinutesOfDay in startMins until endMins
                    val minsLeft = (endMins - nowMinutesOfDay).coerceAtLeast(1)
                    val isLast = idx == displayedBlocks.lastIndex

                    val accent = when {
                        isNowActive -> palette.tealPrimary
                        isDoneToday -> palette.emeraldSuccess
                        else -> palette.outline
                    }

                    val displayTitle = localizedRoutineTitle(block, uiLang)
                    val displayDesc = localizedRoutineDescription(block, uiLang)
                    val timeLabel = "${formatTime12h(block.startHour, block.startMinute)} – ${formatTime12h(block.endHour, block.endMinute)}"
                    val scheduleLabel = ScheduleFallbackAdvisor.formatScheduleRepeatLabel(block, uiLang == UiLanguage.BANGLA)
                    val isExpanded = expandedBlockId == block.id
                    var menuExpanded by remember(block.id) { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        // Left Visual Timeline Rail
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(26.dp)
                                .fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(16.dp)
                                    .background(if (idx == 0) androidx.compose.ui.graphics.Color.Transparent else accent.copy(alpha = 0.55f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (isNowActive) 18.dp else 14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isDoneToday -> palette.emeraldSuccess
                                            isNowActive -> palette.tealPrimary
                                            else -> palette.surface
                                        }
                                    )
                                    .border(
                                        width = if (isNowActive) 3.dp else 2.dp,
                                        color = if (isNowActive) palette.tealPrimary.copy(alpha = 0.4f) else accent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDoneToday) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = palette.onPrimaryAccent,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .background(if (isLast) androidx.compose.ui.graphics.Color.Transparent else accent.copy(alpha = 0.45f))
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        // Clean Timeline Card
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isNowActive) palette.tealContainer.copy(alpha = 0.25f) else palette.card
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 10.dp)
                                .border(
                                    width = if (isNowActive) 1.25.dp else 0.75.dp,
                                    color = when {
                                        isNowActive -> palette.tealPrimary
                                        isDoneToday -> palette.emeraldSuccess.copy(alpha = 0.45f)
                                        else -> palette.outline.copy(alpha = 0.45f)
                                    },
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    expandedBlockId = if (isExpanded) null else block.id
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompactIconBadge(
                                        icon = routineBlockIcon(block.blockType),
                                        accent = if (isNowActive) palette.tealPrimary else if (isDoneToday) palette.emeraldSuccess else palette.blueSecondary,
                                        sizeDp = 32,
                                        iconSizeDp = 17
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = timeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isNowActive) palette.tealPrimary else palette.textSecondary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = displayTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textDecoration = if (isDoneToday) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (isDoneToday) palette.emeraldSuccess else palette.textPrimary
                                        )
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { menuExpanded = true }
                                        ) {
                                            Icon(Icons.Default.MoreVert, contentDescription = "More actions", modifier = Modifier.size(18.dp))
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = palette.blueSecondary) },
                                                text = { Text(strings.routineTestVoiceAction) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onTestRoutineVoice(block)
                                                }
                                            )
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                                text = { Text(strings.routineEditAction) },
                                                onClick = {
                                                    menuExpanded = false
                                                    editingBlock = block
                                                    showEditor = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = palette.crimsonError) },
                                                text = { Text(strings.routineDeleteAction, color = palette.crimsonError) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onDeleteScheduleBlock(block.id)
                                                }
                                            )
                                        }
                                    }
                                    Checkbox(
                                        checked = isDoneToday,
                                        onCheckedChange = { onToggleRoutineDoneToday(block) },
                                        modifier = Modifier.testTag("routine_done_checkbox_${block.id}")
                                    )
                                }

                                // Compact Date / Week + Live NOW Badge + Quick Alarm & Voice Toggle Row
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 40.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isNowActive) {
                                            StatusPill(
                                                text = "${strings.nowHappeningLabel} • ${strings.minLeftFormat.format(minsLeft)}",
                                                accent = palette.tealPrimary
                                            )
                                        } else {
                                            StatusPill(
                                                text = scheduleLabel,
                                                accent = if (block.specificDateKey.isNotBlank()) palette.amberWarning else palette.blueSecondary,
                                                icon = if (block.specificDateKey.isNotBlank()) Icons.Default.CalendarMonth else Icons.Default.Repeat
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = if (block.alarmEnabled) palette.blueContainer else palette.canvas,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (block.alarmEnabled) palette.blueSecondary.copy(alpha = 0.5f) else palette.outline),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    onUpdateRoutineFlags(block, !block.alarmEnabled, block.voiceEnabled)
                                                }
                                        ) {
                                            Icon(
                                                imageVector = if (block.alarmEnabled) Icons.Default.Alarm else Icons.Default.AlarmOff,
                                                contentDescription = strings.routineAlarmSwitchLabel,
                                                tint = if (block.alarmEnabled) palette.blueSecondary else palette.textSecondary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp).size(14.dp)
                                            )
                                        }
                                        Surface(
                                            color = if (block.voiceEnabled) palette.tealContainer else palette.canvas,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (block.voiceEnabled) palette.tealPrimary.copy(alpha = 0.5f) else palette.outline),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    onUpdateRoutineFlags(block, block.alarmEnabled, !block.voiceEnabled)
                                                }
                                        ) {
                                            Icon(
                                                imageVector = if (block.voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                                contentDescription = strings.routineVoiceSwitchLabel,
                                                tint = if (block.voiceEnabled) palette.tealPrimary else palette.textSecondary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp).size(14.dp)
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = isExpanded && displayDesc.isNotBlank()) {
                                    Text(
                                        text = displayDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(start = 40.dp, top = 2.dp, bottom = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }

        PinnedBottomActionDock {
            CommandPrimaryButton(
                text = strings.addRoutineBlockBtn,
                icon = Icons.Default.Add,
                onClick = {
                    editingBlock = null
                    showEditor = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .testTag("add_schedule_block_btn")
            )
        }
    }

    if (showEditor) {
        ScheduleBlockEditorDialog(
            initial = editingBlock,
            defaultDateKey = selectedDateKey ?: todayKey,
            uiLang = uiLang,
            onDismiss = { showEditor = false },
            onSave = { block, allowOverwrite ->
                if (onSaveScheduleBlock(block, allowOverwrite)) {
                    showEditor = false
                    true
                } else {
                    false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleBlockEditorDialog(
    initial: ScheduleBlockEntity?,
    defaultDateKey: String,
    uiLang: UiLanguage,
    onDismiss: () -> Unit,
    onSave: (ScheduleBlockEntity, Boolean) -> Boolean
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var blockType by remember { mutableStateOf(initial?.blockType ?: "GROWTH") }
    var startHour by remember { mutableIntStateOf(initial?.startHour ?: 8) }
    var startMinute by remember { mutableIntStateOf(initial?.startMinute ?: 0) }
    var endHour by remember { mutableIntStateOf(initial?.endHour ?: 9) }
    var endMinute by remember { mutableIntStateOf(initial?.endMinute ?: 0) }
    var alarmEnabled by remember { mutableStateOf(initial?.alarmEnabled ?: true) }
    var voiceEnabled by remember { mutableStateOf(initial?.voiceEnabled ?: true) }
    var useSpecificDate by remember { mutableStateOf(initial?.specificDateKey?.isNotBlank() == true) }
    var specificDateKey by remember {
        mutableStateOf(initial?.specificDateKey?.takeIf { it.isNotBlank() } ?: defaultDateKey)
    }
    var daysMask by remember {
        mutableIntStateOf(initial?.daysOfWeekMask?.takeIf { it != 0 } ?: 127)
    }
    var conflictDetected by remember { mutableStateOf(false) }
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = { Text(if (initial == null) strings.addRoutineBlockBtn else strings.routineEditAction) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initial == null) {
                    Text(strings.routinePresetsLabel, style = MaterialTheme.typography.labelLarge, color = palette.tealPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        routinePresets.forEach { preset ->
                            val chipText = if (uiLang == UiLanguage.BANGLA) preset.labelBn else preset.labelEn
                            val fillTitle = if (uiLang == UiLanguage.BANGLA) preset.titleBn else preset.titleEn
                            FilterChip(
                                selected = blockType == preset.blockType && title == fillTitle,
                                onClick = {
                                    title = fillTitle
                                    blockType = preset.blockType
                                    val startTot = startHour * 60 + startMinute
                                    val endTot = (startTot + preset.durationMin).coerceAtMost(23 * 60 + 55)
                                    endHour = endTot / 60
                                    endMinute = endTot % 60
                                },
                                leadingIcon = { Icon(preset.icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                label = { Text(chipText) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.taskEditorTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Visual 12h Clock Picker Triggers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = palette.canvas,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.tealPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickingStart = true }
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(strings.routineStartTimeLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(16.dp))
                                Text(formatTime12h(startHour, startMinute), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Surface(
                        color = palette.canvas,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.blueSecondary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickingStart = false }
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(strings.routineEndTimeLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(16.dp))
                                Text(formatTime12h(endHour, endMinute), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                val modeChipColors = FilterChipDefaults.filterChipColors(
                    containerColor = palette.surface,
                    labelColor = palette.textSecondary,
                    iconColor = palette.textSecondary,
                    selectedContainerColor = palette.tealPrimary,
                    selectedLabelColor = palette.onPrimaryAccent,
                    selectedLeadingIconColor = palette.onPrimaryAccent
                )
                val selectedChipBorder = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = true,
                    borderColor = palette.outline.copy(alpha = 0.7f),
                    selectedBorderColor = palette.tealPrimary,
                    borderWidth = 1.dp,
                    selectedBorderWidth = 1.5.dp
                )
                val unselectedChipBorder = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = false,
                    borderColor = palette.outline.copy(alpha = 0.7f),
                    selectedBorderColor = palette.tealPrimary,
                    borderWidth = 1.dp,
                    selectedBorderWidth = 1.5.dp
                )

                // Weekly Days vs Specific Date selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !useSpecificDate,
                        onClick = { useSpecificDate = false },
                        leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = {
                            Text(
                                strings.routineWeeklyDaysLabel,
                                fontWeight = if (!useSpecificDate) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = modeChipColors,
                        border = if (!useSpecificDate) selectedChipBorder else unselectedChipBorder,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = useSpecificDate,
                        onClick = { useSpecificDate = true },
                        leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = {
                            Text(
                                strings.routineSpecificDateLabel,
                                fontWeight = if (useSpecificDate) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = modeChipColors,
                        border = if (useSpecificDate) selectedChipBorder else unselectedChipBorder,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!useSpecificDate) {
                    val allSelected = daysMask == 127
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = allSelected,
                                onClick = { daysMask = if (allSelected) 0 else 127 },
                                label = {
                                    Text(
                                        strings.routineEverydayLabel,
                                        fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = modeChipColors,
                                border = if (allSelected) selectedChipBorder else unselectedChipBorder,
                                modifier = Modifier.testTag("routine_everyday_chip")
                            )
                            weekDayOptions.forEach { d ->
                                val bit = 1 shl d.bitIndex
                                val isSelected = (daysMask and bit) != 0
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { daysMask = daysMask xor bit },
                                    label = {
                                        Text(
                                            text = if (uiLang == UiLanguage.BANGLA) d.shortBn else d.shortEn,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    colors = modeChipColors,
                                    border = if (isSelected) selectedChipBorder else unselectedChipBorder,
                                    modifier = Modifier.testTag("routine_day_chip_${d.bitIndex}")
                                )
                            }
                        }
                        if (daysMask == 0) {
                            Text(
                                text = when (uiLang) {
                                    UiLanguage.BANGLA -> "কমপক্ষে ১টি দিন সিলেক্ট করুন"
                                    UiLanguage.BANGLISH -> "Kompokkhe 1ta din select koro"
                                    UiLanguage.ENGLISH -> "Select at least 1 day"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.amberWarning
                            )
                        }
                    }
                } else {
                    Surface(
                        color = palette.canvas,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.amberWarning.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showDatePicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = palette.amberWarning, modifier = Modifier.size(18.dp))
                                Text(specificDateKey, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(strings.routineSelectDateBtn, style = MaterialTheme.typography.labelMedium, color = palette.tealPrimary)
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.taskEditorDescLabel) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Separate switches for Alarm Sound and Voice Callout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Alarm, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(18.dp))
                        Text(strings.routineAlarmSwitchLabel, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = alarmEnabled, onCheckedChange = { alarmEnabled = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(18.dp))
                        Text(strings.routineVoiceSwitchLabel, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = voiceEnabled, onCheckedChange = { voiceEnabled = it })
                }

                if (conflictDetected) {
                    Text(
                        text = "Time overlaps with an existing block. Tap Save again to overwrite.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.amberWarning
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = useSpecificDate || daysMask != 0,
                onClick = {
                val startTotal = startHour * 60 + startMinute
                val endTotal = endHour * 60 + endMinute
                val (finalEndHr, finalEndMin) = if (endTotal <= startTotal) {
                    val adj = (startTotal + 30).coerceAtMost(23 * 60 + 59)
                    (adj / 60) to (adj % 60)
                } else {
                    endHour to endMinute
                }
                val block = ScheduleBlockEntity(
                    id = initial?.id ?: 0L,
                    startHour = startHour,
                    startMinute = startMinute,
                    endHour = finalEndHr,
                    endMinute = finalEndMin,
                    title = title.ifBlank { "Focus Block" },
                    description = description.ifBlank { "Committed discipline session" },
                    blockType = blockType,
                    isCommitted = true,
                    sortOrder = initial?.sortOrder ?: startHour,
                    alarmEnabled = alarmEnabled,
                    completedDateKey = initial?.completedDateKey.orEmpty(),
                    specificDateKey = if (useSpecificDate) specificDateKey else "",
                    daysOfWeekMask = if (useSpecificDate) 127 else daysMask,
                    voiceEnabled = voiceEnabled
                )
                val saved = onSave(block, conflictDetected)
                if (!saved) conflictDetected = true
            }) {
                Text(if (conflictDetected) "Overwrite" else strings.taskEditorSaveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.proofCancelBtn) }
        }
    )

    val isStart = pickingStart
    if (isStart != null) {
        val pickerState = rememberTimePickerState(
            initialHour = if (isStart) startHour else endHour,
            initialMinute = if (isStart) startMinute else endMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { pickingStart = null },
            containerColor = palette.card,
            title = { Text(if (isStart) strings.routineStartTimeLabel else strings.routineEndTimeLabel) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(onClick = {
                    if (isStart) {
                        startHour = pickerState.hour
                        startMinute = pickerState.minute
                        val sTot = startHour * 60 + startMinute
                        val eTot = endHour * 60 + endMinute
                        if (eTot <= sTot) {
                            val next = (sTot + 60).coerceAtMost(23 * 60 + 59)
                            endHour = next / 60
                            endMinute = next % 60
                        }
                    } else {
                        endHour = pickerState.hour
                        endMinute = pickerState.minute
                    }
                    pickingStart = null
                }) {
                    Text(strings.permOk)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = null }) { Text(strings.proofCancelBtn) }
            }
        )
    }

    if (showDatePicker) {
        val initialMillis = remember(specificDateKey) {
            runCatching {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(specificDateKey)?.time
            }.getOrNull() ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        specificDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
                    }
                    showDatePicker = false
                }) {
                    Text(strings.permOk)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.proofCancelBtn) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
