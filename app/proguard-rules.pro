# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# ---------- Minification safety: preserve existing user data ----------
# These rules ensure Room and Gson work the same after minification so
# existing customers' databases and serialized data are not broken.

# Room: keep entities and their fields so DB column names stay stable
-keep class com.tatav.iwt.data.WorkoutSession { *; }
-keep class com.tatav.iwt.data.UserSettings { *; }

# Room: keep TypeConverters (uses Gson and reflection)
-keep class com.tatav.iwt.data.Converters { *; }

# Gson: keep model classes used in Room TypeConverters (JSON in DB uses these field names)
# If these are obfuscated, existing JSON in workout_sessions table would fail to deserialize
-keep class com.tatav.iwt.data.WorkoutInterval { *; }
-keep class com.tatav.iwt.data.StreakInfo { *; }

# Gson TypeToken
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.Unused
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Room Database and DAOs (Room's AAR has rules; these reinforce for our package)
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# ---------- Crashlytics ----------
# Preserve line number and source file for Crashlytics deobfuscation
-keepattributes SourceFile,LineNumberTable

# Optional: keep custom exception class names in stack traces
-keep public class * extends java.lang.Exception

# Firebase Crashlytics
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
-keep public class com.google.firebase.crashlytics.** { *; }
-dontwarn com.google.firebase.crashlytics.**
# Play review/app-update ktx reference a compile-time-only annotation from play-services-basement.
-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite
