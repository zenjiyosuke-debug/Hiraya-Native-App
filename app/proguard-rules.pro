# Annotations & Signatures (required for Firebase POJOs, @Keep, @JavascriptInterface, kotlinx.serialization)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,JavascriptInterface

# Kotlin Serialization (@Serializable Navigation Compose routes & payloads)
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class * {
    static ** Companion;
}
-keepclasseswithmembers class * {
    public synthetic <methods>;
}
-keep,includedescriptorclasses class com.example.ui.**$$serializer { *; }
-keepclassmembers class com.example.ui.** {
    *** Companion;
}

# Explicit @Keep classes and members (Data models, Firebase POJOs)
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Firebase Firestore PropertyName mapping
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}

# Preserve app data model constructors and fields for Firestore serialization
-keep class com.example.data.model.** { *; }

# WebView @JavascriptInterface for YouTube Watch Together bridge
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.example.ui.screens.HirayaYouTubeBridge {
    public *;
}

# LiveKit & WebRTC native JNI bindings
-keep class io.livekit.** { *; }
-keep class livekit.org.webrtc.** { *; }
-keep class org.webrtc.** { *; }
-dontwarn io.livekit.**
-dontwarn livekit.org.webrtc.**
-dontwarn org.webrtc.**

# OkHttp / Conscrypt / JSSE optional runtime checks
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Optional desktop Java classes referenced by android.gov.nist (LiveKit transitive dep)
-dontwarn com.sun.nio.sctp.MessageInfo
-dontwarn com.sun.nio.sctp.SctpChannel
-dontwarn org.apache.log4j.Level
-dontwarn org.apache.log4j.Logger
-dontwarn org.apache.log4j.Priority

# Strip verbose debug logging in release builds while preserving Log.w and Log.e
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

