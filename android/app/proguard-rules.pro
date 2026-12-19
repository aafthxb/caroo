# ProGuard rules for Caroo Vehicle Studio
-keepattributes *Annotation*
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.caroo.vehiclestudio.data.model.** { *; }
