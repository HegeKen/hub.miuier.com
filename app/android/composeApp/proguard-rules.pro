# kotlinx.serialization：保留 @Serializable 类的 serializer 与 Companion
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.miuier.hub.**$$serializer { *; }
-keepclassmembers class com.miuier.hub.** {
    *** Companion;
}
-keepclasseswithmembers class com.miuier.hub.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Coil 3 通过 META-INF/services 自动注册 Fetcher / Decoder 实现
-keep class * implements coil3.util.FetcherServiceLoaderTarget { *; }
-keep class * implements coil3.util.DecoderServiceLoaderTarget { *; }
