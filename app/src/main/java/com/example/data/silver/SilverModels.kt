package com.example.data.silver

/**
 * How a user got (or did not get) access to the silver version.
 * [wire] is the exact string stored in Firestore (`silver_users.access`).
 */
enum class SilverAccess(val wire: String) {
    NONE("none"),
    REFERRALS("referrals"),
    PAID("paid"),
    GRANDFATHERED("grandfathered"),
    ADMIN("admin"),

    /**
     * Explicit server-side revocation (refund / abuse / admin removed
     * access). Unlike a plain "none" doc — which can be stale and must
     * never lock a payer out — "revoked" clears the local grant cache
     * and closes the gate. Set it on the silver_users doc (and the
     * subscriber doc) from the admin side / console.
     */
    REVOKED("revoked");

    companion object {
        /** Unknown / missing values fall back to [NONE] instead of crashing. */
        fun fromWire(value: String?): SilverAccess {
            val normalized = value?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.wire == normalized } ?: NONE
        }
    }
}

/** One `silver_users/{telegramUserId}` document, parsed by hand (no toObject). */
data class SilverUserDoc(
    val telegramUserId: Long = 0,
    val code: String = "",
    val displayName: String = "",
    val username: String = "",
    val phoneMasked: String = "",
    val referralCount: Int = 0,
    val access: SilverAccess = SilverAccess.NONE,
    val referredByCode: String = ""
)

/** One `silver_payments/{id}` document. [status]: "pending" / "approved" / "rejected". */
data class SilverPaymentDoc(
    val id: String = "",
    val telegramUserId: Long = 0,
    val displayName: String = "",
    val phoneMasked: String = "",
    /** Full number the payer sent from, shown only in the admin panel. */
    val senderPhone: String = "",
    val method: String = "bit",
    val amountShekels: Int = 4,
    val status: String = "pending",
    val createdAtMs: Long = 0
)

/** One `silver_referrals/{referrerId}_{friendId}` document. */
data class SilverReferralDoc(
    val id: String = "",
    val referrerTelegramUserId: Long = 0,
    val friendTelegramUserId: Long = 0,
    val friendDisplayName: String = "",
    val createdAtMs: Long = 0
)

/** `app_config/silver_payment` — one phone number pays via Bit or PayBox.
 * [payboxLink] is legacy: kept empty for old Firestore rules, never shown. */
data class SilverPaymentConfig(
    val amountShekels: Int = 4,
    val bitPhone: String = "",
    val payboxLink: String = "",
    val note: String = ""
)

/** UI state for the silver gate / share screen. */
data class SilverUiState(
    val loading: Boolean = true,
    val granted: Boolean = false,
    val access: SilverAccess = SilverAccess.NONE,
    val code: String = "",
    val referralCount: Int = 0,
    val needed: Int = 3,
    val phoneMasked: String = "",
    val displayName: String = "",
    val pendingPayment: Boolean = false,
    val paymentConfig: SilverPaymentConfig = SilverPaymentConfig(),
    val referredByName: String = "",
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null
)
