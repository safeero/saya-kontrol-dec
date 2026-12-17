package com.example.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.local.MeterEntity
import com.example.model.BleConnectionState
import com.example.model.MeterTelemetry
import com.example.model.ScannedBleDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class BleMeterClient(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val _connectionState = MutableStateFlow<BleConnectionState>(BleConnectionState.Disconnected)
    val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _scannedDevices = MutableStateFlow<List<ScannedBleDevice>>(emptyList())
    val scannedDevices: StateFlow<List<ScannedBleDevice>> = _scannedDevices.asStateFlow()

    private val _telemetry = MutableStateFlow(MeterTelemetry())
    val telemetry: StateFlow<MeterTelemetry> = _telemetry.asStateFlow()

    private var activeGatt: BluetoothGatt? = null
    private var activeMeterConfig: MeterEntity? = null
    private var relayCharacteristic: BluetoothGattCharacteristic? = null
    private var telemetryCharacteristic: BluetoothGattCharacteristic? = null
    private var pendingRelayState: Boolean? = null

    fun isBleSupported(): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE) && bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val address = device.address ?: return
            val name = try {
                device.name ?: result.scanRecord?.deviceName ?: "BLE Meter ($address)"
            } catch (_: SecurityException) {
                "BLE Device"
            }

            _scannedDevices.update { current ->
                val filtered = current.filterNot { it.address == address }
                (filtered + ScannedBleDevice(name = name, address = address, rssi = result.rssi))
                    .sortedByDescending { it.rssi }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            _connectionState.value = BleConnectionState.Error("BLE Scan error ($errorCode)")
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan(): Boolean {
        val adapter = bluetoothAdapter ?: run {
            _connectionState.value = BleConnectionState.Error("BLE_NOT_SUPPORTED")
            return false
        }
        if (!adapter.isEnabled) {
            _connectionState.value = BleConnectionState.Error("BLUETOOTH_DISABLED")
            return false
        }
        val scanner = adapter.bluetoothLeScanner ?: return false
        return try {
            _scannedDevices.value = emptyList()
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            scanner.startScan(null, settings, scanCallback)
            _connectionState.value = BleConnectionState.Scanning
            true
        } catch (se: SecurityException) {
            _connectionState.value = BleConnectionState.Error("PERMISSION_DENIED")
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        } catch (_: SecurityException) {
        } catch (_: IllegalStateException) {
        }
        if (_connectionState.value is BleConnectionState.Scanning) {
            _connectionState.value = BleConnectionState.Disconnected
        }
    }

    @SuppressLint("MissingPermission")
    fun connect(meter: MeterEntity): Boolean {
        stopScan()
        disconnect()

        val adapter = bluetoothAdapter ?: return false
        if (!adapter.isEnabled) {
            _connectionState.value = BleConnectionState.Error("BLUETOOTH_DISABLED")
            return false
        }

        activeMeterConfig = meter
        _connectionState.value = BleConnectionState.Connecting(meter.macAddress, meter.alias)

        return try {
            val device: BluetoothDevice = adapter.getRemoteDevice(meter.macAddress)
            activeGatt = device.connectGatt(
                context,
                false,
                gattCallback,
                BluetoothDevice.TRANSPORT_LE
            )
            true
        } catch (se: SecurityException) {
            _connectionState.value = BleConnectionState.Error("PERMISSION_DENIED")
            false
        } catch (iae: IllegalArgumentException) {
            _connectionState.value = BleConnectionState.Error("INVALID_MAC")
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun writeRelayCommand(turnOn: Boolean): Boolean {
        val gatt = activeGatt ?: return false
        val char = relayCharacteristic ?: return false
        val config = activeMeterConfig ?: return false
        val hexPayload = if (turnOn) config.relayOnHex else config.relayOffHex
        val bytes = TelemetryParser.hexToBytes(hexPayload)
        pendingRelayState = turnOn

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val status = gatt.writeCharacteristic(
                    char,
                    bytes,
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                )
                status == android.bluetooth.BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                char.value = bytes
                @Suppress("DEPRECATION")
                char.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(char)
            }
        } catch (_: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        try {
            activeGatt?.disconnect()
            activeGatt?.close()
        } catch (_: SecurityException) {
        }
        activeGatt = null
        relayCharacteristic = null
        telemetryCharacteristic = null
        pendingRelayState = null
        if (_connectionState.value is BleConnectionState.Connected ||
            _connectionState.value is BleConnectionState.Connecting
        ) {
            _connectionState.value = BleConnectionState.Disconnected
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            val meter = activeMeterConfig
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                _connectionState.value = BleConnectionState.Connected(
                    address = meter?.macAddress ?: gatt.device.address,
                    name = meter?.alias ?: gatt.device.address
                )
                try {
                    gatt.discoverServices()
                } catch (_: SecurityException) {
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                relayCharacteristic = null
                telemetryCharacteristic = null
                try {
                    gatt.close()
                } catch (_: SecurityException) {
                }
                if (activeGatt == gatt) activeGatt = null
                _connectionState.value = BleConnectionState.Disconnected
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return
            val config = activeMeterConfig ?: return

            val targetServiceUuid = parseUuidOrNull(config.serviceUuid)
            val relayUuid = parseUuidOrNull(config.relayCharUuid)
            val telemetryUuid = parseUuidOrNull(config.telemetryCharUuid)

            val service = targetServiceUuid?.let { gatt.getService(it) }
                ?: gatt.services.firstOrNull { srv ->
                    srv.characteristics.any { it.uuid == relayUuid || it.uuid == telemetryUuid }
                }

            relayCharacteristic = relayUuid?.let { uuid ->
                service?.getCharacteristic(uuid) ?: gatt.services.firstNotNullOfOrNull { it.getCharacteristic(uuid) }
            }
            telemetryCharacteristic = telemetryUuid?.let { uuid ->
                service?.getCharacteristic(uuid) ?: gatt.services.firstNotNullOfOrNull { it.getCharacteristic(uuid) }
            }

            telemetryCharacteristic?.let { tChar ->
                enableNotifications(gatt, tChar)
            }
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == relayCharacteristic?.uuid) {
                val targetState = pendingRelayState
                if (targetState != null) {
                    _telemetry.update { it.copy(isRelayOn = targetState, lastUpdatedMs = System.currentTimeMillis()) }
                    pendingRelayState = null
                }
            }
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == telemetryCharacteristic?.uuid) {
                @Suppress("DEPRECATION")
                val value = characteristic.value ?: return
                _telemetry.update { TelemetryParser.parse(value, it) }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (characteristic.uuid == telemetryCharacteristic?.uuid) {
                _telemetry.update { TelemetryParser.parse(value, it) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableNotifications(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
        try {
            gatt.setCharacteristicNotification(characteristic, true)
            val cccd = characteristic.getDescriptor(CCCD_UUID) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(cccd)
            }
        } catch (_: SecurityException) {
        }
    }

    private fun parseUuidOrNull(raw: String): UUID? = try {
        UUID.fromString(raw.trim())
    } catch (_: IllegalArgumentException) {
        null
    }

    companion object {
        private val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
