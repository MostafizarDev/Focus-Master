package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.hub.FINANCE_CATEGORIES
import com.example.data.hub.FinanceEntry
import com.example.data.hub.FinanceType
import com.example.data.hub.formatMoneyAmount
import com.example.data.hub.resolveFinanceCategoryLabel
import com.example.export.ExportPreviewPayload
import com.example.export.PersonalHubExportHelper
import com.example.model.UiLanguage
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.HubExportPreviewSheet
import com.example.ui.theme.LocalFocusPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun MoneyScreen(
    entries: List<FinanceEntry>,
    uiLanguage: UiLanguage,
    onBack: () -> Unit,
    onAddEntry: (FinanceType, Double, String, String, String, Long) -> Unit,
    onToggleSettled: (Long) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    openAddOnStart: Boolean = false,
    onConsumedOpenAdd: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val palette = LocalFocusPalette.current
    val isBn = uiLanguage == UiLanguage.BANGLA
    var selectedTab by remember { mutableIntStateOf(0) } // 0=All, 1=Due, 2=Summary
    var showAddSheet by remember { mutableStateOf(false) }
    var exportPayload by remember { mutableStateOf<ExportPreviewPayload?>(null) }

    LaunchedEffect(openAddOnStart) {
        if (openAddOnStart) {
            showAddSheet = true
            onConsumedOpenAdd()
        }
    }

    // Month switcher state
    var monthOffset by remember { mutableIntStateOf(0) }
    val selectedMonthCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val selectedMonthKey = remember(selectedMonthCal) {
        SimpleDateFormat("yyyy-MM", Locale.US).format(selectedMonthCal.time)
    }
    val selectedMonthLabel = remember(selectedMonthCal) {
        SimpleDateFormat("MMMM yyyy", Locale.US).format(selectedMonthCal.time)
    }

    val monthEntries = remember(entries, selectedMonthKey) {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
        entries.filter { fmt.format(Date(it.dateMillis)) == selectedMonthKey }
    }
    val monthIncome = remember(monthEntries) {
        monthEntries.filter { it.type == FinanceType.INCOME }.sumOf { it.amount }
    }
    val monthExpense = remember(monthEntries) {
        monthEntries.filter { it.type == FinanceType.EXPENSE }.sumOf { it.amount }
    }
    val balance = monthIncome - monthExpense
    val pendingDues = remember(entries) {
        entries.filter { it.type == FinanceType.DUE_TO_PAY || it.type == FinanceType.DUE_TO_RECEIVE }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.US) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = if (isBn) "ওয়ালেট" else "Wallet",
            subtitle = selectedMonthLabel,
            leadingIcon = Icons.Default.AccountBalanceWallet,
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val bmp = PersonalHubExportHelper.renderWalletReportBitmap(selectedMonthLabel, monthEntries, isBn)
                            val csv = PersonalHubExportHelper.buildWalletCsv(selectedMonthLabel, monthEntries, isBn)
                            exportPayload = ExportPreviewPayload(
                                sheetTitle = if (isBn) "ওয়ালেট রিপোর্ট প্রিভিউ" else "Wallet Report Preview",
                                fileBaseName = "wallet_$selectedMonthKey",
                                bitmap = bmp,
                                textContent = csv,
                                textFileExt = "csv",
                                textMimeType = "text/csv",
                                textActionLabel = "CSV"
                            )
                        },
                        modifier = Modifier.testTag("wallet_export_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = if (isBn) "এক্সপোর্ট / ইমেজ সেভ" else "Preview & Export",
                            tint = palette.tealPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { showAddSheet = true },
                        modifier = Modifier.testTag("wallet_add_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = if (isBn) "নতুন এন্ট্রি" else "Add entry",
                            tint = palette.emeraldSuccess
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
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Compact Month Switcher
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.card,
                    border = BorderStroke(0.75.dp, palette.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { monthOffset -= 1 },
                            modifier = Modifier.testTag("wallet_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = if (isBn) "আগের মাস" else "Previous month",
                                tint = palette.textSecondary
                            )
                        }
                        Text(
                            text = selectedMonthLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        IconButton(
                            onClick = { monthOffset += 1 },
                            modifier = Modifier.testTag("wallet_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = if (isBn) "পরের মাস" else "Next month",
                                tint = palette.textSecondary
                            )
                        }
                    }
                }
            }

            // Compact Monthly Summary Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WalletSummaryCell(
                        label = if (isBn) "আয়" else "Income",
                        amount = formatMoneyAmount(monthIncome),
                        accent = palette.emeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    WalletSummaryCell(
                        label = if (isBn) "খরচ" else "Expense",
                        amount = formatMoneyAmount(monthExpense),
                        accent = palette.crimsonError,
                        modifier = Modifier.weight(1f)
                    )
                    WalletSummaryCell(
                        label = if (isBn) "ব্যালেন্স" else "Balance",
                        amount = formatMoneyAmount(balance),
                        accent = if (balance >= 0) palette.blueSecondary else palette.amberWarning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Simple Slim Tab Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WalletSlimTab(
                        label = if (isBn) "সব" else "All",
                        selected = selectedTab == 0,
                        accent = palette.tealPrimary,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wallet_tab_all")
                    )
                    WalletSlimTab(
                        label = if (isBn) "দেনা (${pendingDues.size})" else "Due (${pendingDues.size})",
                        selected = selectedTab == 1,
                        accent = palette.amberWarning,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wallet_tab_due")
                    )
                    WalletSlimTab(
                        label = if (isBn) "সামারি" else "Summary",
                        selected = selectedTab == 2,
                        accent = palette.blueSecondary,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wallet_tab_summary")
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    if (monthEntries.isEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            EmptyStateCard(
                                icon = Icons.Default.AccountBalanceWallet,
                                title = if (isBn) "এই মাসে কোনো হিসাব নেই" else "No entries for this month",
                                subtitle = if (isBn) "তারিখ ও মাসসহ আয়, খরচ বা দেনা-পাওনা সহজে যোগ করুন।" else "Add income, expenses, or dues with any date and month.",
                                accent = palette.emeraldSuccess,
                                actionLabel = if (isBn) "হিসাব যোগ করুন" else "Add Entry",
                                onAction = { showAddSheet = true }
                            )
                        }
                    } else {
                        items(monthEntries, key = { it.id }) { entry ->
                            CompactWalletRow(
                                entry = entry,
                                isBn = isBn,
                                dateLabel = dateFmt.format(Date(entry.dateMillis)),
                                onMarkPaid = { onToggleSettled(entry.id) },
                                onDelete = { onDeleteEntry(entry.id) }
                            )
                        }
                    }
                }
                1 -> {
                    if (pendingDues.isEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            EmptyStateCard(
                                icon = Icons.Default.CheckCircle,
                                title = if (isBn) "কোনো বাকি দেনা বা পাওনা নেই" else "All settled up",
                                subtitle = if (isBn) "দেনা 'Paid' করলে তা স্বয়ংক্রিয়ভাবে খরচে যুক্ত হয়ে যাবে।" else "Marking a payable as Paid automatically moves it to Expenses.",
                                accent = palette.amberWarning,
                                actionLabel = if (isBn) "দেনা/পাওনা যোগ" else "Add Due",
                                onAction = { showAddSheet = true }
                            )
                        }
                    } else {
                        items(pendingDues, key = { it.id }) { entry ->
                            CompactWalletRow(
                                entry = entry,
                                isBn = isBn,
                                dateLabel = dateFmt.format(Date(entry.dateMillis)),
                                onMarkPaid = { onToggleSettled(entry.id) },
                                onDelete = { onDeleteEntry(entry.id) }
                            )
                        }
                    }
                }
                else -> {
                    val byCat = monthEntries
                        .filter { it.type == FinanceType.EXPENSE }
                        .groupBy { resolveFinanceCategoryLabel(it.categoryKey, isBn) }
                        .map { (label, list) -> label to list.sumOf { it.amount } }
                        .sortedByDescending { it.second }

                    val incomeByCat = monthEntries
                        .filter { it.type == FinanceType.INCOME }
                        .groupBy { resolveFinanceCategoryLabel(it.categoryKey, isBn) }
                        .map { (label, list) -> label to list.sumOf { it.amount } }
                        .sortedByDescending { it.second }

                    if (byCat.isEmpty() && incomeByCat.isEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            EmptyStateCard(
                                icon = Icons.Default.TrendingUp,
                                title = if (isBn) "এই মাসে কোনো সামারি নেই" else "No summary for $selectedMonthLabel",
                                subtitle = if (isBn) "আয় বা খরচ যোগ করলে খাত অনুযায়ী হিসাব এখানে দেখাবে।" else "Add income or expenses to see the breakdown.",
                                accent = palette.blueSecondary
                            )
                        }
                    } else {
                        if (byCat.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isBn) "খরচের খাত" else "Expenses by Category",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(byCat, key = { "exp_${it.first}" }) { (label, sum) ->
                                val ratio = if (monthExpense > 0) (sum / monthExpense).toFloat().coerceIn(0f, 1f) else 0f
                                CompactCategoryBarRow(
                                    label = label,
                                    value = "${formatMoneyAmount(sum)} (${(ratio * 100).toInt()}%)",
                                    ratio = ratio,
                                    accent = palette.crimsonError
                                )
                            }
                        }
                        if (incomeByCat.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isBn) "আয়ের খাত" else "Income by Category",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(incomeByCat, key = { "inc_${it.first}" }) { (label, sum) ->
                                val ratio = if (monthIncome > 0) (sum / monthIncome).toFloat().coerceIn(0f, 1f) else 0f
                                CompactCategoryBarRow(
                                    label = label,
                                    value = formatMoneyAmount(sum),
                                    ratio = ratio,
                                    accent = palette.emeraldSuccess
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.emeraldSuccess)
                        .clickable { showAddSheet = true }
                        .testTag("wallet_bottom_add_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isBn) "নতুন এন্ট্রি যোগ করুন" else "Add Entry",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddWalletEntrySheet(
            isBn = isBn,
            initialDateMillis = if (monthOffset == 0) System.currentTimeMillis() else selectedMonthCal.timeInMillis,
            onDismiss = { showAddSheet = false },
            onSave = { type, amount, catValue, person, note, dateMillis ->
                onAddEntry(type, amount, catValue, note, person, dateMillis)
                showAddSheet = false
            }
        )
    }

    exportPayload?.let { payload ->
        HubExportPreviewSheet(
            payload = payload,
            isBn = isBn,
            onDismiss = { exportPayload = null }
        )
    }
}

