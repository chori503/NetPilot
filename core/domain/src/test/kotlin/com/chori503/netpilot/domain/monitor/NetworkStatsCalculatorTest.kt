package com.chori503.netpilot.domain.monitor

import com.chori503.netpilot.domain.devices.NetworkDevice
import com.chori503.netpilot.domain.identification.Confidence
import com.chori503.netpilot.domain.identification.DeviceIdentity
import com.chori503.netpilot.domain.identification.DeviceType
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.DiscoverySource
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.model.WifiBand
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkStatsCalculatorTest {

    private var seq = 0

    private fun device(
        medium: ConnectionMedium,
        online: Boolean = true,
        blocked: Boolean = false,
        randomized: Boolean = false,
    ): NetworkDevice {
        val mac = MacAddress.parse("A4:5E:60:00:00:%02X".format(seq++))!!
        return NetworkDevice(
            connection = ConnectedDevice(mac, Ipv4Address.parse("192.168.1.$seq"), null, medium, online, setOf(DiscoverySource.ROUTER)),
            identity = DeviceIdentity(null, null, null, DeviceType.UNKNOWN, Confidence.LOW, randomized),
            activeRules = if (blocked) setOf(AccessRuleType.WIFI_DENY) else emptySet(),
            isThisPhone = false,
            isProtected = false,
        )
    }

    @Test
    fun `aggregates counts, media, bands and signal buckets`() {
        val devices = listOf(
            device(ConnectionMedium.Wired),
            device(ConnectionMedium.Wireless(WifiBand.GHZ_2_4, -55)),
            device(ConnectionMedium.Wireless(WifiBand.GHZ_5, -70), blocked = true),
            device(ConnectionMedium.Wireless(WifiBand.GHZ_5, -80), online = false),
            device(ConnectionMedium.Wireless(WifiBand.GHZ_5, null), randomized = true),
        )

        val stats = NetworkStatsCalculator.of(devices)

        assertEquals(5, stats.total)
        assertEquals(4, stats.online)
        assertEquals(1, stats.offline)
        assertEquals(1, stats.wired)
        assertEquals(4, stats.wireless)
        assertEquals(1, stats.blocked)
        assertEquals(1, stats.randomizedMac)
        assertEquals(mapOf(WifiBand.GHZ_2_4 to 1, WifiBand.GHZ_5 to 3), stats.byBand)
        // Offline device is excluded from signal; the null-signal online one is UNKNOWN.
        assertEquals(1, stats.bySignal[SignalQuality.STRONG])
        assertEquals(1, stats.bySignal[SignalQuality.MEDIUM])
        assertEquals(1, stats.bySignal[SignalQuality.UNKNOWN])
    }

    @Test
    fun `signal buckets follow RSSI thresholds`() {
        assertEquals(SignalQuality.STRONG, NetworkStatsCalculator.signalOf(-45))
        assertEquals(SignalQuality.STRONG, NetworkStatsCalculator.signalOf(-60))
        assertEquals(SignalQuality.MEDIUM, NetworkStatsCalculator.signalOf(-61))
        assertEquals(SignalQuality.WEAK, NetworkStatsCalculator.signalOf(-80))
        assertEquals(SignalQuality.UNKNOWN, NetworkStatsCalculator.signalOf(null))
    }
}
