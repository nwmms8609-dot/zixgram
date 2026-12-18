/* Field layout must match what libtgcallsjni.so writes via JNI.
 * Adapted from Telegram X (GPLv3). */
package org.thunderdog.challegram.voip;

import androidx.annotation.Keep;

@Keep
public class NetworkStats {
  public long bytesSentWifi;
  public long bytesRecvdWifi;
  public long bytesSentMobile;
  public long bytesRecvdMobile;

  public NetworkStats() { }
}
