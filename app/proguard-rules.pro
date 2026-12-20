# Media3 & ExoPlayer keep rules for R8 shrinking and optimization
-keep class androidx.media3.** { *; }
-keep interface androidx.media3.** { *; }
-keepclassmembers class androidx.media3.exoplayer.** { *; }
-keepclassmembers class androidx.media3.session.** { *; }
-keep class * extends androidx.media3.session.MediaSessionService { *; }
-keep class * extends androidx.media3.exoplayer.DefaultRenderersFactory { *; }
-dontwarn androidx.media3.**
-dontwarn com.google.common.**

# Keep Android AudioFX classes used by Equalizer / BassBoost / LoudnessEnhancer
-keep class android.media.audiofx.** { *; }

# Keep Jetpack DataStore Preferences reflection/proto internals
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn androidx.datastore.**

# Keep Kotlin Coroutines internals
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# Keep application MediaPlaybackService and models
-keep class com.example.service.MediaPlaybackService { *; }
-keep class com.example.model.** { *; }

# Strip verbose/debug logging from release APKs for faster startup & smaller DEX
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
