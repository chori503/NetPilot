package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.activity.ActivityEntry
import com.chori503.netpilot.domain.activity.ActivityLogRepository
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.DiscoverySource
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.network.LanSnapshot
import com.chori503.netpilot.domain.router.ActiveRouter
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.domain.router.RouterId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal object TestDevices {
    val routerId = RouterId(1)
    val phoneIp = Ipv4Address.parse("192.168.100.20")!!
    val gatewayIp = Ipv4Address.parse("192.168.100.1")!!
    val lan = LanSnapshot(deviceIp = phoneIp, prefixLength = 24, gateway = gatewayIp)

    val phoneMac = MacAddress.parse("DA:A1:19:00:00:01")!!
    val otherMac = MacAddress.parse("A4:5E:60:0B:1C:2D")!!
    val gatewayMac = MacAddress.parse("00:E0:FC:12:34:56")!!

    fun device(
        mac: MacAddress,
        ip: String?,
        online: Boolean = true,
        medium: ConnectionMedium = ConnectionMedium.Wireless(band = null, signalDbm = null),
    ) = ConnectedDevice(
        mac = mac,
        ipAddress = ip?.let { Ipv4Address.parse(it)!! },
        hostname = null,
        medium = medium,
        isOnline = online,
        sources = setOf(DiscoverySource.ROUTER),
    )

    val devices = listOf(
        device(phoneMac, phoneIp.value),
        device(otherMac, "192.168.100.30"),
    )

    fun guard(lanSnapshot: LanSnapshot? = lan, protected: Set<MacAddress> = emptySet()) =
        SelfLockoutGuard(localNetwork = { lanSnapshot }, protectedDevices = { protected })

    fun active(adapter: RouterAdapter) = ActiveRouter(routerId, adapter)
}

internal class InMemoryManagedRules(initial: Map<RouterId, Set<AccessRule>> = emptyMap()) : ManagedRuleRepository {
    private val rules = initial.mapValues { it.value.toMutableSet() }.toMutableMap()

    override suspend fun rulesFor(router: RouterId): Set<AccessRule> = rules[router].orEmpty().toSet()

    override suspend fun markApplied(router: RouterId, rule: AccessRule) {
        rules.getOrPut(router) { mutableSetOf() } += rule
    }

    override suspend fun markRemoved(router: RouterId, rule: AccessRule) {
        rules[router]?.remove(rule)
    }
}

internal class RecordingActivityLog : ActivityLogRepository {
    private val entries = MutableStateFlow<List<ActivityEntry>>(emptyList())

    override suspend fun record(entry: ActivityEntry) {
        entries.value = entries.value + entry
    }

    override fun observeRecent(limit: Int): Flow<List<ActivityEntry>> =
        entries.map { it.reversed().take(limit) }

    fun single(): ActivityEntry = entries.value.single()
}
