package com.bijlialert.bihar.ui.portal

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bijlialert.bihar.portal.PortalConfig
import com.bijlialert.bihar.portal.webview.OfficialPortalWebViewClient
import com.bijlialert.bihar.ui.dashboard.MainAppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PortalWebViewScreen(
    viewModel: MainAppViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val banner by viewModel.statusBannerHindi.collectAsStateWithLifecycle()

    var currentUrl by remember { mutableStateOf(PortalConfig.BIHAR_SMART_METER_PORTAL_URL) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webClientRef by remember { mutableStateOf<OfficialPortalWebViewClient?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Official SBPDCL Smart Meter Portal") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PortalConfig.BIHAR_SMART_METER_PORTAL_URL))
                        context.startActivity(intent)
                    }) {
                        Icon(Icons.Default.OpenInNew, contentDescription = "Open Official Website")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "कृपया आधिकारिक पोर्टल पर लॉगिन/OTP/CAPTCHA स्वयं पूरा करें।",
                        style = MaterialTheme.typography.bodySmall
                    )
                    banner?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeAccount?.let { acc ->
                            FilledTonalButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Consumer Number", acc.consumerNumber))
                                Toast.makeText(context, "Consumer Number copied", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy CA")
                            }
                        }
                        FilledTonalButton(onClick = {
                            val wv = webViewRef
                            val client = webClientRef
                            if (wv != null && client != null) {
                                client.triggerDomExtraction(wv)
                            }
                        }) {
                            Icon(Icons.Default.Sync, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Read Balance")
                        }
                    }
                }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

                        val client = OfficialPortalWebViewClient(
                            accountIdProvider = { activeAccount?.id ?: "default" },
                            onPageStartedCallback = { url -> currentUrl = url },
                            onExtractionResult = { res -> viewModel.onPortalExtractionResult(res) },
                            onBlockedDomain = { blocked ->
                                Toast.makeText(
                                    ctx,
                                    "Blocked untrusted domain: $blocked",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onNetworkError = {
                                Toast.makeText(
                                    ctx,
                                    "आधिकारिक पोर्टल लोड नहीं हो सका।",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                        webClientRef = client
                        webViewClient = client
                        webViewRef = this
                        loadUrl(PortalConfig.BIHAR_SMART_METER_PORTAL_URL)
                    }
                }
            )
        }
    }
}
