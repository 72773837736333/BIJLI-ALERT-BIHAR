# Preserve JavascriptInterface bridge methods on OfficialPortalWebViewClient
-keepclassmembers class com.bijlialert.bihar.portal.webview.** {
    @android.webkit.JavascriptInterface <methods>;
}

# Room entities
-keep class com.bijlialert.bihar.data.database.** { *; }
