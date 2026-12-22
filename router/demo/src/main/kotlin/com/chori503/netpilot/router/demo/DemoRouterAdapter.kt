package com.chori503.netpilot.router.demo

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.DiscoverySource
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.model.RouterCredentials
import com.chori503.netpilot.domain.model.RouterInfo
import com.chori503.netpilot.domain.model.RouterModel
import com.chori503.netpilot.domain.model.RouterVendor
import com.chori503.netpilot.domain.model.WifiBand
import com.chori503.netpilot.domain.network.LocalNetworkInfo
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.domain.router.RouterCapabilities
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * In-memory router that behaves like a real one from NetPilot's point of view, so the full
 * access-control flow (preview → apply → verify → undo) can be exercised on an emulator.
 *
 * Simulated behaviour:
 * - Rule changes take [applyDelay] to be accepted, like a router committing to flash.
 * - Wireless devices with a Wi-Fi deny rule drop offline; wired devices are unaffected.
 * - This phone appears in the table with its real LAN IP, so the lockout guard can be tested.
 *
 * Device MACs use real IEEE OUIs so vendor identification works as with real hardware.
 */
class DemoRouterAdapter(
    private val localNetwork: LocalNetworkInfo,
    private val applyDelay: Duration = 600.milliseconds,
) : RouterAdapter {

    override val model = RouterModel(RouterVendor.OTHER, MODEL_NAME)

    private val mutex = Mutex()
    private val rules = mutableSetOf<AccessRule>()

    override suspend fun authenticate(credentials: RouterCredentials) = RouterResult.Success(Unit)

    override suspend fun logout() = RouterResult.Success(Unit)

    override suspend fun getCapabilities() = RouterResult.Success(CAPABILITIES)

    override suspend fun getRouterInfo(): RouterResult<RouterInfo> = RouterResult.Success(
        RouterInfo(model, firmwareVersion = "demo-1.0", hardwareVersion = null, serialNumber = null, uptimeSeconds = null),
    )

    override suspend fun getConnectedDevices(): RouterResult<List<ConnectedDevice>> {
        val subnet = localNetwork.current()?.deviceIp?.value?.substringBeforeLast('.') ?: DEFAULT_SUBNET
        val currentRules = mutex.withLock { rules.toSet() }
        val devices = buildList {
            ownEntry(subnet)?.let(::add)
            SAMPLE_DEVICES.forEach { add(it.toConnected(subnet)) }
        }.map { device -> device.applyWifiDeny(currentRules) }
        return RouterResult.Success(devices)
    }

    override suspend fun getAccessRules(): RouterResult<List<AccessRule>> =
        RouterResult.Success(mutex.withLock { rules.toList() })

    override suspend fun addAccessRule(rule: AccessRule): RouterResult<Unit> = mutate { rules += rule }

    override suspend fun removeAccessRule(rule: AccessRule): RouterResult<Unit> = mutate { rules -= rule }

    private suspend fun mutate(change: () -> Unit): RouterResult<Unit> {
        delay(applyDelay)
        mutex.withLock { change() }
        return RouterResult.Success(Unit)
    }

    private fun ownEntry(subnet: String): ConnectedDevice? {
        val ownIp = localNetwork.current()?.deviceIp ?: return null
        if (ownIp.value.substringBeforeLast('.') != subnet) return null
        return ConnectedDevice(
            mac = OWN_MAC,
            ipAddress = ownIp,
            hostname = OWN_HOSTNAME,
            medium = ConnectionMedium.Wireless(WifiBand.GHZ_5, signalDbm = -48),
            isOnline = true,
            sources = setOf(DiscoverySource.ROUTER),
        )
    }

    private fun ConnectedDevice.applyWifiDeny(currentRules: Set<AccessRule>): ConnectedDevice {
        val denied = AccessRule(mac, AccessRuleType.WIFI_DENY) in currentRules
        return if (denied && medium is ConnectionMedium.Wireless) copy(isOnline = false) else this
    }

    private data class SampleDevice(
        val mac: String,
        val hostSuffix: Int,
        val hostname: String?,
        val medium: ConnectionMedium,
        val online: Boolean = true,
    ) {
        fun toConnected(subnet: String) = ConnectedDevice(
            mac = requireNotNull(MacAddress.parse(mac)),
            ipAddress = Ipv4Address.parse("$subnet.$hostSuffix"),
            hostname = hostname,
            medium = medium,
            isOnline = online,
            sources = setOf(DiscoverySource.ROUTER),
        )
    }

    companion object {
        const val MODEL_NAME = "Router de demostración"
        private const val DEFAULT_SUBNET = "192.168.100"
        private const val OWN_HOSTNAME = "android-7f3a91c2d4e5b6a8"
        private val OWN_MAC = requireNotNull(MacAddress.parse("3A:F1:6C:20:9B:01"))

        private val CAPABILITIES = RouterCapabilities(
            setOf(
                RouterCapability.READ_ROUTER_INFO,
                RouterCapability.LIST_CONNECTED_DEVICES,
                RouterCapability.READ_ACCESS_RULES,
                RouterCapability.BLOCK_INTERNET,
                RouterCapability.DENY_WIFI,
            ),
        )

        private fun wifi(band: WifiBand, dbm: Int) = ConnectionMedium.Wireless(band, dbm)

        private val SAMPLE_DEVICES = listOf(
            SampleDevice("00:00:F0:7A:41:C3", 21, "Galaxy-S23-Ultra", wifi(WifiBand.GHZ_5, -52)),
            SampleDevice("DA:A1:19:5E:22:90", 22, "iPhone-de-Ana", wifi(WifiBand.GHZ_5, -61)),
            SampleDevice("6A:3C:88:11:F4:07", 23, null, wifi(WifiBand.GHZ_2_4, -70)),
            SampleDevice("00:1A:11:B2:7D:45", 24, "Pixel-8-Pro", wifi(WifiBand.GHZ_5, -58)),
            SampleDevice("00:09:BF:4A:21:7C", 30, null, wifi(WifiBand.GHZ_5, -55)),
            SampleDevice("00:04:1F:93:0C:5A", 31, "PS5-Sala", ConnectionMedium.Wired),
            SampleDevice("00:12:F0:6E:8A:12", 40, "DESKTOP-7H2K9QL", ConnectionMedium.Wired),
            SampleDevice("00:03:93:2B:C4:E8", 41, "MacBook-Air", wifi(WifiBand.GHZ_5, -63), online = false),
            SampleDevice("00:1C:62:D1:05:3F", 50, "LGwebOSTV", ConnectionMedium.Wired),
            SampleDevice("00:0D:4B:8C:61:27", 51, "Roku-Ultra", wifi(WifiBand.GHZ_5, -60)),
            SampleDevice("00:71:47:3E:9A:B0", 60, "Echo-Dot", wifi(WifiBand.GHZ_2_4, -66)),
            SampleDevice("00:4B:12:A1:B2:C3", 61, "esp-a1b2c3", wifi(WifiBand.GHZ_2_4, -72)),
            SampleDevice("00:BC:99:47:2D:E6", 70, null, ConnectionMedium.Wired),
        )
    }
}
