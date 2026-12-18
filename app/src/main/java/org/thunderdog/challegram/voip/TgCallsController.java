/*
 * JNI bridge to Telegram X's libtgcallsjni.so (tgcalls + WebRTC).
 *
 * Native method signatures and the @Keep callback names/signatures are
 * exactly the surface the built library exports/expects, verified
 * against the CI artifact's JNI symbols and Telegram X sources at the
 * built commit. Adapted from Telegram X (GPLv3), stripped of all TGX
 * app coupling (no Tdlib/VoIPInstance): 2ixgram feeds TDLib signaling
 * in through handleIncomingSignalingData and receives outgoing
 * signaling via ConnectionStateListener.onSignallingDataEmitted.
 */
package org.thunderdog.challegram.voip;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

@SuppressWarnings("JavaJniMissingFunction")
@Keep
public class TgCallsController {
  private final ConnectionStateListener connectionStateListener;
  private long nativePtr;

  public TgCallsController(
    @NonNull String version,
    @NonNull CallConfiguration configuration,
    @NonNull CallOptions options,
    @NonNull ConnectionStateListener stateListener,
    @Nullable byte[] opusDnnWeights
  ) {
    if (configuration.state.encryptionKey == null
        || configuration.state.encryptionKey.length != 256) {
      throw new IllegalArgumentException("encryptionKey length");
    }
    this.connectionStateListener = stateListener;
    this.nativePtr = newInstance(version, configuration, options, opusDnnWeights);
    if (this.nativePtr == 0) {
      throw new IllegalStateException("tgcalls newInstance returned 0");
    }
  }

  private long nativePtr() {
    long ptr = nativePtr;
    if (ptr == 0) throw new IllegalStateException("destroyed");
    return ptr;
  }

  private native long newInstance(
    @NonNull String version,
    @NonNull CallConfiguration configuration,
    @NonNull CallOptions options,
    @Nullable byte[] opusDnnWeights
  );

  private native long preferredConnectionId(long ptr);
  private native @Nullable String lastError(long ptr);
  private native @Nullable String debugLog(long ptr);
  private native void fetchNetworkStats(long ptr, NetworkStats out);
  private native void processIncomingSignalingData(long ptr, byte[] buffer);
  private native void updateNetworkType(long ptr, int newType);
  private native void updateMicrophoneDisabled(long ptr, boolean isDisabled);
  private native void updateEchoCancellationStrength(long ptr, int strength);
  private native void updateAudioOutputGainControlEnabled(long ptr, boolean isEnabled);
  private native void destroyInstance(long ptr);

  // Called from 2ixgram (TDLib UpdateNewCallSignalingData).
  public synchronized void handleIncomingSignalingData(byte[] buffer) {
    if (nativePtr != 0 && buffer != null) {
      processIncomingSignalingData(nativePtr, buffer);
    }
  }

  public synchronized void setMicDisabled(boolean isDisabled) {
    if (nativePtr != 0) updateMicrophoneDisabled(nativePtr, isDisabled);
  }

  public synchronized void setNetworkType(int type) {
    if (nativePtr != 0) updateNetworkType(nativePtr, type);
  }

  public synchronized long getConnectionId() {
    return nativePtr != 0 ? preferredConnectionId(nativePtr) : 0;
  }

  @Nullable
  public synchronized String getLastError() {
    return nativePtr != 0 ? lastError(nativePtr) : null;
  }

  @Nullable
  public synchronized String collectDebugLog() {
    return nativePtr != 0 ? debugLog(nativePtr) : null;
  }

  public synchronized void destroy() {
    if (nativePtr != 0) {
      destroyInstance(nativePtr);
      nativePtr = 0;
    }
  }

  // Called from native code (tgvoip.cpp). Names/signatures must not change.

  @Keep
  protected final void handleStateChange(int state) {
    connectionStateListener.onConnectionStateChanged(this, state);
  }

  @Keep
  protected final void handleSignalBarsChange(int count) {
    connectionStateListener.onSignalBarCountChanged(count);
  }

  @Keep
  protected final void handleEmittedSignalingData(byte[] buffer) {
    connectionStateListener.onSignallingDataEmitted(buffer);
  }

  @Keep
  protected final void handleRemoteMediaStateChange(int audioState, int videoState) {
    connectionStateListener.onRemoteMediaStateChanged(this, audioState, videoState);
  }

  @Keep
  protected final void handleAudioLevelChange(float audioLevel) {
    // Not surfaced in the UI yet.
  }

  @Keep
  protected final void handleStop(@NonNull NetworkStats totalStats,
                                  @Nullable String debugLog) {
    connectionStateListener.onStopped(this, totalStats, debugLog);
  }
}
