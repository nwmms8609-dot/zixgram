package com.example.data.tdlib

import androidx.compose.runtime.Immutable

/**
 * Voice-call UI state, driven by TDLib call updates (see
 * [TdLibRepository.callState]).
 *
 * Honest limitation: there is no VoIP media engine (tgcalls) in the app yet,
 * so signaling and key exchange can progress through these phases — even to
 * [CallPhase.READY] — but no audio actually flows. [CallUiState.audioAvailable]
 * therefore stays false until a media engine is integrated; the UI should
 * surface that instead of pretending the call carries sound.
 */
enum class CallPhase {
    /** Outgoing call created, waiting for the peer to answer. */
    CALLING,

    /** Incoming call ringing, not yet accepted. */
    RINGING,

    /** Accepted / answered, exchanging keys and connecting. */
    CONNECTING,

    /** TDLib reports the call ready (signaling done; see audioAvailable). */
    READY,

    /** Hang-up / decline sent, waiting for TDLib to confirm discard. */
    HANGING_UP,

    /** Call discarded (hung up, declined, missed, disconnected). */
    ENDED,

    /** Call failed with an error; see [CallUiState.errorMessage]. */
    ERROR
}

@Immutable
data class CallUiState(
    val callId: Int,
    val userId: Long,
    val peerName: String,
    val avatarPath: String?,
    val initials: String,
    val avatarColorIndex: Int,
    val isOutgoing: Boolean,
    val isVideo: Boolean,
    val phase: CallPhase,
    val statusText: String,
    /** Wall-clock ms when the call reached READY; null before that. */
    val startedAtMs: Long? = null,
    /** Key-exchange verification emojis from CallStateReady, when present. */
    val emojis: List<String> = emptyList(),
    val errorMessage: String? = null,
    /** True only once a VoIP media engine carries real audio. */
    val audioAvailable: Boolean = false,
    /** Short Hebrew reason audio is unavailable, for diagnosis. */
    val audioDiagnostic: String? = null
)
