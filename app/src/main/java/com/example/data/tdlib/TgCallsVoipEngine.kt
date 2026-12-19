package com.example.data.tdlib

import android.content.Context
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import org.drinkless.tdlib.TdApi
import org.thunderdog.challegram.N
import org.thunderdog.challegram.voip.CallConfiguration
import org.thunderdog.challegram.voip.CallOptions
import org.thunderdog.challegram.voip.ConnectionStateListener
import org.thunderdog.challegram.voip.NetworkStats
import org.thunderdog.challegram.voip.TgCallsController
import org.thunderdog.challegram.voip.annotation.CallNetworkType
import org.thunderdog.challegram.voip.annotation.CallState
import org.thunderdog.challegram.voip.annotation.DataSavingOption
import java.io.File

/**
 * Real 1:1 call media engine on Telegram X's libtgcallsjni.so
 * (tgcalls + WebRTC), built in CI by build-tgcalls.yml and packaged
 * into the APK by build-apk.yml together with the org.webrtc /
 * org.jni_zero Java classes from TGX's :tgcalls module AAR.
 *
 * Audio routing (earpiece/speaker, communication mode) is done here
 * through AudioManager; the native side owns capture/playback via
 * WebRTC's JavaAudioDeviceModule. start() returns true only when the
 * native instance was actually created for a protocol version both
 * sides support. Nothing here fakes a connected call: the UI learns
 * about real connection through onStateChanged(ESTABLISHED).
 */
class TgCallsVoipEngine(private val appContext: Context) : ZixVoipEngine {

    /** Short Hebrew reason the last start() failed; null on success. */
    override var failureReason: String? = null
        private set

    private var controller: TgCallsController? = null
    private var audioManager: AudioManager? = null
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var previousSpeakerOn: Boolean = false
    private var audioRoutingActive = false

    override fun start(
        callId: Int,
        isOutgoing: Boolean,
        ready: TdApi.CallStateReady,
        sendSignalingData: (ByteArray) -> Unit,
        onStateChanged: (connected: Boolean) -> Unit
    ): Boolean {
        // The native engine needs the org.webrtc Java classes from
        // TGX's :tgcalls AAR at runtime; without them newInstance
        // would fail deep inside JNI. Refuse cleanly instead.
        if (!ZixVoipEngines.webrtcClassesPresent()) {
            Log.w(TAG, "org.webrtc classes not packaged; call stays without audio")
            failureReason = "חסרות מחלקות WebRTC בגרסה הזו"
            return false
        }
        if (!ZixVoipEngines.nativeLibraryPresent()) {
            Log.w(TAG, "libtgcallsjni.so not packaged; call stays without audio")
            failureReason = "מנוע הקול לא נארז בגרסה הזו"
            return false
        }
        val supportedVersions = runCatching { N.getTgCallsVersions()?.toList().orEmpty() }
            .onFailure { Log.w(TAG, "getTgCallsVersions failed", it) }
            .getOrDefault(emptyList())
        val peerVersions = ready.protocol?.libraryVersions?.filterNotNull().orEmpty()
        val version = peerVersions.firstOrNull { it.isNotEmpty() && it in supportedVersions }
        if (version == null) {
            Log.w(TAG, "no common tgcalls version: peer=$peerVersions ours=$supportedVersions")
            failureReason = "אין גרסת פרוטוקול משותפת (צד שני: " +
                peerVersions.joinToString().ifEmpty { "אין" } +
                "; מנוע: " + supportedVersions.joinToString().ifEmpty { "אין" } + ")"
            return false
        }

        val voipDir = File(appContext.filesDir, "voip").apply { mkdirs() }
        val configuration = CallConfiguration(
            ready,
            isOutgoing,
            File(voipDir, "persistent.dat"),
            File(voipDir, "call.log"),
            File(voipDir, "call-stats.log"),
            PACKET_TIMEOUT_MS,
            CONNECT_TIMEOUT_MS,
            DataSavingOption.NEVER,
            false, // forceTcp
            null, // proxy
            false, // enableAcousticEchoCanceler: prefer system AEC
            false, // enableNoiseSuppressor: prefer system NS
            true, // enableAutomaticGainControl
            false, // enableStunMarking
            true, true, // H265 encoder/decoder
            true, true // H264 encoder/decoder
        )
        val options = CallOptions(
            currentNetworkType(),
            true, // audioGainControlEnabled
            ECHO_CANCELLATION_STRENGTH,
            false // isMicDisabled
        )
        val listener = object : ConnectionStateListener {
            override fun onConnectionStateChanged(context: TgCallsController, newState: Int) {
                Log.d(TAG, "tgcalls state=$newState callId=$callId")
                when (newState) {
                    CallState.ESTABLISHED -> onStateChanged(true)
                    CallState.FAILED -> onStateChanged(false)
                }
            }

            override fun onSignallingDataEmitted(data: ByteArray) {
                sendSignalingData(data)
            }

            override fun onStopped(
                releasedContext: TgCallsController,
                finalStats: NetworkStats,
                debugLog: String?
            ) {
                Log.d(TAG, "tgcalls stopped callId=$callId")
                onStateChanged(false)
            }
        }

        var createError: Throwable? = null
        val created = runCatching {
            TgCallsController(version, configuration, options, listener, null)
        }.onFailure {
            createError = it
            Log.w(TAG, "TgCallsController creation failed", it)
        }.getOrNull() ?: run {
            failureReason = "מנוע הקול לא נוצר: " +
                (createError?.let { it.javaClass.simpleName + " " + (it.message ?: "") }
                    ?: "שגיאה לא ידועה")
            return false
        }

        controller = created
        startAudioRouting()
        Log.d(TAG, "tgcalls engine started callId=$callId version=$version outgoing=$isOutgoing")
        return true
    }

    override fun receiveSignalingData(callId: Int, data: ByteArray) {
        runCatching { controller?.handleIncomingSignalingData(data) }
            .onFailure { Log.w(TAG, "processIncomingSignalingData failed", it) }
    }

    override fun setMuted(muted: Boolean) {
        runCatching { controller?.setMicDisabled(muted) }
        runCatching { audioManager?.isMicrophoneMute = muted }
    }

    override fun setSpeaker(speakerOn: Boolean) {
        runCatching {
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = speakerOn
        }
    }

    override fun stop() {
        runCatching { controller?.destroy() }
        controller = null
        stopAudioRouting()
    }

    private fun startAudioRouting() {
        runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager = am
            previousAudioMode = am.mode
            @Suppress("DEPRECATION")
            previousSpeakerOn = am.isSpeakerphoneOn
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            audioRoutingActive = true
        }.onFailure { Log.w(TAG, "audio routing start failed", it) }
    }

    private fun stopAudioRouting() {
        if (!audioRoutingActive) return
        runCatching {
            audioManager?.let { am ->
                am.isMicrophoneMute = false
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = previousSpeakerOn
                am.mode = previousAudioMode
            }
        }
        audioRoutingActive = false
        audioManager = null
    }

    private fun currentNetworkType(): Int {
        return runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE)
                as ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            when {
                caps == null -> CallNetworkType.UNKNOWN
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> CallNetworkType.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ->
                    CallNetworkType.ETHERNET
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                    CallNetworkType.MOBILE_LTE
                else -> CallNetworkType.UNKNOWN
            }
        }.getOrDefault(CallNetworkType.UNKNOWN)
    }

    private companion object {
        const val TAG = "ZixCall"
        const val PACKET_TIMEOUT_MS = 10_000L
        const val CONNECT_TIMEOUT_MS = 30_000L
        const val ECHO_CANCELLATION_STRENGTH = 1
    }
}
