package com.chori503.netpilot.router.demo

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.network.LanSnapshot
import com.chori503.netpilot.domain.router.RouterResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoRouterAdapterTest {

    private val lan = LanSnapshot(Ipv4Address.parse("10.0.2.16")!!, 24, Ipv4Address.parse("10.0.2.2"))
    private val router = DemoRouterAdapter(localNetwork = { lan })

    private suspend fun devices() = (router.getConnectedDevices() as RouterResult.Success).value

    @Test
    fun `devices live on the phone's subnet and include this phone`() = runTest {
        val devices = devices()

        assertTrue(devices.all { it.ipAddress!!.value.startsWith("10.0.2.") })
        assertEquals(1, devices.count { it.ipAddress == lan.deviceIp })
    }

    @Test
    fun `wifi deny takes wireless devices offline but not wired ones`() = runTest {
        val wireless = devices().first { it.medium is ConnectionMedium.Wireless && it.isOnline && it.ipAddress != lan.deviceIp }
        val wired = devices().first { it.medium == ConnectionMedium.Wired }

        router.addAccessRule(AccessRule(wireless.mac, AccessRuleType.WIFI_DENY))
        router.addAccessRule(AccessRule(wired.mac, AccessRuleType.WIFI_DENY))

        val after = devices()
        assertFalse(after.first { it.mac == wireless.mac }.isOnline)
        assertTrue(after.first { it.mac == wired.mac }.isOnline)
    }

    @Test
    fun `rules are applied and removed`() = runTest {
        val rule = AccessRule(devices().last().mac, AccessRuleType.INTERNET_BLOCK)

        router.addAccessRule(rule)
        assertEquals(listOf(rule), (router.getAccessRules() as RouterResult.Success).value)

        router.removeAccessRule(rule)
        assertTrue((router.getAccessRules() as RouterResult.Success).value.isEmpty())
    }

    @Test
    fun `without a LAN the phone is not listed`() = runTest {
        val offline = DemoRouterAdapter(localNetwork = { null })

        val devices = (offline.getConnectedDevices() as RouterResult.Success).value

        assertTrue(devices.none { it.hostname?.startsWith("android-") == true })
    }
}
