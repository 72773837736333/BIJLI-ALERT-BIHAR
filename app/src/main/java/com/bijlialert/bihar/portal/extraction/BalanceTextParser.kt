package com.bijlialert.bihar.portal.extraction

/**
 * Multi-line balance parser for official SBPDCL / Bihar Bijli Smart Meter
 * WebView pages, BBSM App screens (com.sew.scm.eesl), and official notifications.
 * Never fabricates a balance if no clear numeric balance is present.
 */
object BalanceTextParser {

    private val LABELED_PATTERNS = listOf(
        // Same-line or next-line after "Current/Available/Meter/Prepaid/Net Balance"
        Regex("""(?is)(?:current|available|meter|prepaid|net|account)\s+balance\b[^0-9\-₹]{0,40}(?:rs\.?|inr|₹)?\s*(-?\s*\d+(?:,\d+)*(?:\.\d{1,2})?)"""),
        // Generic "Balance" followed by currency or newline + number
        Regex("""(?is)\bbalance\b[^0-9\-₹]{0,30}(?:rs\.?|inr|₹)\s*(-?\s*\d+(?:,\d+)*(?:\.\d{1,2})?)"""),
        Regex("""(?is)\bbalance\b\s*[:\-\n\r]+\s*(?:rs\.?|inr|₹)?\s*(-?\s*\d+(?:,\d+)*(?:\.\d{1,2})?)"""),
        // Negative rupee format anywhere near balance/meter/recharge context
        Regex("""(?is)(?:rs\.?|inr|₹)\s*(-\s*\d+(?:,\d+)*(?:\.\d{1,2})?)"""),
        // Negative sign before currency symbol: -₹ 45.50 or -Rs. 45.50
        Regex("""(?is)(-\s*)(?:rs\.?|inr|₹)\s*(\d+(?:,\d+)*(?:\.\d{1,2})?)"""),
        // Hindi label
        Regex("""(?is)बैलेंस[^0-9\-₹]{0,30}(?:₹|rs\.?)?\s*(-?\s*\d+(?:,\d+)*(?:\.\d{1,2})?)""")
    )

    fun extractBalanceFromText(text: String): Double? {
        if (text.isBlank()) return null

        // Pattern 5 (-₹ 45.50) has 2 capture groups
        val negPrefixMatch = Regex("""(?is)-\s*(?:rs\.?|inr|₹)\s*(\d+(?:,\d+)*(?:\.\d{1,2})?)""").find(text)
        if (negPrefixMatch != null) {
            val num = negPrefixMatch.groupValues[1].replace(",", "").toDoubleOrNull()
            if (num != null) return -kotlin.math.abs(num)
        }

        for (pattern in LABELED_PATTERNS) {
            val match = pattern.find(text) ?: continue
            val raw = if (match.groupValues.size >= 3 && match.groupValues[1].contains("-")) {
                "-" + match.groupValues[2]
            } else {
                match.groupValues[1]
            }
            val cleaned = raw.replace(",", "").replace(" ", "")
            val value = cleaned.toDoubleOrNull()
            if (value != null && value in -100000.0..500000.0) {
                return value
            }
        }
        return null
    }
}
