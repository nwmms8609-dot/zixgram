package org.thunderdog.challegram.voip.annotation;

/** Values from Telegram X CallNetworkType. */
public final class CallNetworkType {
  private CallNetworkType() { }
  public static final int UNKNOWN = 0;
  public static final int MOBILE_GPRS = 1;
  public static final int MOBILE_EDGE = 2;
  public static final int MOBILE_HSPA = 4;
  public static final int MOBILE_LTE = 5;
  public static final int WIFI = 6;
  public static final int ETHERNET = 7;
  public static final int OTHER_HIGH_SPEED = 8;
  public static final int OTHER_LOW_SPEED = 9;
  public static final int DIALUP = 10;
  public static final int OTHER_MOBILE = 11;
}
