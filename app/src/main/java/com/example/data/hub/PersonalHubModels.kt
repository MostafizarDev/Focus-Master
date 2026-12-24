package com.example.data.hub

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class FinanceType { EXPENSE, INCOME, DUE_TO_PAY, DUE_TO_RECEIVE }

data class FinanceCategoryInfo(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val isIncomeDefault: Boolean = false
)

val FINANCE_CATEGORIES: List<FinanceCategoryInfo> = listOf(
    FinanceCategoryInfo("RENT", "House Rent", "বাসা ভাড়া"),
    FinanceCategoryInfo("FOOD", "Food", "খাবার"),
    FinanceCategoryInfo("GROCERY", "Grocery", "গ্রোসারি"),
    FinanceCategoryInfo("TRAVEL", "Travel", "যাতায়াত"),
    FinanceCategoryInfo("ESSENTIAL", "Essential", "নিত্যপ্রয়োজনীয়"),
    FinanceCategoryInfo("HOME", "Home", "বাসার খরচ"),
    FinanceCategoryInfo("EDUCATION", "Education", "শিক্ষা"),
    FinanceCategoryInfo("MOBILE_NET", "Mobile & Net", "মোবাইল/ইন্টারনেট"),
    FinanceCategoryInfo("SALARY", "Salary", "স্যালারি", isIncomeDefault = true),
    FinanceCategoryInfo("FREELANCE", "Freelancing", "ফ্রিল্যান্সিং", isIncomeDefault = true),
    FinanceCategoryInfo("OTHER", "Other", "অন্যান্য")
)

data class FinanceEntry(
    val id: Long,
    val type: FinanceType = FinanceType.EXPENSE,
    val amount: Double,
    val categoryKey: String = "OTHER",
    val note: String = "",
    val personName: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val isSettled: Boolean = false
)

data class CountryHoliday(
    val monthDay: String, // MM-dd
    val name: String
)

data class CountryMeta(
    val code: String,
    val name: String,
    val timeZoneId: String,
    val holidays: List<CountryHoliday>
)

