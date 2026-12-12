# =====================================================================
# R8 / ProGuard Rules for Jharkhand GK (com.freejharkhand.gk)
# Maximizes DEX code optimization, obfuscation, and memory efficiency
# while preserving Play Console crash deobfuscation and SDK contracts.
# =====================================================================

# Preserve stack trace line numbers for Google Play Console deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep AndroidX Startup initializers loaded reflectively via AndroidManifest metadata
-keep class * extends androidx.startup.Initializer { <init>(); }

# Suppress optional desktop/JVM dependency warnings from transitive libraries
-dontwarn com.squareup.moshi.**
-dontwarn okio.**
-dontwarn com.google.android.gms.ads.**
-dontwarn com.google.android.ump.**
