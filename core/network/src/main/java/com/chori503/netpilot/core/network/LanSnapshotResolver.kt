package com.chori503.netpilot.core.network

import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.network.LanSnapshot
import java.net.Inet4Address
import java.net.InetAddress

/** An address assigned to the interface with its prefix length (from `LinkAddress`). */
internal data class InterfaceAddress(val address: InetAddress, val prefixLength: Int)

/**
 * Pure mapping from link properties to a [LanSnapshot], kept free of Android types so it can be
 * tested on the JVM.
 */
internal object LanSnapshotResolver {

    fun resolve(addresses: List<InterfaceAddress>, defaultGateways: List<InetAddress>): LanSnapshot? {
        val lanAddress = addresses
            .asSequence()
            .filter { it.address is Inet4Address && !it.address.isLoopbackAddress && !it.address.isLinkLocalAddress }
            .mapNotNull { entry -> entry.address.toIpv4()?.let { it to entry.prefixLength } }
            .firstOrNull { (ip, _) -> ip.isPrivate }
            ?: return null

        val gateway = defaultGateways
            .asSequence()
            .filterIsInstance<Inet4Address>()
            .filterNot { it.isAnyLocalAddress }
            .mapNotNull { it.toIpv4() }
            .firstOrNull()

        return LanSnapshot(deviceIp = lanAddress.first, prefixLength = lanAddress.second, gateway = gateway)
    }

    private fun InetAddress.toIpv4(): Ipv4Address? = hostAddress?.let(Ipv4Address::parse)
}
