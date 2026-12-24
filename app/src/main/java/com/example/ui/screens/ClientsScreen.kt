package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.hub.ClientRecord
import com.example.data.hub.MAIN_CURRENCIES
import com.example.data.hub.SUPPORTED_COUNTRIES
import com.example.data.hub.findCountryMetaOrNull
import com.example.data.hub.formatClientMoney
import com.example.data.hub.formatLocalTimeForCountry
import com.example.data.hub.nextUpcomingHoliday
import com.example.export.ExportPreviewPayload
import com.example.export.PersonalHubExportHelper
import com.example.model.UiLanguage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.HubExportPreviewSheet
import com.example.ui.theme.LocalFocusPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClientsScreen(
    clients: List<ClientRecord>,
    uiLanguage: UiLanguage,
    onBack: () -> Unit,
    onSaveClient: (Long?, String, String, String, String, Double, String, Boolean?) -> Unit,
    onTogglePaid: (Long) -> Unit,
    onAddPayment: (Long, Double, String) -> Unit,
    onDeleteClient: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalFocusPalette.current
    val isBn = uiLanguage == UiLanguage.BANGLA
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var filterTab by remember { mutableIntStateOf(0) } // 0=Total, 1=Due, 2=Paid
    var editingClient by remember { mutableStateOf<ClientRecord?>(null) }
    var showClientSheet by remember { mutableStateOf(false) }
    var paymentTargetClient by remember { mutableStateOf<ClientRecord?>(null) }
    var exportPayload by remember { mutableStateOf<ExportPreviewPayload?>(null) }

    val dueClients = remember(clients) { clients.filter { it.dueAmount > 0.0 } }
    val paidClients = remember(clients) { clients.filter { it.totalBill > 0.0 && it.dueAmount <= 0.0 } }
    val filteredClients = remember(clients, dueClients, paidClients, filterTab) {
        when (filterTab) {
            1 -> dueClients
            2 -> paidClients
            else -> clients
        }
    }
    val totalAmountLabel = remember(clients) {
        formatGroupedClientAmounts(clients) { it.totalBill }
    }
    val dueAmountLabel = remember(dueClients, clients) {
        formatGroupedClientAmounts(dueClients, fallbackCurrency = clients.firstOrNull()?.currency) { it.dueAmount }
    }
    val paidAmountLabel = remember(paidClients, clients) {
        formatGroupedClientAmounts(clients, fallbackCurrency = clients.firstOrNull()?.currency) { it.paidAmount }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            tick = System.currentTimeMillis()
        }
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.US) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = if (isBn) "ক্লায়েন্ট" else "Clients",
            leadingIcon = Icons.Default.Groups,
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val bmp = PersonalHubExportHelper.renderClientsReportBitmap(clients, isBn)
                            val csv = PersonalHubExportHelper.buildClientsCsv(clients)
                            exportPayload = ExportPreviewPayload(
                                sheetTitle = if (isBn) "ক্লায়েন্ট সারাংশ প্রিভিউ" else "Clients Summary Preview",
                                fileBaseName = "clients_summary",
                                bitmap = bmp,
                                textContent = csv,
                                textFileExt = "csv",
                                textMimeType = "text/csv",
                                textActionLabel = "CSV"
                            )
                        },
                        modifier = Modifier.testTag("clients_export_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = if (isBn) "এক্সপোর্ট / ইমেজ সেভ" else "Preview & Export",
                            tint = palette.tealPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            editingClient = null
                            showClientSheet = true
                        },
                        modifier = Modifier.testTag("clients_add_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = if (isBn) "ক্লায়েন্ট যোগ করুন" else "Add client",
                            tint = palette.blueSecondary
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 3 Compact Summary Filter Buttons: Total | Due | Paid (with counts + amounts)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClientFilterTabButton(
                        label = if (isBn) "মোট" else "Total",
                        count = clients.size,
                        amountText = totalAmountLabel,
                        selected = filterTab == 0,
                        accent = palette.blueSecondary,
                        onClick = { filterTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clients_filter_total")
                    )
                    ClientFilterTabButton(
                        label = if (isBn) "বকেয়া" else "Due",
                        count = dueClients.size,
                        amountText = dueAmountLabel,
                        selected = filterTab == 1,
                        accent = palette.amberWarning,
                        onClick = { filterTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clients_filter_due")
                    )
                    ClientFilterTabButton(
                        label = if (isBn) "পেইড" else "Paid",
                        count = paidClients.size,
                        amountText = paidAmountLabel,
                        selected = filterTab == 2,
                        accent = palette.emeraldSuccess,
                        onClick = { filterTab = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clients_filter_paid")
                    )
                }
            }

            if (filteredClients.isEmpty()) {
                item {
                    val emptyTitle = when {
                        clients.isEmpty() -> if (isBn) "কোনো ক্লায়েন্ট নেই" else "No clients yet"
                        filterTab == 1 -> if (isBn) "কোনো বকেয়া ক্লায়েন্ট নেই" else "No due clients"
                        else -> if (isBn) "কোনো পরিশোধিত ক্লায়েন্ট নেই" else "No paid clients yet"
                    }
                    val emptySub = when {
                        clients.isEmpty() -> if (isBn) "দেশ, কারেন্সি, লাইভ সময়, ছুটি ও পেমেন্ট সহজভাবে রাখুন।" else "Track client country, currency, local time, holidays, and payments."
                        filterTab == 1 -> if (isBn) "সব ক্লায়েন্টের বিল পরিশোধিত আছে।" else "All billed clients are currently settled."
                        else -> if (isBn) "কোনো ক্লায়েন্টে Paid ক্লিক করলে এখানে দেখাবে।" else "Tap Paid on any client card to see them here."
                    }
                    EmptyStateCard(
                        icon = Icons.Default.Groups,
                        title = emptyTitle,
                        subtitle = emptySub,
                        accent = when (filterTab) {
                            1 -> palette.amberWarning
                            2 -> palette.emeraldSuccess
                            else -> palette.blueSecondary
                        },
                        actionLabel = if (clients.isEmpty()) (if (isBn) "ক্লায়েন্ট যোগ করুন" else "Add Client") else null,
                        onAction = if (clients.isEmpty()) {
                            {
                                editingClient = null
                                showClientSheet = true
                            }
                        } else null
                    )
                }
            } else {
                items(filteredClients, key = { it.id }) { client ->
                    var expanded by remember(client.id) { mutableStateOf(false) }
                    val matchedCountry = remember(client.countryCode) { findCountryMetaOrNull(client.countryCode) }
                    val displayCountry = matchedCountry?.name ?: client.countryCode.ifBlank { "" }
                    val localTime = remember(matchedCountry, tick) { matchedCountry?.let { formatLocalTimeForCountry(it) } }
                    val holiday = remember(matchedCountry, tick) { matchedCountry?.let { nextUpcomingHoliday(it) } }
                    val metaLine = buildString {
                        if (displayCountry.isNotBlank()) append(displayCountry)
                        if (localTime != null) {
                            if (isNotEmpty()) append(" · ")
                            append(localTime)
                        }
                        if (holiday != null) {
                            val dText = when (holiday.second) {
                                0 -> if (isBn) "আজ" else "Today"
                                1 -> if (isBn) "কাল" else "Tmrw"
                                else -> if (isBn) "${holiday.second}দ" else "${holiday.second}d"
                            }
                            if (isNotEmpty()) append(" · ")
                            append("${holiday.first} ($dText)")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = palette.card,
                        border = BorderStroke(
                            0.75.dp,
                            if (client.dueAmount > 0.0) palette.amberWarning.copy(alpha = 0.4f) else palette.outline.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Top row: Name + Meta + Edit/Delete icons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = client.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (metaLine.isNotBlank()) {
                                        Text(
                                            text = metaLine,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingClient = client
                                        showClientSheet = true
                                    },
                                    modifier = Modifier.testTag("client_edit_${client.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = if (isBn) "এডিট" else "Edit client",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteClient(client.id) },
                                    modifier = Modifier.testTag("client_delete_${client.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = if (isBn) "মুছে ফেলুন" else "Delete client",
                                        tint = palette.textMuted.copy(alpha = 0.75f),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            // Compact inline Bill strip + slim Pay / Details actions
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompactBillCell(
                                    label = if (isBn) "মোট" else "Total",
                                    value = formatClientMoney(client.totalBill, client.currency),
                                    accent = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                CompactBillCell(
                                    label = if (isBn) "পরিশোধ" else "Paid",
                                    value = formatClientMoney(client.paidAmount, client.currency),
                                    accent = palette.emeraldSuccess,
                                    modifier = Modifier.weight(1f)
                                )
                                CompactBillCell(
                                    label = if (isBn) "বকেয়া" else "Due",
                                    value = formatClientMoney(client.dueAmount, client.currency),
                                    accent = if (client.dueAmount > 0.0) palette.amberWarning else palette.emeraldSuccess,
                                    modifier = Modifier.weight(1f)
                                )

                                // 1-Tap Paid <-> Unpaid toggle pill
                                val isClientPaid = client.totalBill > 0.0 && client.dueAmount <= 0.0
                                if (client.totalBill > 0.0) {
                                    val pillAccent = if (isClientPaid) palette.emeraldSuccess else palette.amberWarning
                                    Surface(
                                        onClick = { onTogglePaid(client.id) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = pillAccent.copy(alpha = 0.14f),
                                        border = BorderStroke(0.75.dp, pillAccent.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .height(34.dp)
                                            .testTag("client_toggle_paid_${client.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isClientPaid) Icons.Default.Check else Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = pillAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (isClientPaid) {
                                                    if (isBn) "Paid" else "Paid"
                                                } else {
                                                    if (isBn) "Unpaid" else "Unpaid"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = pillAccent
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        onClick = { paymentTargetClient = client },
                                        shape = RoundedCornerShape(9.dp),
                                        color = palette.emeraldSuccess.copy(alpha = 0.14f),
                                        border = BorderStroke(0.75.dp, palette.emeraldSuccess.copy(alpha = 0.42f)),
                                        modifier = Modifier
                                            .height(34.dp)
                                            .testTag("client_pay_${client.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Payments,
                                                contentDescription = null,
                                                tint = palette.emeraldSuccess,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (isBn) "পেমেন্ট" else "Pay",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.emeraldSuccess
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = { expanded = !expanded },
                                    shape = RoundedCornerShape(9.dp),
                                    color = palette.cardElevated.copy(alpha = 0.6f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (isBn) "বিস্তারিত" else "Details",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = expanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 8.dp, top = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    HorizontalDivider(color = palette.outline.copy(alpha = 0.22f))
                                    if (client.contact.isNotBlank()) {
                                        Text(
                                            text = "${if (isBn) "যোগাযোগ" else "Contact"}: ${client.contact}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    if (client.notes.isNotBlank()) {
                                        Text(
                                            text = client.notes,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    if (client.payments.isNotEmpty()) {
                                        client.payments.forEach { p ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${dateFmt.format(Date(p.dateMillis))}${if (p.note.isNotBlank()) " · ${p.note}" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = formatClientMoney(p.amount, client.currency),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.emeraldSuccess
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            onClick = { paymentTargetClient = client },
                                            shape = RoundedCornerShape(8.dp),
                                            color = palette.emeraldSuccess.copy(alpha = 0.12f),
                                            border = BorderStroke(0.75.dp, palette.emeraldSuccess.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .height(32.dp)
                                                .testTag("client_partial_pay_${client.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = null,
                                                    tint = palette.emeraldSuccess,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = if (isBn) "আংশিক পেমেন্ট" else "Partial Pay",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.emeraldSuccess
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.blueSecondary)
                        .clickable {
                            editingClient = null
                            showClientSheet = true
                        }
                        .testTag("clients_bottom_add_btn"),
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
                            text = if (isBn) "নতুন ক্লায়েন্ট যোগ করুন" else "Add Client",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    if (showClientSheet) {
        ClientEditorSheet(
            existing = editingClient,
            isBn = isBn,
            onDismiss = { showClientSheet = false },
            onSave = { name, countryValue, contact, notes, bill, currency, markPaid ->
                onSaveClient(editingClient?.id, name, countryValue, contact, notes, bill, currency, markPaid)
                showClientSheet = false
            }
        )
    }

    paymentTargetClient?.let { target ->
        AddClientPaymentSheet(
            client = target,
            isBn = isBn,
            onDismiss = { paymentTargetClient = null },
            onSave = { amount, note ->
                onAddPayment(target.id, amount, note)
                paymentTargetClient = null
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
private fun CompactBillCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientEditorSheet(
    existing: ClientRecord?,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double, String, Boolean?) -> Unit
) {
    val palette = LocalFocusPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var countryInput by remember {
        mutableStateOf(
            existing?.let { rec -> findCountryMetaOrNull(rec.countryCode)?.name ?: rec.countryCode }.orEmpty()
        )
    }
    var currencyInput by remember { mutableStateOf(existing?.currency ?: "USD") }
    var contact by remember { mutableStateOf(existing?.contact.orEmpty()) }
    var totalBillText by remember { mutableStateOf(existing?.totalBill?.takeIf { it > 0 }?.toString()?.removeSuffix(".0").orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    val initialIsPaid = existing != null && existing.totalBill > 0.0 && existing.dueAmount <= 0.0
    var selectedPaid by remember { mutableStateOf(initialIsPaid) }
    var statusChanged by remember { mutableStateOf(false) }

    val filteredCountries = remember(countryInput) {
        val q = countryInput.trim().lowercase()
        if (q.isEmpty()) SUPPORTED_COUNTRIES
        else SUPPORTED_COUNTRIES.filter {
            it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
        }
    }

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
                text = if (existing != null) (if (isBn) "ক্লায়েন্ট এডিট" else "Edit Client")
                else (if (isBn) "নতুন ক্লায়েন্ট" else "New Client"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                label = { Text(if (isBn) "ক্লায়েন্টের নাম" else "Client name") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_name_input")
            )

            // Type OR pick country horizontally
            OutlinedTextField(
                value = countryInput,
                onValueChange = { countryInput = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                label = { Text(if (isBn) "দেশ লিখুন বা সিলেক্ট করুন" else "Country (type or pick)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_country_input")
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredCountries, key = { it.code }) { c ->
                    val isSelected = countryInput.trim().equals(c.name, ignoreCase = true) ||
                        countryInput.trim().equals(c.code, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { countryInput = c.name },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.blueSecondary.copy(alpha = 0.2f),
                            selectedLabelColor = palette.blueSecondary
                        ),
                        label = { Text(c.name, maxLines = 1) }
                    )
                }
            }

            // 5 Main Currency Quick Chips + Custom Currency Field
            Text(
                text = if (isBn) "কারেন্সি" else "Currency",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MAIN_CURRENCIES.forEach { opt ->
                    val isSelected = currencyInput.trim().equals(opt.code, ignoreCase = true) ||
                        currencyInput.trim() == opt.symbol
                    Surface(
                        onClick = { currencyInput = opt.code },
                        shape = RoundedCornerShape(9.dp),
                        color = if (isSelected) palette.tealPrimary else palette.cardElevated.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (isSelected) palette.tealPrimary else palette.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${opt.symbol} ${opt.code}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = totalBillText,
                    onValueChange = { totalBillText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text(if (isBn) "মোট বিল" else "Total bill") },
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = currencyInput,
                    onValueChange = { currencyInput = it.take(6) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(if (isBn) "কাস্টম" else "Code") },
                    placeholder = { Text("AED") },
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("client_currency_input")
                )
            }

            // Payment Status toggle: Unpaid <-> Paid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBn) "স্ট্যাটাস" else "Status",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary
                )
                Surface(
                    onClick = {
                        selectedPaid = false
                        statusChanged = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (!selectedPaid) palette.amberWarning else palette.cardElevated.copy(alpha = 0.55f),
                    border = BorderStroke(
                        0.8.dp,
                        if (!selectedPaid) palette.amberWarning else palette.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("client_status_unpaid_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isBn) "Unpaid" else "Unpaid",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (!selectedPaid) Color.White else palette.textSecondary
                        )
                    }
                }
                Surface(
                    onClick = {
                        selectedPaid = true
                        statusChanged = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedPaid) palette.emeraldSuccess else palette.cardElevated.copy(alpha = 0.55f),
                    border = BorderStroke(
                        0.8.dp,
                        if (selectedPaid) palette.emeraldSuccess else palette.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("client_status_paid_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isBn) "Paid" else "Paid",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedPaid) Color.White else palette.textSecondary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = contact,
                onValueChange = { contact = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                label = { Text(if (isBn) "ইমেইল / হোয়াটসঅ্যাপ" else "Contact (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                shape = RoundedCornerShape(12.dp),
                label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Notes (optional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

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
                val canSave = name.isNotBlank()
                Surface(
                    onClick = {
                        if (canSave) {
                            val rawCountry = countryInput.trim()
                            val savedCountry = findCountryMetaOrNull(rawCountry)?.code ?: rawCountry
                            onSave(
                                name.trim(),
                                savedCountry,
                                contact.trim(),
                                notes.trim(),
                                totalBillText.toDoubleOrNull() ?: 0.0,
                                currencyInput.trim().ifEmpty { "USD" },
                                if (statusChanged) selectedPaid else null
                            )
                        }
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(12.dp),
                    color = if (canSave) palette.blueSecondary else palette.outline.copy(alpha = 0.45f),
                    modifier = Modifier
                        .weight(1.8f)
                        .height(42.dp)
                        .testTag("client_save_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isBn) "সেভ করুন" else "Save Client",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (canSave) Color.White else palette.textMuted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddClientPaymentSheet(
    client: ClientRecord,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit
) {
    val palette = LocalFocusPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf(if (client.dueAmount > 0) client.dueAmount.toString().removeSuffix(".0") else "") }
    var note by remember { mutableStateOf("") }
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
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${if (isBn) "পেমেন্ট" else "Payment"} · ${client.name} (${client.currency.uppercase(Locale.US)})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                label = { Text(if (isBn) "পরিমাণ (${client.currency.uppercase(Locale.US)})" else "Amount (${client.currency.uppercase(Locale.US)})") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Note (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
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
                            color = palette.textSecondary
                        )
                    }
                }
                Surface(
                    onClick = { if (amount > 0.0) onSave(amount, note.trim()) },
                    enabled = amount > 0.0,
                    shape = RoundedCornerShape(12.dp),
                    color = if (amount > 0.0) palette.emeraldSuccess else palette.outline.copy(alpha = 0.45f),
                    modifier = Modifier
                        .weight(1.8f)
                        .height(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isBn) "সেভ করুন" else "Save Payment",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (amount > 0.0) Color.White else palette.textMuted
                        )
                    }
                }
            }
        }
    }
}

private fun formatGroupedClientAmounts(
    list: List<ClientRecord>,
    fallbackCurrency: String? = null,
    selector: (ClientRecord) -> Double
): String {
    val grouped = list
        .groupBy { it.currency.uppercase(Locale.US) }
        .mapValues { (_, items) -> items.sumOf(selector) }
        .filterValues { it > 0.0 }
        .map { (curr, sum) -> formatClientMoney(sum, curr) }
    if (grouped.isNotEmpty()) return grouped.joinToString(" · ")
    return if (!fallbackCurrency.isNullOrBlank()) formatClientMoney(0.0, fallbackCurrency) else "0"
}

@Composable
private fun ClientFilterTabButton(
    label: String,
    count: Int,
    amountText: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else palette.card,
        border = BorderStroke(
            width = if (selected) 1.dp else 0.75.dp,
            color = if (selected) accent.copy(alpha = 0.55f) else palette.outline.copy(alpha = 0.3f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "$label ($count)",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = amountText,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = if (selected) accent else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

