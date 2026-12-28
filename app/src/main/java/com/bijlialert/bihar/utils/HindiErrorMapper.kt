package com.bijlialert.bihar.utils

import com.bijlialert.bihar.data.models.PortalSyncStatus

object HindiErrorMapper {
    fun toHindiMessage(status: PortalSyncStatus): String = when (status) {
        PortalSyncStatus.IDLE -> "सिंक के लिए तैयार।"
        PortalSyncStatus.SYNCING -> "आधिकारिक पोर्टल से बैलेंस जांचा जा रहा है..."
        PortalSyncStatus.SUCCESS -> "बैलेंस सफलतापूर्वक अपडेट हो गया।"
        PortalSyncStatus.NO_INTERNET -> "इंटरनेट उपलब्ध नहीं है। कृपया मोबाइल डेटा या Wi-Fi जांचें।"
        PortalSyncStatus.PORTAL_UNAVAILABLE -> "SBPDCL/स्मार्ट मीटर पोर्टल अभी उपलब्ध नहीं है। कृपया थोड़ी देर बाद प्रयास करें।"
        PortalSyncStatus.LOGIN_EXPIRED -> "पोर्टल लॉगिन सत्र समाप्त हो गया है। कृपया आधिकारिक पोर्टल में दोबारा लॉगिन करें।"
        PortalSyncStatus.CAPTCHA_REQUIRED -> "आधिकारिक पोर्टल पर CAPTCHA सत्यापन आवश्यक है। कृपया पोर्टल खोलकर स्वयं पूरा करें।"
        PortalSyncStatus.OTP_REQUIRED -> "आधिकारिक पोर्टल पर OTP सत्यापन आवश्यक है। कृपया पोर्टल खोलकर OTP दर्ज करें।"
        PortalSyncStatus.INVALID_CONSUMER_NUMBER -> "उपभोक्ता संख्या (Consumer Number) अमान्य है। कृपया 8 से 16 अंकों की सही संख्या दर्ज करें।"
        PortalSyncStatus.PORTAL_LAYOUT_CHANGED -> "आधिकारिक पोर्टल का लेआउट बदल गया है। ऑटोमैटिक डेटा नहीं पढ़ा जा सका—कृपया 'आधिकारिक पोर्टल खोलें' का उपयोग करें।"
        PortalSyncStatus.BALANCE_NOT_FOUND -> "पोर्टल पेज पर बैलेंस की जानकारी नहीं मिली। कृपया आधिकारिक वेबसाइट पर जांचें।"
        PortalSyncStatus.EXTRACTION_UNSUPPORTED -> "इस पेज से ऑटोमैटिक बैलेंस पढ़ना समर्थित नहीं है। कृपया आधिकारिक वेबसाइट खोलें।"
        PortalSyncStatus.DUPLICATE_REFRESH -> "रिफ्रेश पहले से चल रहा है या हाल ही में पूरा हुआ है।"
        PortalSyncStatus.BACKGROUND_RESTRICTED -> "बैटरी सेवर या बैकग्राउंड प्रतिबंध के कारण ऑटो-चेक सीमित है।"
        PortalSyncStatus.ERROR -> "बैलेंस अपडेट करने में त्रुटि हुई। कृपया पुनः प्रयास करें।"
    }

    fun toEnglishMessage(status: PortalSyncStatus): String = when (status) {
        PortalSyncStatus.IDLE -> "Ready to sync."
        PortalSyncStatus.SYNCING -> "Checking balance from official portal..."
        PortalSyncStatus.SUCCESS -> "Balance updated successfully."
        PortalSyncStatus.NO_INTERNET -> "No internet connection. Please check mobile data or Wi-Fi."
        PortalSyncStatus.PORTAL_UNAVAILABLE -> "SBPDCL/Smart Meter portal is currently unavailable."
        PortalSyncStatus.LOGIN_EXPIRED -> "Portal login session expired. Please sign in again via Official Portal."
        PortalSyncStatus.CAPTCHA_REQUIRED -> "CAPTCHA verification required on official portal. Please complete manually."
        PortalSyncStatus.OTP_REQUIRED -> "OTP verification required on official portal. Please complete manually."
        PortalSyncStatus.INVALID_CONSUMER_NUMBER -> "Invalid Consumer Number. Enter 8 to 16 digits."
        PortalSyncStatus.PORTAL_LAYOUT_CHANGED -> "Official portal layout changed. Automatic extraction paused—use Open Official Portal."
        PortalSyncStatus.BALANCE_NOT_FOUND -> "Balance field not found on portal page."
        PortalSyncStatus.EXTRACTION_UNSUPPORTED -> "Automatic extraction is not supported for this page. Please open Official Website."
        PortalSyncStatus.DUPLICATE_REFRESH -> "Refresh already in progress or within cooldown."
        PortalSyncStatus.BACKGROUND_RESTRICTED -> "Android battery/background restriction limits instant updates."
        PortalSyncStatus.ERROR -> "Unable to update balance. Please try again."
    }
}
