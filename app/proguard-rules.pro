# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

-keep class org.drinkless.tdlib.** { *; }
-keepclassmembers class org.drinkless.tdlib.** { *; }
-dontwarn org.drinkless.tdlib.**

-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.firebase.** { *; }
-keepclassmembers class com.example.data.firebase.** { *; }

# tgcalls / WebRTC: native code looks these classes, fields and
# callbacks up by exact name through JNI. Renaming or shrinking any
# of them breaks call audio at runtime, not at build time.
-keep class org.thunderdog.challegram.** { *; }
-keepclassmembers class org.thunderdog.challegram.** { *; }
-keep class org.webrtc.** { *; }
-keepclassmembers class org.webrtc.** { *; }
-keep class org.jni_zero.** { *; }
-keepclassmembers class org.jni_zero.** { *; }
-dontwarn org.webrtc.**
-dontwarn org.jni_zero.**
