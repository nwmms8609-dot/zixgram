package com.example.data.tdlib

import androidx.compose.runtime.Immutable

/**
 * Voice-call UI state, driven by TDLib call updates (see
 * [TdLibRepository.callState]).
 *
 * The tgcalls media engine starts only at [CallPhase.READY], after the
 * peer answers, so [CallUiState.audioAvailable] is false while ringing
 * even in a healthy build. The UI must not present that as a failure:
 * it warns only when the engine failed after READY, or when this build
 * has no engine packaged at all ([CallUiState.audioDiagnostic] set
 * before READY).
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
    val audioDiagnostic: String? = null,
    /**
     * Live one-line engine diagnostic shown during READY (engine
     * connection state, signaling in/out counts, mic/output state),
     * so one screenshot shows where audio is stuck. Null before the
     * engine starts.
     */
    val engineDiagnostic: String? = null
)