@Composable
private fun WalletSummaryCell(
    label: String,
    amount: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.card,
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WalletSlimTab(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusPalette.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else palette.card)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactCategoryBarRow(
    label: String,
    value: String,
    ratio: Float,
    accent: Color
) {
    val palette = LocalFocusPalette.current
    CommandGlassCard(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
        contentSpacing = 5.dp,
        cornerRadius = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            color = accent,
            trackColor = palette.outline.copy(alpha = 0.28f),
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun CompactWalletRow(
    entry: FinanceEntry,
    isBn: Boolean,
    dateLabel: String,
    onMarkPaid: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val catLabel = resolveFinanceCategoryLabel(entry.categoryKey, isBn)
    val isDue = entry.type == FinanceType.DUE_TO_PAY || entry.type == FinanceType.DUE_TO_RECEIVE
    val accent = when (entry.type) {
        FinanceType.INCOME -> palette.emeraldSuccess
        FinanceType.EXPENSE -> palette.crimsonError
        FinanceType.DUE_TO_PAY -> palette.amberWarning
        FinanceType.DUE_TO_RECEIVE -> palette.blueSecondary
    }
    val typeTag = when (entry.type) {
        FinanceType.INCOME -> if (isBn) "আয়" else "Income"
        FinanceType.EXPENSE -> if (isBn) "খরচ" else "Expense"
        FinanceType.DUE_TO_PAY -> if (isBn) "দিতে হবে" else "To Pay"
        FinanceType.DUE_TO_RECEIVE -> if (isBn) "পাবো" else "Receive"
    }
    val icon = if (entry.type == FinanceType.INCOME || entry.type == FinanceType.DUE_TO_RECEIVE) {
        Icons.Default.TrendingUp
    } else {
        Icons.Default.TrendingDown
    }
    val titleText = if (entry.personName.isNotBlank()) "${entry.personName} · $catLabel" else catLabel
    val metaText = buildString {
        append(dateLabel)
        append(" · ")
        append(typeTag)
        if (entry.note.isNotBlank()) {
            append(" · ")
            append(entry.note)
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.card,
        border = BorderStroke(0.75.dp, if (isDue) accent.copy(alpha = 0.4f) else palette.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = formatMoneyAmount(entry.amount),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1
                )
                if (isDue) {
                    Surface(
                        onClick = onMarkPaid,
                        shape = RoundedCornerShape(8.dp),
                        color = palette.emeraldSuccess.copy(alpha = 0.14f),
                        border = BorderStroke(0.75.dp, palette.emeraldSuccess.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("wallet_pay_${entry.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = palette.emeraldSuccess,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (entry.type == FinanceType.DUE_TO_PAY) {
                                    if (isBn) "Paid" else "Paid"
                                } else {
                                    if (isBn) "পেয়েছি" else "Got"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.emeraldSuccess
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("wallet_delete_${entry.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = if (isBn) "মুছে ফেলুন" else "Delete",
                    tint = palette.textMuted.copy(alpha = 0.75f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

private data class WalletTypeOption(
    val type: FinanceType,
    val labelEn: String,
    val labelBn: String,
    val icon: ImageVector,
    val color: Color,
    val saveLabelEn: String,
    val saveLabelBn: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWalletEntrySheet(
    isBn: Boolean,
    initialDateMillis: Long,
    onDismiss: () -> Unit,
    onSave: (FinanceType, Double, String, String, String, Long) -> Unit
) {
    val palette = LocalFocusPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val typeOptions = remember(palette) {
        listOf(
            WalletTypeOption(
                type = FinanceType.EXPENSE,
                labelEn = "Expense",
                labelBn = "খরচ",
                icon = Icons.Default.ArrowUpward,
                color = palette.crimsonError,
                saveLabelEn = "Save Expense",
                saveLabelBn = "খরচ সেভ"
            ),
            WalletTypeOption(
                type = FinanceType.INCOME,
                labelEn = "Income",
                labelBn = "আয়",
                icon = Icons.Default.ArrowDownward,
                color = palette.emeraldSuccess,
                saveLabelEn = "Save Income",
                saveLabelBn = "আয় সেভ"
            ),
            WalletTypeOption(
                type = FinanceType.DUE_TO_PAY,
                labelEn = "To Pay",
                labelBn = "দিতে হবে",
                icon = Icons.Default.Schedule,
                color = palette.amberWarning,
                saveLabelEn = "Save Payable",
                saveLabelBn = "দেনা সেভ"
            ),
            WalletTypeOption(
                type = FinanceType.DUE_TO_RECEIVE,
                labelEn = "Receive",
                labelBn = "পাবো",
                icon = Icons.Default.CallReceived,
                color = palette.blueSecondary,
                saveLabelEn = "Save Due",
                saveLabelBn = "পাওনা সেভ"
            )
        )
    }

    var selectedType by remember { mutableStateOf(FinanceType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var selectedCategoryKey by remember { mutableStateOf("FOOD") }
    var customCategory by remember { mutableStateOf("") }
    var personName by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedDateMillis by remember { mutableLongStateOf(initialDateMillis) }
    var showDatePicker by remember { mutableStateOf(false) }

    val dateLabelFmt = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.US) }
    val activeOpt = typeOptions.first { it.type == selectedType }
    val activeAccent by animateColorAsState(
        targetValue = activeOpt.color,
        animationSpec = tween(200),
        label = "wallet_type_accent"
    )
    val amount = amountText.toDoubleOrNull() ?: 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isBn) "নতুন ওয়ালেট এন্ট্রি" else "Add Entry",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            // Compact 4-Color Type Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                typeOptions.forEach { opt ->
                    CompactTypeChip(
                        option = opt,
                        selected = selectedType == opt.type,
                        isBn = isBn,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedType = opt.type
                            if (opt.type == FinanceType.INCOME && selectedCategoryKey !in listOf("SALARY", "FREELANCE", "OTHER")) {
                                selectedCategoryKey = "FREELANCE"
                            }
                        }
                    )
                }
            }

            // Amount + Date side by side for clean compact layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    prefix = {
                        Text(
                            text = "৳ ",
                            fontWeight = FontWeight.Bold,
                            color = activeAccent
                        )
                    },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        color = palette.textPrimary
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = activeAccent,
                        unfocusedBorderColor = activeAccent.copy(alpha = 0.45f),
                        cursorColor = activeAccent
                    ),
                    label = { Text(if (isBn) "পরিমাণ" else "Amount") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_amount_input")
                )

                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.cardElevated.copy(alpha = if (palette.isDark) 0.5f else 0.7f),
                    border = BorderStroke(0.9.dp, palette.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("wallet_pick_date_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = activeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = if (isBn) "তারিখ ও মাস" else "Date",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Text(
                                text = dateLabelFmt.format(Date(selectedDateMillis)),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (selectedType == FinanceType.DUE_TO_PAY || selectedType == FinanceType.DUE_TO_RECEIVE) {
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    label = {
                        Text(
                            if (selectedType == FinanceType.DUE_TO_PAY) {
                                if (isBn) "কাকে দিতে হবে" else "Who to pay"
                            } else {
                                if (isBn) "কার কাছ থেকে পাবেন" else "Who owes you"
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_person_input")
                )
            }

            // Left-to-right horizontal category strip
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 6.dp)
            ) {
                items(FINANCE_CATEGORIES, key = { it.key }) { cat ->
                    val isSelected = customCategory.isBlank() && selectedCategoryKey == cat.key
                    Surface(
                        onClick = {
                            customCategory = ""
                            selectedCategoryKey = cat.key
                        },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) activeAccent else palette.cardElevated.copy(alpha = if (palette.isDark) 0.5f else 0.72f),
                        border = BorderStroke(
                            width = if (isSelected) 0.dp else 0.8.dp,
                            color = if (isSelected) Color.Transparent else palette.outline.copy(alpha = 0.4f)
                        )
                    ) {
                        Text(
                            text = if (isBn) cat.labelBn else cat.labelEn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else palette.textPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customCategory,
                    onValueChange = { customCategory = it },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(if (isBn) "কাস্টম ক্যাটাগরি" else "Custom category") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = activeAccent,
                        cursorColor = activeAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_custom_category_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(if (isBn) "নোট" else "Note") },
                    modifier = Modifier.weight(1f)
                )
            }

            // Simple, slim Save / Cancel buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    color = palette.cardElevated.copy(alpha = 0.55f),
                    border = BorderStroke(0.8.dp, palette.outline.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isBn) "বাতিল" else "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (amount > 0.0) {
                            val finalCategory = customCategory.trim().ifEmpty { selectedCategoryKey }
                            onSave(selectedType, amount, finalCategory, personName.trim(), note.trim(), selectedDateMillis)
                        }
                    },
                    enabled = amount > 0.0,
                    shape = RoundedCornerShape(12.dp),
                    color = if (amount > 0.0) activeAccent else palette.outline.copy(alpha = 0.45f),
                    modifier = Modifier
                        .weight(1.8f)
                        .height(42.dp)
                        .testTag("wallet_save_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isBn) activeOpt.saveLabelBn else activeOpt.saveLabelEn,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (amount > 0.0) Color.White else palette.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
                            val localCal = Calendar.getInstance().apply {
                                set(utcCal.get(Calendar.YEAR), utcCal.get(Calendar.MONTH), utcCal.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            selectedDateMillis = localCal.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(if (isBn) "ঠিক আছে" else "OK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(if (isBn) "বাতিল" else "Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun CompactTypeChip(
    option: WalletTypeOption,
    selected: Boolean,
    isBn: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) option.color else option.color.copy(alpha = 0.1f),
        animationSpec = tween(160),
        label = "wallet_chip_bg"
    )
    val fg = if (selected) Color.White else option.color
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(0.8.dp, if (selected) option.color else option.color.copy(alpha = 0.35f)),
        modifier = modifier.height(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = if (isBn) option.labelBn else option.labelEn,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.1.sp,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