val SUPPORTED_COUNTRIES: List<CountryMeta> = listOf(
    CountryMeta(
        code = "US",
        name = "USA",
        timeZoneId = "America/New_York",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("05-25", "Memorial Day"),
            CountryHoliday("07-04", "Independence Day"),
            CountryHoliday("09-07", "Labor Day"),
            CountryHoliday("11-26", "Thanksgiving"),
            CountryHoliday("12-25", "Christmas Day")
        )
    ),
    CountryMeta(
        code = "UK",
        name = "United Kingdom",
        timeZoneId = "Europe/London",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("05-04", "Early May Bank Holiday"),
            CountryHoliday("05-25", "Spring Bank Holiday"),
            CountryHoliday("08-31", "Summer Bank Holiday"),
            CountryHoliday("12-25", "Christmas Day"),
            CountryHoliday("12-26", "Boxing Day")
        )
    ),
    CountryMeta(
        code = "CA",
        name = "Canada",
        timeZoneId = "America/Toronto",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("07-01", "Canada Day"),
            CountryHoliday("09-07", "Labour Day"),
            CountryHoliday("10-12", "Thanksgiving"),
            CountryHoliday("12-25", "Christmas Day")
        )
    ),
    CountryMeta(
        code = "AU",
        name = "Australia",
        timeZoneId = "Australia/Sydney",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("01-26", "Australia Day"),
            CountryHoliday("04-25", "ANZAC Day"),
            CountryHoliday("12-25", "Christmas Day"),
            CountryHoliday("12-26", "Boxing Day")
        )
    ),
    CountryMeta(
        code = "DE",
        name = "Germany",
        timeZoneId = "Europe/Berlin",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("05-01", "Labour Day"),
            CountryHoliday("10-03", "German Unity Day"),
            CountryHoliday("12-25", "Christmas Day"),
            CountryHoliday("12-26", "Second Christmas Day")
        )
    ),
    CountryMeta(
        code = "AE",
        name = "UAE",
        timeZoneId = "Asia/Dubai",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("12-01", "Commemoration Day"),
            CountryHoliday("12-02", "UAE National Day")
        )
    ),
    CountryMeta(
        code = "BD",
        name = "Bangladesh",
        timeZoneId = "Asia/Dhaka",
        holidays = listOf(
            CountryHoliday("02-21", "Language Movement Day"),
            CountryHoliday("03-26", "Independence Day"),
            CountryHoliday("04-14", "Pohela Boishakh"),
            CountryHoliday("05-01", "May Day"),
            CountryHoliday("12-16", "Victory Day"),
            CountryHoliday("12-25", "Christmas Day")
        )
    ),
    CountryMeta(
        code = "NL",
        name = "Netherlands",
        timeZoneId = "Europe/Amsterdam",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("04-27", "King's Day"),
            CountryHoliday("05-05", "Liberation Day"),
            CountryHoliday("12-25", "Christmas Day")
        )
    ),
    CountryMeta(
        code = "SG",
        name = "Singapore",
        timeZoneId = "Asia/Singapore",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("05-01", "Labour Day"),
            CountryHoliday("08-09", "National Day"),
            CountryHoliday("12-25", "Christmas Day")
        )
    ),
    CountryMeta(
        code = "SA",
        name = "Saudi Arabia",
        timeZoneId = "Asia/Riyadh",
        holidays = listOf(
            CountryHoliday("02-22", "Founding Day"),
            CountryHoliday("09-23", "Saudi National Day")
        )
    ),
    CountryMeta(
        code = "QA",
        name = "Qatar",
        timeZoneId = "Asia/Qatar",
        holidays = listOf(
            CountryHoliday("12-18", "Qatar National Day")
        )
    ),
    CountryMeta(
        code = "IN",
        name = "India",
        timeZoneId = "Asia/Kolkata",
        holidays = listOf(
            CountryHoliday("01-26", "Republic Day"),
            CountryHoliday("08-15", "Independence Day"),
            CountryHoliday("10-02", "Gandhi Jayanti"),
            CountryHoliday("12-25", "Christmas Day")
        )
    ),
    CountryMeta(
        code = "MY",
        name = "Malaysia",
        timeZoneId = "Asia/Kuala_Lumpur",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("05-01", "Labour Day"),
            CountryHoliday("08-31", "Merdeka Day"),
            CountryHoliday("09-16", "Malaysia Day"),
            CountryHoliday("12-25", "Christmas Day")
        )
    ),
    CountryMeta(
        code = "FR",
        name = "France",
        timeZoneId = "Europe/Paris",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("05-01", "Labour Day"),
            CountryHoliday("07-14", "Bastille Day"),
            CountryHoliday("12-25", "Christmas Day")
        )
    ),
    CountryMeta(
        code = "IT",
        name = "Italy",
        timeZoneId = "Europe/Rome",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("04-25", "Liberation Day"),
            CountryHoliday("06-02", "Republic Day"),
            CountryHoliday("12-25", "Christmas Day")
        )
    ),
    CountryMeta(
        code = "JP",
        name = "Japan",
        timeZoneId = "Asia/Tokyo",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("02-11", "National Foundation Day"),
            CountryHoliday("05-03", "Constitution Day"),
            CountryHoliday("11-03", "Culture Day")
        )
    ),
    CountryMeta(
        code = "NZ",
        name = "New Zealand",
        timeZoneId = "Pacific/Auckland",
        holidays = listOf(
            CountryHoliday("01-01", "New Year's Day"),
            CountryHoliday("02-06", "Waitangi Day"),
            CountryHoliday("04-25", "ANZAC Day"),
            CountryHoliday("12-25", "Christmas Day")
        )
    )
)

fun findCountryMetaOrNull(countryCodeOrName: String): CountryMeta? {
    val norm = countryCodeOrName.trim().lowercase()
    if (norm.isEmpty()) return null
    return SUPPORTED_COUNTRIES.firstOrNull {
        it.code.lowercase() == norm || it.name.lowercase() == norm
    }
}

fun findCountryMeta(countryCodeOrName: String): CountryMeta {
    return findCountryMetaOrNull(countryCodeOrName) ?: SUPPORTED_COUNTRIES.first()
}

fun resolveFinanceCategoryLabel(keyOrCustom: String, isBn: Boolean): String {
    val trimmed = keyOrCustom.trim()
    if (trimmed.isEmpty()) return if (isBn) "অন্যান্য" else "Other"
    val preset = FINANCE_CATEGORIES.firstOrNull {
        it.key.equals(trimmed, ignoreCase = true) ||
            it.labelEn.equals(trimmed, ignoreCase = true) ||
            it.labelBn.equals(trimmed, ignoreCase = true)
    }
    return if (preset != null) {
        if (isBn) preset.labelBn else preset.labelEn
    } else {
        trimmed
    }
}

