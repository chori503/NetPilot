package com.chori503.netpilot.domain.model

sealed interface ConnectionMedium {
    data object Wired : ConnectionMedium
    data class Wireless(val band: WifiBand?, val signalDbm: Int?) : ConnectionMedium
    data object Unknown : ConnectionMedium
}

enum class WifiBand { GHZ_2_4, GHZ_5, GHZ_6 }

/** Where a device observation came from; results from several sources are merged. */
enum class DiscoverySource { ROUTER, ARP, ICMP, TCP_PROBE, MDNS }

data class ConnectedDevice(
    val mac: MacAddress,
    val ipAddress: Ipv4Address?,
    val hostname: String?,
    val medium: ConnectionMedium,
    val isOnline: Boolean,
    val sources: Set<DiscoverySource>,
)
