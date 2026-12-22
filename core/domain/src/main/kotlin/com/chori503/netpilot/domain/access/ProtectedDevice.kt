package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.model.MacAddress
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** A device the user marked as "never block", across every router. */
data class ProtectedDevice(
    val mac: MacAddress,
    val label: String,
    val addedAt: Instant,
)

fun interface ProtectedDeviceSource {
    suspend fun protectedMacs(): Set<MacAddress>
}

interface ProtectedDeviceRepository : ProtectedDeviceSource {
    fun observeAll(): Flow<List<ProtectedDevice>>

    /** Inserts or relabels the device. */
    suspend fun save(device: ProtectedDevice)

    suspend fun remove(mac: MacAddress)
}