fun formatLocalTimeForCountry(country: CountryMeta): String {
    val fmt = SimpleDateFormat("hh:mm a", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone(country.timeZoneId)
    return fmt.format(Date())
}

fun nextUpcomingHoliday(country: CountryMeta): Pair<String, Int>? {
    val tz = TimeZone.getTimeZone(country.timeZoneId)
    val now = Calendar.getInstance(tz)
    val currentYear = now.get(Calendar.YEAR)
    var best: Pair<String, Int>? = null
    for (h in country.holidays) {
        val parts = h.monthDay.split('-')
        val m = (parts.getOrNull(0)?.toIntOrNull() ?: 1) - 1
        val d = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val target = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.before(todayStart)) {
            target.add(Calendar.YEAR, 1)
        }
        val diffDays = Math.round((target.timeInMillis - todayStart.timeInMillis).toDouble() / 86_400_000.0).toInt()
        if (best == null || diffDays < best.second) {
            best = h.name to diffDays
        }
    }
    return best
}

data class ClientPayment(
    val id: Long,
    val amount: Double,
    val note: String = "",
    val dateMillis: Long = System.currentTimeMillis()
)

data class CurrencyOption(
    val code: String,
    val symbol: String
)

val MAIN_CURRENCIES: List<CurrencyOption> = listOf(
    CurrencyOption("USD", "$"),
    CurrencyOption("EUR", "€"),
    CurrencyOption("GBP", "£"),
    CurrencyOption("CAD", "CA$"),
    CurrencyOption("BDT", "৳")
)

data class ClientRecord(
    val id: Long,
    val name: String,
    val countryCode: String = "US",
    val contact: String = "",
    val notes: String = "",
    val totalBill: Double = 0.0,
    val currency: String = "USD",
    val payments: List<ClientPayment> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val paidAmount: Double get() = payments.sumOf { it.amount }
    val dueAmount: Double get() = (totalBill - paidAmount).coerceAtLeast(0.0)
}

data class PersonalNote(
    val id: Long,
    val title: String,
    val content: String = "",
    val tag: String = "Research",
    val isPinned: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class HabitItem(
    val id: Long,
    val title: String,
    val completedDateKeys: Set<String> = emptySet(),
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun isDoneOn(dateKey: String): Boolean = dateKey in completedDateKeys

    fun currentStreak(todayKey: String = todayHubDateKey()): Int {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.time = fmt.parse(todayKey) ?: Date()
        var streak = 0
        // If not done today yet, allow streak starting from yesterday
        if (todayKey !in completedDateKeys) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (fmt.format(cal.time) in completedDateKeys) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }
}

data class EventItem(
    val id: Long,
    val title: String,
    val dateMillis: Long,
    val category: String = "Delivery",
    val note: String = ""
)

data class PersonalHubState(
    val financeEntries: List<FinanceEntry> = emptyList(),
    val clients: List<ClientRecord> = emptyList(),
    val notes: List<PersonalNote> = emptyList(),
    val habits: List<HabitItem> = emptyList(),
    val events: List<EventItem> = emptyList()
)

fun todayHubDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun formatMoneyAmount(amount: Double): String {
    val clean = if (amount % 1.0 == 0.0) String.format(Locale.US, "%,.0f", amount)
    else String.format(Locale.US, "%,.2f", amount)
    return "৳$clean"
}

fun formatClientMoney(amount: Double, currencyCodeOrSymbol: String): String {
    val clean = if (amount % 1.0 == 0.0) String.format(Locale.US, "%,.0f", amount)
    else String.format(Locale.US, "%,.2f", amount)
    val raw = currencyCodeOrSymbol.trim()
    if (raw.isEmpty()) return "৳$clean"
    val preset = MAIN_CURRENCIES.firstOrNull {
        it.code.equals(raw, ignoreCase = true) || it.symbol == raw
    }
    if (preset != null) return "${preset.symbol}$clean"
    return if (raw.length == 1 && !raw[0].isLetterOrDigit()) "$raw$clean" else "${raw.uppercase(Locale.US)} $clean"
}
