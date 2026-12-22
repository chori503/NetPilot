package com.chori503.netpilot.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProtectedDeviceDao {
    @Query("SELECT * FROM protected_devices ORDER BY label COLLATE NOCASE")
    fun observeAll(): Flow<List<ProtectedDeviceEntity>>

    @Query("SELECT mac FROM protected_devices")
    suspend fun allMacs(): List<String>

    @Upsert
    suspend fun upsert(device: ProtectedDeviceEntity)

    @Query("DELETE FROM protected_devices WHERE mac = :mac")
    suspend fun delete(mac: String)
}

@Dao
interface DeviceNicknameDao {
    @Query("SELECT * FROM device_nicknames ORDER BY nickname COLLATE NOCASE")
    fun observeAll(): Flow<List<DeviceNicknameEntity>>

    @Query("SELECT * FROM device_nicknames")
    suspend fun all(): List<DeviceNicknameEntity>

    @Upsert
    suspend fun upsert(nickname: DeviceNicknameEntity)

    @Query("DELETE FROM device_nicknames WHERE mac = :mac")
    suspend fun delete(mac: String)
}

@Dao
interface ManagedRuleDao {
    @Query("SELECT * FROM managed_rules WHERE router_id = :routerId")
    suspend fun rulesFor(routerId: Long): List<ManagedRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: ManagedRuleEntity)

    @Query("DELETE FROM managed_rules WHERE router_id = :routerId AND mac = :mac AND rule_type = :ruleType")
    suspend fun delete(routerId: Long, mac: String, ruleType: String)
}

@Dao
interface ActivityLogDao {
    @Insert
    suspend fun insert(entry: ActivityLogEntity)

    @Query("SELECT * FROM activity_log ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ActivityLogEntity>>
}
