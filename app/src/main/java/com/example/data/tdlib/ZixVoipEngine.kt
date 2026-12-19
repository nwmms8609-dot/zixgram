package com.example.data.tdlib

import android.content.Context
import android.util.Log
import org.drinkless.tdlib.TdApi

/**
 * Media engine for 1:1 calls, behind a hard availability gate.
 *
 * TDLib only does signaling. Real audio needs Telegram's native tgcalls
 * library (`libtgcallsjni.so`, WebRTC inside), which has no ready-made
 * Maven artifact; `.github/workflows/build-tgcalls.yml` builds it from
 * Telegram X in CI and `build-apk.yml` packages it (plus the
 * org.webrtc Java classes) into the APK. The JNI bridge is
 * [TgCallsVoipEngine] over org.thunderdog.challegram.voip classes.
 * [CallUiState.audioAvailable] may turn true only after the engine
 * actually started; loading a .so alone is not audio.
 */
interface ZixVoipEngine {
    /** Starts media for a call TDLib reported ready. */
    fun start(
        callId: Int,
        isOutgoing: Boolean,
        ready: TdApi.CallStateReady,
        sendSignalingData: (ByteArray) -> Unit,
        onStateChanged: (engineState: Int) -> Unit,
        onDiagnosticChanged: (String) -> Unit = {}
    ): Boolean

    /** Feeds one UpdateNewCallSignalingData payload into the engine. */
    fun receiveSignalingData(callId: Int, data: ByteArray)

    /** Short Hebrew reason start() failed, when known. */
    val failureReason: String? get() = null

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
                        // Dependency order from the artifact's DT_NEEDED:
                        // libc++_shared, libsslx, libcryptox, then the engine.
                        for (lib in listOf("c++_shared", "sslx", "cryptox", "tgcallsjni")) {
                            runCatching { System.loadLibrary(lib) }
                        }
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
     * Returns the real tgcalls engine, or null when the native library
     * is not packaged in this APK (e.g. a build where the tgcalls
     * artifact download was unavailable). Never a stub: when this
     * returns an engine, start() still has to succeed before the UI
     * may claim audio is available.
     */
    fun create(context: Context): ZixVoipEngine? =
        if (nativeLibraryPresent()) TgCallsVoipEngine(context.applicationContext) else null

    /**
     * Short Hebrew reason this APK cannot carry call audio at all
     * (engine or WebRTC classes not packaged), or null when both are
     * present. Lets the UI warn before the peer answers only when
     * audio is truly impossible in this build — while ringing with a
     * packaged engine, audio simply has not started yet.
     */
    /**
     * True when the org.webrtc Java classes from TGX's :tgcalls AAR
     * are packaged. The audio device module lives in the
     * org.webrtc.audio subpackage — probing
     * "org.webrtc.JavaAudioDeviceModule" (no .audio) always fails and
     * made every call refuse to start with a false packaging error.
     */
    fun webrtcClassesPresent(): Boolean = runCatching {
        Class.forName("org.webrtc.audio.JavaAudioDeviceModule")
        Class.forName("org.webrtc.PeerConnectionFactory")
        true
    }.onFailure { Log.w(TAG, "org.webrtc classes missing", it) }
        .getOrDefault(false)

    fun packagingFailureReason(): String? {
        if (!nativeLibraryPresent()) return "מנוע הקול לא נארז בגרסה הזו"
        return if (webrtcClassesPresent()) null
        else "חסרות מחלקות WebRTC בגרסה הזו"
    }

    /** Protocol versions the packaged native engine actually supports. */
    fun supportedVersions(): List<String> {
        if (!nativeLibraryPresent()) return emptyList()
        return runCatching {
            org.thunderdog.challegram.N.getTgCallsVersions()
                ?.filterNotNull()?.filter { it.isNotEmpty() }.orEmpty()
        }.onFailure { Log.w(TAG, "getTgCallsVersions failed", it) }
            .getOrDefault(emptyList())
    }
}
