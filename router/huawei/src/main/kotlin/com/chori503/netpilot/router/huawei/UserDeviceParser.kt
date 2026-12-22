package com.chori503.netpilot.router.huawei

import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.DiscoverySource
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.model.WifiBand

/** One device as the router reports it, before mapping to the domain model. */
internal data class HuaweiDevice(
    val mac: MacAddress,
    val ip: Ipv4Address?,
    val hostname: String?,
    val alias: String?,
    val ssid: String?,
    val portType: String,
    val online: Boolean,
)

/**
 * Parses `GetLanUserDevInfo.asp`, whose body is a sequence of
 * `new USERDevice(a,b,c,...)` constructor calls with JS-escaped string arguments.
 *
 * Field order (from the page's `function USERDevice(...)` signature):
 * Domain, IpAddr, MacAddr, Port, IpType, DevType, DevStatus, PortType, Time, HostName,
 * IPv4Enabled, IPv6Enabled, DeviceType, UserDevAlias, UserSpecifiedDeviceType, LeaseTimeRemaining.
 */
internal object UserDeviceParser {

    private val ENTRY = Regex("""new\s+USERDevice\s*\(([^)]*)\)""")
    private val ARG = Regex(""""((?:[^"\\]|\\.)*)"""")

    private const val IP = 1
    private const val MAC = 2
    private const val PORT = 3
    private const val STATUS = 6
    private const val PORT_TYPE = 7
    private const val HOSTNAME = 9
    private const val ALIAS = 13
    private const val MIN_FIELDS = 14

    fun parse(body: String): List<HuaweiDevice> =
        ENTRY.findAll(body)
            .map { match -> ARG.findAll(match.groupValues[1]).map { JsEscape.decode(it.groupValues[1]) }.toList() }
            .filter { it.size >= MIN_FIELDS }
            .mapNotNull { fields ->
                val mac = MacAddress.parse(fields[MAC]) ?: return@mapNotNull null
                HuaweiDevice(
                    mac = mac,
                    ip = fields[IP].takeIf { it != "--" }?.let(Ipv4Address::parse),
                    hostname = fields[HOSTNAME].ifBlank { null },
                    alias = fields[ALIAS].ifBlank { null },
                    ssid = fields[PORT].ifBlank { null },
                    portType = fields[PORT_TYPE],
                    online = fields[STATUS].equals("Online", ignoreCase = true),
                )
            }
            // The router can list the same MAC on 2.4 and 5 GHz; keep the online entry.
            .groupBy { it.mac }
            .map { (_, group) -> group.firstOrNull { it.online } ?: group.first() }

    fun toConnectedDevice(device: HuaweiDevice): ConnectedDevice = ConnectedDevice(
        mac = device.mac,
        ipAddress = device.ip,
        hostname = device.hostname ?: device.alias,
        medium = mediumOf(device),
        isOnline = device.online,
        sources = setOf(DiscoverySource.ROUTER),
    )

    private fun mediumOf(device: HuaweiDevice): ConnectionMedium {
        val wireless = device.portType.contains("WIFI", ignoreCase = true) ||
            device.ssid?.startsWith("SSID", ignoreCase = true) == true
        return if (wireless) ConnectionMedium.Wireless(band = bandOf(device.ssid), signalDbm = null) else ConnectionMedium.Wired
    }

    /** HG8245W5 dual-band: SSID1-4 are 2.4 GHz, SSID5-8 are 5 GHz (confirmed on AMCLARO firmware). */
    private fun bandOf(ssid: String?): WifiBand? {
        val index = ssid?.removePrefix("SSID")?.toIntOrNull() ?: return null
        return if (index >= 5) WifiBand.GHZ_5 else WifiBand.GHZ_2_4
    }
}
