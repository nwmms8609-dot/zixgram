/*
 * Minimal JNI surface for Telegram X's libtgcallsjni.so.
 * Adapted from Telegram X (GPLv3): only the native declaration the
 * library exports is reproduced; no TGX app code is included.
 */
package org.thunderdog.challegram;

import androidx.annotation.Keep;

@Keep
public final class N {
  private N() { }

  public static native String[] getTgCallsVersions();
}
