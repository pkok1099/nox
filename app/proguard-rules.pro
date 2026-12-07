# Keep Room and Kotlin Serialization classes
-keepattributes *Annotation*

# Keep WebView JavascriptInterface methods (JS bridge NoxBridge) — R8 full mode strips them otherwise
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
