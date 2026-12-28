package com.bijlialert.bihar.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bijlialert.bihar.ui.dashboard.MainAppViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(viewModel: MainAppViewModel) {
    val recharges by viewModel.rechargeHistory.collectAsStateWithLifecycle()
    val snapshots by viewModel.snapshotHistory.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isHindi = settings.languageCode == "hi"

    var showRechargesOnly by remember { mutableStateOf(false) }
    var daysFilter by remember { mutableIntStateOf(30) } // 7, 30, 365 (All)

    val cutoffMillis = if (daysFilter >= 365) 0L else {
        System.currentTimeMillis() - daysFilter * 24L * 60L * 60L * 1000L
    }

    val filteredRecharges = recharges.filter { it.rechargeDateMillis >= cutoffMillis }
    val filteredSnapshots = snapshots.filter { it.fetchedAtMillis >= cutoffMillis }
    val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (isHindi) "रिचार्ज और बैलेंस इतिहास" else "Recharge & Balance History",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = daysFilter == 7,
                onClick = { daysFilter = 7 },
                label = { Text("7D") }
            )
            FilterChip(
                selected = daysFilter == 30,
                onClick = { daysFilter = 30 },
                label = { Text("30D") }
            )
            FilterChip(
                selected = daysFilter == 365,
                onClick = { daysFilter = 365 },
                label = { Text(if (isHindi) "सभी" else "All") }
            )
            FilterChip(
                selected = showRechargesOnly,
                onClick = { showRechargesOnly = !showRechargesOnly },
                label = { Text(if (isHindi) "केवल रिचार्ज" else "Recharges Only") }
            )
        }

        if (filteredRecharges.isEmpty() && (showRechargesOnly || filteredSnapshots.isEmpty())) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (isHindi)
                        "आधिकारिक पोर्टल से अभी कोई सत्यापित लेनदेन रिकॉर्ड उपलब्ध नहीं है। ऐप कभी नकली इतिहास नहीं बनाता।"
                    else
                        "No verified transaction records available from the official portal yet. Missing history is never fabricated.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredRecharges) { r ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Recharge: ₹${String.format(Locale.US, "%.2f", r.rechargeAmount)}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = fmt.format(Date(r.rechargeDateMillis)),
                                style = MaterialTheme.typography.bodySmall
                            )
                            r.transactionStatus?.let {
                                Text(text = "Status: $it", style = MaterialTheme.typography.bodySmall)
                            }
                            r.previousBalance?.let {
                                Text(
                                    text = "Previous: ₹${String.format(Locale.US, "%.2f", it)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            r.updatedBalance?.let {
                                Text(
                                    text = "Updated: ₹${String.format(Locale.US, "%.2f", it)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
                if (!showRechargesOnly) {
                    items(filteredSnapshots) { s ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                val bal = s.balanceAmount?.let {
                                    "₹${String.format(Locale.US, "%.2f", it)}"
                                } ?: "UNKNOWN"
                                Text(
                                    text = "Snapshot: $bal (${s.status.name})",
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = fmt.format(Date(s.fetchedAtMillis)),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
