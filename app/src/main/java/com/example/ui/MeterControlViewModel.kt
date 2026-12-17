package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ble.BleMeterClient
import com.example.ble.TestBenchMeterEngine
import com.example.data.MeterRepository
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferencesStore
import com.example.data.local.MeterEntity
import com.example.data.local.SwitchEventEntity
import com.example.data.local.UserPreferences
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.BleConnectionState
import com.example.model.BleDefaults
import com.example.model.MeterTelemetry
import com.example.model.ScannedBleDevice
import com.example.model.TariffRates
import com.example.model.TurkishTariffPeriod
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MeterDashboardUiState(
    val language: AppLanguage = AppLanguage.AR,
    val strings: AppStrings = AppStrings.forLanguage(AppLanguage.AR),
    val connectionState: BleConnectionState = BleConnectionState.Disconnected,
    val scannedDevices: List<ScannedBleDevice> = emptyList(),
    val savedMeters: List<MeterEntity> = emptyList(),
    val activeMeter: MeterEntity? = null,
    val telemetry: MeterTelemetry = MeterTelemetry(),
    val currentTariffPeriod: TurkishTariffPeriod = TurkishTariffPeriod.currentForTurkey(),
    val tariffRates: TariffRates = TariffRates(),
    val testBenchEnabled: Boolean = false,
    val sessionPaused: Boolean = false,
    val sessionKwh: Double = 0.0,
    val recentEvents: List<SwitchEventEntity> = emptyList(),
    val bleSupported: Boolean = true,
    val bluetoothEnabled: Boolean = false,
    val hasBlePermissions: Boolean = false,
    val errorBanner: String? = null
) {
    val isMeterOnline: Boolean
        get() = testBenchEnabled || connectionState is BleConnectionState.Connected
}

class MeterControlViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MeterRepository(
        meterDao = AppDatabase.getInstance(application).meterDao(),
        prefsStore = AppPreferencesStore(application)
    )
    private val bleClient = BleMeterClient(application)
    private val testBenchEngine = TestBenchMeterEngine()

    private val hasBlePermissionsFlow = MutableStateFlow(false)
    private val bluetoothEnabledFlow = MutableStateFlow(bleClient.isBluetoothEnabled())
    private val currentPeriodFlow = MutableStateFlow(TurkishTariffPeriod.currentForTurkey())
    private val errorBannerFlow = MutableStateFlow<String?>(null)

    private var lastObservedBleKwh: Double? = null

    private data class CoreRuntimeBundle(
        val prefs: UserPreferences,
        val connState: BleConnectionState,
        val scanned: List<ScannedBleDevice>,
        val savedMeters: List<MeterEntity>,
        val events: List<SwitchEventEntity>
    )

    private data class TelemetryAndPermissionBundle(
        val bleTelemetry: MeterTelemetry,
        val benchTelemetry: MeterTelemetry,
        val hasPermissions: Boolean,
        val btEnabled: Boolean,
        val period: TurkishTariffPeriod,
        val error: String?
    )

    val uiState: StateFlow<MeterDashboardUiState> = combine(
        combine(
            repository.userPreferences,
            bleClient.connectionState,
            bleClient.scannedDevices,
            repository.savedMeters,
            repository.recentEvents
        ) { prefs, connState, scanned, savedMeters, events ->
            CoreRuntimeBundle(prefs, connState, scanned, savedMeters, events)
        },
        combine(
            bleClient.telemetry,
            testBenchEngine.telemetry,
            hasBlePermissionsFlow,
            bluetoothEnabledFlow,
            currentPeriodFlow
        ) { bleTelemetry, benchTelemetry, hasPerms, btEnabled, period ->
            TelemetryAndPermissionBundle(bleTelemetry, benchTelemetry, hasPerms, btEnabled, period, null)
        },
        errorBannerFlow
    ) { core, runtime, errorMsg ->
        val prefs = core.prefs
        val strings = AppStrings.forLanguage(prefs.language)
        val activeMeter = core.savedMeters.firstOrNull { it.macAddress == prefs.selectedMeterMac }
            ?: core.savedMeters.firstOrNull()

        val effectiveTelemetry = if (prefs.testBenchEnabled) runtime.benchTelemetry else runtime.bleTelemetry
        val effectiveConnectionState = if (prefs.testBenchEnabled) {
            BleConnectionState.Connected(
                address = activeMeter?.macAddress ?: "TEST-BENCH-TR",
                name = activeMeter?.alias ?: "Daire Test Sayacı"
            )
        } else {
            core.connState
        }

        MeterDashboardUiState(
            language = prefs.language,
            strings = strings,
            connectionState = effectiveConnectionState,
            scannedDevices = core.scanned,
            savedMeters = core.savedMeters,
            activeMeter = activeMeter,
            telemetry = effectiveTelemetry,
            currentTariffPeriod = runtime.period,
            tariffRates = prefs.tariffRates,
            testBenchEnabled = prefs.testBenchEnabled,
            sessionPaused = prefs.sessionPaused,
            sessionKwh = prefs.sessionKwh,
            recentEvents = core.events,
            bleSupported = bleClient.isBleSupported(),
            bluetoothEnabled = runtime.btEnabled,
            hasBlePermissions = runtime.hasPermissions,
            errorBanner = errorMsg ?: mapConnectionError(core.connState, strings)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MeterDashboardUiState(
            bleSupported = bleClient.isBleSupported(),
            bluetoothEnabled = bleClient.isBluetoothEnabled()
        )
    )

    init {
        // 1-second loop for Turkish time-of-use period updates & isolated Test Bench ticks
        viewModelScope.launch {
            while (isActive) {
                val period = TurkishTariffPeriod.currentForTurkey()
                currentPeriodFlow.value = period
                bluetoothEnabledFlow.value = bleClient.isBluetoothEnabled()

                val snapshot = uiState.value
                if (snapshot.testBenchEnabled) {
                    val deltaKwh = testBenchEngine.stepSecond(period)
                    if (!snapshot.sessionPaused && deltaKwh > 0.0) {
                        repository.setSessionKwh(snapshot.sessionKwh + deltaKwh)
                    }
                }
                delay(1000L)
            }
        }

        // Accumulate session sub-counter deltas from live BLE telemetry when not paused
        viewModelScope.launch {
            bleClient.telemetry.collect { ble ->
                val prev = lastObservedBleKwh
                if (ble.lastUpdatedMs > 0L) {
                    if (prev != null && ble.totalKwh > prev) {
                        val delta = ble.totalKwh - prev
                        val snapshot = uiState.value
                        if (!snapshot.testBenchEnabled && !snapshot.sessionPaused) {
                            repository.setSessionKwh(snapshot.sessionKwh + delta)
                        }
                    }
                    lastObservedBleKwh = ble.totalKwh
                }
            }
        }
    }

    private fun mapConnectionError(state: BleConnectionState, strings: AppStrings): String? {
        if (state !is BleConnectionState.Error) return null
        return when (state.message) {
            "BLE_NOT_SUPPORTED" -> strings.bleErrorNotSupported
            "BLUETOOTH_DISABLED" -> strings.bluetoothDisabledDesc
            "PERMISSION_DENIED" -> strings.blePermissionsRequiredDesc
            else -> state.message
        }
    }

    fun updatePermissionState(granted: Boolean) {
        hasBlePermissionsFlow.value = granted
        bluetoothEnabledFlow.value = bleClient.isBluetoothEnabled()
    }

    fun clearErrorBanner() {
        errorBannerFlow.value = null
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (uiState.value.language == AppLanguage.AR) AppLanguage.TR else AppLanguage.AR
            repository.setLanguage(next)
        }
    }

    fun setTestBenchEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                bleClient.stopScan()
                bleClient.disconnect()
            }
            repository.setTestBenchEnabled(enabled)
            errorBannerFlow.value = null
        }
    }

    fun startBleScan() {
        errorBannerFlow.value = null
        if (!bleClient.isBleSupported()) {
            errorBannerFlow.value = uiState.value.strings.bleErrorNotSupported
            return
        }
        bleClient.startScan()
    }

    fun stopBleScan() {
        bleClient.stopScan()
    }

    fun connectToScannedDevice(device: ScannedBleDevice) {
        viewModelScope.launch {
            val existing = repository.getMeter(device.address)
            val meter = existing?.copy(lastConnectedAtMs = System.currentTimeMillis()) ?: MeterEntity(
                macAddress = device.address,
                alias = device.name.ifBlank { "Sayaç ${device.address.takeLast(5)}" },
                serviceUuid = BleDefaults.DEFAULT_SERVICE_UUID,
                relayCharUuid = BleDefaults.DEFAULT_RELAY_CHAR_UUID,
                telemetryCharUuid = BleDefaults.DEFAULT_TELEMETRY_CHAR_UUID
            )
            repository.saveMeter(meter)
            repository.setSelectedMeterMac(meter.macAddress)
            if (uiState.value.testBenchEnabled) {
                repository.setTestBenchEnabled(false)
            }
            bleClient.connect(meter)
        }
    }

    fun connectToSavedMeter(meter: MeterEntity) {
        viewModelScope.launch {
            repository.setSelectedMeterMac(meter.macAddress)
            repository.saveMeter(meter.copy(lastConnectedAtMs = System.currentTimeMillis()))
            if (!uiState.value.testBenchEnabled) {
                bleClient.connect(meter)
            }
        }
    }

    fun disconnectMeter() {
        bleClient.disconnect()
    }

    fun toggleMasterRelay(turnOn: Boolean) {
        viewModelScope.launch {
            val snapshot = uiState.value
            val meterAddress = snapshot.activeMeter?.macAddress ?: "TEST-BENCH-TR"
            val meterAlias = snapshot.activeMeter?.alias ?: "Sayaç"

            if (snapshot.testBenchEnabled) {
                testBenchEngine.setRelay(turnOn)
                repository.logEvent(
                    meterAddress = meterAddress,
                    meterAlias = meterAlias,
                    action = if (turnOn) "POWER_ON" else "POWER_OFF",
                    source = "TEST_BENCH"
                )
                snapshot.activeMeter?.let {
                    repository.saveMeter(it.copy(lastRelayOn = turnOn))
                }
            } else {
                val ok = bleClient.writeRelayCommand(turnOn)
                if (!ok) {
                    errorBannerFlow.value = snapshot.strings.bleErrorWriteFailed
                } else {
                    repository.logEvent(
                        meterAddress = meterAddress,
                        meterAlias = meterAlias,
                        action = if (turnOn) "POWER_ON" else "POWER_OFF",
                        source = "BLE_GATT"
                    )
                    snapshot.activeMeter?.let {
                        repository.saveMeter(it.copy(lastRelayOn = turnOn))
                    }
                }
            }
        }
    }

    fun toggleSessionPause() {
        viewModelScope.launch {
            val snapshot = uiState.value
            val nextPaused = !snapshot.sessionPaused
            repository.setSessionPaused(nextPaused)
            repository.logEvent(
                meterAddress = snapshot.activeMeter?.macAddress ?: "LOCAL",
                meterAlias = snapshot.activeMeter?.alias ?: "Session",
                action = if (nextPaused) "SESSION_PAUSE" else "SESSION_RESUME",
                source = if (snapshot.testBenchEnabled) "TEST_BENCH" else "BLE_GATT"
            )
        }
    }

    fun resetSessionCounter() {
        viewModelScope.launch {
            val snapshot = uiState.value
            repository.setSessionKwh(0.0)
            repository.logEvent(
                meterAddress = snapshot.activeMeter?.macAddress ?: "LOCAL",
                meterAlias = snapshot.activeMeter?.alias ?: "Session",
                action = "SESSION_RESET",
                source = if (snapshot.testBenchEnabled) "TEST_BENCH" else "BLE_GATT"
            )
        }
    }

    fun saveMeterConfig(meter: MeterEntity) {
        viewModelScope.launch {
            repository.saveMeter(meter)
            if (uiState.value.activeMeter == null) {
                repository.setSelectedMeterMac(meter.macAddress)
            }
        }
    }

    fun deleteMeter(macAddress: String) {
        viewModelScope.launch {
            if (uiState.value.activeMeter?.macAddress == macAddress) {
                bleClient.disconnect()
                repository.setSelectedMeterMac(null)
            }
            repository.deleteMeter(macAddress)
        }
    }

    fun updateTariffRates(rates: TariffRates) {
        viewModelScope.launch {
            repository.setTariffRates(rates)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    override fun onCleared() {
        super.onCleared()
        bleClient.stopScan()
        bleClient.disconnect()
    }
}
