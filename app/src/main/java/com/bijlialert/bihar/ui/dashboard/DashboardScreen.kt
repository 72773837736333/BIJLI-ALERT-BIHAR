package com.bijlialert.bihar.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.bijlialert.bihar.utils.BbsmAppBridge
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bijlialert.bihar.data.models.BalanceStatus
import com.bijlialert.bihar.data.models.PortalSyncStatus
import com.bijlialert.bihar.ui.theme.BijliAmber
import com.bijlialert.bihar.ui.theme.BijliGreen
import com.bijlialert.bihar.ui.theme.BijliGrey
import com.bijlialert.bihar.ui.theme.BijliRed
import com.bijlialert.bihar.ui.theme.PureWhite
import com.bijlialert.bihar.utils.HindiErrorMapper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: MainAppViewModel,
    onOpenOfficialPortal: () -> Unit,
    onOpenAccountSetup: () -> Unit
) {
    val account by viewModel.activeAccount.collectAsStateWithLifecycle()
    val snapshot by viewModel.latestSnapshot.collectAsStateWithLifecycle()
    val recharges by viewModel.rechargeHistory.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val bannerMsg by viewModel.statusBannerHindi.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val isHindi = settings.languageCode == "hi"
    val isAutoReaderOn = BbsmAppBridge.isAccessibilityReaderEnabled(context)
    val isBgNotifOn = BbsmAppBridge.isNotificationListenerEnabled(context)
    var showManualEntryDialog by remember { mutableStateOf(false) }

    val status = snapshot?.status ?: BalanceStatus.UNKNOWN
    val cardColor by animateColorAsState(
        targetValue = when (status) {
            BalanceStatus.POSITIVE -> BijliGreen
            BalanceStatus.ZERO -> BijliAmber
            BalanceStatus.NEGATIVE -> BijliRed
            BalanceStatus.UNKNOWN -> BijliGrey
        },
        label = "balanceCardColor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = BijliGreen,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (isHindi) "बिजली अलर्ट बिहार" else "Bijli Alert Bihar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "SBPDCL Smart Prepaid Meter",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isOnline) BijliGreen.copy(alpha = 0.15f) else BijliRed.copy(alpha = 0.15f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = if (isOnline) BijliGreen else BijliRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isOnline) (if (isHindi) "ऑनलाइन" else "Online")
                        else (if (isHindi) "ऑफलाइन" else "Offline"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOnline) BijliGreen else BijliRed
                    )
                }
            }
        }

        // Prompt to add Consumer Number if none saved yet
        if (account == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isHindi) "उपभोक्ता संख्या (Consumer Number) जोड़ें"
                        else "Add Your SBPDCL Consumer Number",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isHindi)
                            "शुरू करने के लिए अपनी SBPDCL स्मार्ट मीटर उपभोक्ता संख्या सुरक्षित रूप से सेव करें और आधिकारिक पोर्टल से लॉगिन करें।"
                        else
                            "Save your SBPDCL Consumer Number securely (Android Keystore) and sign in on the official portal.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = onOpenAccountSetup,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isHindi) "अकाउंट सेटअप करें" else "Setup Account")
                    }
                }
            }
        }

        // Primary Balance Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isHindi) "वर्तमान बिजली बैलेंस" else "Current Electricity Balance",
                        color = PureWhite.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PureWhite.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = status.name,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                val balanceDisplay = snapshot?.balanceAmount?.let {
                    String.format(Locale.US, "₹ %.2f", it)
                } ?: if (isHindi) "उपलब्ध नहीं (UNKNOWN)" else "Unavailable (UNKNOWN)"

                Text(
                    text = balanceDisplay,
                    color = PureWhite,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                if (status == BalanceStatus.NEGATIVE) {
                    Text(
                        text = "सावधान! आपका बिजली बैलेंस माइनस में है। कृपया जल्द से जल्द रिचार्ज करें।",
                        color = PureWhite,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                } else if (status == BalanceStatus.UNKNOWN) {
                    Text(
                        text = bannerMsg ?: HindiErrorMapper.toHindiMessage(settings.lastSyncStatus),
                        color = PureWhite.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                account?.let { acc ->
                    Text(
                        text = "${acc.provider} • ${acc.maskedConsumerNumber()}" +
                            if (acc.nickname.isNotBlank()) " (${acc.nickname})" else "",
                        color = PureWhite.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                val lastSuccessText = if (settings.lastSuccessfulSyncMillis > 0L) {
                    val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
                    val label = if (isHindi) "अंतिम सफल अपडेट: " else "Last Verified Update: "
                    label + fmt.format(Date(settings.lastSuccessfulSyncMillis))
                } else {
                    if (isHindi) "अभी तक कोई सत्यापित अपडेट नहीं" else "No verified live update yet"
                }

                Text(
                    text = lastSuccessText,
                    color = PureWhite.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // EMERGENCY SILENCE BUTTON (CHUP KAREIN) + UNMUTE CONTROL
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { viewModel.emergencySilence() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BijliRed)
                ) {
                    Icon(Icons.Default.VolumeOff, contentDescription = null, tint = PureWhite)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "CHUP KAREIN",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PureWhite
                    )
                }

                if (settings.isManuallyMuted) {
                    Text(
                        text = if (isHindi)
                            "वॉइस अलर्ट मैन्युअल रूप से म्यूट है। यह आपके वास्तविक बैलेंस को नहीं बदलता।"
                        else
                            "Voice alert is manually muted. Actual balance status is unchanged.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = { viewModel.unmuteVoice() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isHindi) "UNMUTE / आवाज़ चालू करें" else "UNMUTE / VOICE ON")
                    }
                }
            }
        }

        // Quick Actions Row: Refresh Now + Open Official Portal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { viewModel.refreshNow() },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (settings.lastSyncStatus == PortalSyncStatus.SYNCING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isHindi) "रिफ्रेश करें" else "Refresh Now")
            }

            OutlinedButton(
                onClick = onOpenOfficialPortal,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isHindi) "आधिकारिक पोर्टल" else "Official Portal")
            }
        }


        // Direct Bihar Bijli Smart Meter App Integration Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isHindi) "Bihar Bijli Smart Meter ऐप से ऑटो-रीड" else "Auto-Read from BBSM App",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { BbsmAppBridge.openBbsmApp(context) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isHindi) "Bihar Bijli Smart Meter ऐप खोलें" else "Open Bihar Bijli Smart Meter App")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { BbsmAppBridge.openAccessibilitySettings(context) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isAutoReaderOn) "Auto-Read: ON" else "Enable Auto-Read",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    OutlinedButton(
                        onClick = { BbsmAppBridge.openNotificationListenerSettings(context) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isBgNotifOn) "BG Monitor: ON" else "Enable BG Monitor",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // Portal Sync Status & Metrics Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isHindi) "खाता और पोर्टल सारांश" else "Account & Portal Summary",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                MetricRow(
                    label = if (isHindi) "पोर्टल सिंक स्थिति" else "Portal Sync Status",
                    value = if (isHindi) HindiErrorMapper.toHindiMessage(settings.lastSyncStatus)
                    else HindiErrorMapper.toEnglishMessage(settings.lastSyncStatus)
                )
                val lastRecharge = recharges.firstOrNull()
                MetricRow(
                    label = if (isHindi) "अंतिम रिचार्ज" else "Last Recharge",
                    value = lastRecharge?.let {
                        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
                        "₹${String.format(Locale.US, "%.2f", it.rechargeAmount)} (${fmt.format(Date(it.rechargeDateMillis))})"
                    } ?: if (isHindi) "उपलब्ध नहीं" else "Not available yet"
                )
                MetricRow(
                    label = if (isHindi) "कुल रिचार्ज इतिहास" else "Total Recharge History",
                    value = if (recharges.isEmpty()) {
                        if (isHindi) "0 रिकॉर्ड" else "0 records"
                    } else {
                        val sum = recharges.sumOf { it.rechargeAmount }
                        "${recharges.size} (₹${String.format(Locale.US, "%.2f", sum)})"
                    }
                )
                snapshot?.todayConsumptionRupees?.let { deduction ->
                    MetricRow(
                        label = if (isHindi) "आज की खपत / कटौती" else "Today's Consumption",
                        value = "₹${String.format(Locale.US, "%.2f", deduction)}"
                    )
                }

                // Transparent Manual Portal Fallback Button
                TextButton(
                    onClick = { showManualEntryDialog = true },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (isHindi) "पोर्टल से देखा गया बैलेंस दर्ज करें (Fallback)"
                        else "Record Verified Portal Balance (Fallback)"
                    )
                }
            }
        }
    }

    if (showManualEntryDialog) {
        var amountInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManualEntryDialog = false },
            title = {
                Text(
                    if (isHindi) "पोर्टल से सत्यापित बैलेंस दर्ज करें"
                    else "Record Verified Portal Balance"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isHindi)
                            "यदि आधिकारिक पोर्टल पर ऑटोमैटिक डेटा पढ़ना समर्थित नहीं है, तो आधिकारिक पोर्टल पर दिखने वाला सटीक बैलेंस यहाँ दर्ज करें (माइनस के लिए - लगाएं)।"
                        else
                            "If automatic extraction is unavailable on the portal, enter the exact balance shown on the official website (use - for negative).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Balance (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = amountInput.trim().toDoubleOrNull()
                    if (parsed != null) {
                        viewModel.recordManualPortalBalance(parsed)
                        showManualEntryDialog = false
                    }
                }) {
                    Text(if (isHindi) "सेव करें" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualEntryDialog = false }) {
                    Text(if (isHindi) "रद्द करें" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.55f)
        )
    }
}
