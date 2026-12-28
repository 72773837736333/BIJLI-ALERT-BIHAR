package com.bijlialert.bihar.portal

import android.net.Uri

/**
 * Official SBPDCL & Bihar Smart Meter Portal configuration.
 * Enforces strict origin allowlisting so WebView navigation and JS bridges
 * never leak consumer data to untrusted domains.
 */
object PortalConfig {
    const val SBPDCL_OFFICIAL_URL = "https://www.sbpdcl.co.in/"
    const val BIHAR_SMART_METER_PORTAL_URL = "https://biharbijlismartmeter.edfeesl.com/portal/"
    const val SMART_METER_ORIGIN = "https://biharbijlismartmeter.edfeesl.com"

    val ALLOWED_HOSTS: Set<String> = setOf(
        "biharbijlismartmeter.edfeesl.com",
        "www.sbpdcl.co.in",
        "sbpdcl.co.in"
    )

    /**
     * Payment/CAPTCHA helper hosts that may render embedded official frames
     * (never granted JS bridge access).
     */
    val ALLOWED_EMBEDDED_RESOURCE_HOSTS: Set<String> = setOf(
        "www.google.com",
        "www.gstatic.com",
        "recaptcha.net"
    )

    fun isOfficialNavigationAllowed(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (uri.scheme != "https") return false
        val host = uri.host?.lowercase() ?: return false
        return host in ALLOWED_HOSTS
    }

    fun isVerifiedSmartMeterOrigin(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        return uri.scheme == "https" &&
            uri.host?.equals("biharbijlismartmeter.edfeesl.com", ignoreCase = true) == true
    }
}
