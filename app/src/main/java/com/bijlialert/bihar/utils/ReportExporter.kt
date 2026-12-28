package com.bijlialert.bihar.utils

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.bijlialert.bihar.data.models.BalanceSnapshot
import com.bijlialert.bihar.data.models.ConsumerAccount
import com.bijlialert.bihar.data.models.RechargeTransaction
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports verified portal recharge history and balance snapshots to CSV or PDF.
 * Never fabricates missing rows or unavailable fields.
 */
object ReportExporter {
    private val dateFormatter = SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale.US)

    fun buildCsvContent(
        account: ConsumerAccount,
        recharges: List<RechargeTransaction>,
        snapshots: List<BalanceSnapshot>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("# Bijli Alert Bihar - Official Portal History Export")
        sb.appendLine("# Provider,${account.provider}")
        sb.appendLine("# Masked Consumer Number,${account.maskedConsumerNumber()}")
        sb.appendLine()
        sb.appendLine("Section,Date,Amount_INR,Previous_Balance_INR,Updated_Balance_INR,Status")
        recharges.forEach { r ->
            val prev = r.previousBalance?.let { String.format(Locale.US, "%.2f", it) } ?: ""
            val upd = r.updatedBalance?.let { String.format(Locale.US, "%.2f", it) } ?: ""
            val status = r.transactionStatus?.replace(",", " ") ?: ""
            sb.appendLine(
                "RECHARGE,${dateFormatter.format(Date(r.rechargeDateMillis))}," +
                    "${String.format(Locale.US, "%.2f", r.rechargeAmount)},$prev,$upd,$status"
            )
        }
        snapshots.forEach { s ->
            val bal = s.balanceAmount?.let { String.format(Locale.US, "%.2f", it) } ?: ""
            sb.appendLine(
                "BALANCE_SNAPSHOT,${dateFormatter.format(Date(s.fetchedAtMillis))},,,$bal,${s.status.name}"
            )
        }
        return sb.toString()
    }

    fun exportCsv(
        context: Context,
        account: ConsumerAccount,
        recharges: List<RechargeTransaction>,
        snapshots: List<BalanceSnapshot>
    ): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "bijli_alert_report_${System.currentTimeMillis()}.csv")
        file.writeText(buildCsvContent(account, recharges, snapshots), Charsets.UTF_8)
        return file
    }

    fun exportPdf(
        context: Context,
        account: ConsumerAccount,
        recharges: List<RechargeTransaction>,
        snapshots: List<BalanceSnapshot>
    ): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "bijli_alert_report_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0B192C")
            textSize = 18f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#15803D")
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 10.5f
        }

        var y = 48f
        canvas.drawText("Bijli Alert Bihar - Balance & Recharge Report", 40f, y, titlePaint)
        y += 22f
        canvas.drawText(
            "Provider: ${account.provider} | Meter: ${account.meterType} | Consumer: ${account.maskedConsumerNumber()}",
            40f,
            y,
            bodyPaint
        )
        y += 16f
        canvas.drawText("Generated: ${dateFormatter.format(Date())}", 40f, y, bodyPaint)
        y += 28f

        canvas.drawText("Recharge History (${recharges.size} records)", 40f, y, headerPaint)
        y += 18f
        if (recharges.isEmpty()) {
            canvas.drawText("No verified recharge records available from portal.", 40f, y, bodyPaint)
            y += 18f
        } else {
            recharges.take(25).forEach { r ->
                if (y > 780f) {
                    doc.finishPage(page)
                    page = doc.startPage(pageInfo)
                    canvas = page.canvas
                    y = 48f
                }
                val line = "${dateFormatter.format(Date(r.rechargeDateMillis))} | Rs.${
                    String.format(Locale.US, "%.2f", r.rechargeAmount)
                } | Status: ${r.transactionStatus ?: "N/A"}"
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 16f
            }
        }

        y += 16f
        canvas.drawText("Balance Snapshots (${snapshots.size} records)", 40f, y, headerPaint)
        y += 18f
        if (snapshots.isEmpty()) {
            canvas.drawText("No verified balance snapshots recorded yet.", 40f, y, bodyPaint)
        } else {
            snapshots.take(25).forEach { s ->
                if (y > 780f) {
                    doc.finishPage(page)
                    page = doc.startPage(pageInfo)
                    canvas = page.canvas
                    y = 48f
                }
                val balStr = s.balanceAmount?.let { "Rs.${String.format(Locale.US, "%.2f", it)}" } ?: "UNKNOWN"
                val line = "${dateFormatter.format(Date(s.fetchedAtMillis))} | $balStr | ${s.status.name}"
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 16f
            }
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
