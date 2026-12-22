package com.chori503.netpilot.domain.devices

import com.chori503.netpilot.domain.access.FakeRouterAdapter
import com.chori503.netpilot.domain.access.TestDevices
import com.chori503.netpilot.domain.access.TestDevices.device
import com.chori503.netpilot.domain.access.TestDevices.otherMac
import com.chori503.netpilot.domain.access.TestDevices.phoneMac
import com.chori503.netpilot.domain.identification.DeviceIdentifier
import com.chori503.netpilot.domain.identification.DeviceType
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.ActiveRouter
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GetNetworkDevicesUseCaseTest {

    private val offlineMac = MacAddress.parse("00:09:BF:00:00:05")!!
    private val table = listOf(
        device(offlineMac, "192.168.100.5", online = false),
        device(otherMac, "192.168.100.30"),
        device(phoneMac, TestDevices.phoneIp.value),
    )

    private fun useCase(
        router: ActiveRouter?,
        protected: Set<MacAddress> = emptySet(),
        nicknames: Map<MacAddress, String> = emptyMap(),
    ) = GetNetworkDevicesUseCase(
        routerProvider = { router },
        identifier = DeviceIdentifier { mac -> if (mac.oui == "00:09:BF") "Nintendo" else null },
        localNetwork = { TestDevices.lan },
        protectedDevices = { protected },
        nicknames = { nicknames },
    )

    @Test
    fun `combines identity, rules, self and protection, ordered for display`() = runTest {
        val rule = AccessRule(otherMac, AccessRuleType.INTERNET_BLOCK)
        val adapter = FakeRouterAdapter(devices = table, initialRules = setOf(rule))

        val snapshot = (useCase(ActiveRouter(TestDevices.routerId, adapter, isSimulated = true), setOf(otherMac))()
            as RouterResult.Success).value

        assertEquals(listOf(phoneMac, otherMac, offlineMac), snapshot.devices.map { it.connection.mac })
        assertTrue(snapshot.devices[0].isThisPhone)
        assertEquals(setOf(AccessRuleType.INTERNET_BLOCK), snapshot.devices[1].activeRules)
        assertTrue(snapshot.devices[1].isProtected)
        assertEquals(DeviceType.GAME_CONSOLE, snapshot.devices[2].identity.type)
        assertTrue(snapshot.isSimulated)
    }

    @Test
    fun `rules are empty when the router cannot report them`() = runTest {
        val adapter = FakeRouterAdapter(devices = table, capabilities = setOf(RouterCapability.LIST_CONNECTED_DEVICES))

        val snapshot = (useCase(TestDevices.active(adapter))() as RouterResult.Success).value

        assertTrue(snapshot.devices.all { it.activeRules.isEmpty() })
        assertFalse(snapshot.isSimulated)
    }

    @Test
    fun `fails when the router cannot list devices`() = runTest {
        val adapter = FakeRouterAdapter(capabilities = setOf(RouterCapability.READ_ACCESS_RULES))

        assertEquals(
            RouterResult.Failure(RouterError.Unsupported(setOf(RouterCapability.LIST_CONNECTED_DEVICES))),
            useCase(TestDevices.active(adapter))(),
        )
    }

    @Test
    fun `a blocked device missing from the connected table still appears, offline`() = runTest {
        // Rule for a MAC that is NOT in the connected table (blocked earlier, now disconnected).
        val goneMac = MacAddress.parse("A4:5E:60:11:22:33")!!
        val rule = AccessRule(goneMac, AccessRuleType.WIFI_DENY)
        val adapter = FakeRouterAdapter(devices = table, initialRules = setOf(rule))

        val snapshot = (useCase(TestDevices.active(adapter))() as RouterResult.Success).value

        val phantom = snapshot.devices.first { it.connection.mac == goneMac }
        assertFalse(phantom.connection.isOnline)
        assertEquals(setOf(AccessRuleType.WIFI_DENY), phantom.activeRules)
        assertEquals(null, phantom.connection.ipAddress)
    }

    @Test
    fun `nicknames are applied to connected and offline-blocked devices`() = runTest {
        val goneMac = MacAddress.parse("A4:5E:60:11:22:33")!!
        val adapter = FakeRouterAdapter(
            devices = table,
            initialRules = setOf(AccessRule(goneMac, AccessRuleType.WIFI_DENY)),
        )
        val names = mapOf(otherMac to "PC de Ana", goneMac to "Tablet vieja")

        val snapshot = (useCase(TestDevices.active(adapter), nicknames = names)() as RouterResult.Success).value

        assertEquals("PC de Ana", snapshot.devices.first { it.connection.mac == otherMac }.nickname)
        assertEquals("Tablet vieja", snapshot.devices.first { it.connection.mac == goneMac }.nickname)
        assertEquals(null, snapshot.devices.first { it.connection.mac == phoneMac }.nickname)
    }

    @Test
    fun `fails without session`() = runTest {
        assertEquals(RouterResult.Failure(RouterError.NotAuthenticated), useCase(null)())
    }
}
