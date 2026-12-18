package com.example.data.tdlib

import android.util.Log
import org.drinkless.tdlib.TdApi

/**
 * Media engine for 1:1 calls, behind a hard availability gate.
 *
 * TDLib only does signaling. Real audio needs Telegram's native tgcalls
 * library (`libtgcallsjni.so`, WebRTC inside), which has no ready-made
 * Maven artifact; `.github/workflows/build-tgcalls.yml` builds it from
 * Telegram X in CI. Until that library is actually packaged in the APK
 * *and* a JNI bridge implementation of this interface exists,
 * [ZixVoipEngines.create] returns null and
 * [CallUiState.audioAvailable] must stay false. Loading a .so alone is
 * not audio, and the UI must never pretend otherwise.
 */
interface ZixVoipEngine {
    /** Starts media for a call TDLib reported ready. */
    fun start(
        callId: Int,
        isOutgoing: Boolean,
        ready: TdApi.CallStateReady,
        sendSignalingData: (ByteArray) -> Unit,
        onStateChanged: (connected: Boolean) -> Unit
    ): Boolean

    /** Feeds one UpdateNewCallSignalingData payload into the engine. */
    fun receiveSignalingData(callId: Int, data: ByteArray)

    fun setMuted(muted: Boolean)
    fun setSpeaker(speakerOn: Boolean)
    fun stop()
}

object ZixVoipEngines {
    private const val TAG = "ZixCall"

    @Volatile
    private var probed = false

    @Volatile
    private var libraryPresent = false

    /**
     * True only if libtgcallsjni.so is packaged and loads. This is a
     * packaging probe for diagnostics, not a claim that audio works:
     * the JNI bridge still has to be wired before any call carries sound.
     */
    fun nativeLibraryPresent(): Boolean {
        if (!probed) {
            synchronized(this) {
                if (!probed) {
                    libraryPresent = try {
                        System.loadLibrary("tgcallsjni")
                        true
                    } catch (e: UnsatisfiedLinkError) {
                        Log.d(TAG, "tgcallsjni not packaged yet: ${e.message}")
                        false
                    } catch (e: Throwable) {
                        Log.w(TAG, "tgcallsjni probe failed", e)
                        false
                    }
                    probed = true
                }
            }
        }
        return libraryPresent
    }

    /**
     * Returns a working engine, or null while audio is not integrated.
     *
     * The bridge implementation lands here once CI produces
     * libtgcallsjni.so and its JNI surface (the Java classes it expects)
     * is known exactly. Do not return a stub that reports success.
     */
    fun create(): ZixVoipEngine? = null
}
