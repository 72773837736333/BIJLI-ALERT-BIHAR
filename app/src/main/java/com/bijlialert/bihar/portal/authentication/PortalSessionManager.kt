package com.bijlialert.bihar.portal.authentication

import android.webkit.CookieManager
import com.bijlialert.bihar.portal.PortalConfig

enum class SessionState {
    UNVERIFIED,
    AUTHENTICATED,
    EXPIRED,
    CAPTCHA_REQUIRED,
    OTP_REQUIRED
}

/**
 * Manages official WebView session cookies without storing or logging passwords,
 * OTPs, or raw session tokens.
 */
class PortalSessionManager {
    @Volatile
    var sessionState: SessionState = SessionState.UNVERIFIED
        private set

    fun updateState(newState: SessionState) {
        sessionState = newState
    }

    fun hasPortalSessionCookie(): Boolean {
        return try {
            val cookie = CookieManager.getInstance()
                .getCookie(PortalConfig.BIHAR_SMART_METER_PORTAL_URL)
            !cookie.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun clearSessionCookies() {
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
            // Safe fallback if WebView CookieManager is unavailable in tests
        }
        sessionState = SessionState.UNVERIFIED
    }
}
