# =====================================================================
# R8 / ProGuard Rules for Jharkhand GK (com.freejharkhand.gk)
# Maximizes DEX code optimization, obfuscation, and memory efficiency
# while preventing R8 Full Mode cold-start crashes and preserving
# Play Console crash deobfuscation and SDK reflection contracts.
# =====================================================================

# Preserve stack trace line numbers and generic/annotation metadata for R8 Full Mode
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault
-renamesourcefileattribute SourceFile

# Preserve entry points, providers, and ViewModel factory contracts under R8 Full Mode
-keep public class com.example.JharkhandGkApplication {
    public <init>();
}
-keep public class com.example.MainActivity {
    public <init>();
}
-keep public class androidx.core.content.FileProvider {
    public <init>();
}
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * implements androidx.lifecycle.ViewModelProvider$Factory {
    <init>(...);
    public *** create(...);
}

# CRITICAL FIX (R8 Full Mode + AGP 8+/9+):
# play-services-ads transitively includes work-runtime:2.7.0 -> room-runtime:2.2.5.
# Room instantiates WorkDatabase_Impl reflectively via Class.forName(...).newInstance()
# inside WorkManagerInitializer BEFORE Application.onCreate() runs.
# room-runtime:2.2.5's bundled consumer rule omits `{ <init>(); }`, causing R8 Full Mode
# to strip WorkDatabase_Impl.<init>() and crash immediately on app icon tap in release .aab.
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class androidx.work.impl.WorkDatabase {
    *;
}
-keep class androidx.work.impl.WorkDatabase_Impl {
    *;
}
-keep class androidx.work.WorkerParameters {
    *;
}
-keep public class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.InputMerger {
    public <init>();
}

# Preserve domain models & enums used in JSON serialization / state
-keep class com.example.models.** { *; }

# Keep AndroidX Startup initializers loaded reflectively via AndroidManifest metadata
-keep class * implements androidx.startup.Initializer {
    public <init>();
}
-keep class * extends androidx.startup.Initializer {
    public <init>();
}

# Keep Kotlin Coroutines MainDispatcherFactory service providers
-keep class * implements kotlinx.coroutines.internal.MainDispatcherFactory {
    public <init>();
}

# Keep Google Mobile Ads SDK and UMP consent classes
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.ump.** { *; }

# Suppress optional desktop/JVM dependency warnings from transitive libraries
-dontwarn com.squareup.moshi.**
-dontwarn okio.**
-dontwarn com.google.android.gms.ads.**
-dontwarn com.google.android.ump.**
-dontwarn androidx.room.paging.**
