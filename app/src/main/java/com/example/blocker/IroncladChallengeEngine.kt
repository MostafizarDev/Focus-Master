package com.example.blocker

import android.util.Base64
import com.example.data.local.UserSettings
import com.example.model.DisciplineMode
import com.example.model.UiLanguage
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class MathProblem(
    val prompt: String,
    val answer: Int
)

data class ReasonValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object IroncladChallengeEngine {
    const val IRONCLAD_WAIT_SECONDS = 45
    const val IRONCLAD_DAILY_OVERRIDE_CAP = 2
    const val IRONCLAD_COOLDOWN_MILLIS = 30 * 60_000L
    const val IRONCLAD_GRANT_MINUTES = 5

    const val STANDARD_WAIT_SECONDS = 10
    const val STANDARD_DAILY_OVERRIDE_CAP = 3
    const val STANDARD_COOLDOWN_MILLIS = 15 * 60_000L
    const val STANDARD_GRANT_MINUTES = 5

    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val PBKDF2_KEY_BITS = 256
    private const val SALT_BYTES = 16

    val ANTI_TAMPER_PACKAGES: Set<String> = setOf(
        "com.android.settings",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller"
    )

    private val KEYBOARD_MASH_TOKENS = listOf(
        "asdf", "sdfg", "dfgh", "fghj", "ghjk", "hjkl",
        "qwer", "wert", "erty", "rtyu", "tyui", "yuio", "uiop",
        "zxcv", "xcvb", "cvbn", "vbnm",
        "1234", "2345", "3456", "4567", "5678", "6789", "0987", "abcd"
    )

    private val ALWAYS_BLOCKED_PHRASES = listOf(
        "just scrolling", "just for fun", "for fun", "i am bored", "im bored",
        "bored right now", "time pass", "timepass", "passing time", "kill time",
        "nothing much", "nothing special", "no reason", "just because",
        "check feed", "check reels", "watch reels", "watch video", "watch videos",
        "test reason", "testing only", "testing this", "blah blah",
        // Banglish
        "emni", "emnitei", "ektu scroll", "boring lagche", "bore lagche",
        "boro lagche", "val lagche na", "valo lagche na", "somoy katabo",
        "shomoy katabo", "reels dekhbo", "video dekhbo", "newsfeed dekhbo",
        "feed dekhbo", "kichu na", "kono karon nai", "amar iccha",
        "mon chaiche", "mon chay", "dekte iccha", "dekhte iccha",
        // Bangla
        "এমনি", "এমনিতেই", "একটু স্ক্রল", "বিরক্ত লাগছে", "বোর লাগছে",
        "ভালো লাগছে না", "সময় কাটাবো", "সময় কাটাবো", "টাইম পাস",
        "রিলস দেখবো", "ভিডিও দেখবো", "ফিড দেখবো", "কিছু না", "কোনো কারণ নেই",
        "আমার ইচ্ছা", "মন চাইছে"
    )

    // Allowed once inside a longer, concrete explanation (>= 70 chars) so polite phrasing
    // like "...result sheet tag koreche, ajke khub dorkar" is not rejected locally.
    private val SOFT_FILLER_PHRASES = listOf(
        "just checking", "just looking", "just browsing", "one minute",
        "just one minute", "only one minute", "few minutes", "need to use",
        "want to use", "want to see", "want to check", "please open",
        "open it now", "let me in", "unlock please",
        // Banglish
        "ektu dekhbo", "ektu dekhi", "ektu chalabo", "ek minute", "ek minit",
        "shudhu ektu", "sudhu ektu", "khub dorkar", "emni khulbo",
        "please khule dao", "khule daw", "khule dao",
        // Bangla
        "একটু দেখবো", "একটু দেখি", "একটু চালাবো", "এক মিনিট", "শুধু একটু",
        "খুলে দাও", "খুলে দেন"
    )

    private val random = SecureRandom()

