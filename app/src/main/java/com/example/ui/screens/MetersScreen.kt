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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.MeterEntity
import com.example.i18n.AppStrings
import com.example.model.BleConnectionState
import com.example.model.BleDefaults
import com.example.model.ScannedBleDevice
import com.example.ui.MeterDashboardUiState
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.ElectricGreenDim
import com.example.ui.theme.GridStroke
import com.example.ui.theme.GridStrokeStrong
import com.example.ui.theme.IndustrialAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateElevated

@Composable
fun MetersScreen(
    uiState: MeterDashboardUiState,
    onRequestPermissions: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnectScanned: (ScannedBleDevice) -> Unit,
    onConnectSaved: (MeterEntity) -> Unit,
    onDisconnect: () -> Unit,
    onSaveMeterConfig: (MeterEntity) -> Unit,
    onDeleteMeter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = uiState.strings
    val isScanning = uiState.connectionState is BleConnectionState.Scanning
    var editingMeter by remember { mutableStateOf<MeterEntity?>(null) }

    editingMeter?.let { initial ->
        MeterConfigDialog(
            strings = strings,
            initial = initial,
            onDismiss = { editingMeter = null },
            onSave = { updated ->
                onSaveMeterConfig(updated)
                editingMeter = null
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                border = BorderStroke(1.5.dp, ElectricCyan)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.scannerSheetTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!uiState.hasBlePermissions) {
                                    onRequestPermissions()
                                } else if (isScanning) {
                                    onStopScan()
                                } else {
                                    onStartScan()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("ble_scan_toggle_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isScanning) IndustrialAmber else ElectricCyan,
                                contentColor = AsphaltBlack
                            )
                        ) {
                            Icon(
                                imageVector = if (isScanning) Icons.Filled.Stop else Icons.Filled.BluetoothSearching,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isScanning) strings.stopScanBtn else strings.startScanBtn,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                editingMeter = MeterEntity(
                                    macAddress = "",
                                    alias = "",
                                    serviceUuid = BleDefaults.DEFAULT_SERVICE_UUID,
                                    relayCharUuid = BleDefaults.DEFAULT_RELAY_CHAR_UUID,
                                    telemetryCharUuid = BleDefaults.DEFAULT_TELEMETRY_CHAR_UUID
                                )
                            },
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("add_manual_meter_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, GridStrokeStrong)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = strings.addManualMeterBtn,
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Text(
                        text = strings.nearbyDevicesTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispSilver
                    )

                    if (uiState.scannedDevices.isEmpty()) {
                        Text(
                            text = strings.noDevicesFoundYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispSilver
                        )
                    }
                }
            }
        }

        items(uiState.scannedDevices, key = { it.address }) { device ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SlateElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GridStrokeStrong)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bluetooth,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = device.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${device.address} • ${device.rssi} dBm",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CrispSilver
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onConnectScanned(device) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("connect_scanned_${device.address}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricGreen,
                            contentColor = AsphaltBlack
                        )
                    ) {
                        Text(strings.connectAction, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            Text(
                text = strings.savedMetersTitle,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (uiState.savedMeters.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, GridStroke)
                ) {
                    Text(
                        text = strings.noSavedMetersDesc,
                        style = MaterialTheme.typography.bodyLarge,
                        color = CrispSilver,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.savedMeters, key = { it.macAddress }) { meter ->
                val isConnectedToThis = uiState.connectionState is BleConnectionState.Connected &&
                    uiState.connectionState.address == meter.macAddress
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isConnectedToThis) ElectricGreenDim else CarbonSurface
                    ),
                    border = BorderStroke(
                        1.5.dp,
                        if (isConnectedToThis) ElectricGreen else GridStrokeStrong
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = meter.alias,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = meter.macAddress,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CrispSilver
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingMeter = meter },
                                    modifier = Modifier.testTag("edit_meter_${meter.macAddress}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = strings.editMeterBtn,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteMeter(meter.macAddress) },
                                    modifier = Modifier.testTag("delete_meter_${meter.macAddress}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = strings.deleteMeterBtn,
                                        tint = AlertRed,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (isConnectedToThis) onDisconnect() else onConnectSaved(meter)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("saved_meter_connect_${meter.macAddress}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isConnectedToThis) AlertRed else ElectricGreen,
                                    contentColor = if (isConnectedToThis) PureWhite else AsphaltBlack
                                )
                            ) {
                                Text(
                                    text = if (isConnectedToThis) strings.disconnectAction else strings.connectAction,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MeterConfigDialog(
    strings: AppStrings,
    initial: MeterEntity,
    onDismiss: () -> Unit,
    onSave: (MeterEntity) -> Unit
) {
    val isNew = initial.macAddress.isBlank()
    var alias by remember { mutableStateOf(initial.alias) }
    var mac by remember { mutableStateOf(initial.macAddress) }
    var serviceUuid by remember { mutableStateOf(initial.serviceUuid) }
    var relayUuid by remember { mutableStateOf(initial.relayCharUuid) }
    var telemetryUuid by remember { mutableStateOf(initial.telemetryCharUuid) }
    var onHex by remember { mutableStateOf(initial.relayOnHex) }
    var offHex by remember { mutableStateOf(initial.relayOffHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        titleContentColor = PureWhite,
        title = {
            Text(
                text = if (isNew) strings.addManualMeterBtn else strings.editMeterBtn,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text(strings.meterAliasLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mac,
                    onValueChange = { mac = it.uppercase() },
                    enabled = isNew,
                    label = { Text(strings.meterMacLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = serviceUuid,
                    onValueChange = { serviceUuid = it },
                    label = { Text(strings.serviceUuidLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = relayUuid,
                    onValueChange = { relayUuid = it },
                    label = { Text(strings.relayCharUuidLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = telemetryUuid,
                    onValueChange = { telemetryUuid = it },
                    label = { Text(strings.telemetryCharUuidLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = onHex,
                        onValueChange = { onHex = it },
                        label = { Text(strings.onHexLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = offHex,
                        onValueChange = { offHex = it },
                        label = { Text(strings.offHexLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanMac = mac.trim().uppercase()
                    if (cleanMac.isNotEmpty()) {
                        onSave(
                            initial.copy(
                                macAddress = cleanMac,
                                alias = alias.ifBlank { cleanMac },
                                serviceUuid = serviceUuid.trim(),
                                relayCharUuid = relayUuid.trim(),
                                telemetryCharUuid = telemetryUuid.trim(),
                                relayOnHex = onHex.trim().ifBlank { BleDefaults.DEFAULT_ON_HEX },
                                relayOffHex = offHex.trim().ifBlank { BleDefaults.DEFAULT_OFF_HEX }
                            )
                        )
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_meter_config_button")
            ) {
                Text(strings.saveAction)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text(strings.cancelAction, color = CrispSilver)
            }
        }
    )
}
