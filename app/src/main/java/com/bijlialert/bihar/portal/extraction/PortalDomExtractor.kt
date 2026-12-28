package com.bijlialert.bihar.portal.extraction

import com.bijlialert.bihar.data.models.RechargeTransaction
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

sealed class ExtractionResult {
    data class VerifiedPortalData(
        val balanceAmount: Double,
        val consumerName: String? = null,
        val todayConsumptionRupees: Double? = null,
        val todayConsumptionUnits: Double? = null,
        val recharges: List<RechargeTransaction> = emptyList(),
        val extractedAtMillis: Long = System.currentTimeMillis()
    ) : ExtractionResult()

    data object LoginRequired : ExtractionResult()
    data object CaptchaRequired : ExtractionResult()
    data object OtpRequired : ExtractionResult()
    data object PortalMaintenance : ExtractionResult()
    data class LayoutChanged(val diagnosticHint: String) : ExtractionResult()
    data object BalanceNotFound : ExtractionResult()
    data class Unsupported(val reason: String) : ExtractionResult()
}

/**
 * Isolated DOM inspection script & Kotlin parser for authorized user-visible pages
 * on https://biharbijlismartmeter.edfeesl.com/portal/.
 *
 * Compliance rules:
 * 1. Runs ONLY on verified official origin after user-initiated page load.
 * 2. NEVER bypasses CAPTCHA, OTP, or login screens.
 * 3. NEVER fabricates balances or missing transaction fields.
 * 4. If the portal changes layout or blocks reading, returns LayoutChanged / Unsupported
 *    so the UI can guide the user to the official website directly.
 */
object PortalDomExtractor {
    const val EXTRACTOR_SCHEMA_VERSION = "2026.12.v1"

    /**
     * Read-only JavaScript snippet evaluated inside WebView on verified official origin.
     * Collects only visible text labels/values — never reads password or OTP input fields.
     */
    val READ_ONLY_INSPECTION_JS: String = """
        (function() {
            try {
                var text = (document.body && document.body.innerText) ? document.body.innerText : "";
                var lower = text.toLowerCase();
                var hasPasswordInput = !!document.querySelector('input[type="password"]');
                var hasCaptcha = !!(document.querySelector('iframe[src*="recaptcha"]') ||
                                    document.querySelector('[class*="captcha"], [id*="captcha"]') ||
                                    lower.indexOf('verify captcha') !== -1);
                var hasOtp = (lower.indexOf('enter otp') !== -1 ||
                              lower.indexOf('verify otp') !== -1 ||
                              lower.indexOf('otp expired') !== -1);
                var isMaintenance = (lower.indexOf('under maintenance') !== -1);

                var rows = [];
                var tableRows = document.querySelectorAll('table tr');
                for (var i = 0; i < Math.min(tableRows.length, 40); i++) {
                    var cells = [];
                    var tds = tableRows[i].querySelectorAll('td, th');
                    for (var j = 0; j < tds.length; j++) {
                        cells.push((tds[j].innerText || "").trim());
                    }
                    if (cells.length > 0) rows.push(cells);
                }

                return JSON.stringify({
                    schemaVersion: "$EXTRACTOR_SCHEMA_VERSION",
                    url: window.location.href,
                    hasPasswordInput: hasPasswordInput,
                    hasCaptcha: hasCaptcha,
                    hasOtp: hasOtp,
                    isMaintenance: isMaintenance,
                    visibleTextSample: text.substring(0, 8000),
                    tableRows: rows
                });
            } catch (e) {
                return JSON.stringify({ error: "dom_read_error" });
            }
        })();
    """.trimIndent()

    private val BALANCE_PATTERNS = listOf(
        Regex("""(?i)(?:current|available|meter|prepaid|net)\s+balance\s*[:\-]?\s*(?:rs\.?|inr|₹)?\s*(-?\d+(?:,\d+)*(?:\.\d{1,2})?)"""),
        Regex("""(?i)balance\s*\((?:rs\.?|inr|₹)\)\s*[:\-]?\s*(-?\d+(?:,\d+)*(?:\.\d{1,2})?)"""),
        Regex("""(?i)बैलेंस\s*[:\-]?\s*(?:₹|rs\.?)?\s*(-?\d+(?:,\d+)*(?:\.\d{1,2})?)""")
    )

    private val CONSUMER_NAME_PATTERN =
        Regex("""(?i)(?:consumer|customer)\s+name\s*[:\-]\s*([A-Za-z][A-Za-z .]{2,60})""")

    private val TODAY_CONSUMPTION_PATTERN =
        Regex("""(?i)today'?s?\s+(?:consumption|deduction)\s*[:\-]?\s*(?:rs\.?|inr|₹)?\s*(\d+(?:\.\d{1,2})?)""")

