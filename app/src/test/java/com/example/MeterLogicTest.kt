package com.example

import com.example.ble.TelemetryParser
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.MeterTelemetry
import com.example.model.TariffRates
import com.example.model.TurkishTariffPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Calendar
import java.util.TimeZone

class MeterLogicTest {

    @Test
    fun parsesAsciiTelemetryFrameCorrectly() {
        val frame = "V=231.5,A=4.80,W=1111,HZ=50.02,KWH=125.40,T1=60.0,T2=40.0,T3=25.4,R=1"
        val parsed = TelemetryParser.parse(frame.toByteArray(Charsets.UTF_8), MeterTelemetry())

        assertEquals(231.5, parsed.voltageV, 0.01)
        assertEquals(4.80, parsed.currentA, 0.01)
        assertEquals(1111.0, parsed.powerW, 0.1)
        assertEquals(50.02, parsed.frequencyHz, 0.01)
        assertEquals(125.40, parsed.totalKwh, 0.01)
        assertTrue(parsed.isRelayOn)
    }

    @Test
    fun parsesBinaryTelemetryFrameCorrectly() {
        val buffer = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putShort(2305.toShort()) // 230.5 V
        buffer.putShort(0.toShort())    // 0.00 A
        buffer.putInt(0)                // 0.0 W
        buffer.putInt(24580)            // 245.80 kWh
        buffer.put(0.toByte())          // relay OFF
        buffer.put(0.toByte())
        buffer.put(0.toByte())
        buffer.put(0.toByte())

        val parsed = TelemetryParser.parse(buffer.array(), MeterTelemetry(isRelayOn = true))
        assertEquals(230.5, parsed.voltageV, 0.01)
        assertEquals(0.0, parsed.currentA, 0.01)
        assertEquals(245.80, parsed.totalKwh, 0.01)
        assertFalse(parsed.isRelayOn)
    }

    @Test
    fun resolvesTurkishTariffPeriodsAccurately() {
        val istanbul = TimeZone.getTimeZone("Europe/Istanbul")
        val cal = Calendar.getInstance(istanbul).apply {
            set(2026, Calendar.MAY, 10, 10, 30, 0)
        }
        assertEquals(TurkishTariffPeriod.T1_GUNDUZ, TurkishTariffPeriod.currentForTurkey(cal.timeInMillis))

        cal.set(Calendar.HOUR_OF_DAY, 19)
        assertEquals(TurkishTariffPeriod.T2_PUANT, TurkishTariffPeriod.currentForTurkey(cal.timeInMillis))

        cal.set(Calendar.HOUR_OF_DAY, 23)
        assertEquals(TurkishTariffPeriod.T3_GECE, TurkishTariffPeriod.currentForTurkey(cal.timeInMillis))
    }

    @Test
    fun estimatesThreeTierTurkishBillCorrectly() {
        val rates = TariffRates(t1TryPerKwh = 2.0, t2TryPerKwh = 3.0, t3TryPerKwh = 1.0)
        val total = rates.estimateTotalCostTry(t1Kwh = 10.0, t2Kwh = 5.0, t3Kwh = 20.0)
        assertEquals(55.0, total, 0.001)
    }

    @Test
    fun bilingualStringsProvideBothArabicAndTurkish() {
        val ar = AppStrings.forLanguage(AppLanguage.AR)
        val tr = AppStrings.forLanguage(AppLanguage.TR)
        assertTrue(ar.turnPowerOffAction.contains("فصل"))
        assertTrue(tr.turnPowerOffAction.contains("Kes"))
    }
}
