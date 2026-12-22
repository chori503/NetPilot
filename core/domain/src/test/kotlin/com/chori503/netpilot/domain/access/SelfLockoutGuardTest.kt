package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.access.TestDevices.device
import com.chori503.netpilot.domain.access.TestDevices.devices
import com.chori503.netpilot.domain.access.TestDevices.gatewayIp
import com.chori503.netpilot.domain.access.TestDevices.gatewayMac
import com.chori503.netpilot.domain.access.TestDevices.guard
import com.chori503.netpilot.domain.access.TestDevices.lan
import com.chori503.netpilot.domain.access.TestDevices.otherMac
import com.chori503.netpilot.domain.access.TestDevices.phoneIp
import com.chori503.netpilot.domain.access.TestDevices.phoneMac
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SelfLockoutGuardTest {

    @Test
    fun `blocking another device is allowed`() = runTest {
        assertEquals(RouterResult.Success(Unit), guard().check(AccessAction.BLOCK_INTERNET, otherMac, devices))
    }

    @Test
    fun `blocking this phone is refused for every restrictive action`() = runTest {
        listOf(AccessAction.BLOCK_INTERNET, AccessAction.DENY_WIFI).forEach { action ->
            assertEquals(
                RouterResult.Failure(RouterError.WouldLockOutSelf(phoneMac)),
                guard().check(action, phoneMac, devices),
            )
        }
    }

    @Test
    fun `stale offline entries with this phone's IP are also treated as self`() = runTest {
        val staleMac = MacAddress.parse("DA:A1:19:00:00:99")!!
        val table = devices + device(staleMac, phoneIp.value, online = false)

        assertEquals(
            RouterResult.Failure(RouterError.WouldLockOutSelf(staleMac)),
            guard().check(AccessAction.DENY_WIFI, staleMac, table),
        )
    }

    @Test
    fun `blocking the gateway is refused`() = runTest {
        val table = devices + device(gatewayMac, gatewayIp.value)

        assertEquals(
            RouterResult.Failure(RouterError.TargetIsGateway(gatewayMac)),
            guard().check(AccessAction.BLOCK_INTERNET, gatewayMac, table),
        )
    }

    @Test
    fun `protected device is refused`() = runTest {
        assertEquals(
            RouterResult.Failure(RouterError.ProtectedDevice(otherMac)),
            guard(protected = setOf(otherMac)).check(AccessAction.BLOCK_INTERNET, otherMac, devices),
        )
    }

    @Test
    fun `fails closed when this phone is not on a LAN`() = runTest {
        assertEquals(
            RouterResult.Failure(RouterError.SelfIdentityUnknown),
            guard(lanSnapshot = null).check(AccessAction.BLOCK_INTERNET, otherMac, devices),
        )
    }

    @Test
    fun `fails closed when the reported address is not a private LAN address`() = runTest {
        val cgnat = lan.copy(deviceIp = Ipv4Address.parse("100.64.10.5")!!)

        assertEquals(
            RouterResult.Failure(RouterError.SelfIdentityUnknown),
            guard(lanSnapshot = cgnat).check(AccessAction.BLOCK_INTERNET, otherMac, devices),
        )
    }

    @Test
    fun `fails closed when the router does not list this phone`() = runTest {
        val table = listOf(device(otherMac, "192.168.100.30"))

        assertEquals(
            RouterResult.Failure(RouterError.SelfIdentityUnknown),
            guard().check(AccessAction.BLOCK_INTERNET, otherMac, table),
        )
    }

    @Test
    fun `removing a rule is always allowed, even for this phone`() = runTest {
        listOf(AccessAction.UNBLOCK_INTERNET, AccessAction.ALLOW_WIFI).forEach { action ->
            assertEquals(RouterResult.Success(Unit), guard(lanSnapshot = null).check(action, phoneMac, emptyList()))
        }
    }
}
