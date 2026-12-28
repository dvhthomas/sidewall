# Preserve stack trace readability alongside Play Console mapping.txt
-keepattributes SourceFile,LineNumberTable,*Annotation*,InnerClasses,Signature

# Keep Kotlinx Serialization models & generated serializers
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.sidewall.core.**$$serializer { *; }
-keepclassmembers class dev.sidewall.core.** {
    *** Companion;
}
-keep class dev.sidewall.core.** { *; }

# Keep LiteRT-LM JNI and reflection entrypoints intact
-keep class com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**

# Keep ML Kit OCR & GenAI reflection/native entrypoints intact
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
