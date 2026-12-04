-keepclassmembers class com.elegance.music.data.remote.potoken.PoTokenWebView {
    @android.webkit.JavascriptInterface public *;
}

-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

-keepclassmembers class * {
    void resume(...);
    void resumeWithException(...);
}

-if @kotlinx.serialization.Serializable class **
-keepclasseswithmembers class <1> {
    static <1>$Companion Companion;
}

-if @kotlinx.serialization.Serializable class **
-keepclasseswithmembers class <1> {
    kotlinx.serialization.KSerializer serializer(...);
}

-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

-keep class org.schabi.newpipe.extractor.services.youtube.protos.** { *; }
-keep class org.schabi.newpipe.extractor.timeago.patterns.** { *; }
-keep class org.mozilla.javascript.** { *; }
-dontwarn org.mozilla.javascript.**
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-keep class kotlin.Metadata { *; }