    fun isAntiTamperTarget(packageName: String): Boolean = packageName in ANTI_TAMPER_PACKAGES

    fun isIroncladActive(settings: UserSettings, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return settings.disciplineMode == DisciplineMode.IRONCLAD || settings.ironcladLockUntilMillis > nowMillis
    }

    fun isDowngrade(from: DisciplineMode, to: DisciplineMode): Boolean = to.ordinal < from.ordinal

    fun requiresIroncladChallenge(settings: UserSettings, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isIroncladActive(settings, nowMillis)
    }

    fun hasPartnerPin(settings: UserSettings): Boolean {
        return settings.partnerPinHash.isNotBlank() && settings.partnerPinSalt.isNotBlank()
    }

    fun formatRemainingLock(
        untilMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        lang: UiLanguage = UiLanguage.ENGLISH
    ): String {
        val diffMin = ((untilMillis - nowMillis) / 60_000L).coerceAtLeast(0L)
        if (diffMin <= 0L) return ""
        val hours = diffMin / 60L
        val mins = diffMin % 60L
        return when (lang) {
            UiLanguage.BANGLA -> when {
                hours > 0 && mins > 0 -> "${hours}ঘ ${mins}মি বাকি"
                hours > 0 -> "${hours}ঘ বাকি"
                else -> "${mins}মি বাকি"
            }
            UiLanguage.BANGLISH -> when {
                hours > 0 && mins > 0 -> "${hours}h ${mins}m baki"
                hours > 0 -> "${hours}h baki"
                else -> "${mins}m baki"
            }
            UiLanguage.ENGLISH -> when {
                hours > 0 && mins > 0 -> "${hours}h ${mins}m left"
                hours > 0 -> "${hours}h left"
                else -> "${mins}m left"
            }
        }
    }

    fun generateMathProblems(count: Int = 3): List<MathProblem> {
        return List(count) { idx ->
            when (idx % 3) {
                0 -> {
                    val a = 14 + random.nextInt(38)
                    val b = 13 + random.nextInt(37)
                    MathProblem("$a + $b = ?", a + b)
                }
                1 -> {
                    val a = 45 + random.nextInt(49)
                    val b = 12 + random.nextInt(31)
                    MathProblem("$a - $b = ?", a - b)
                }
                else -> {
                    val a = 6 + random.nextInt(8)
                    val b = 4 + random.nextInt(9)
                    val c = 3 + random.nextInt(15)
                    MathProblem("($a × $b) + $c = ?", a * b + c)
                }
            }
        }
    }

