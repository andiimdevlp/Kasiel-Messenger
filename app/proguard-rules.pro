# Kotlin/serialization
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*, Exceptions
-keepclassmembers class com.kasiel.messenger.core.network.dto.** { *** Companion; }
-keepclasseswithmembers class com.kasiel.messenger.core.network.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.kasiel.messenger.core.network.dto.**$$serializer { *; }
-keep class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**

# Retrofit/OkHttp
-keep class retrofit2.** { *; }
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**

# Firebase
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Coroutines
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-dontwarn kotlinx.coroutines.**
