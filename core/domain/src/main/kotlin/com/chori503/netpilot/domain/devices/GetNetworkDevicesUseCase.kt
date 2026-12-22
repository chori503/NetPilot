package com.chori503.netpilot.domain.devices

import com.chori503.netpilot.domain.access.ProtectedDeviceSource
import com.chori503.netpilot.domain.identification.DeviceIdentifier
import com.chori503.netpilot.domain.identification.DeviceIdentity
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.DiscoverySource
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.network.LocalNetworkInfo
import com.chori503.netpilot.domain.router.ActiveRouterProvider
import com.chori503.netpilot.domain.router.RouterCapabilities
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import com.chori503.netpilot.domain.router.flatMap

data class NetworkDevice(
    val connection: ConnectedDevice,
    val identity: DeviceIdentity,
    val activeRules: Set<AccessRuleType>,
    val isThisPhone: Boolean,
    val isProtected: Boolean,
    /** User-assigned name; when set, the UI shows it instead of the detected title. */
    val nickname: String? = null,
)

data class NetworkSnapshot(
    val devices: List<NetworkDevice>,
    val capabilities: RouterCapabilities,
    val isSimulated: Boolean,
)

/** Builds the device list shown to the user: router table + identity + current rules. */
class GetNetworkDevicesUseCase(
    private val routerProvider: ActiveRouterProvider,
    private val identifier: DeviceIdentifier,
    private val localNetwork: LocalNetworkInfo,
    private val protectedDevices: ProtectedDeviceSource,
    private val nicknames: DeviceNicknameSource,
) {

    suspend operator fun invoke(): RouterResult<NetworkSnapshot> {
        val router = routerProvider.activeRouter()
            ?: return RouterResult.Failure(RouterError.NotAuthenticated)
        val adapter = router.adapter

        return adapter.getCapabilities().flatMap { capabilities ->
            if (RouterCapability.LIST_CONNECTED_DEVICES !in capabilities) {
                return@flatMap RouterResult.Failure(RouterError.Unsupported(setOf(RouterCapability.LIST_CONNECTED_DEVICES)))
            }
            adapter.getConnectedDevices().flatMap { connected ->
                val rules = if (RouterCapability.READ_ACCESS_RULES in capabilities) {
                    when (val result = adapter.getAccessRules()) {
                        is RouterResult.Success -> result.value
                        is RouterResult.Failure -> return@flatMap result
                    }
                } else {
                    emptyList()
                }
                val rulesByMac = rules.groupBy({ it.mac }, { it.type })
                val ownIp = localNetwork.current()?.deviceIp
                val protected = protectedDevices.protectedMacs()
                val nicknameOf = nicknames.nicknames()

                val connectedDevices = connected.map { device ->
                    NetworkDevice(
                        connection = device,
                        identity = identifier.identify(device.mac, device.hostname),
                        activeRules = rulesByMac[device.mac].orEmpty().toSet(),
                        isThisPhone = ownIp != null && device.ipAddress == ownIp,
                        isProtected = device.mac in protected,
                        nickname = nicknameOf[device.mac],
                    )
                }

                // A device blocked earlier may no longer be in the router's connected table, yet
                // its rule is still enforced. Surface those as offline entries so they remain
                // visible and can be unblocked; otherwise a block is stuck with no way to undo it.
                val connectedMacs = connected.mapTo(mutableSetOf()) { it.mac }
                val offlineBlocked = (rulesByMac.keys - connectedMacs).map { mac ->
                    NetworkDevice(
                        connection = offlineConnection(mac),
                        identity = identifier.identify(mac, hostname = null),
                        activeRules = rulesByMac[mac].orEmpty().toSet(),
                        isThisPhone = false,
                        isProtected = mac in protected,
                        nickname = nicknameOf[mac],
                    )
                }

                val devices = (connectedDevices + offlineBlocked).sortedWith(DEVICE_ORDER)
                RouterResult.Success(NetworkSnapshot(devices, capabilities, router.isSimulated))
            }
        }
    }

    /** A device known only from an access rule: on the network's books but not currently seen. */
    private fun offlineConnection(mac: MacAddress) = ConnectedDevice(
        mac = mac,
        ipAddress = null,
        hostname = null,
        medium = ConnectionMedium.Unknown,
        isOnline = false,
        sources = setOf(DiscoverySource.ROUTER),
    )

    private companion object {
        /** This phone first, then online devices, then by IP so the list is stable between refreshes. */
        val DEVICE_ORDER = compareByDescending<NetworkDevice> { it.isThisPhone }
            .thenByDescending { it.connection.isOnline }
            .thenBy { it.connection.ipAddress?.value?.split('.')?.lastOrNull()?.toIntOrNull() ?: Int.MAX_VALUE }
    }
}
