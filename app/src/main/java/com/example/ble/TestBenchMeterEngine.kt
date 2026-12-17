package com.example.ble

import com.example.model.MeterTelemetry
import com.example.model.TurkishTariffPeriod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.sin

/**
 * Isolated Safe Test Bench controller — ONLY active when user explicitly enables
 * "Safe Test Bench Mode" to inspect the UI and relay behavior without live 230V hardware.
 */
class TestBenchMeterEngine {

    private var tickCount = 0
    private val _telemetry = MutableStateFlow(
        MeterTelemetry(
            voltageV = 231.2,
            currentA = 6.45,
            powerW = 1491.0,
            frequencyHz = 50.0,
            totalKwh = 248.35,
            t1Kwh = 112.10,
            t2Kwh = 78.45,
            t3Kwh = 57.80,
            isRelayOn = true,
            lastUpdatedMs = System.currentTimeMillis()
        )
    )
    val telemetry: StateFlow<MeterTelemetry> = _telemetry.asStateFlow()

    fun setRelay(turnOn: Boolean) {
        _telemetry.update { current ->
            if (turnOn) {
                current.copy(
                    isRelayOn = true,
                    currentA = 6.40,
                    powerW = 231.0 * 6.40,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            } else {
                // Load electricity is cut off, while meter electronics & voltage remain online
                current.copy(
                    isRelayOn = false,
                    currentA = 0.0,
                    powerW = 0.0,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            }
        }
    }

    /**
     * Advances 1 second of realistic Turkish 230V/50Hz telemetry and returns
     * the kWh delta accrued during this tick (0.0 when relay is OFF).
     */
    fun stepSecond(period: TurkishTariffPeriod): Double {
        tickCount++
        var deltaKwh = 0.0
        _telemetry.update { current ->
            val voltage = 230.8 + sin(tickCount * 0.25) * 1.4
            val freq = 50.00 + sin(tickCount * 0.15) * 0.03
            if (!current.isRelayOn) {
                current.copy(
                    voltageV = voltage,
                    currentA = 0.0,
                    powerW = 0.0,
                    frequencyHz = freq,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            } else {
                val amps = 6.20 + sin(tickCount * 0.4) * 0.85
                val watts = voltage * amps
                // Accelerated slightly for observable test-bench meter increments (1 tick ~ 0.001 kWh)
                deltaKwh = (watts / 1000.0) * (1.0 / 3600.0) * 15.0
                val nextT1 = if (period == TurkishTariffPeriod.T1_GUNDUZ) current.t1Kwh + deltaKwh else current.t1Kwh
                val nextT2 = if (period == TurkishTariffPeriod.T2_PUANT) current.t2Kwh + deltaKwh else current.t2Kwh
                val nextT3 = if (period == TurkishTariffPeriod.T3_GECE) current.t3Kwh + deltaKwh else current.t3Kwh
                current.copy(
                    voltageV = voltage,
                    currentA = amps,
                    powerW = watts,
                    frequencyHz = freq,
                    totalKwh = current.totalKwh + deltaKwh,
                    t1Kwh = nextT1,
                    t2Kwh = nextT2,
                    t3Kwh = nextT3,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            }
        }
        return deltaKwh
    }
}
