package org.thunderdog.challegram.voip.annotation;

/** Values from Telegram X CallState (tgcalls State enum). */
public final class CallState {
  private CallState() { }
  public static final int WAIT_INIT = 1;
  public static final int WAIT_INIT_ACK = 2;
  public static final int ESTABLISHED = 3;
  public static final int FAILED = 4;
  public static final int RECONNECTING = 5;
}