    /**
     * Pure Kotlin parser so it can be thoroughly unit-tested with mock portal snapshots.
     */
    fun parsePayloadJson(rawJson: String, accountId: String, nowMillis: Long = System.currentTimeMillis()): ExtractionResult {
        val obj = runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return ExtractionResult.LayoutChanged("Malformed JSON snapshot from WebView")

        if (obj.has("error")) {
            return ExtractionResult.Unsupported("Portal DOM could not be read safely")
        }

        if (obj.optBoolean("isMaintenance", false)) {
            return ExtractionResult.PortalMaintenance
        }
        if (obj.optBoolean("hasOtp", false)) {
            return ExtractionResult.OtpRequired
        }
        if (obj.optBoolean("hasCaptcha", false) && obj.optBoolean("hasPasswordInput", false)) {
            return ExtractionResult.CaptchaRequired
        }
        if (obj.optBoolean("hasPasswordInput", false)) {
            return ExtractionResult.LoginRequired
        }
        if (obj.optBoolean("hasCaptcha", false)) {
            return ExtractionResult.CaptchaRequired
        }

        val visibleText = obj.optString("visibleTextSample", "")
        if (visibleText.isBlank()) {
            return ExtractionResult.LayoutChanged("Rendered portal page contained no readable text")
        }

        val balance = BalanceTextParser.extractBalanceFromText(visibleText) ?: extractBalance(visibleText)
            ?: return if (visibleText.contains("balance", ignoreCase = true) ||
                visibleText.contains("बैलेंस")
            ) {
                ExtractionResult.LayoutChanged("Balance label found but numeric value format changed")
            } else {
                ExtractionResult.BalanceNotFound
            }

        val consumerName = CONSUMER_NAME_PATTERN.find(visibleText)?.groupValues?.getOrNull(1)?.trim()
        val todayDeduction = TODAY_CONSUMPTION_PATTERN.find(visibleText)
            ?.groupValues?.getOrNull(1)?.toDoubleOrNull()

        val recharges = parseRechargeTable(obj, accountId)

        return ExtractionResult.VerifiedPortalData(
            balanceAmount = balance,
            consumerName = consumerName,
            todayConsumptionRupees = todayDeduction,
            recharges = recharges,
            extractedAtMillis = nowMillis
        )
    }

    private fun extractBalance(text: String): Double? {
        for (pattern in BALANCE_PATTERNS) {
            val match = pattern.find(text)
            if (match != null) {
                val numeric = match.groupValues[1].replace(",", "")
                val value = numeric.toDoubleOrNull()
                if (value != null) return value
            }
        }
        return null
    }

    private fun parseRechargeTable(obj: JSONObject, accountId: String): List<RechargeTransaction> {
        val rows = obj.optJSONArray("tableRows") ?: return emptyList()
        if (rows.length() < 2) return emptyList()

        val dateFormats = listOf(
            SimpleDateFormat("dd/MM/yyyy", Locale.US),
            SimpleDateFormat("dd-MM-yyyy", Locale.US),
            SimpleDateFormat("yyyy-MM-dd", Locale.US),
            SimpleDateFormat("dd MMM yyyy", Locale.US)
        )

        val results = mutableListOf<RechargeTransaction>()
        for (i in 1 until rows.length()) {
            val row = rows.optJSONArray(i) ?: continue
            if (row.length() < 2) continue
            val cells = (0 until row.length()).map { row.optString(it, "").trim() }

            val parsedDate = cells.firstNotNullOfOrNull { cell ->
                dateFormats.firstNotNullOfOrNull { fmt ->
                    runCatching { fmt.parse(cell)?.time }.getOrNull()
                }
            } ?: continue

            val parsedAmount = cells.firstNotNullOfOrNull { cell ->
                val cleaned = cell.replace(Regex("""[₹,\s]|(?i)rs\.?|inr"""), "")
                val num = cleaned.toDoubleOrNull()
                if (num != null && num > 0.0 && !cell.contains("/") && !cell.contains("-")) num else null
            } ?: continue

            val statusCell = cells.firstOrNull {
                it.equals("Success", ignoreCase = true) ||
                    it.equals("Paid", ignoreCase = true) ||
                    it.equals("Completed", ignoreCase = true) ||
                    it.equals("Failed", ignoreCase = true) ||
                    it.equals("Pending", ignoreCase = true)
            }

            results.add(
                RechargeTransaction(
                    accountId = accountId,
                    rechargeDateMillis = parsedDate,
                    rechargeAmount = parsedAmount,
                    previousBalance = null,
                    updatedBalance = null,
                    transactionStatus = statusCell
                )
            )
        }
        return results
    }
}
