package com.bijlialert.bihar.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bijlialert.bihar.data.models.ThemeMode
import com.bijlialert.bihar.ui.dashboard.MainAppViewModel
import com.bijlialert.bihar.ui.theme.BijliRed
import com.bijlialert.bihar.ui.theme.PureWhite
import com.bijlialert.bihar.utils.HindiErrorMapper

@Composable
fun SettingsScreen(
    viewModel: MainAppViewModel,
    onOpenAccountSettings: () -> Unit
) {
    val account by viewModel.activeAccount.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isHindi = settings.languageCode == "hi"
    val voices = viewModel.getAvailableHindiVoiceNames()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (isHindi) "सेटिंग्स" else "Settings",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        // Account Section
        SettingsCard(title = if (isHindi) "अकाउंट (SBPDCL)" else "Account (SBPDCL)") {
            Text(
                text = account?.let {
                    "${it.maskedConsumerNumber()} • ${it.consumerName ?: it.provider}"
                } ?: if (isHindi) "कोई अकाउंट सेव नहीं है" else "No account saved"
            )
            Button(onClick = onOpenAccountSettings, modifier = Modifier.fillMaxWidth()) {
                Text(if (isHindi) "उपभोक्ता खाता प्रबंधित करें" else "Manage Consumer Account")
            }
            OutlinedButton(
                onClick = { viewModel.clearAllAccountData() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isHindi) "सारा अकाउंट डेटा साफ़ करें" else "Clear All Account Data")
            }
        }

        // Monitoring Section
        SettingsCard(title = if (isHindi) "ऑटोमैटिक मॉनिटरिंग" else "Automatic Monitoring") {
            SwitchRow(
                label = if (isHindi) "ऑटो मॉनिटरिंग चालू करें" else "Enable Auto Monitoring",
                checked = settings.autoMonitoringEnabled,
                onCheckedChange = { viewModel.setAutoMonitoring(it) }
            )
            SwitchRow(
                label = if (isHindi) "फोन अनलॉक पर रिफ्रेश करें" else "Refresh on Phone Unlock",
                checked = settings.refreshOnUnlock,
                onCheckedChange = { viewModel.setRefreshOnUnlock(it) }
            )
            Text(
                text = if (isHindi) "मॉनिटरिंग अंतराल (मिनट)" else "Monitoring Interval (minutes)",
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15L, 30L, 60L, 120L).forEach { mins ->
                    FilterChip(
                        selected = settings.monitoringIntervalMinutes == mins,
                        onClick = { viewModel.setMonitoringInterval(mins) },
                        label = { Text("${mins}m") }
                    )
                }
            }
            Text(
                text = "Last Sync: ${HindiErrorMapper.toHindiMessage(settings.lastSyncStatus)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Voice Section
        SettingsCard(title = if (isHindi) "हिंदी वॉइस अलर्ट" else "Hindi Voice Alerts") {
            SwitchRow(
                label = if (isHindi) "वॉइस अलर्ट चालू करें" else "Enable Voice Alerts",
                checked = settings.voiceAlertsEnabled,
                onCheckedChange = { viewModel.setVoiceAlertsEnabled(it) }
            )
            Text(
                text = if (isHindi) "रिमाइंडर अंतराल (मिनट)" else "Reminder Frequency (minutes)",
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5L, 15L, 30L, 60L).forEach { mins ->
                    FilterChip(
                        selected = settings.reminderFrequencyMinutes == mins,
                        onClick = { viewModel.setReminderFrequency(mins) },
                        label = { Text("${mins}m") }
                    )
                }
            }
            Text(
                text = "Voice Volume: ${settings.voiceVolumePercent}%",
                style = MaterialTheme.typography.bodySmall
            )
            Slider(
                value = settings.voiceVolumePercent.toFloat(),
                onValueChange = { viewModel.setVoiceVolume(it.toInt()) },
                valueRange = 10f..100f
            )
            if (voices.isNotEmpty()) {
                Text(
                    text = if (isHindi) "हिंदी आवाज़ चुनें" else "Select Hindi Voice",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    voices.take(3).forEachIndexed { idx, voiceName ->
                        FilterChip(
                            selected = settings.selectedHindiVoiceName == voiceName,
                            onClick = { viewModel.setHindiVoice(voiceName) },
                            label = { Text("Hindi ${idx + 1}") }
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { viewModel.testHindiVoice() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isHindi) "आवाज़ टेस्ट करें (Test Voice)" else "Test Hindi Voice")
            }
        }

        // Emergency Controls
        SettingsCard(title = if (isHindi) "आपातकालीन नियंत्रण" else "Emergency Controls") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { viewModel.emergencySilence() },
                    colors = ButtonDefaults.buttonColors(containerColor = BijliRed),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("CHUP KAREIN", color = PureWhite, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { viewModel.unmuteVoice() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("UNMUTE")
                }
            }
        }

        // Appearance & Language
        SettingsCard(title = if (isHindi) "थीम और भाषा" else "Appearance & Language") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = { Text(mode.name) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.languageCode == "hi",
                    onClick = { viewModel.setLanguage("hi") },
                    label = { Text("हिंदी") }
                )
                FilterChip(
                    selected = settings.languageCode == "en",
                    onClick = { viewModel.setLanguage("en") },
                    label = { Text("English") }
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
