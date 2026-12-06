# Keep kotlinx.serialization classes used for local JSON backup
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.mindfulpace.app.data.backup.**$$serializer { *; }
-keepclassmembers class com.mindfulpace.app.data.backup.** {
    *** Companion;
}
