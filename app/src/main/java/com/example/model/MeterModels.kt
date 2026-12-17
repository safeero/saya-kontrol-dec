package com.example.model

import java.util.Calendar
import java.util.TimeZone

enum class AppLanguage(val code: String) {
    AR("ar"),
    TR("tr")
}

enum class TurkishTariffPeriod(
    val code: String,
    val startHour: Int,
    val endHour: Int
) {
    T1_GUNDUZ("T1", 6, 17),
    T2_PUANT("T2", 17, 22),
    T3_GECE("T3", 22, 6);

    companion object {
        fun currentForTurkey(nowMillis: Long = System.currentTimeMillis()): TurkishTariffPeriod {
            val calendar = Calendar.getInstance(TimeZone.getTimeZone("Europe/Istanbul")).apply {
                timeInMillis = nowMillis
            }
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            return when {
                hour in 6..16 -> T1_GUNDUZ
                hour in 17..21 -> T2_PUANT
                else -> T3_GECE
            }
        }
    }
}

data class MeterTelemetry(
    val voltageV: Double = 0.0,
    val currentA: Double = 0.0,
    val powerW: Double = 0.0,
    val frequencyHz: Double = 50.0,
    val totalKwh: Double = 0.0,
    val t1Kwh: Double = 0.0,
    val t2Kwh: Double = 0.0,
    val t3Kwh: Double = 0.0,
    val isRelayOn: Boolean = false,
    val lastUpdatedMs: Long = 0L
)

data class ScannedBleDevice(
    val name: String,
    val address: String,
    val rssi: Int
)

sealed interface BleConnectionState {
    data object Disconnected : BleConnectionState
    data object Scanning : BleConnectionState
    data class Connecting(val address: String, val name: String) : BleConnectionState
    data class Connected(val address: String, val name: String) : BleConnectionState
    data class Error(val message: String) : BleConnectionState
}

data class TariffRates(
    val t1TryPerKwh: Double = 2.07,
    val t2TryPerKwh: Double = 3.10,
    val t3TryPerKwh: Double = 1.28
) {
    fun rateFor(period: TurkishTariffPeriod): Double = when (period) {
        TurkishTariffPeriod.T1_GUNDUZ -> t1TryPerKwh
        TurkishTariffPeriod.T2_PUANT -> t2TryPerKwh
        TurkishTariffPeriod.T3_GECE -> t3TryPerKwh
    }

    fun estimateTotalCostTry(t1Kwh: Double, t2Kwh: Double, t3Kwh: Double): Double =
        (t1Kwh * t1TryPerKwh) + (t2Kwh * t2TryPerKwh) + (t3Kwh * t3TryPerKwh)
}

object BleDefaults {
    // Standard Nordic UART / Common BLE Smart Meter Relay Service UUIDs (user-configurable per meter)
    const val DEFAULT_SERVICE_UUID = "0000ffe0-0000-1000-8000-00805f9b34fb"
    const val DEFAULT_RELAY_CHAR_UUID = "0000ffe1-0000-1000-8000-00805f9b34fb"
    const val DEFAULT_TELEMETRY_CHAR_UUID = "0000ffe2-0000-1000-8000-00805f9b34fb"
    const val DEFAULT_ON_HEX = "01"
    const val DEFAULT_OFF_HEX = "00"
}
