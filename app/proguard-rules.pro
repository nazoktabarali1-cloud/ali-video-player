# ProGuard rules for VideoPlayer
-keepattributes *Annotation*
-keep class com.videoplayer.pro.model.** { *; }
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
