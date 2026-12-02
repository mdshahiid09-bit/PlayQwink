# Kotlin & Coroutines
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
-keepclassmembers class * {
    @kotlin.Metadata <fields>;
    @kotlin.Metadata <methods>;
}

# Firebase Realtime Database DataSnapshot.getValue models
-keepclassmembers class com.playqwink.free.data.model.** {
    *;
}
-keep class com.playqwink.free.data.model.** { *; }

# Firebase RTDB & Auth
-keepattributes *Annotation*
-keep class com.google.firebase.database.** { *; }
-keep class com.google.firebase.auth.** { *; }
-dontwarn com.google.firebase.**

# Google Sign-In / Play Services
-keep class com.google.android.gms.auth.api.signin.** { *; }
-dontwarn com.google.android.gms.**

# WebView JS Bridge for Games
-keepclassmembers class com.playqwink.free.feature.games.QwinkJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
