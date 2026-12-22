package com.chori503.netpilot.core.data.repository

import android.util.Log
import com.chori503.netpilot.core.data.db.ActivityLogDao
import com.chori503.netpilot.core.data.db.DeviceNicknameDao
import com.chori503.netpilot.core.data.db.DeviceNicknameEntity
import com.chori503.netpilot.core.data.db.ManagedRuleDao
import com.chori503.netpilot.core.data.db.ProtectedDeviceDao
import com.chori503.netpilot.core.data.mapper.toDomain
import com.chori503.netpilot.core.data.mapper.toEntity
import com.chori503.netpilot.domain.access.ManagedRuleRepository
import com.chori503.netpilot.domain.access.ProtectedDevice
import com.chori503.netpilot.domain.access.ProtectedDeviceRepository
import com.chori503.netpilot.domain.activity.ActivityEntry
import com.chori503.netpilot.domain.activity.ActivityLogRepository
import com.chori503.netpilot.domain.devices.DeviceNickname
import com.chori503.netpilot.domain.devices.DeviceNicknameRepository
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.RouterId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

class RoomProtectedDeviceRepository @Inject constructor(
    private val dao: ProtectedDeviceDao,
) : ProtectedDeviceRepository {

    override fun observeAll(): Flow<List<ProtectedDevice>> =
        dao.observeAll().map { rows -> rows.mapNotNull { it.toDomain() } }

    override suspend fun protectedMacs(): Set<MacAddress> =
        dao.allMacs().mapNotNull(MacAddress::parse).toSet()

    override suspend fun save(device: ProtectedDevice) = dao.upsert(device.toEntity())

    override suspend fun remove(mac: MacAddress) = dao.delete(mac.value)
}

class RoomDeviceNicknameRepository @Inject constructor(
    private val dao: DeviceNicknameDao,
) : DeviceNicknameRepository {

    override fun observeAll(): Flow<List<DeviceNickname>> =
        dao.observeAll().map { rows -> rows.mapNotNull { it.toDomain() } }

    override suspend fun nicknames(): Map<MacAddress, String> =
        dao.all().mapNotNull { row -> MacAddress.parse(row.mac)?.let { it to row.nickname } }.toMap()

    override suspend fun setNickname(mac: MacAddress, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) dao.delete(mac.value) else dao.upsert(DeviceNicknameEntity(mac.value, trimmed))
    }

    override suspend fun clear(mac: MacAddress) = dao.delete(mac.value)

    private fun DeviceNicknameEntity.toDomain(): DeviceNickname? =
        MacAddress.parse(mac)?.let { DeviceNickname(it, nickname) }
}

class RoomManagedRuleRepository @Inject constructor(
    private val dao: ManagedRuleDao,
    private val clock: Clock,
) : ManagedRuleRepository {

    override suspend fun rulesFor(router: RouterId): Set<AccessRule> =
        dao.rulesFor(router.value).mapNotNull { it.toDomain() }.toSet()

    override suspend fun markApplied(router: RouterId, rule: AccessRule) =
        dao.insert(rule.toEntity(router, Instant.now(clock)))

    override suspend fun markRemoved(router: RouterId, rule: AccessRule) =
        dao.delete(router.value, rule.mac.value, rule.type.name)
}

class RoomActivityLogRepository @Inject constructor(
    private val dao: ActivityLogDao,
) : ActivityLogRepository {

    /** Never throws (see contract): the router change already happened when this runs. */
    override suspend fun record(entry: ActivityEntry) {
        try {
            dao.insert(entry.toEntity())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            // Only the exception type is logged: entries contain MAC addresses.
            Log.w(TAG, "Could not persist activity entry: ${error.javaClass.simpleName}")
        }
    }

    override fun observeRecent(limit: Int): Flow<List<ActivityEntry>> =
        dao.observeRecent(limit).map { rows -> rows.mapNotNull { it.toDomain() } }

    private companion object {
        const val TAG = "ActivityLog"
    }
}
