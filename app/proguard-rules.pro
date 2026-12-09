-keepattributes *Annotation*, InnerClasses, Signature, Exceptions, RuntimeVisibleAnnotations, AnnotationDefault

# kotlinx.serialization
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class bd.net.techcity.customer.**$$serializer { *; }
-keepclassmembers class bd.net.techcity.customer.** { *** Companion; }
-keepclasseswithmembers class bd.net.techcity.customer.** { kotlinx.serialization.KSerializer serializer(...); }

# Retrofit
-keep interface bd.net.techcity.customer.data.api.ApiService { *; }
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking interface retrofit2.Call

-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
