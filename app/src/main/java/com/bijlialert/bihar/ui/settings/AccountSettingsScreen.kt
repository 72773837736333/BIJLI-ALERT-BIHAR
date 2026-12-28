package com.bijlialert.bihar.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bijlialert.bihar.ui.dashboard.MainAppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingsScreen(
    viewModel: MainAppViewModel,
    onNavigateBack: () -> Unit,
    onVerifyOnOfficialPortal: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val banner by viewModel.statusBannerHindi.collectAsStateWithLifecycle()

    var editingId by remember(activeAccount) { mutableStateOf(activeAccount?.id) }
    var consumerNumber by remember(activeAccount) { mutableStateOf(activeAccount?.consumerNumber ?: "") }
    var consumerName by remember(activeAccount) { mutableStateOf(activeAccount?.consumerName ?: "") }
    var nickname by remember(activeAccount) { mutableStateOf(activeAccount?.nickname ?: "") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Account Settings (SBPDCL)") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Provider: SBPDCL  |  Meter Type: Smart Prepaid",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = consumerNumber,
                onValueChange = { consumerNumber = it.filter { ch -> ch.isDigit() } },
                label = { Text("Consumer Number (CA Number)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = consumerName,
                onValueChange = { consumerName = it },
                label = { Text("Consumer Name (if officially available)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text("Account Nickname (e.g. Home, Shop)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            banner?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (viewModel.saveAccount(editingId, consumerNumber, consumerName, nickname, false)) {
                        onNavigateBack()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Securely (Android Keystore)")
            }

            OutlinedButton(
                onClick = {
                    if (viewModel.saveAccount(editingId, consumerNumber, consumerName, nickname, false)) {
                        onVerifyOnOfficialPortal()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save & Verify on Official Portal")
            }

            OutlinedButton(
                onClick = {
                    editingId = null
                    consumerNumber = ""
                    consumerName = ""
                    nickname = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("+ Add Another Account")
            }

            if (accounts.isNotEmpty()) {
                Text(
                    text = "Saved Accounts (${accounts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                accounts.forEach { acc ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acc.maskedConsumerNumber() +
                                        if (acc.id == activeAccount?.id) " (Active)" else "",
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${acc.nickname.ifBlank { acc.provider }} • ${acc.meterType}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (acc.id != activeAccount?.id) {
                                OutlinedButton(onClick = { viewModel.switchAccount(acc.id) }) {
                                    Text("Use")
                                }
                            }
                            IconButton(onClick = { viewModel.deleteAccount(acc.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Account")
                            }
                        }
                    }
                }
            }
        }
    }
}
