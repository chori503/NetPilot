package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.access.TestDevices.device
import com.chori503.netpilot.domain.access.TestDevices.devices
import com.chori503.netpilot.domain.access.TestDevices.otherMac
import com.chori503.netpilot.domain.access.TestDevices.phoneMac
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewAccessActionUseCaseTest {

    private fun preview(adapter: RouterAdapter?) = PreviewAccessActionUseCase(
        routerProvider = { adapter?.let(TestDevices::active) },
        lockoutGuard = TestDevices.guard(),
    )

    private suspend fun previewOf(adapter: RouterAdapter, action: AccessAction, target: MacAddress) =
        (preview(adapter)(action, target) as RouterResult.Success).value

    @Test
    fun `clean preview for a known device`() = runTest {
        val result = previewOf(FakeRouterAdapter(devices = devices), AccessAction.BLOCK_INTERNET, otherMac)

        assertEquals(devices[1], result.device)
        assertNull(result.blockedBy)
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun `randomized MAC is warned only for restrictive actions`() = runTest {
        val randomized = MacAddress.parse("DA:A1:19:00:00:42")!!
        val table = devices + device(randomized, "192.168.100.40")
        val router = FakeRouterAdapter(devices = table)

        assertTrue(AccessWarning.RANDOMIZED_MAC in previewOf(router, AccessAction.BLOCK_INTERNET, randomized).warnings)
        assertTrue(AccessWarning.RANDOMIZED_MAC !in previewOf(router, AccessAction.UNBLOCK_INTERNET, randomized).warnings)
    }

    @Test
    fun `device missing from router table is warned`() = runTest {
        val unknown = MacAddress.parse("A4:5E:60:FF:FF:FF")!!

        val result = previewOf(FakeRouterAdapter(devices = devices), AccessAction.BLOCK_INTERNET, unknown)

        assertTrue(AccessWarning.NOT_SEEN_BY_ROUTER in result.warnings)
        assertNull(result.device)
    }

    @Test
    fun `denying wifi to a wired device is warned`() = runTest {
        val wired = MacAddress.parse("A4:5E:60:00:00:10")!!
        val table = devices + device(wired, "192.168.100.10", medium = ConnectionMedium.Wired)

        val result = previewOf(FakeRouterAdapter(devices = table), AccessAction.DENY_WIFI, wired)

        assertTrue(AccessWarning.WIRED_DEVICE in result.warnings)
    }

    @Test
    fun `action already in effect is warned`() = runTest {
        val rule = AccessRule(otherMac, AccessRuleType.INTERNET_BLOCK)
        val router = FakeRouterAdapter(devices = devices, initialRules = setOf(rule))

        assertTrue(AccessWarning.ALREADY_IN_EFFECT in previewOf(router, AccessAction.BLOCK_INTERNET, otherMac).warnings)
        assertTrue(AccessWarning.ALREADY_IN_EFFECT in previewOf(FakeRouterAdapter(devices = devices), AccessAction.UNBLOCK_INTERNET, otherMac).warnings)
    }

    @Test
    fun `preview reports that blocking this phone would be refused`() = runTest {
        val result = previewOf(FakeRouterAdapter(devices = devices), AccessAction.DENY_WIFI, phoneMac)

        assertEquals(RouterError.WouldLockOutSelf(phoneMac), result.blockedBy)
    }

    @Test
    fun `preview fails when the router cannot support the action`() = runTest {
        val router = FakeRouterAdapter(
            devices = devices,
            capabilities = setOf(RouterCapability.LIST_CONNECTED_DEVICES, RouterCapability.READ_ACCESS_RULES),
        )

        val result = preview(router)(AccessAction.DENY_WIFI, otherMac)

        assertEquals(RouterResult.Failure(RouterError.Unsupported(setOf(RouterCapability.DENY_WIFI))), result)
    }

    @Test
    fun `preview without session fails`() = runTest {
        assertEquals(RouterResult.Failure(RouterError.NotAuthenticated), preview(null)(AccessAction.BLOCK_INTERNET, otherMac))
    }
}
