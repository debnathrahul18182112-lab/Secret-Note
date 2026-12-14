# SecretNote R8 / ProGuard Rules

# Preserve line numbers for readable crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep org.json classes used by Eclipse Core & Update Checker
-keep class org.json.** { *; }
-dontwarn org.json.**

# Keep WebView & any JavaScript interfaces used by Dynamic Labs
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes *Annotation*
-keep class android.webkit.** { *; }

# Keep Kotlin Coroutines machinery intact under R8
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**

# Keep SecretNote data & Eclipse Core remote models
-keep class com.example.data.** { *; }
-keep class com.example.eclipse.** { *; }

# Keep AndroidX FileProvider for in-app APK installer
-keep class androidx.core.content.FileProvider { *; }
