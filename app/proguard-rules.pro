# =====================================================================
# R8 / ProGuard Rules for Jharkhand GK (com.freejharkhand.gk)
# =====================================================================

# Preserve stack trace line numbers for Google Play Console deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Kotlin metadata & generic signatures required by Moshi KotlinJsonAdapterFactory
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations
-keepattributes Signature,InnerClasses,EnclosingMethod
-keep class kotlin.Metadata { *; }

# Keep all JSON & SharedPreferences domain models used by Moshi reflection
-keep class com.example.models.** { *; }

# Keep Moshi & KotlinJsonAdapterFactory reflection classes
-keep class com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory { *; }
-keep class com.squareup.moshi.** { *; }
-dontwarn com.squareup.moshi.**

# Keep Google Mobile Ads & UMP Consent SDK public APIs
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.android.ump.** { public *; }
-dontwarn com.google.android.gms.ads.**
-dontwarn com.google.android.ump.**
