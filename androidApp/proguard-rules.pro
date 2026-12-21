# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
# Ktor / OkHttp optional deps
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
-dontwarn okhttp3.internal.platform.**
