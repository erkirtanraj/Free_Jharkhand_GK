# =====================================================================
# R8 / ProGuard Rules for Jharkhand GK (com.freejharkhand.gk)
# =====================================================================

# Preserve stack trace line numbers for Google Play Console deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations, generics, and Kotlin metadata for runtime libraries
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,AnnotationDefault
-keep class kotlin.Metadata { *; }
-keep class kotlin.jvm.internal.DefaultConstructorMarker { *; }
-keep class kotlin.reflect.jvm.internal.ReflectionFactoryImpl { *; }

# Keep Android entry points
-keep class com.example.JharkhandGkApplication { *; }
-keep class com.example.MainActivity { *; }

# Keep all JSON & SharedPreferences domain models
-keep class com.example.models.** { *; }

# Keep Moshi core adapters & suppress optional reflection warnings
-keep class com.squareup.moshi.** { *; }
-dontwarn com.squareup.moshi.**
-dontwarn okio.**

# Keep Google Mobile Ads & UMP Consent SDK public APIs and callbacks
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.android.ump.** { public *; }
-dontwarn com.google.android.gms.ads.**
-dontwarn com.google.android.ump.**

# Keep AndroidX Startup & WorkManager initializers used transitively by GMA SDK
-keep class * extends androidx.startup.Initializer { <init>(); }
