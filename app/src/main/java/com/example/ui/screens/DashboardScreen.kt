package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.MeterDashboardUiState
import com.example.ui.components.MasterBreakerCard
import com.example.ui.components.SessionSubCounterCard
import com.example.ui.components.TelemetryGrid
import com.example.ui.components.TestBenchBanner
import com.example.ui.components.TurkishTariffCard
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedDim
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.GridStrokeStrong
import com.example.ui.theme.IndustrialAmber
import com.example.ui.theme.PureWhite

@Composable
fun DashboardScreen(
    uiState: MeterDashboardUiState,
    onRequestPermissions: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onNavigateToMeters: () -> Unit,
    onEnableTestBench: () -> Unit,
    onDisableTestBench: () -> Unit,
    onToggleRelay: (Boolean) -> Unit,
    onToggleSessionPause: () -> Unit,
    onResetSession: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = uiState.strings
    var pendingRelayTarget by remember { mutableStateOf<Boolean?>(null) }

    pendingRelayTarget?.let { targetOn ->
        AlertDialog(
            onDismissRequest = { pendingRelayTarget = null },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            textContentColor = CrispSilver,
            title = {
                Text(
                    text = if (targetOn) strings.confirmPowerOnTitle else strings.confirmPowerOffTitle,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = if (targetOn) strings.confirmPowerOnBody else strings.confirmPowerOffBody,
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onToggleRelay(targetOn)
                        pendingRelayTarget = null
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_relay_dialog_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (targetOn) ElectricGreen else AlertRed,
                        contentColor = if (targetOn) AsphaltBlack else PureWhite
                    )
                ) {
                    Text(strings.confirmAction, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRelayTarget = null },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cancel_relay_dialog_button")
                ) {
                    Text(strings.cancelAction, color = CrispSilver)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (uiState.testBenchEnabled) {
            item {
                TestBenchBanner(
                    strings = strings,
                    onDisableTestBench = onDisableTestBench
                )
            }
        }

        uiState.errorBanner?.let { errorMsg ->
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = AlertRedDim,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, AlertRed)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = AlertRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite
                            )
                        }
                        TextButton(
                            onClick = onDismissError,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("OK", color = PureWhite)
                        }
                    }
                }
            }
        }

        if (!uiState.testBenchEnabled && !uiState.hasBlePermissions && uiState.bleSupported) {
            item {
                PermissionOrBluetoothCard(
                    title = strings.blePermissionsRequiredTitle,
                    description = strings.blePermissionsRequiredDesc,
                    buttonLabel = strings.grantPermissionsBtn,
                    testTag = "grant_ble_permissions_button",
                    onClick = onRequestPermissions
                )
            }
        } else if (!uiState.testBenchEnabled && !uiState.bluetoothEnabled && uiState.bleSupported) {
            item {
                PermissionOrBluetoothCard(
                    title = strings.bluetoothDisabledTitle,
                    description = strings.bluetoothDisabledDesc,
                    buttonLabel = strings.openBluetoothSettingsBtn,
                    testTag = "open_bluetooth_settings_button",
                    onClick = onOpenBluetoothSettings
                )
            }
        }

        if (!uiState.isMeterOnline) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.5.dp, GridStrokeStrong)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.noMeterSelectedTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.noMeterSelectedDesc,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CrispSilver
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onNavigateToMeters,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("empty_scan_meters_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = AsphaltBlack
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BluetoothSearching,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.scanMetersButton, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        OutlinedButton(
                            onClick = onEnableTestBench,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("empty_enable_test_bench_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, IndustrialAmber)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Science,
                                contentDescription = null,
                                tint = IndustrialAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.enableTestBenchButton,
                                style = MaterialTheme.typography.labelLarge,
                                color = IndustrialAmber
                            )
                        }
                    }
                }
            }
        }

        item {
            MasterBreakerCard(
                strings = strings,
                isRelayOn = uiState.telemetry.isRelayOn,
                isOnline = uiState.isMeterOnline,
                meterAlias = uiState.activeMeter?.alias
                    ?: if (uiState.testBenchEnabled) "Daire Test Sayacı (230V)" else strings.statusDisconnected,
                onRequestToggle = { targetOn -> pendingRelayTarget = targetOn }
            )
        }

        item {
            TelemetryGrid(
                strings = strings,
                telemetry = uiState.telemetry,
                tariffRates = uiState.tariffRates
            )
        }

        item {
            TurkishTariffCard(
                strings = strings,
                activePeriod = uiState.currentTariffPeriod,
                telemetry = uiState.telemetry,
                tariffRates = uiState.tariffRates
            )
        }

        item {
            SessionSubCounterCard(
                strings = strings,
                sessionKwh = uiState.sessionKwh,
                isPaused = uiState.sessionPaused,
                onTogglePause = onToggleSessionPause,
                onReset = onResetSession
            )
        }
    }
}

@Composable
private fun PermissionOrBluetoothCard(
    title: String,
    description: String,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.5.dp, IndustrialAmber)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = IndustrialAmber,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite
            )
            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(testTag),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IndustrialAmber,
                    contentColor = AsphaltBlack
                )
            ) {
                Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
