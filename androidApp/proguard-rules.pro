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

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
# --- Accounts (Agent 2): kotlinx.serialization DTOs and Ktor ---
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.adhamelgendy.nixura.**$$serializer { *; }
-keepclassmembers class com.adhamelgendy.nixura.** { *** Companion; }
-keepclasseswithmembers class com.adhamelgendy.nixura.** { kotlinx.serialization.KSerializer serializer(...); }
-dontwarn org.slf4j.**
-dontwarn io.ktor.**

# --- Release with R8 (2026-12-01) ---
# Readable crash stack traces in Play Console (upload the mapping.txt with each release; the bundle includes it).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room finds the generated <Database>_Impl by name on Android.
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# Widgets, receivers, workers and activities are kept through the manifest and the libraries' own rules.

# Play review-ktx references an annotation that is not shipped (annotation only, no code needs it).
-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite
