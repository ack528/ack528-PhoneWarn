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

# Keep application classes
-keep class com.phonewarn.** { *; }

# Keep AndroidX classes
-keep class androidx.** { *; }

# Keep Google Material Design classes
-keep class com.google.android.material.** { *; }

# Keep sensor-related classes
-keep class android.hardware.** { *; }

# Keep notification-related classes
-keep class android.app.Notification** { *; }

# Keep window manager-related classes
-keep class android.view.WindowManager** { *; }

# Keep broadcast receiver-related classes
-keep class android.content.BroadcastReceiver** { *; }
