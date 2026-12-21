package com.example.data.silver

import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.random.Random

const val NEEDED_REFERRALS = 3
const val PRICE_SHEKELS = 4
const val SITE_URL = "https://nwmms8609-dot.github.io/zixgram/"

/**
 * Pure silver-version rules: phones, referral codes/links and who gets in.
 * No Android imports here, so everything is unit-testable on the JVM.
 * The same functions are also exposed as top-level delegations below.
 */
object SilverLogic {

    const val NEEDED_REFERRALS = 3
    const val PRICE_SHEKELS = 4
    const val SITE_URL = "https://nwmms8609-dot.github.io/zixgram/"

    // No public Bit/PayBox deep link accepts a phone+amount, so the gate
    // copies the number and opens the payment app itself (store fallback).
    const val BIT_PACKAGE = "com.bnhp.payments.paymentsapp"
    const val PAYBOX_PACKAGE = "com.payboxapp"

    fun paymentPackage(method: String): String =
        if (method.trim().lowercase() == "paybox") PAYBOX_PACKAGE else BIT_PACKAGE

    /** Unambiguous alphabet: no 0/O, 1/I/L. */
    const val CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    const val CODE_LENGTH = 8

    private const val PHONE_SALT = "zix-silver-v1:"

    // ---------------------------------------------------------------- phone

    /**
     * Digits only, Israeli international form folded to local form
     * (+972 / 972 / 00972 -> leading 0). Returns "" when the result is
     * not a valid Israeli number.
     */
    fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        val local = when {
            digits.startsWith("00972") -> "0" + digits.drop(5)
            // 972 + 9-digit mobile = 12, 972 + 8-digit landline = 11.
            digits.startsWith("972") && digits.length in 11..12 -> "0" + digits.drop(3)
            else -> digits
        }
        return if (isValidPhone(local)) local else ""
    }

    /** Mobile 05XXXXXXXX (10 digits) or landline 0[2-9]XXXXXXX (9 digits). */
    fun isValidPhone(normalized: String): Boolean {
        if (normalized.length == 10) {
            return normalized.startsWith("05") && normalized.all { it.isDigit() }
        }
        if (normalized.length == 9) {
            // Landline 0[2-9]XXXXXXX; the 05 mobile prefix needs 10 digits,
            // so a 9-digit 05... is a truncated mobile, not a landline.
            return normalized[0] == '0' && normalized[1] in '2'..'9' &&
                normalized[1] != '5' && normalized.all { it.isDigit() }
        }
        return false
    }

    /** "0501234567" -> "050-***-4567". Invalid input -> "". */
    fun maskPhone(normalized: String): String {
        if (!isValidPhone(normalized)) return ""
        return normalized.take(3) + "-***-" + normalized.takeLast(4)
    }

    /**
     * Salted SHA-256 hex of a normalized phone, for matching a payment to a
     * user without storing the raw number. Invalid input -> "".
     */
    fun phoneHash(normalized: String): String {
        if (!isValidPhone(normalized)) return ""
        return sha256Hex(PHONE_SALT + normalized)
    }

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    // ----------------------------------------------------------------- code

    fun generateCode(random: Random): String = buildString(CODE_LENGTH) {
        repeat(CODE_LENGTH) {
            append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)])
        }
    }

    /** Uppercase, spaces and hyphens removed. Other characters are kept. */
    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(" ", "").replace("-", "")

    fun isValidCode(code: String): Boolean {
        val normalized = normalizeCode(code)
        return normalized.length == CODE_LENGTH && normalized.all { it in CODE_ALPHABET }
    }

    // ----------------------------------------------------------------- link

    fun referralLink(code: String, displayName: String): String {
        val normalized = normalizeCode(code)
        if (normalized.isBlank()) return SITE_URL
        val base = SITE_URL + "?ref=" + normalized
        val name = displayName.trim()
        if (name.isBlank()) return base
        return base + "&from=" + URLEncoder.encode(name, "UTF-8")
    }

    /**
     * Extracts a referral code from a share link (`?ref=CODE`), a deep link
     * (`zixgram://ref/CODE`) or a raw code typed/pasted by the user.
     * Returns the normalized code, or "" when there is no valid code.
     */
    fun parseRefCode(urlOrCode: String): String {
        val input = urlOrCode.trim()
        if (input.isBlank()) return ""

        val deepLink = Regex("""(?i)zixgram://ref/([A-Za-z0-9-]+)""")
            .find(input)?.groupValues?.getOrNull(1)
        if (deepLink != null) {
            val normalized = normalizeCode(deepLink)
            return if (isValidCode(normalized)) normalized else ""
        }

        val query = Regex("""(?i)[?&]ref=([^&#\s]+)""")
            .find(input)?.groupValues?.getOrNull(1)
        if (query != null) {
            val normalized = normalizeCode(query)
            return if (isValidCode(normalized)) normalized else ""
        }

        val normalized = normalizeCode(input)
        return if (isValidCode(normalized)) normalized else ""
    }

    // --------------------------------------------------------------- access

    fun isAccessGranted(access: SilverAccess, referralCount: Int): Boolean =
        when (access) {
            SilverAccess.ADMIN,
            SilverAccess.PAID,
            SilverAccess.GRANDFATHERED -> true
            // NONE with enough referrals also counts: the stored access may
            // simply not have been flipped to REFERRALS yet.
            SilverAccess.REFERRALS,
            SilverAccess.NONE -> referralCount >= NEEDED_REFERRALS
            // Explicit revocation wins over everything, referrals too.
            SilverAccess.REVOKED -> false
        }

    /**
     * Users who were already logged in the first time the silver gate is
     * observed keep access for free — but only until that decision has been
     * recorded once.
     */
    fun shouldGrandfather(
        firstObservedAuthWasReady: Boolean,
        alreadyDecided: Boolean
    ): Boolean = firstObservedAuthWasReady && !alreadyDecided

    fun canCountReferral(
        referrerId: Long,
        friendId: Long,
        alreadyCounted: Boolean,
        deviceClaimedByOther: Boolean
    ): Boolean =
        referrerId > 0L && friendId > 0L && referrerId != friendId &&
            !alreadyCounted && !deviceClaimedByOther

    /** "0/3" .. "3/3"; the count is capped at [needed] and floored at 0. */
    fun progressLabel(count: Int, needed: Int): String {
        val total = needed.coerceAtLeast(1)
        return "${count.coerceIn(0, total)}/$total"
    }
}

