package org.thunderdog.challegram.voip;

import androidx.annotation.Nullable;

/** Callbacks from the tgcalls bridge into 2ixgram. */
public interface ConnectionStateListener {
  default void onConnectionStateChanged(TgCallsController context, int newState) { }
  default void onSignalBarCountChanged(int newCount) { }
  default void onStopped(TgCallsController releasedContext, NetworkStats finalStats,
                         @Nullable String debugLog) { }
  default void onRemoteMediaStateChanged(TgCallsController context, int audioState,
                                         int videoState) { }
  default void onSignallingDataEmitted(byte[] data) { }
}
