# Preserve Firebase & Firestore model reflection / Parcelables / Coroutines
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*

-keepclassmembers class com.example.data.model.** {
    *;
}
-keep class com.example.data.model.** { *; }

# Keep Google Play Services / Credential Manager / AdMob classes used via reflection
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.ump.** { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Remove debug logging calls in R8 release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
