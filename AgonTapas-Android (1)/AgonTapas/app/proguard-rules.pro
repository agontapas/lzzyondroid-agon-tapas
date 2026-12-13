# Keep Agon Tapas Kotlin & Room classes for release APK minification
-keepattributes *Annotation*
-keepattributes Signature,InnerClasses,EnclosingMethod

# Room Database & Entities
-keep class com.clarity.wellbeing.data.local.** { *; }

# Android System Services & Receivers declared in AndroidManifest.xml
-keep class com.clarity.wellbeing.system.** { *; }
-keep class com.clarity.wellbeing.MainActivity { *; }
-keep class com.clarity.wellbeing.ui.launcher.MinimalistHomeActivity { *; }
-keep class com.clarity.wellbeing.ui.components.FocusOverlayActivity { *; }
-keep class com.clarity.wellbeing.ui.components.UninstallWarningActivity { *; }

# Keep Jetpack Compose runtime intact
-dontwarn androidx.compose.**
-dontwarn kotlinx.coroutines.**
