# Keep kotlinx.serialization models used for offline adhkar JSON
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.hisndhikr.app.data.models.**$$serializer { *; }
-keepclassmembers class com.hisndhikr.app.data.models.** {
    *** Companion;
}
