package com.example.coach

import com.example.data.local.TaskEntity
import com.example.model.CoachLanguage
import com.example.model.TaskStatus

object OfflineHeadmasterBank {

    val canonicalBengaliWarnings = listOf(
        "আবার কি ফেসবুকে চলে এলে? তোমার জরুরি কাজটা কিন্তু এখনো বাকি। চলো, এখনই কাজে ফিরে যাই।",
        "প্রতিবার দুই-তিন দিন পর থেমে গেলে চলবে না। আজ অভ্যাসটা বদলে ফেলো, তুমি নিশ্চয়ই পারবে।",
        "আজকের প্রতিটি মনোযোগী মিনিটই তোমার আগামী দিনের সাফল্য গড়বে। চলো, এখন ফোকাস শুরু করি।",
        "আর পাঁচ মিনিট পরে নয়, এখনই সময় কাজটা শেষ করার।"
    )

    val canonicalEnglishWarnings = listOf(
        "Distraction blocked. Your important work is still unfinished. Let's get back on track right now.",
        "Don't stop halfway after a couple of days. Break that habit today and finish strong.",
        "Every focused minute today builds the career and future you want, not endless scrolling.",
        "Not five more minutes. Finish your priority task first, and enjoy your break guilt-free later."
    )

    fun resolveUserFirstName(preferredName: String, googleDisplayName: String?): String {
        val custom = preferredName.trim()
        if (custom.isNotEmpty()) return custom
        val firstFromGoogle = googleDisplayName
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.firstOrNull()
            ?.trim()
            .orEmpty()
        return firstFromGoogle
    }

    fun blockingWarning(
        appLabel: String,
        language: CoachLanguage,
        pendingCount: Int,
        totalTaskCount: Int = pendingCount,
        timerActive: Boolean = false,
        userName: String = ""
    ): String {
        val name = userName.trim()
        val enPrefix = if (name.isNotEmpty()) "$name, " else ""
        val bnPrefix = if (name.isNotEmpty()) "$name, " else ""
        return when (language) {
            CoachLanguage.BENGALI -> when {
                timerActive ->
                    "${bnPrefix}এখন ফোকাস সেশন চলছে। টাইমার শেষ না হওয়া পর্যন্ত $appLabel বন্ধ থাকবে। মনোযোগ দিয়ে কাজটা শেষ করো।"
                pendingCount > 0 ->
                    "${bnPrefix}আবার কি $appLabel দেখতে এলে? তোমার $pendingCount টা কাজ এখনো বাকি আছে। চলো, আগে কাজগুলো শেষ করি।"
                totalTaskCount == 0 ->
                    "${bnPrefix}আজ এখনো কোনো কাজ যোগ করা হয়নি আর ফোকাস মিনিটও জমা হয়নি। আগে একটা কাজ শেষ করো অথবা ফোকাস সেশন চালাও।"
                else ->
                    "${bnPrefix}এই মুহূর্তে $appLabel ব্যবহারের অনুমতি নেই। তোমার বিনোদনের সময় বা নির্ধারিত ঘণ্টা দেখে নাও।"
            }
            CoachLanguage.ENGLISH -> when {
                timerActive ->
                    "${enPrefix}your Focus Session is running right now. $appLabel stays paused until the timer ends."
                pendingCount > 0 ->
                    "${enPrefix}back on $appLabel? You still have $pendingCount unfinished task(s). Let's knock them out first."
                totalTaskCount == 0 ->
                    "${enPrefix}no tasks added and zero focus minutes logged yet today. Finish a task or a Focus Session first."
                else ->
                    "${enPrefix}$appLabel is currently locked. Check your earned reward minutes or evening schedule."
            }
            CoachLanguage.BILINGUAL -> when {
                timerActive ->
                    "${if (name.isNotEmpty()) "$name, " else ""}ekhon Focus Session cholche! Timer shesh na howa porjonto $appLabel lock thakbe."
                pendingCount > 0 ->
                    "${if (name.isNotEmpty()) "$name, " else ""}abar $appLabel khulcho? Ekhono $pendingCount ta kaj baki ache, age shegulo sesh koro!"
                totalTaskCount == 0 ->
                    "${if (name.isNotEmpty()) "$name, " else ""}ajke ekhono kono task add koro ni. Age ekta task ba Focus Session shuru koro!"
                else ->
                    "${if (name.isNotEmpty()) "$name, " else ""}$appLabel ekhon lock ache. Tomar earned reward minutes ba time window check koro."
            }
        }
    }

