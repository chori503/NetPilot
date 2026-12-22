package com.chori503.netpilot.domain.monitor

import com.chori503.netpilot.domain.devices.NetworkDevice
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.WifiBand

enum class SignalQuality { STRONG, MEDIUM, WEAK, UNKNOWN }

/** Aggregated view of the network, derived from the router's device list. */
data class NetworkStats(
    val total: Int,
    val online: Int,
    val wired: Int,
    val wireless: Int,
    val blocked: Int,
    val randomizedMac: Int,
    val byBand: Map<WifiBand, Int>,
    val bySignal: Map<SignalQuality, Int>,
) {
    val offline: Int get() = total - online
}

/** Pure aggregation so it is unit-testable without a router. */
object NetworkStatsCalculator {

    fun of(devices: List<NetworkDevice>): NetworkStats {
        val wireless = devices.filter { it.connection.medium is ConnectionMedium.Wireless }
        return NetworkStats(
            total = devices.size,
            online = devices.count { it.connection.isOnline },
            wired = devices.count { it.connection.medium == ConnectionMedium.Wired },
            wireless = wireless.size,
            blocked = devices.count { it.activeRules.isNotEmpty() },
            randomizedMac = devices.count { it.identity.hasRandomizedMac },
            byBand = wireless
                .mapNotNull { (it.connection.medium as? ConnectionMedium.Wireless)?.band }
                .groupingBy { it }
                .eachCount(),
            bySignal = wireless
                .filter { it.connection.isOnline }
                .groupingBy { signalOf((it.connection.medium as ConnectionMedium.Wireless).signalDbm) }
                .eachCount(),
        )
    }

    /** Typical Wi-Fi RSSI buckets: >= -60 strong, -60..-75 usable, < -75 weak. */
    fun signalOf(dbm: Int?): SignalQuality = when {
        dbm == null -> SignalQuality.UNKNOWN
        dbm >= -60 -> SignalQuality.STRONG
        dbm >= -75 -> SignalQuality.MEDIUM
        else -> SignalQuality.WEAK
    }
}