// ------------------------------------------------------- top-level aliases

fun normalizePhone(raw: String): String = SilverLogic.normalizePhone(raw)

fun isValidPhone(normalized: String): Boolean = SilverLogic.isValidPhone(normalized)

fun maskPhone(normalized: String): String = SilverLogic.maskPhone(normalized)

fun phoneHash(normalized: String): String = SilverLogic.phoneHash(normalized)

fun generateCode(random: Random): String = SilverLogic.generateCode(random)

fun normalizeCode(raw: String): String = SilverLogic.normalizeCode(raw)

fun isValidCode(code: String): Boolean = SilverLogic.isValidCode(code)

fun referralLink(code: String, displayName: String): String =
    SilverLogic.referralLink(code, displayName)

fun parseRefCode(urlOrCode: String): String = SilverLogic.parseRefCode(urlOrCode)

fun isAccessGranted(access: SilverAccess, referralCount: Int): Boolean =
    SilverLogic.isAccessGranted(access, referralCount)

fun shouldGrandfather(
    firstObservedAuthWasReady: Boolean,
    alreadyDecided: Boolean
): Boolean = SilverLogic.shouldGrandfather(firstObservedAuthWasReady, alreadyDecided)

fun canCountReferral(
    referrerId: Long,
    friendId: Long,
    alreadyCounted: Boolean,
    deviceClaimedByOther: Boolean
): Boolean = SilverLogic.canCountReferral(
    referrerId, friendId, alreadyCounted, deviceClaimedByOther
)

fun progressLabel(count: Int, needed: Int): String =
    SilverLogic.progressLabel(count, needed)
