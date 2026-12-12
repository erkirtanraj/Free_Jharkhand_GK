# =====================================================================
# R8 / ProGuard Rules for Jharkhand GK (com.freejharkhand.gk)
# Maximizes DEX code optimization, obfuscation, and memory efficiency
# while preserving Play Console crash deobfuscation and SDK contracts.
# =====================================================================

# Preserve stack trace line numbers for Google Play Console deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve entry points and ViewModel factory contracts under R8 full mode
-keep public class com.example.JharkhandGkApplication { <init>(); }
-keep public class com.example.MainActivity { <init>(); }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * implements androidx.lifecycle.ViewModelProvider$Factory {
    <init>(...);
    public *** create(...);
}

# Preserve domain models & enums used in JSON serialization / state
-keep class com.example.models.** { *; }

# Keep AndroidX Startup initializers loaded reflectively via AndroidManifest metadata
-keep class * implements androidx.startup.Initializer { <init>(); }
-keep class * extends androidx.startup.Initializer { <init>(); }

# Keep Kotlin Coroutines MainDispatcherFactory service providers
-keep class * implements kotlinx.coroutines.internal.MainDispatcherFactory { <init>(); }

# Keep Google Mobile Ads SDK and UMP consent classes
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.ump.** { *; }

# Suppress optional desktop/JVM dependency warnings from transitive libraries
-dontwarn com.squareup.moshi.**
-dontwarn okio.**
-dontwarn com.google.android.gms.ads.**
-dontwarn com.google.android.ump.**
