package com.chori503.netpilot.domain.devices

import com.chori503.netpilot.domain.model.MacAddress
import kotlinx.coroutines.flow.Flow

/** A name the user assigned to a device, keyed by MAC and shown instead of the detected title. */
data class DeviceNickname(val mac: MacAddress, val name: String)

/** Read access used when building the device list. */
fun interface DeviceNicknameSource {
    suspend fun nicknames(): Map<MacAddress, String>
}

interface DeviceNicknameRepository : DeviceNicknameSource {
    fun observeAll(): Flow<List<DeviceNickname>>

    /** A non-blank name (trimmed) is stored; a blank one clears any existing nickname. */
    suspend fun setNickname(mac: MacAddress, name: String)

    suspend fun clear(mac: MacAddress)
}
