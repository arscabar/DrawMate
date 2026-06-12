# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in C:\Program Files (x86)\Android\android-sdk/tools/proguard/proguard-android.txt
# You can edit the include path and specify your own rules as well.

# Keep Hilt / Dagger classes
-keep class * implements cmake.Android { *; }

# Gson specific rules if obfuscated
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keep class com.drawingmate.data.model.** { *; }
-keep class com.drawingmate.domain.model.** { *; }
