# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.poolamko.app.**$$serializer { *; }
-keepclassmembers class com.poolamko.app.** { *** Companion; }
-keepclasseswithmembers class com.poolamko.app.** { kotlinx.serialization.KSerializer serializer(...); }