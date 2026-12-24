# Trubble ProGuard / R8 Keep Rules (Release Shrink & Obfuscation Safety)

# Preserve all Trubble models, DTOs, providers, player controllers, utils, and Firebase sync records
-keep class com.example.data.model.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.data.provider.** { *; }
-keep class com.example.integrations.** { *; }
-keep class com.example.player.** { *; }
-keep class com.example.widget.** { *; }
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*, Exceptions

# Kotlin Metadata, Coroutines & Serialization
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-dontwarn kotlinx.serialization.**
-dontwarn kotlin.reflect.**
-dontwarn com.google.gson.**

# NewPipeExtractor v0.26.5 + Rhino JS Engine + Jsoup + Nanojson + Protobuf
-keep class org.schabi.newpipe.** { *; }
-keep interface org.schabi.newpipe.** { *; }
-dontwarn org.schabi.newpipe.**
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.** { *; }
-dontwarn org.mozilla.**
-keep class org.jsoup.** { *; }
-dontwarn org.jsoup.**
-keep class com.grack.nanojson.** { *; }
-dontwarn com.grack.nanojson.**
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.protobuf.**
-dontwarn javax.lang.model.**
-dontwarn javax.annotation.**
-dontwarn org.slf4j.**

# OkHttp, Okio & Coil
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class coil.** { *; }
-dontwarn coil.**

# AndroidX Media3 ExoPlayer & MediaSession
-keep class androidx.media3.** { *; }
-keep interface androidx.media3.** { *; }
-keep class * extends androidx.media3.exoplayer.audio.AudioProcessor { *; }
-dontwarn androidx.media3.**

# Firebase Realtime Database & Core
-keep class com.google.firebase.** { *; }
-keepclassmembers class com.example.integrations.DeviceSyncInfo { *; }
-keepclassmembers class com.example.integrations.CloudUserSnapshot { *; }
-dontwarn com.google.firebase.**

# Standard org.json & Android AudioFX
-keep class org.json.** { *; }
-keep class android.media.audiofx.** { *; }

# Strip debug/verbose Logcat calls in release builds (AppLogger retains its bounded in-app buffer)
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