    fun dailyLimitWarning(
        appLabel: String,
        usedMin: Int,
        limitMin: Int,
        language: CoachLanguage,
        userName: String = ""
    ): String {
        val name = userName.trim()
        val prefix = if (name.isNotEmpty()) "$name, " else ""
        return when (language) {
            CoachLanguage.BENGALI ->
                "${prefix}আজকের সীমা শেষ! $appLabel বা সোশ্যাল মিডিয়ায় তুমি ইতিমধ্যে $usedMin মিনিট ($limitMin মিনিটের মধ্যে) কাটিয়ে ফেলেছ। এখন কাজ শুরু করো।"
            CoachLanguage.ENGLISH ->
                "${prefix}daily limit reached! You already used $usedMin of $limitMin minutes today. $appLabel is now locked until tomorrow."
            CoachLanguage.BILINGUAL ->
                "${prefix}ajker limit shesh! Tumi already $usedMin minute ($limitMin min er moddhe) use kore felcho. $appLabel ekhon lock!"
        }
    }

    fun ironcladBlockingWarning(
        appLabel: String,
        language: CoachLanguage,
        userName: String = ""
    ): String {
        val name = userName.trim()
        val prefix = if (name.isNotEmpty()) "$name, " else ""
        return when (language) {
            CoachLanguage.BENGALI ->
                "${prefix}আয়রনক্ল্যাড মোড চালু আছে। $appLabel এখন পুরোপুরি লক। কাজ শেষ না করে ঢোকার চেষ্টা কোরো না।"
            CoachLanguage.ENGLISH ->
                "${prefix}Ironclad Mode is locked in. $appLabel is strictly blocked. Return to your mission."
            CoachLanguage.BILINGUAL ->
                "${prefix}Ironclad Mode cholche! $appLabel ekhon hard lock kora. Kono ojuhat cholbe na, kaje fire jao!"
        }
    }

    fun buildOfflineDirective(
        language: CoachLanguage,
        tasks: List<TaskEntity>,
        todayFocusMinutes: Int,
        socialMinutes: Int,
        focusScore: Int,
        userName: String = ""
    ): String {
        val name = userName.trim()
        val pending = tasks.filter { it.status != TaskStatus.COMPLETED.name }
        val mandatoryPending = pending.count { it.isMandatory }
        val nextTask = pending.firstOrNull()?.title ?: "তোমার পরের গুরুত্বপূর্ণ কাজ"

        return when (language) {
            CoachLanguage.BENGALI -> buildString {
                appendLine(
                    if (name.isNotEmpty()) "শোনো $name, আজকের অবস্থাটা এক নজরে দেখে নিই।"
                    else "শোনো, আজকের অবস্থাটা এক নজরে দেখে নিই।"
                )
                appendLine("তোমার আজকের ফোকাস স্কোর $focusScore। মোট ফোকাস করেছ $todayFocusMinutes মিনিট, আর সোশ্যাল মিডিয়ায় গেছে $socialMinutes মিনিট।")
                if (pending.isNotEmpty()) {
                    appendLine("এখন '$nextTask' কাজটা দিয়ে শুরু করো। এখনো ${pending.size} টি কাজ বাকি, যার মধ্যে $mandatoryPending টি বাধ্যতামূলক।")
                } else {
                    appendLine("দারুণ করেছ, সব কাজ শেষ! এখন ওয়েবসাইট, পোর্টফোলিও বা ইংরেজি চর্চায় একটু বাড়তি সময় দিতে পারো।")
                }
                append(canonicalBengaliWarnings[(todayFocusMinutes + pending.size) % canonicalBengaliWarnings.size])
            }
            CoachLanguage.ENGLISH -> buildString {
                appendLine(
                    if (name.isNotEmpty()) "$name, here is your quick progress check:"
                    else "Here is your quick progress check:"
                )
                appendLine("Focus Score is $focusScore out of 100. You've focused for $todayFocusMinutes minutes, with $socialMinutes minutes on social apps.")
                if (pending.isNotEmpty()) {
                    appendLine("Start right now with '$nextTask'. ${pending.size} task(s) are left, including $mandatoryPending mandatory.")
                } else {
                    appendLine("Great job, your core queue is clear! Put some extra time into your portfolio or English practice.")
                }
                append(canonicalEnglishWarnings[(todayFocusMinutes + pending.size) % canonicalEnglishWarnings.size])
            }
            CoachLanguage.BILINGUAL -> buildString {
                appendLine(
                    if (name.isNotEmpty()) "$name, cholo ajker progress ta ek nojore dekhi:"
                    else "Cholo ajker progress ta ek nojore dekhi:"
                )
                appendLine("Tomar Focus Score ekhon $focusScore. Focus korecho $todayFocusMinutes min ar social app e geche $socialMinutes min.")
                if (pending.isNotEmpty()) {
                    appendLine("Ekhoni '$nextTask' diye shuru koro. Mot ${pending.size} ta kaj baki, tar moddhe $mandatoryPending ta mandatory.")
                } else {
                    appendLine("Shabash! Sob task sesh. Ekhon portfolio ba English practice e ektu time dao.")
                }
                append("Age kaj sesh koro, tarpor nishchinte break nio.")
            }
        }
    }

