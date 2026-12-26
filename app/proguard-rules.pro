# Project-specific R8 / ProGuard rules for release builds

# Preserve Kotlin metadata & annotations needed by serialization, Ktor, and Room
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlin.Metadata { *; }

# Keep kotlinx.serialization generated serializers used by InnerTubeX & Ktor
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.metrolist.innertubex.**$$serializer { *; }
-keepclassmembers class com.metrolist.innertubex.** {
    *** Companion;
}
-keepclasseswithmembers class com.metrolist.innertubex.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.metrolist.innertubex.** { *; }

# NewPipeExtractor & Rhino JavaScript engine rules
-keep class org.schabi.newpipe.** { *; }
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-keep class com.grack.nanojson.** { *; }
-keep class org.jsoup.** { *; }
-dontwarn org.mozilla.javascript.tools.**
-dontwarn org.mozilla.javascript.**
-dontwarn org.schabi.newpipe.**
-dontwarn edu.umd.cs.findbugs.**
-dontwarn javax.annotation.**

# Ktor / OkHttp / Okio / TLS provider optional references
-dontwarn io.ktor.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**

# Keep Room entities & local models
-keep class com.example.data.local.** { *; }
-keep class com.example.data.model.** { *; }
-keep class com.example.player.MusicDownloadService { *; }

# Strip debug/verbose logs from release APKs
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
