package com.chori503.netpilot.domain.network

import com.chori503.netpilot.domain.model.Ipv4Address

/** This phone's view of the LAN it shares with the router. */
data class LanSnapshot(
    val deviceIp: Ipv4Address,
    val prefixLength: Int,
    val gateway: Ipv4Address?,
) {
    init {
        require(prefixLength in VALID_PREFIX) { "Invalid IPv4 prefix length: $prefixLength" }
    }

    private companion object {
        val VALID_PREFIX = 0..32
    }
}

/** Returns the current Wi-Fi/Ethernet LAN snapshot, or null when the phone is not on a LAN. */
fun interface LocalNetworkInfo {
    fun current(): LanSnapshot?
}
