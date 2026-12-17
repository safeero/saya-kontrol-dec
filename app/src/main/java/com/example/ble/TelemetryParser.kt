package com.example.ble

import com.example.model.MeterTelemetry
import java.nio.ByteBuffer
import java.nio.ByteOrder

object TelemetryParser {

    fun hexToBytes(hex: String): ByteArray {
        val cleaned = hex.replace(" ", "").replace("0x", "", ignoreCase = true)
        if (cleaned.isEmpty() || cleaned.length % 2 != 0) return byteArrayOf(0x01)
        return ByteArray(cleaned.length / 2) { index ->
            val byteStr = cleaned.substring(index * 2, index * 2 + 2)
            byteStr.toIntOrNull(16)?.toByte() ?: 0
        }
    }

    /**
     * Parses either UTF-8 key-value telemetry frames:
     *   "V=230.4,A=5.20,W=1198,HZ=50.0,KWH=142.50,T1=80.0,T2=40.0,T3=22.5,R=1"
     * or compact 16-byte little-endian binary frames:
     *   [0..1] voltage*10 (UInt16), [2..3] current*100 (UInt16),
     *   [4..7] powerW*10 (UInt32), [8..11] totalKwh*100 (UInt32),
     *   [12] relay (0/1), [13..15] reserved
     */
    fun parse(payload: ByteArray, previous: MeterTelemetry): MeterTelemetry {
        if (payload.isEmpty()) return previous

        val asAscii = payload.toString(Charsets.UTF_8).trim()
        if (asAscii.contains("V=") || asAscii.contains("KWH=") || asAscii.contains("R=")) {
            return parseKeyValueAscii(asAscii, previous)
        }

        if (payload.size >= 13) {
            val buffer = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN)
            val voltage = (buffer.short.toInt() and 0xFFFF) / 10.0
            val current = (buffer.short.toInt() and 0xFFFF) / 100.0
            val power = (buffer.int.toLong() and 0xFFFFFFFFL) / 10.0
            val totalKwh = (buffer.int.toLong() and 0xFFFFFFFFL) / 100.0
            val relayOn = buffer.get().toInt() != 0
            return previous.copy(
                voltageV = voltage,
                currentA = current,
                powerW = power,
                totalKwh = totalKwh,
                isRelayOn = relayOn,
                lastUpdatedMs = System.currentTimeMillis()
            )
        }

        if (payload.size == 1) {
            return previous.copy(
                isRelayOn = payload[0].toInt() != 0,
                lastUpdatedMs = System.currentTimeMillis()
            )
        }

        return previous
    }

    private fun parseKeyValueAscii(frame: String, previous: MeterTelemetry): MeterTelemetry {
        var voltage = previous.voltageV
        var current = previous.currentA
        var power = previous.powerW
        var freq = previous.frequencyHz
        var totalKwh = previous.totalKwh
        var t1 = previous.t1Kwh
        var t2 = previous.t2Kwh
        var t3 = previous.t3Kwh
        var relay = previous.isRelayOn

        frame.split(",", ";", "\n").forEach { part ->
            val kv = part.split("=")
            if (kv.size == 2) {
                val key = kv[0].trim().uppercase()
                val value = kv[1].trim()
                when (key) {
                    "V", "VOLT" -> value.toDoubleOrNull()?.let { voltage = it }
                    "A", "AMP", "I" -> value.toDoubleOrNull()?.let { current = it }
                    "W", "PWR", "P" -> value.toDoubleOrNull()?.let { power = it }
                    "HZ", "FREQ" -> value.toDoubleOrNull()?.let { freq = it }
                    "KWH", "E" -> value.toDoubleOrNull()?.let { totalKwh = it }
                    "T1" -> value.toDoubleOrNull()?.let { t1 = it }
                    "T2" -> value.toDoubleOrNull()?.let { t2 = it }
                    "T3" -> value.toDoubleOrNull()?.let { t3 = it }
                    "R", "RELAY" -> relay = value == "1" || value.equals("ON", ignoreCase = true) || value.equals("TRUE", ignoreCase = true)
                }
            }
        }

        return MeterTelemetry(
            voltageV = voltage,
            currentA = current,
            powerW = power,
            frequencyHz = freq,
            totalKwh = totalKwh,
            t1Kwh = t1,
            t2Kwh = t2,
            t3Kwh = t3,
            isRelayOn = relay,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }
}
