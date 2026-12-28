package com.bijlialert.bihar.ui.reports

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bijlialert.bihar.ui.dashboard.MainAppViewModel
import com.bijlialert.bihar.utils.ReportExporter
import java.io.File
import java.util.Calendar
import java.util.Locale

@Composable
fun ReportsScreen(viewModel: MainAppViewModel) {
    val context = LocalContext.current
    val account by viewModel.activeAccount.collectAsStateWithLifecycle()
    val recharges by viewModel.rechargeHistory.collectAsStateWithLifecycle()
    val snapshots by viewModel.snapshotHistory.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isHindi = settings.languageCode == "hi"

    val cal = Calendar.getInstance()
    val currentMonth = cal.get(Calendar.MONTH)
    val currentYear = cal.get(Calendar.YEAR)

    val monthRecharges = recharges.filter {
        val c = Calendar.getInstance().apply { timeInMillis = it.rechargeDateMillis }
        c.get(Calendar.MONTH) == currentMonth && c.get(Calendar.YEAR) == currentYear
    }
    val monthlyRechargeTotal = monthRecharges.sumOf { it.rechargeAmount }
    val negativeCount = snapshots.count { (it.balanceAmount ?: 0.0) < 0.0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (isHindi) "मासिक रिपोर्ट और एक्सपोर्ट" else "Monthly Reports & Export",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isHindi) "इस महीने का सारांश" else "Current Month Summary",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text("Monthly Recharges: ${monthRecharges.size} (₹${String.format(Locale.US, "%.2f", monthlyRechargeTotal)})")
                Text("Recorded Balance Snapshots: ${snapshots.size}")
                Text("Negative Balance Detections: $negativeCount")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val acc = account
                    if (acc == null) {
                        Toast.makeText(context, "Please add an account first", Toast.LENGTH_SHORT).show()
                    } else {
                        val file = ReportExporter.exportPdf(context, acc, recharges, snapshots)
                        shareExportedFile(context, file, "application/pdf")
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export PDF")
            }

            OutlinedButton(
                onClick = {
                    val acc = account
                    if (acc == null) {
                        Toast.makeText(context, "Please add an account first", Toast.LENGTH_SHORT).show()
                    } else {
                        val file = ReportExporter.exportCsv(context, acc, recharges, snapshots)
                        shareExportedFile(context, file, "text/csv")
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.TableChart, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export CSV")
            }
        }
    }
}

private fun shareExportedFile(context: Context, file: File, mimeType: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Bijli Alert Report"))
}
