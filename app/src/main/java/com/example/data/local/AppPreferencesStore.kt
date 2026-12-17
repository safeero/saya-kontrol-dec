package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.TariffRates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sayac_kontrol_prefs")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.AR,
    val selectedMeterMac: String? = null,
    val tariffRates: TariffRates = TariffRates(),
    val testBenchEnabled: Boolean = false,
    val sessionPaused: Boolean = false,
    val sessionKwh: Double = 0.0
)

class AppPreferencesStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val SELECTED_METER_MAC = stringPreferencesKey("selected_meter_mac")
        val T1_RATE = doublePreferencesKey("t1_rate_try")
        val T2_RATE = doublePreferencesKey("t2_rate_try")
        val T3_RATE = doublePreferencesKey("t3_rate_try")
        val TEST_BENCH = booleanPreferencesKey("test_bench_enabled")
        val SESSION_PAUSED = booleanPreferencesKey("session_paused")
        val SESSION_KWH = doublePreferencesKey("session_kwh")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.AR.code
        val lang = if (langCode == AppLanguage.TR.code) AppLanguage.TR else AppLanguage.AR
        UserPreferences(
            language = lang,
            selectedMeterMac = prefs[Keys.SELECTED_METER_MAC],
            tariffRates = TariffRates(
                t1TryPerKwh = prefs[Keys.T1_RATE] ?: 2.07,
                t2TryPerKwh = prefs[Keys.T2_RATE] ?: 3.10,
                t3TryPerKwh = prefs[Keys.T3_RATE] ?: 1.28
            ),
            testBenchEnabled = prefs[Keys.TEST_BENCH] ?: false,
            sessionPaused = prefs[Keys.SESSION_PAUSED] ?: false,
            sessionKwh = prefs[Keys.SESSION_KWH] ?: 0.0
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSelectedMeterMac(mac: String?) {
        context.dataStore.edit {
            if (mac == null) it.remove(Keys.SELECTED_METER_MAC) else it[Keys.SELECTED_METER_MAC] = mac
        }
    }

    suspend fun setTariffRates(rates: TariffRates) {
        context.dataStore.edit {
            it[Keys.T1_RATE] = rates.t1TryPerKwh
            it[Keys.T2_RATE] = rates.t2TryPerKwh
            it[Keys.T3_RATE] = rates.t3TryPerKwh
        }
    }

    suspend fun setTestBenchEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TEST_BENCH] = enabled }
    }

    suspend fun setSessionPaused(paused: Boolean) {
        context.dataStore.edit { it[Keys.SESSION_PAUSED] = paused }
    }

    suspend fun setSessionKwh(kwh: Double) {
        context.dataStore.edit { it[Keys.SESSION_KWH] = kwh }
    }
}
