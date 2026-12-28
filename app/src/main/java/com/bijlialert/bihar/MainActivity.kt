package com.bijlialert.bihar

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bijlialert.bihar.ui.dashboard.DashboardScreen
import com.bijlialert.bihar.ui.dashboard.MainAppViewModel
import com.bijlialert.bihar.ui.history.HistoryScreen
import com.bijlialert.bihar.ui.portal.PortalWebViewScreen
import com.bijlialert.bihar.ui.reports.ReportsScreen
import com.bijlialert.bihar.ui.settings.AccountSettingsScreen
import com.bijlialert.bihar.ui.settings.SettingsScreen
import com.bijlialert.bihar.ui.theme.BijliAlertTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission handled gracefully in NotificationService */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val app = application as BijliAlertApp

        setContent {
            val viewModel: MainAppViewModel = viewModel(
                factory = MainAppViewModel.Factory(app.container)
            )
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isHindi = settings.languageCode == "hi"
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route ?: "home"

            val topLevelRoutes = setOf("home", "history", "reports", "settings")

            BijliAlertTheme(themeMode = settings.themeMode) {
                Scaffold(
                    bottomBar = {
                        if (currentRoute in topLevelRoutes) {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = currentRoute == "home",
                                    onClick = { navController.navigate("home") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                    label = { Text(if (isHindi) "होम" else "Home") }
                                )
                                NavigationBarItem(
                                    selected = currentRoute == "history",
                                    onClick = { navController.navigate("history") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                                    label = { Text(if (isHindi) "इतिहास" else "History") }
                                )
                                NavigationBarItem(
                                    selected = currentRoute == "reports",
                                    onClick = { navController.navigate("reports") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Default.Assessment, contentDescription = null) },
                                    label = { Text(if (isHindi) "रिपोर्ट" else "Reports") }
                                )
                                NavigationBarItem(
                                    selected = currentRoute == "settings",
                                    onClick = { navController.navigate("settings") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    label = { Text(if (isHindi) "सेटिंग्स" else "Settings") }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("home") {
                            DashboardScreen(
                                viewModel = viewModel,
                                onOpenOfficialPortal = { navController.navigate("portal") },
                                onOpenAccountSetup = { navController.navigate("account_settings") }
                            )
                        }
                        composable("history") {
                            HistoryScreen(viewModel = viewModel)
                        }
                        composable("reports") {
                            ReportsScreen(viewModel = viewModel)
                        }
                        composable("settings") {
                            SettingsScreen(
                                viewModel = viewModel,
                                onOpenAccountSettings = { navController.navigate("account_settings") }
                            )
                        }
                        composable("account_settings") {
                            AccountSettingsScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onVerifyOnOfficialPortal = { navController.navigate("portal") }
                            )
                        }
                        composable("portal") {
                            PortalWebViewScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
