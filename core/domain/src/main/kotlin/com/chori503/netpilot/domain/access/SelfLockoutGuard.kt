package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.network.LocalNetworkInfo
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult

/**
 * Prevents restrictive actions that would cut off the device running NetPilot, the LAN gateway,
 * or a device the user protected.
 *
 * Android does not expose its own MAC (it reports `02:00:00:00:00:00`), so this phone's MAC is
 * resolved by matching its LAN IP against the router's device table. The check fails closed:
 * if this phone cannot be identified, the action is refused rather than risked.
 */
class SelfLockoutGuard(
    private val localNetwork: LocalNetworkInfo,
    private val protectedDevices: ProtectedDeviceSource,
) {

    /** @param devices the router's current device table. */
    suspend fun check(action: AccessAction, target: MacAddress, devices: List<ConnectedDevice>): RouterResult<Unit> {
        if (!action.isRestrictive) return RouterResult.Success(Unit)
        if (target in protectedDevices.protectedMacs()) {
            return RouterResult.Failure(RouterError.ProtectedDevice(target))
        }
        val lan = localNetwork.current()?.takeIf { it.deviceIp.isPrivate }
            ?: return RouterResult.Failure(RouterError.SelfIdentityUnknown)

        if (lan.gateway != null && devices.any { it.mac == target && it.ipAddress == lan.gateway }) {
            return RouterResult.Failure(RouterError.TargetIsGateway(target))
        }
        // Stale offline entries holding this phone's IP count as "self" too: protecting one
        // extra device is cheaper than locking the user out.
        val ownMacs = devices.filter { it.ipAddress == lan.deviceIp }.map { it.mac }.toSet()
        return when {
            ownMacs.isEmpty() -> RouterResult.Failure(RouterError.SelfIdentityUnknown)
            target in ownMacs -> RouterResult.Failure(RouterError.WouldLockOutSelf(target))
            else -> RouterResult.Success(Unit)
        }
    }
}
