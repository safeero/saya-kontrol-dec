package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.AppLanguage
import com.example.ui.components.SayacTopBar
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MetersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.PureWhite

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_METERS = "meters"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun SayacKontrolApp(
    viewModel: MeterControlViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val requiredBlePermissions = rememberRequiredBlePermissions()
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = requiredBlePermissions.all { perm ->
            grants[perm] == true || hasPermission(context, perm)
        }
        viewModel.updatePermissionState(allGranted)
    }

    LaunchedEffect(Unit) {
        val granted = requiredBlePermissions.all { perm -> hasPermission(context, perm) }
        viewModel.updatePermissionState(granted)
    }

    val requestBlePermissions = {
        permissionLauncher.launch(requiredBlePermissions)
    }

    val openBluetoothSettings = {
        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    val layoutDirection = if (uiState.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = uiState.strings

    val destinations = listOf(
        NavDestinationItem(
            route = ROUTE_DASHBOARD,
            label = strings.navDashboard,
            selectedIcon = Icons.Filled.ElectricBolt,
            unselectedIcon = Icons.Outlined.ElectricBolt,
            testTag = "nav_dashboard"
        ),
        NavDestinationItem(
            route = ROUTE_METERS,
            label = strings.navMeters,
            selectedIcon = Icons.Filled.Bluetooth,
            unselectedIcon = Icons.Outlined.Bluetooth,
            testTag = "nav_meters"
        ),
        NavDestinationItem(
            route = ROUTE_HISTORY,
            label = strings.navHistory,
            selectedIcon = Icons.Filled.History,
            unselectedIcon = Icons.Outlined.History,
            testTag = "nav_history"
        ),
        NavDestinationItem(
            route = ROUTE_SETTINGS,
            label = strings.navSettings,
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "nav_settings"
        )
    )

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(AsphaltBlack)
        ) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = AsphaltBlack,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = CarbonSurface,
                            contentColor = PureWhite
                        ) {
                            destinations.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    modifier = Modifier.testTag(item.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricCyan,
                                        selectedTextColor = ElectricCyan,
                                        indicatorColor = ElectricCyanDim,
                                        unselectedIconColor = CrispSilver,
                                        unselectedTextColor = CrispSilver
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = CarbonSurface,
                            contentColor = PureWhite
                        ) {
                            destinations.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    modifier = Modifier.testTag(item.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ElectricCyan,
                                        selectedTextColor = ElectricCyan,
                                        indicatorColor = ElectricCyanDim,
                                        unselectedIconColor = CrispSilver,
                                        unselectedTextColor = CrispSilver
                                    )
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SayacTopBar(
                            strings = strings,
                            connectionState = uiState.connectionState,
                            testBenchEnabled = uiState.testBenchEnabled,
                            onToggleLanguage = viewModel::toggleLanguage
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 720.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_DASHBOARD,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(ROUTE_DASHBOARD) {
                                    DashboardScreen(
                                        uiState = uiState,
                                        onRequestPermissions = requestBlePermissions,
                                        onOpenBluetoothSettings = openBluetoothSettings,
                                        onNavigateToMeters = { navigateTo(ROUTE_METERS) },
                                        onEnableTestBench = { viewModel.setTestBenchEnabled(true) },
                                        onDisableTestBench = { viewModel.setTestBenchEnabled(false) },
                                        onToggleRelay = viewModel::toggleMasterRelay,
                                        onToggleSessionPause = viewModel::toggleSessionPause,
                                        onResetSession = viewModel::resetSessionCounter,
                                        onDismissError = viewModel::clearErrorBanner
                                    )
                                }
                                composable(ROUTE_METERS) {
                                    MetersScreen(
                                        uiState = uiState,
                                        onRequestPermissions = requestBlePermissions,
                                        onStartScan = viewModel::startBleScan,
                                        onStopScan = viewModel::stopBleScan,
                                        onConnectScanned = viewModel::connectToScannedDevice,
                                        onConnectSaved = viewModel::connectToSavedMeter,
                                        onDisconnect = viewModel::disconnectMeter,
                                        onSaveMeterConfig = viewModel::saveMeterConfig,
                                        onDeleteMeter = viewModel::deleteMeter
                                    )
                                }
                                composable(ROUTE_HISTORY) {
                                    HistoryScreen(
                                        uiState = uiState,
                                        onClearHistory = viewModel::clearHistory
                                    )
                                }
                                composable(ROUTE_SETTINGS) {
                                    SettingsScreen(
                                        uiState = uiState,
                                        onUpdateTariffRates = viewModel::updateTariffRates,
                                        onToggleTestBench = viewModel::setTestBenchEnabled
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun rememberRequiredBlePermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    }

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