    fun generateSecurityCode(): String {
        fun chunk(len: Int): String = buildString(len) {
            repeat(len) { append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)]) }
        }
        return "${chunk(4)}-${chunk(4)}-${chunk(4)}"
    }

    fun normalizeCode(input: String): String =
        input.uppercase(Locale.US).replace(Regex("[^A-Z0-9-]"), "")

    fun validateStrictReason(
        raw: String,
        previousReason: String? = null,
        lang: UiLanguage = UiLanguage.ENGLISH
    ): ReasonValidationResult {
        val trimmed = raw.trim().replace(Regex("\\s+"), " ")
        if (trimmed.length < 35) {
            return ReasonValidationResult(
                false,
                when (lang) {
                    UiLanguage.BANGLA -> "কমপক্ষে ৩৫ অক্ষরে স্পষ্ট ও আসল কারণ লিখুন (এখন ${trimmed.length} অক্ষর)।"
                    UiLanguage.BANGLISH -> "Kompokkhe 35 okkhore valid o clear karon likhun (ekhon ${trimmed.length})."
                    UiLanguage.ENGLISH -> "Write a clear, genuine reason of at least 35 characters (${trimmed.length}/35)."
                }
            )
        }

        val words = trimmed.split(" ").filter { w ->
            w.any { it.isLetterOrDigit() || it in '\u0980'..'\u09FF' }
        }
        if (words.size < 6) {
            return ReasonValidationResult(
                false,
                when (lang) {
                    UiLanguage.BANGLA -> "কমপক্ষে ৬টি শব্দে নির্দিষ্ট কাজ বা জরুরি প্রয়োজনের কথা লিখুন।"
                    UiLanguage.BANGLISH -> "Kompokkhe 6 ta shobde specific kaj ba joruri proyojon ta likhun."
                    UiLanguage.ENGLISH -> "Explain the exact task or emergency in at least 6 words."
                }
            )
        }

        val lower = trimmed.lowercase(Locale.ROOT)
        val nonSpace = lower.filter { !it.isWhitespace() }
        if (nonSpace.toSet().size < 10) {
            return ReasonValidationResult(
                false,
                when (lang) {
                    UiLanguage.BANGLA -> "একই অক্ষর বারবার দিয়ে ফাঁকি দেওয়া যাবে না। আসল কারণ লিখুন।"
                    UiLanguage.BANGLISH -> "Eki okkhor barbar dile hobe na. Asol karon likhun."
                    UiLanguage.ENGLISH -> "Too little character variety. Please write a real explanation."
                }
            )
        }

        if (Regex("(.)\\1{3,}").containsMatchIn(nonSpace)) {
            return ReasonValidationResult(
                false,
                when (lang) {
                    UiLanguage.BANGLA -> "এলোমেলো বা বারবার একই অক্ষর গ্রহণযোগ্য নয়।"
                    UiLanguage.BANGLISH -> "Barbar eki letter ba fake text cholbe na."
                    UiLanguage.ENGLISH -> "Repeated characters are not accepted as a valid reason."
                }
            )
        }

        val normalizedWords = words.map { it.lowercase(Locale.ROOT).trim { ch -> !ch.isLetterOrDigit() && ch !in '\u0980'..'\u09FF' } }
            .filter { it.isNotEmpty() }
        val uniqueRatio = if (normalizedWords.isEmpty()) 0.0 else normalizedWords.toSet().size.toDouble() / normalizedWords.size
        if (uniqueRatio < 0.6) {
            return ReasonValidationResult(
                false,
                when (lang) {
                    UiLanguage.BANGLA -> "একই শব্দ বারবার কপি করবেন না। প্রতিটি কথা অর্থবহ হতে হবে।"
                    UiLanguage.BANGLISH -> "Eki shobdo barbar repeat korben na. Meaningful karon din."
                    UiLanguage.ENGLISH -> "Do not repeat the same words. Give a meaningful reason."
                }
            )
        }

        val alphaOnly = lower.replace(Regex("\\s+"), "")
        if (KEYBOARD_MASH_TOKENS.any { alphaOnly.contains(it) }) {
            return ReasonValidationResult(
                false,
                when (lang) {
                    UiLanguage.BANGLA -> "কিবোর্ড ম্যাস (যেমন asdf/qwer/1234) গ্রহণ করা হবে না।"
                    UiLanguage.BANGLISH -> "Keyboard mash (asdf/qwer/1234) cholbe na. Valid karon likhun."
                    UiLanguage.ENGLISH -> "Keyboard mashing detected. Please enter a genuine reason."
                }
            )
        }

        // Check vowel / Bengali script presence to reject consonant gibberish like "bcdfghjklmnp qrstvwxyz"
        val latinLetters = nonSpace.count { it in 'a'..'z' }
        val bengaliChars = nonSpace.count { it in '\u0980'..'\u09FF' }
        val totalLetters = latinLetters + bengaliChars
        if (totalLetters < 18) {
            return ReasonValidationResult(
                false,
                when (lang) {
                    UiLanguage.BANGLA -> "শুধু সংখ্যা বা চিহ্ন নয়, পরিষ্কার বাংলা বা ইংরেজিতে লিখুন।"
                    UiLanguage.BANGLISH -> "Shudhu number ba symbol na, clear Bangla ba English e likhun."
                    UiLanguage.ENGLISH -> "Use real words, not just numbers or symbols."
                }
            )
        }
        if (latinLetters >= 15 && bengaliChars < 4) {
            val vowels = nonSpace.count { it in "aeiouy" }
            val vowelRatio = vowels.toDouble() / latinLetters
            if (vowelRatio < 0.18 || vowelRatio > 0.78) {
                return ReasonValidationResult(
                    false,
                    when (lang) {
                        UiLanguage.BANGLA -> "লেখাটি অর্থবোধক মনে হচ্ছে না। আসল কারণ স্পষ্ট করে লিখুন।"
                        UiLanguage.BANGLISH -> "Lekha ta gibberish mone hocche. Asol karon ta clear kore likhun."
                        UiLanguage.ENGLISH -> "That looks like random gibberish. Write a real sentence."
                    }
                )
            }
        }

        val matchedAlways = ALWAYS_BLOCKED_PHRASES.firstOrNull { lower.contains(it) }
        val matchedSoft = SOFT_FILLER_PHRASES.filter { lower.contains(it) }
        val matchedVague = matchedAlways ?: if (matchedSoft.isNotEmpty() && (trimmed.length < 70 || matchedSoft.size >= 2)) {
            matchedSoft.first()
        } else {
            null
        }
        if (matchedVague != null) {
            return ReasonValidationResult(
                false,
                when (lang) {
                    UiLanguage.BANGLA -> "দুর্বল বা অস্পষ্ট অজুহাত ('$matchedVague') গ্রহণযোগ্য নয়। কোন কাজ, রেজাল্ট বা জরুরি প্রয়োজনের জন্য ঢুকবেন তা স্পষ্ট করে লিখুন।"
                    UiLanguage.BANGLISH -> "Durbol ojuhat ('$matchedVague') cholbe na. Kon kaj, result ba joruri proyojoner jonno dhukben seta clear kore likhun."
                    UiLanguage.ENGLISH -> "Weak excuse detected ('$matchedVague'). State the specific task, result, or urgent need."
                }
            )
        }

        val prev = previousReason?.trim()?.replace(Regex("\\s+"), " ")?.lowercase(Locale.ROOT)
        if (!prev.isNullOrBlank() && isTooSimilar(lower, prev)) {
            return ReasonValidationResult(
                false,
                when (lang) {
                    UiLanguage.BANGLA -> "আগের একই কারণ আবার ব্যবহার করা যাবে না। বর্তমান জরুরি কারণ লিখুন।"
                    UiLanguage.BANGLISH -> "Ager eki karon abar deya jabe na. Ekhonkar notun joruri karon likhun."
                    UiLanguage.ENGLISH -> "You cannot reuse your previous override reason. Explain why right now."
                }
            )
        }

        return ReasonValidationResult(true)
    }

    private fun isTooSimilar(a: String, b: String): Boolean {
        if (a == b) return true
        val tokensA = a.split(" ").filter { it.length >= 3 }.toSet()
        val tokensB = b.split(" ").filter { it.length >= 3 }.toSet()
        if (tokensA.isEmpty() || tokensB.isEmpty()) return false
        val overlap = tokensA.intersect(tokensB).size.toDouble()
        val union = tokensA.union(tokensB).size.toDouble()
        return (overlap / union) >= 0.75
    }

    /**
     * Returns (saltBase64, hashBase64) using PBKDF2WithHmacSHA256.
     * Caller should keep strictly in local DataStore and never sync/log.
     */
    fun hashPartnerPin(pin: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val hash = derivePinHash(pin, salt)
        return encodeBase64(salt) to encodeBase64(hash)
    }

    fun verifyPartnerPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (pin.isEmpty() || saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return runCatching {
            val salt = decodeBase64(saltBase64)
            val expected = decodeBase64(expectedHashBase64)
            val actual = derivePinHash(pin, salt)
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encodeBase64(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decodeBase64(text: String): ByteArray =
        Base64.decode(text, Base64.NO_WRAP)
}
