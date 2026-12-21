package com.example.data.firebase

import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen

/**
 * Resubscribes a Firestore snapshot-listener flow after a transient
 * error (network drop, deadline, aborted...), with backoff, instead
 * of dying silently until the next app restart — a payment approval
 * or announcement arriving after one hiccup must still land.
 *
 * Permanent errors (permission denied, unauthenticated, invalid
 * argument...) are NOT retried: resubscribing would loop forever
 * against the rules. After [MAX_ATTEMPTS] transient failures the
 * error propagates to the collector's catch/fallback as before.
 */
internal fun <T> Flow<T>.retryFirestoreListener(): Flow<T> =
    retryWhen { cause, attempt ->
        if (attempt >= MAX_ATTEMPTS || !isTransientFirestoreError(cause)) {
            false
        } else {
            delay(RETRY_DELAYS_MS[attempt.toInt().coerceAtMost(RETRY_DELAYS_MS.lastIndex)])
            true
        }
    }

private const val MAX_ATTEMPTS = 5L
private val RETRY_DELAYS_MS = longArrayOf(2_000L, 5_000L, 10_000L, 20_000L, 30_000L)

private fun isTransientFirestoreError(cause: Throwable): Boolean {
    val fsEx = generateSequence(cause) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
        ?: return false
    return fsEx.code in TRANSIENT_CODES
}

private val TRANSIENT_CODES = setOf(
    FirebaseFirestoreException.Code.UNAVAILABLE,
    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
    FirebaseFirestoreException.Code.ABORTED,
    FirebaseFirestoreException.Code.INTERNAL,
    FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED,
    FirebaseFirestoreException.Code.CANCELLED,
    FirebaseFirestoreException.Code.UNKNOWN
)
