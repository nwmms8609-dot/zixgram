package com.example.data.tdlib

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * Local call tones, like Telegram: while an outgoing call rings the
 * caller hears a ringback tone ("טווו"), and an incoming call plays
 * the device ringtone with vibration. Both stop the moment the call
 * leaves the ringing phases (answered/connecting/ended), so they
 * never overlap the tgcalls audio. Driven by [CallUiState] from
 * TdLibRepository's callState collector; [sync] is a no-op when the
 * required mode has not changed.
 */
class CallTonePlayer(private val appContext: Context) {

    private enum class Mode { NONE, RINGBACK, INCOMING }

    private var mode = Mode.NONE
    private var toneGenerator: ToneGenerator? = null
    private var ringtone: Ringtone? = null

    @Synchronized
    fun sync(state: CallUiState?) {
        val wanted = when {
            state == null -> Mode.NONE
            // Ringback only once TDLib confirms the outgoing call is
            // really pending on the peer (callId assigned, still
            // CALLING) — never during the local placeholder before
            // CreateCall returns, and never as a substitute for audio.
            state.isOutgoing && state.callId != 0 &&
                state.phase == CallPhase.CALLING ->
                Mode.RINGBACK
            !state.isOutgoing && state.phase == CallPhase.RINGING -> Mode.INCOMING
            else -> Mode.NONE
        }
        if (wanted == mode) return
        stopLocked()
        mode = wanted
        when (wanted) {
            Mode.RINGBACK -> startRingbackLocked()
            Mode.INCOMING -> startIncomingLocked()
            Mode.NONE -> Unit
        }
    }

    private fun startRingbackLocked() {
        runCatching {
            val generator = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 90)
            toneGenerator = generator
            // Supervisory ringback tone, repeating until stopTone().
            generator.startTone(ToneGenerator.TONE_SUP_RINGTONE, -1)
        }.onFailure { Log.w(TAG, "ringback tone failed", it) }
    }

    private fun startIncomingLocked() {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val player = RingtoneManager.getRingtone(appContext, uri)
            if (player != null) {
                player.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    player.isLooping = true
                }
                ringtone = player
                player.play()
            }
        }.onFailure { Log.w(TAG, "incoming ringtone failed", it) }
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)
                    as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0)
            )
        }.onFailure { Log.w(TAG, "incoming vibration failed", it) }
    }

    private fun stopLocked() {
        runCatching { toneGenerator?.stopTone() }
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        runCatching { if (ringtone?.isPlaying == true) ringtone?.stop() }
        ringtone = null
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)
                    as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.cancel()
        }
    }

    private companion object {
        const val TAG = "ZixCall"
    }
}
