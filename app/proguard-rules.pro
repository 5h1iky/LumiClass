# Keep @Serializable data models and serializers for JSON persistence and backup import/export
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.watch.hstimetable.model.**$$serializer { *; }
-keepclassmembers class com.watch.hstimetable.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.watch.hstimetable.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.watch.hstimetable.model.** { *; }

-keep,includedescriptorclasses class com.watch.hstimetable.net.**$$serializer { *; }
-keepclassmembers class com.watch.hstimetable.net.** {
    *** Companion;
}
-keepclasseswithmembers class com.watch.hstimetable.net.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.watch.hstimetable.net.** { *; }
