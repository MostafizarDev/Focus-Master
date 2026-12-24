package com.example.data.hub

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class PersonalHubStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "personal_hub_v1.json")
    private val _state = MutableStateFlow(loadFromDisk())
    val state: StateFlow<PersonalHubState> = _state.asStateFlow()

    private fun nextId(): Long = System.currentTimeMillis() + (Math.random() * 1000).toLong()

    private fun loadFromDisk(): PersonalHubState {
        return runCatching {
            if (!file.exists()) return PersonalHubState()
            decodeJson(file.readText())
        }.getOrDefault(PersonalHubState())
    }

    private suspend fun persist(newState: PersonalHubState) {
        _state.value = newState
        withContext(Dispatchers.IO) {
            runCatching {
                val tmp = File(file.parentFile, "${file.name}.tmp")
                tmp.writeText(encodeJson(newState))
                if (file.exists()) file.delete()
                tmp.renameTo(file)
            }
        }
    }

    fun exportJson(): String = encodeJson(_state.value)

    suspend fun importJson(raw: String): Boolean {
        return runCatching {
            val decoded = decodeJson(raw)
            persist(decoded)
            true
        }.getOrDefault(false)
    }

    // ==================== Finance / Money ====================
    suspend fun addFinanceEntry(
        type: FinanceType,
        amount: Double,
        categoryKey: String,
        note: String,
        personName: String,
        dateMillis: Long = System.currentTimeMillis()
    ) {
        val entry = FinanceEntry(
            id = nextId(),
            type = type,
            amount = amount.coerceAtLeast(0.0),
            categoryKey = categoryKey,
            note = note.trim(),
            personName = personName.trim(),
            dateMillis = dateMillis,
            isSettled = false
        )
        val cur = _state.value
        persist(cur.copy(financeEntries = (listOf(entry) + cur.financeEntries).sortedByDescending { it.dateMillis }))
    }

    suspend fun toggleFinanceSettled(id: Long): FinanceEntry? {
        val cur = _state.value
        var updatedEntry: FinanceEntry? = null
        val newList = cur.financeEntries.map { entry ->
            if (entry.id == id) {
                val moved = when (entry.type) {
                    FinanceType.DUE_TO_PAY -> entry.copy(
                        type = FinanceType.EXPENSE,
                        isSettled = true,
                        dateMillis = System.currentTimeMillis()
                    )
                    FinanceType.DUE_TO_RECEIVE -> entry.copy(
                        type = FinanceType.INCOME,
                        isSettled = true,
                        dateMillis = System.currentTimeMillis()
                    )
                    else -> entry.copy(isSettled = !entry.isSettled)
                }
                updatedEntry = moved
                moved
            } else {
                entry
            }
        }.sortedByDescending { it.dateMillis }
        persist(cur.copy(financeEntries = newList))
        return updatedEntry
    }

    suspend fun deleteFinanceEntry(id: Long) {
        val cur = _state.value
        persist(cur.copy(financeEntries = cur.financeEntries.filterNot { it.id == id }))
    }

    // ==================== Clients ====================
    suspend fun saveClient(
        existingId: Long?,
        name: String,
        countryCode: String,
        contact: String,
        notes: String,
        totalBill: Double,
        currency: String = "USD",
        markPaid: Boolean? = null
    ) {
        val cleanCurrency = currency.trim().ifEmpty { "USD" }
        val safeBill = totalBill.coerceAtLeast(0.0)
        val cur = _state.value
        val updatedList = if (existingId != null) {
            cur.clients.map { existing ->
                if (existing.id == existingId) {
                    val updatedPayments = resolvePaymentsForStatus(existing.payments, safeBill, markPaid)
                    existing.copy(
                        name = name.trim(),
                        countryCode = countryCode,
                        contact = contact.trim(),
                        notes = notes.trim(),
                        totalBill = safeBill,
                        currency = cleanCurrency,
                        payments = updatedPayments
                    )
                } else existing
            }
        } else {
            val initialPayments = if (markPaid == true && safeBill > 0.0) {
                listOf(ClientPayment(id = nextId(), amount = safeBill, note = "Paid"))
            } else {
                emptyList()
            }
            listOf(
                ClientRecord(
                    id = nextId(),
                    name = name.trim(),
                    countryCode = countryCode,
                    contact = contact.trim(),
                    notes = notes.trim(),
                    totalBill = safeBill,
                    currency = cleanCurrency,
                    payments = initialPayments
                )
            ) + cur.clients
        }
        persist(cur.copy(clients = updatedList))
    }

    private fun resolvePaymentsForStatus(
        existingPayments: List<ClientPayment>,
        totalBill: Double,
        markPaid: Boolean?
    ): List<ClientPayment> {
        return when (markPaid) {
            null -> existingPayments
            false -> emptyList()
            true -> {
                if (totalBill <= 0.0) {
                    emptyList()
                } else {
                    val paidSoFar = existingPayments.sumOf { it.amount }
                    when {
                        paidSoFar < totalBill -> {
                            listOf(ClientPayment(id = nextId(), amount = totalBill - paidSoFar, note = "Paid")) + existingPayments
                        }
                        paidSoFar > totalBill -> {
                            listOf(ClientPayment(id = nextId(), amount = totalBill, note = "Paid"))
                        }
                        else -> existingPayments
                    }
                }
            }
        }
    }

    suspend fun toggleClientPaidStatus(clientId: Long): ClientRecord? {
        val cur = _state.value
        var updatedClient: ClientRecord? = null
        val newList = cur.clients.map { c ->
            if (c.id == clientId) {
                if (c.totalBill <= 0.0) {
                    updatedClient = c
                    c
                } else {
                    val currentlyPaid = c.dueAmount <= 0.0
                    val nextPayments = if (currentlyPaid) {
                        emptyList()
                    } else {
                        listOf(ClientPayment(id = nextId(), amount = c.dueAmount, note = "Paid")) + c.payments
                    }
                    val changed = c.copy(payments = nextPayments)
                    updatedClient = changed
                    changed
                }
            } else c
        }
        persist(cur.copy(clients = newList))
        return updatedClient
    }

    suspend fun addClientPayment(clientId: Long, amount: Double, note: String) {
        if (amount <= 0.0) return
        val payment = ClientPayment(id = nextId(), amount = amount, note = note.trim())
        val cur = _state.value
        persist(
            cur.copy(
                clients = cur.clients.map { c ->
                    if (c.id == clientId) c.copy(payments = listOf(payment) + c.payments) else c
                }
            )
        )
    }

    suspend fun deleteClient(id: Long) {
        val cur = _state.value
        persist(cur.copy(clients = cur.clients.filterNot { it.id == id }))
    }

    // ==================== Notes ====================
    suspend fun saveNote(existingId: Long?, title: String, content: String, tag: String) {
        val now = System.currentTimeMillis()
        val cur = _state.value
        val list = if (existingId != null) {
            cur.notes.map {
                if (it.id == existingId) it.copy(title = title.trim(), content = content.trim(), tag = tag, updatedAtMillis = now)
                else it
            }
        } else {
            listOf(PersonalNote(id = nextId(), title = title.trim(), content = content.trim(), tag = tag, updatedAtMillis = now)) + cur.notes
        }
        persist(cur.copy(notes = list.sortedWith(compareByDescending<PersonalNote> { it.isPinned }.thenByDescending { it.updatedAtMillis })))
    }

    suspend fun toggleNotePin(id: Long) {
        val cur = _state.value
        val list = cur.notes.map { if (it.id == id) it.copy(isPinned = !it.isPinned) else it }
            .sortedWith(compareByDescending<PersonalNote> { it.isPinned }.thenByDescending { it.updatedAtMillis })
        persist(cur.copy(notes = list))
    }

    suspend fun deleteNote(id: Long) {
        val cur = _state.value
        persist(cur.copy(notes = cur.notes.filterNot { it.id == id }))
    }

    // ==================== Habits ====================
    suspend fun addHabit(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val cur = _state.value
        persist(cur.copy(habits = cur.habits + HabitItem(id = nextId(), title = clean)))
    }

    suspend fun toggleHabitToday(id: Long, dateKey: String = todayHubDateKey()) {
        val cur = _state.value
        persist(
            cur.copy(
                habits = cur.habits.map { h ->
                    if (h.id == id) {
                        val updated = if (dateKey in h.completedDateKeys) h.completedDateKeys - dateKey else h.completedDateKeys + dateKey
                        h.copy(completedDateKeys = updated)
                    } else h
                }
            )
        )
    }

    suspend fun deleteHabit(id: Long) {
        val cur = _state.value
        persist(cur.copy(habits = cur.habits.filterNot { it.id == id }))
    }

    // ==================== Events ====================
    suspend fun saveEvent(existingId: Long?, title: String, dateMillis: Long, category: String, note: String) {
        val cur = _state.value
        val list = if (existingId != null) {
            cur.events.map {
                if (it.id == existingId) it.copy(title = title.trim(), dateMillis = dateMillis, category = category, note = note.trim())
                else it
            }
        } else {
            cur.events + EventItem(id = nextId(), title = title.trim(), dateMillis = dateMillis, category = category, note = note.trim())
        }
        persist(cur.copy(events = list.sortedBy { it.dateMillis }))
    }

    suspend fun deleteEvent(id: Long) {
        val cur = _state.value
        persist(cur.copy(events = cur.events.filterNot { it.id == id }))
    }

    private fun encodeJson(s: PersonalHubState): String {
        val root = JSONObject()
        val finArr = JSONArray()
        s.financeEntries.forEach { e ->
            finArr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("type", e.type.name)
                    .put("amount", e.amount)
                    .put("categoryKey", e.categoryKey)
                    .put("note", e.note)
                    .put("personName", e.personName)
                    .put("dateMillis", e.dateMillis)
                    .put("isSettled", e.isSettled)
            )
        }
        root.put("finance", finArr)

        val clArr = JSONArray()
        s.clients.forEach { c ->
            val payArr = JSONArray()
            c.payments.forEach { p ->
                payArr.put(JSONObject().put("id", p.id).put("amount", p.amount).put("note", p.note).put("dateMillis", p.dateMillis))
            }
            clArr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("name", c.name)
                    .put("countryCode", c.countryCode)
                    .put("contact", c.contact)
                    .put("notes", c.notes)
                    .put("totalBill", c.totalBill)
                    .put("currency", c.currency)
                    .put("payments", payArr)
                    .put("createdAtMillis", c.createdAtMillis)
            )
        }
        root.put("clients", clArr)

        val noteArr = JSONArray()
        s.notes.forEach { n ->
            noteArr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("title", n.title)
                    .put("content", n.content)
                    .put("tag", n.tag)
                    .put("isPinned", n.isPinned)
                    .put("updatedAtMillis", n.updatedAtMillis)
            )
        }
        root.put("notes", noteArr)

        val habArr = JSONArray()
        s.habits.forEach { h ->
            habArr.put(
                JSONObject()
                    .put("id", h.id)
                    .put("title", h.title)
                    .put("completedDateKeys", JSONArray(h.completedDateKeys.toList()))
                    .put("createdAtMillis", h.createdAtMillis)
            )
        }
        root.put("habits", habArr)

        val evArr = JSONArray()
        s.events.forEach { ev ->
            evArr.put(
                JSONObject()
                    .put("id", ev.id)
                    .put("title", ev.title)
                    .put("dateMillis", ev.dateMillis)
                    .put("category", ev.category)
                    .put("note", ev.note)
            )
        }
        root.put("events", evArr)
        return root.toString()
    }

    private fun decodeJson(raw: String): PersonalHubState {
        val root = JSONObject(raw)
        val finance = mutableListOf<FinanceEntry>()
        root.optJSONArray("finance")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val t = FinanceType.entries.firstOrNull { it.name == o.optString("type") } ?: FinanceType.EXPENSE
                finance.add(
                    FinanceEntry(
                        id = o.optLong("id"),
                        type = t,
                        amount = o.optDouble("amount", 0.0),
                        categoryKey = o.optString("categoryKey", "OTHER"),
                        note = o.optString("note", ""),
                        personName = o.optString("personName", ""),
                        dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                        isSettled = o.optBoolean("isSettled", false)
                    )
                )
            }
        }
        val clients = mutableListOf<ClientRecord>()
        root.optJSONArray("clients")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val pays = mutableListOf<ClientPayment>()
                o.optJSONArray("payments")?.let { pa ->
                    for (j in 0 until pa.length()) {
                        val po = pa.getJSONObject(j)
                        pays.add(ClientPayment(po.optLong("id"), po.optDouble("amount", 0.0), po.optString("note", ""), po.optLong("dateMillis")))
                    }
                }
                clients.add(
                    ClientRecord(
                        id = o.optLong("id"),
                        name = o.optString("name"),
                        countryCode = o.optString("countryCode", "US"),
                        contact = o.optString("contact", ""),
                        notes = o.optString("notes", ""),
                        totalBill = o.optDouble("totalBill", 0.0),
                        currency = o.optString("currency", "BDT"),
                        payments = pays,
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
        val notes = mutableListOf<PersonalNote>()
        root.optJSONArray("notes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                notes.add(
                    PersonalNote(
                        id = o.optLong("id"),
                        title = o.optString("title"),
                        content = o.optString("content", ""),
                        tag = o.optString("tag", "Research"),
                        isPinned = o.optBoolean("isPinned", false),
                        updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
        val habits = mutableListOf<HabitItem>()
        root.optJSONArray("habits")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val keys = mutableSetOf<String>()
                o.optJSONArray("completedDateKeys")?.let { ka ->
                    for (j in 0 until ka.length()) keys.add(ka.getString(j))
                }
                habits.add(HabitItem(o.optLong("id"), o.optString("title"), keys, o.optLong("createdAtMillis")))
            }
        }
        val events = mutableListOf<EventItem>()
        root.optJSONArray("events")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                events.add(
                    EventItem(
                        id = o.optLong("id"),
                        title = o.optString("title"),
                        dateMillis = o.optLong("dateMillis"),
                        category = o.optString("category", "Delivery"),
                        note = o.optString("note", "")
                    )
                )
            }
        }
        return PersonalHubState(
            financeEntries = finance.sortedByDescending { it.dateMillis },
            clients = clients,
            notes = notes.sortedWith(compareByDescending<PersonalNote> { it.isPinned }.thenByDescending { it.updatedAtMillis }),
            habits = habits,
            events = events.sortedBy { it.dateMillis }
        )
    }
}
