package com.bijlialert.bihar.portal.webview

import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.bijlialert.bihar.data.models.PortalSyncStatus
import com.bijlialert.bihar.portal.PortalConfig
import com.bijlialert.bihar.portal.extraction.ExtractionResult
import com.bijlialert.bihar.portal.extraction.PortalDomExtractor
import org.json.JSONTokener

/**
 * Hardened WebViewClient restricted strictly to official SBPDCL and Bihar Smart Meter hosts.
 * - Blocks navigation to untrusted domains.
 * - Never ignores SSL certificate errors.
 * - Only runs read-only DOM extraction on the verified https://biharbijlismartmeter.edfeesl.com origin.
 */
class OfficialPortalWebViewClient(
    private val accountIdProvider: () -> String,
    private val onPageStartedCallback: (String) -> Unit,
    private val onExtractionResult: (ExtractionResult) -> Unit,
    private val onBlockedDomain: (String) -> Unit,
    private val onNetworkError: (PortalSyncStatus) -> Unit
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val targetUrl = request?.url?.toString() ?: return true
        if (PortalConfig.isOfficialNavigationAllowed(targetUrl)) {
            return false // Allow WebView to load official HTTPS page
        }
        onBlockedDomain(targetUrl)
        return true // Block untrusted domain navigation
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (!url.isNullOrBlank()) {
            onPageStartedCallback(url)
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        if (view == null || !PortalConfig.isVerifiedSmartMeterOrigin(url)) {
            return
        }
        triggerDomExtraction(view)
    }

    fun triggerDomExtraction(view: WebView) {
        val currentUrl = view.url
        if (!PortalConfig.isVerifiedSmartMeterOrigin(currentUrl)) {
            onExtractionResult(
                ExtractionResult.Unsupported("Extraction restricted to official Smart Meter origin")
            )
            return
        }
        view.evaluateJavascript(PortalDomExtractor.READ_ONLY_INSPECTION_JS) { rawJsString ->
            if (rawJsString.isNullOrBlank() || rawJsString == "null") {
                onExtractionResult(ExtractionResult.Unsupported("Empty response from portal page"))
                return@evaluateJavascript
            }
            val unquoted = runCatching {
                JSONTokener(rawJsString).nextValue()?.toString() ?: rawJsString
            }.getOrDefault(rawJsString)
            val result = PortalDomExtractor.parsePayloadJson(unquoted, accountIdProvider())
            onExtractionResult(result)
        }
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?
    ) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame == true) {
            onNetworkError(PortalSyncStatus.PORTAL_UNAVAILABLE)
        }
    }

    override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
        // Security policy: NEVER proceed on invalid SSL certificates.
        handler?.cancel()
        onNetworkError(PortalSyncStatus.PORTAL_UNAVAILABLE)
    }
}
