package com.example.data

import com.example.data.local.AppPreferencesStore
import com.example.data.local.MeterDao
import com.example.data.local.MeterEntity
import com.example.data.local.SwitchEventEntity
import com.example.data.local.UserPreferences
import com.example.model.AppLanguage
import com.example.model.TariffRates
import kotlinx.coroutines.flow.Flow

class MeterRepository(
    private val meterDao: MeterDao,
    private val prefsStore: AppPreferencesStore
) {
    val savedMeters: Flow<List<MeterEntity>> = meterDao.observeAllMeters()
    val recentEvents: Flow<List<SwitchEventEntity>> = meterDao.observeRecentEvents()
    val userPreferences: Flow<UserPreferences> = prefsStore.preferences

    suspend fun getMeter(mac: String): MeterEntity? = meterDao.getMeterByMac(mac)

    suspend fun saveMeter(meter: MeterEntity) {
        meterDao.upsertMeter(meter)
    }

    suspend fun deleteMeter(mac: String) {
        meterDao.deleteMeter(mac)
    }

    suspend fun logEvent(
        meterAddress: String,
        meterAlias: String,
        action: String,
        source: String
    ) {
        meterDao.insertEvent(
            SwitchEventEntity(
                meterAddress = meterAddress,
                meterAlias = meterAlias,
                action = action,
                source = source
            )
        )
    }

    suspend fun clearHistory() {
        meterDao.clearEvents()
    }

    suspend fun setLanguage(language: AppLanguage) {
        prefsStore.setLanguage(language)
    }

    suspend fun setSelectedMeterMac(mac: String?) {
        prefsStore.setSelectedMeterMac(mac)
    }

    suspend fun setTariffRates(rates: TariffRates) {
        prefsStore.setTariffRates(rates)
    }

    suspend fun setTestBenchEnabled(enabled: Boolean) {
        prefsStore.setTestBenchEnabled(enabled)
    }

    suspend fun setSessionPaused(paused: Boolean) {
        prefsStore.setSessionPaused(paused)
    }

    suspend fun setSessionKwh(kwh: Double) {
        prefsStore.setSessionKwh(kwh)
    }
}