    fun routineAlarmCallout(
        title: String,
        description: String,
        hour: Int,
        minute: Int,
        language: CoachLanguage,
        userName: String = ""
    ): String {
        val name = userName.trim()
        val time24 = "%02d:%02d".format(hour, minute)
        val bnPeriod = when {
            hour < 5 -> "রাত"
            hour < 12 -> "সকাল"
            hour < 16 -> "দুপুর"
            hour < 19 -> "বিকাল"
            else -> "রাত"
        }
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val minTextBn = if (minute == 0) "" else " $minute মিনিট"
        val bnTime = "$bnPeriod $hour12 টা$minTextBn"
        val namePrefix = if (name.isNotEmpty()) "$name, " else ""

        return when (language) {
            CoachLanguage.BENGALI ->
                "${namePrefix}এখন সময় $bnTime। এখন তোমার '$title' করার সময় হয়েছে। $description। চলো, দেরি না করে কাজটা শুরু করি।"
            CoachLanguage.ENGLISH ->
                "${namePrefix}it's $time24 now. Time for '$title', $description. Let's get started right away!"
            CoachLanguage.BILINGUAL ->
                "${namePrefix}এখন সময় $bnTime। তোমার '$title' এর Routine শুরু হয়েছে। $description। দেরি না করে এখনই start করো।"
        }
    }

    private val morningMotivations = listOf(
        "অলসতা নয়, আজকের প্রতিটি ফোকাস মিনিটই তোমাকে সাধারণ থেকে অসাধারণ বানাবে। ফোন নয়, নিজের ভবিষ্যৎ গড়ো।" to
            "Discipline beats mood. Every focused block today builds the career and life you respect.",
        "তুমি যদি আজ নিজের সময়ের মালিক না হও, তবে রিলস আর শর্টস তোমার সময় কেড়ে নেবে। আজই জিতে দেখাও।" to
            "If you don't command your hours, algorithms will. Win this morning before checking distractions.",
        "সফল মানুষ মুড না থাকলেও কাজ শুরু করে দেয়। তুমিও উঠে পড়ো, প্রথম কাজটাই আসল।" to
            "Winners execute even when they don't feel like it. Start your first task right now.",
        "দুই-তিন দিন পর আর থেমে যেও না। আজ এক ধাপ এগিয়ে যাও, ছোট কাজটাই বড় সাফল্যের ভিত্তি।" to
            "Break the 3-day quit cycle today. One solid focus sprint changes the entire momentum of your day.",
        "আগে দায়িত্ব, পরে বিনোদন। আজ নিজের ওপর গর্ব করার মতো অন্তত একটা বড় কাজ শেষ করে দেখাও।" to
            "Responsibility first, entertainment later. Finish one needle-moving milestone before noon."
    )

    fun dailyMotivationPair(dayIndex: Int): Pair<String, String> {
        val idx = (dayIndex.coerceAtLeast(0)) % morningMotivations.size
        return morningMotivations[idx]
    }

    fun buildMorningGreetingSpeech(
        language: CoachLanguage,
        pendingTasks: Int,
        streakDays: Int,
        dayIndex: Int,
        hour: Int,
        userName: String = ""
    ): String {
        val name = userName.trim()
        val (bnQuote, enQuote) = dailyMotivationPair(dayIndex)
        val bnGreeting = when {
            hour < 12 -> if (name.isNotEmpty()) "শুভ সকাল, $name!" else "শুভ সকাল!"
            hour < 17 -> if (name.isNotEmpty()) "শুভ দুপুর, $name! সময় এখনো তোমার হাতেই আছে।" else "শুভ দুপুর, সময় এখনো তোমার হাতেই আছে।"
            else -> if (name.isNotEmpty()) "শুভ সন্ধ্যা, $name! দিনের বাকি সময়টুকু ভালোভাবে কাজে লাগাও।" else "শুভ সন্ধ্যা, দিনের বাকি সময়টুকু ভালোভাবে কাজে লাগাও।"
        }
        val enGreeting = when {
            hour < 12 -> if (name.isNotEmpty()) "Good Morning, $name!" else "Good Morning!"
            hour < 17 -> if (name.isNotEmpty()) "Good Afternoon, $name!" else "Good Afternoon!"
            else -> if (name.isNotEmpty()) "Good Evening, $name!" else "Good Evening!"
        }
        return when (language) {
            CoachLanguage.BENGALI ->
                "$bnGreeting তোমার ধারাবাহিকতা এখন $streakDays দিনের, আর আজ $pendingTasks টি কাজ বাকি আছে। মনে রেখো, $bnQuote"
            CoachLanguage.ENGLISH ->
                "$enGreeting Your streak is at $streakDays day(s), with $pendingTasks task(s) ahead. Remember, $enQuote"
            CoachLanguage.BILINGUAL ->
                "$bnGreeting তোমার Streak এখন $streakDays দিনের, আর আজ $pendingTasks টা Task বাকি আছে। $bnQuote"
        }
    }
}
