package com.example.data.tdlib

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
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
import androidx.core.content.ContextCompat
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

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
    private var audioFocusRequest: AudioFocusRequest? = null
    private var audioFocusGranted = false

    // Live diagnostic state, surfaced on the call screen so one
    // screenshot shows where audio is stuck.
    private val signalingIn = AtomicInteger(0)
    private val signalingOut = AtomicInteger(0)
    @Volatile private var engineState: Int = 0
    @Volatile private var remoteAudioState: Int = -1
    @Volatile private var micMuted = false
    @Volatile private var speakerOn = false
    @Volatile private var protocolVersion: String = ""
    @Volatile private var serverCount: Int = 0
    @Volatile private var lastError: String? = null
    @Volatile private var diagnosticListener: ((String) -> Unit)? = null

    private fun publishDiagnostic() {
        diagnosticListener?.invoke(diagnosticText())
    }

    private fun diagnosticText(): String {
        val stateText = when (engineState) {
            CallState.WAIT_INIT -> "ממתין לאתחול"
            CallState.WAIT_INIT_ACK -> "מתחבר"
            CallState.ESTABLISHED -> "מחובר"
            CallState.FAILED -> "נכשל"
            CallState.RECONNECTING -> "מתחבר מחדש"
            else -> "מתחיל"
        }
        val micPermission = ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val am = audioManager
        val volume = am?.let {
            runCatching {
                "${it.getStreamVolume(AudioManager.STREAM_VOICE_CALL)}/" +
                    it.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL)
            }.getOrNull()
        }
        return buildString {
            append("מנוע: ").append(stateText)
            append(" · איתות נכנס ").append(signalingIn.get())
            append(" / יוצא ").append(signalingOut.get())
            append(" · מיקרופון: ").append(if (micMuted) "מושתק" else "פתוח")
            append(if (micPermission) ", הרשאה יש" else ", אין הרשאה!")
            append(" · פלט: ").append(if (speakerOn) "רמקול" else "אפרכסת")
            // The actually-selected communication device, not just the
            // requested one: a leftover Bluetooth/wired selection can
            // route call audio to a device that is not really there.
            actualOutputDeviceName()?.let { append(" (בפועל: ").append(it).append(")") }
            if (volume != null) append(" · ווליום ").append(volume)
            append(" · שרתים ").append(serverCount)
            if (protocolVersion.isNotEmpty()) append(" · גרסה ").append(protocolVersion)
            if (remoteAudioState >= 0) {
                append(" · צד שני: ")
                append(if (remoteAudioState == 1) "מדבר" else "מושתק")
            }
            lastError?.takeIf { it.isNotBlank() }?.let { append(" · שגיאה: ").append(it) }
        }
    }

    override fun start(
        callId: Int,
        isOutgoing: Boolean,
        ready: TdApi.CallStateReady,
        sendSignalingData: (ByteArray) -> Unit,
        onStateChanged: (engineState: Int) -> Unit,
        onDiagnosticChanged: (String) -> Unit
    ): Boolean {
        failureReason = null
        diagnosticListener = onDiagnosticChanged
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

        protocolVersion = version
        serverCount = ready.servers?.size ?: 0
        // Telegram X calls VoIP.initialize(context) at startup, which
        // runs org.webrtc.ContextUtils.initialize(context). Without it
        // WebRTC's JavaAudioDeviceModule has no application context and
        // capture/playback can silently never start. Reflection keeps
        // the compile-time independence from the optional tgcalls AAR.
        val contextInitialized = runCatching {
            Class.forName("org.webrtc.ContextUtils")
                .getMethod("initialize", Context::class.java)
                .invoke(null, appContext)
            true
        }.onFailure { Log.w(TAG, "ContextUtils.initialize failed", it) }
            .getOrDefault(false)
        if (!contextInitialized) {
            failureReason = "אתחול WebRTC נכשל"
            return false
        }
        // Audio routing/focus BEFORE creating the native engine, so
        // WebRTC's audio device module initializes in communication
        // mode with the mic unmuted and the earpiece selected.
        startAudioRouting()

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
                engineState = newState
                if (newState == CallState.FAILED) {
                    lastError = runCatching { context.lastError }.getOrNull()
                }
                onStateChanged(newState)
                publishDiagnostic()
            }

            override fun onSignallingDataEmitted(data: ByteArray) {
                signalingOut.incrementAndGet()
                sendSignalingData(data)
                publishDiagnostic()
            }

            override fun onRemoteMediaStateChanged(
                context: TgCallsController,
                audioState: Int,
                videoState: Int
            ) {
                remoteAudioState = audioState
                publishDiagnostic()
            }

            override fun onStopped(
                releasedContext: TgCallsController,
                finalStats: NetworkStats,
                debugLog: String?
            ) {
                Log.d(TAG, "tgcalls stopped callId=$callId")
                lastError = lastError ?: runCatching { releasedContext.lastError }.getOrNull()
                publishDiagnostic()
            }
        }

        var createError: Throwable? = null
        val created = runCatching {
            TgCallsController(version, configuration, options, listener, null)
        }.onFailure {
            createError = it
            Log.w(TAG, "TgCallsController creation failed", it)
        }.getOrNull() ?: run {
            stopAudioRouting()
            failureReason = "מנוע הקול לא נוצר: " +
                (createError?.let { it.javaClass.simpleName + " " + (it.message ?: "") }
                    ?: "שגיאה לא ידועה")
            return false
        }

        controller = created
        // Explicitly unmute: a leftover AudioManager mic mute from a
        // previous call/app must not silence this call.
        runCatching { created.setMicDisabled(false) }
        publishDiagnostic()
        Log.d(TAG, "tgcalls engine started callId=$callId version=$version outgoing=$isOutgoing")
        return true
    }

    override fun receiveSignalingData(callId: Int, data: ByteArray) {
        signalingIn.incrementAndGet()
        runCatching { controller?.handleIncomingSignalingData(data) }
            .onFailure { Log.w(TAG, "processIncomingSignalingData failed", it) }
        publishDiagnostic()
    }

    override fun setMuted(muted: Boolean) {
        micMuted = muted
        runCatching { controller?.setMicDisabled(muted) }
        runCatching { audioManager?.isMicrophoneMute = muted }
        publishDiagnostic()
    }

    override fun setSpeaker(speakerOn: Boolean) {
        this.speakerOn = speakerOn
        audioManager?.let { applyOutputDevice(it, speakerOn) }
        publishDiagnostic()
    }

    /**
     * Selects the built-in speaker or earpiece as the communication
     * device. On API 31+ the deprecated isSpeakerphoneOn flag alone
     * does not reliably move routing when another communication
     * device (Bluetooth headset, wired) is currently selected, which
     * can send call audio to a device the user is not listening to;
     * setCommunicationDevice is the supported way. Falls back to the
     * legacy flag when the device is not listed or the call fails.
     */
    private fun applyOutputDevice(am: AudioManager, speakerOn: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wantedType = if (speakerOn) {
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            } else {
                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
            }
            val device = runCatching {
                am.availableCommunicationDevices.firstOrNull { it.type == wantedType }
            }.getOrNull()
            if (device != null &&
                runCatching { am.setCommunicationDevice(device) }.getOrDefault(false)
            ) {
                return
            }
        }
        runCatching {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = speakerOn
        }
    }

    /** Hebrew name of the device Android actually routes call audio to. */
    private fun actualOutputDeviceName(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val device = runCatching { audioManager?.communicationDevice }.getOrNull()
            ?: return null
        return when (device.type) {
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "אפרכסת"
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "רמקול"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET -> "בלוטות'"
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET -> "אוזניות"
            else -> "אחר"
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
            am.isMicrophoneMute = false
            // Explicitly claim the earpiece: without this, a Bluetooth
            // or wired device selected by a previous call/app can stay
            // the communication device and swallow the call audio.
            applyOutputDevice(am, speakerOn = false)
            speakerOn = false
            micMuted = false
            val focusRequest = AudioFocusRequest.Builder(
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            )
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener { }
                .build()
            audioFocusRequest = focusRequest
            audioFocusGranted =
                am.requestAudioFocus(focusRequest) ==
                    AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            audioRoutingActive = true
        }.onFailure { Log.w(TAG, "audio routing start failed", it) }
    }

    private fun stopAudioRouting() {
        if (!audioRoutingActive) return
        runCatching {
            audioManager?.let { am ->
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
                audioFocusGranted = false
                am.isMicrophoneMute = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { am.clearCommunicationDevice() }
                }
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
