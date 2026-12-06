# Keep general attributes needed for serialization, reflection, Hilt, Room, and WebView JS bridges
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,SourceFile,LineNumberTable,JavascriptInterface
-keep class kotlin.Metadata { *; }
-keepclassmembers class * {
    void resume(...);
    void resumeWithException(...);
}

# WebView @JavascriptInterface bridges (PoTokenWebView & LoginScreen EleganceAuth)
-keepclassmembers class com.elegance.music.data.remote.potoken.PoTokenWebView {
    @android.webkit.JavascriptInterface public *;
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.elegance.music.data.remote.potoken.PoTokenWebView { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Kotlinx Serialization (com.elegance.** models, InnerTubeX, and generated serializers)
-keep,allowobfuscation,allowshrinking interface kotlinx.serialization.KSerializer
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep @kotlinx.serialization.Serializable class com.elegance.** { *; }
-keepclassmembers class com.elegance.** {
    *** Companion;
}
-keepclasseswithmembers class com.elegance.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclasseswithmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class **
-keepclasseswithmembers class <1> {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn kotlinx.serialization.**

# Hilt / Dagger DI
-keep class com.elegance.music.EleganceApp { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class dagger.hilt.** { *; }
-dontwarn dagger.hilt.**
-dontwarn javax.annotation.**
-dontwarn javax.inject.**

# Room Database & Entities / DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.RoomDatabase$Migration { *; }
-keep class com.elegance.music.data.db.** { *; }
-dontwarn androidx.room.**

# DataStore & Protobuf JavaLite
-keep class androidx.datastore.** { *; }
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn com.google.protobuf.**

# Media3 / ExoPlayer / MediaSession
-keep class androidx.media3.session.** { *; }
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.datasource.** { *; }
-keep class com.elegance.music.playback.** { *; }
-dontwarn androidx.media3.**

# OkHttp / Okio / Ktor
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**

# InnerTubeX & QuickJS cipher solver
-keep class com.metrolist.** { *; }
-dontwarn com.metrolist.**
-keep class com.dokar.quickjs.** { *; }
-dontwarn com.dokar.quickjs.**

# NewPipeExtractor & Rhino JS engine
-keep class org.schabi.newpipe.** { *; }
-dontwarn org.schabi.newpipe.**
-keep class com.grack.nanojson.** { *; }
-keep class org.mozilla.javascript.** { *; }
-dontwarn org.mozilla.javascript.**
-dontwarn org.jsoup.**

# Coil 3 image loader
-keep class coil3.** { *; }
-dontwarn coil3.**
-dontwarn timber.log.**
