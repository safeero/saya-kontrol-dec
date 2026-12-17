package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import com.example.model.BleDefaults
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "meters")
data class MeterEntity(
    @PrimaryKey val macAddress: String,
    val alias: String,
    val serviceUuid: String = BleDefaults.DEFAULT_SERVICE_UUID,
    val relayCharUuid: String = BleDefaults.DEFAULT_RELAY_CHAR_UUID,
    val telemetryCharUuid: String = BleDefaults.DEFAULT_TELEMETRY_CHAR_UUID,
    val relayOnHex: String = BleDefaults.DEFAULT_ON_HEX,
    val relayOffHex: String = BleDefaults.DEFAULT_OFF_HEX,
    val lastRelayOn: Boolean = true,
    val lastTotalKwh: Double = 0.0,
    val lastConnectedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "switch_events")
data class SwitchEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val meterAddress: String,
    val meterAlias: String,
    val action: String, // POWER_ON, POWER_OFF, SESSION_PAUSE, SESSION_RESUME, SESSION_RESET
    val source: String, // BLE_GATT, TEST_BENCH
    val timestampMs: Long = System.currentTimeMillis()
)

@Dao
interface MeterDao {
    @Query("SELECT * FROM meters ORDER BY lastConnectedAtMs DESC")
    fun observeAllMeters(): Flow<List<MeterEntity>>

    @Query("SELECT * FROM meters WHERE macAddress = :mac LIMIT 1")
    suspend fun getMeterByMac(mac: String): MeterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeter(meter: MeterEntity)

    @Query("DELETE FROM meters WHERE macAddress = :mac")
    suspend fun deleteMeter(mac: String)

    @Query("SELECT * FROM switch_events ORDER BY timestampMs DESC LIMIT 100")
    fun observeRecentEvents(): Flow<List<SwitchEventEntity>>

    @Insert
    suspend fun insertEvent(event: SwitchEventEntity)

    @Query("DELETE FROM switch_events")
    suspend fun clearEvents()
}

@Database(
    entities = [MeterEntity::class, SwitchEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun meterDao(): MeterDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sayac_kontrol_db"
                ).build().also { instance = it }
            }
        }
    }
}
