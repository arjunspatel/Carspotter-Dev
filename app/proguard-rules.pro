# Add project specific ProGuard rules here.
# Preserve line numbers for crash stack traces while keeping class names obfuscated
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve data models used with Firestore / serialization
-keep class com.example.model.** { *; }

# Keep Firebase / Firestore / App Check / Auth classes and annotations
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName *;
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.ServerTimestamp *;
}
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Coil & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes *Annotation*
