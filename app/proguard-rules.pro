# ==============================================================================
# FlickWave Release R8 / ProGuard Rules (v2.6.3)
# ==============================================================================

-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# FlickWave Core Components & Domain Models
-keep class com.flick.flickwave.core.model.** { *; }
-keep class com.flick.flickwave.core.media.FlickPlaybackService { *; }
-keep class com.flick.flickwave.widget.** { *; }

# kotlinx.serialization & LRCLIB DTOs
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.flick.flickwave.core.data.lyrics.**$$serializer { *; }
-keepclassmembers class com.flick.flickwave.core.data.lyrics.** {
    *** Companion;
}
-keepclasseswithmembers class com.flick.flickwave.core.data.lyrics.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.flick.flickwave.core.data.lyrics.LrclibTrackDto { *; }

# Ktor Client & OkHttp
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn javax.annotation.**
-dontwarn okhttp3.**
-dontwarn okio.**
-keepclassmembers class okhttp3.internal.publicsuffix.PublicSuffixDatabase { *; }

# Room Database, Entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.flick.flickwave.core.data.db.** { *; }
-dontwarn androidx.room.paging.**

# Hilt / Dagger
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }
-dontwarn dagger.hilt.**

# Jetpack Media3 (ExoPlayer + MediaSessionService)
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keep class com.google.common.util.concurrent.ListenableFuture { *; }

# Android Hardware AudioFX (Equalizer + BassBoost)
-keep class android.media.audiofx.** { *; }

# Coil 3
-keep class coil3.** { *; }
-dontwarn coil3.**

# Compose Haze
-keep class dev.chrisbanes.haze.** { *; }
-dontwarn dev.chrisbanes.haze.**

# Vendored Optical Liquid Glass (Kyant0/backdrop AGSL shaders + FloatingTabBar)
-keep class com.flick.flickwave.core.designsystem.backdrop.** { *; }
-keep class com.flick.flickwave.core.designsystem.glass.** { *; }
-keep class com.flick.flickwave.core.designsystem.floatingtabbar.** { *; }
-dontwarn org.intellij.lang.annotations.**

# Jetpack Glance AppWidget & ActionCallbacks
-keep class androidx.glance.** { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
-dontwarn androidx.glance.**
