package com.chori503.netpilot.router.huawei

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.model.RouterCredentials
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HuaweiHg8245AdapterTest {

    private val transport = FakeTransport()
    private val adapter = HuaweiHg8245Adapter(transport)
    private val mac = MacAddress.parse("60:57:C8:B1:3D:42")!!

    private fun credentials() = RouterCredentials("root", "adminHW".toCharArray())

    @Test
    fun `login sends base64 password and the de-BOMed token, and keeps the session`() = runTest {
        val result = adapter.authenticate(credentials())

        assertEquals(RouterResult.Success(Unit), result)
        val login = transport.requests.first { it.path == HuaweiProtocol.LOGIN_PATH }
        assertEquals("cm9vdA==".let { "root" }, login.formBody!!["UserName"])
        assertEquals(java.util.Base64.getEncoder().encodeToString("adminHW".toByteArray()), login.formBody!!["PassWord"])
        assertEquals("19d471fafef80aa19060aa050cd84517", login.formBody!!["x.X_HW_Token"])
        assertEquals(HuaweiProtocol.PRE_LOGIN_COOKIE, login.headers["Cookie"])
    }

    @Test
    fun `wrong credentials map to InvalidCredentials`() = runTest {
        transport.loginSucceeds = false

        assertEquals(RouterResult.Failure(RouterError.InvalidCredentials), adapter.authenticate(credentials()))
    }

    @Test
    fun `lockout page maps to LockedOut`() = runTest {
        transport.loginSucceeds = false
        transport.loginBody = "errloginlockNum reached"

        val result = adapter.authenticate(credentials())

        assertEquals(RouterResult.Failure(RouterError.LockedOut(retryAfterSeconds = 60)), result)
    }

    @Test
    fun `unreachable router maps to Unreachable`() = runTest {
        transport.reachable = false

        assertEquals(RouterResult.Failure(RouterError.Unreachable), adapter.authenticate(credentials()))
    }

    @Test
    fun `operations require an active session`() = runTest {
        assertEquals(RouterResult.Failure(RouterError.NotAuthenticated), adapter.getConnectedDevices())
    }

    @Test
    fun `capabilities exclude internet blocking on this ONT`() = runTest {
        val caps = (adapter.getCapabilities() as RouterResult.Success).value

        assertTrue(RouterCapability.DENY_WIFI in caps)
        assertTrue(RouterCapability.LIST_CONNECTED_DEVICES in caps)
        assertFalse(RouterCapability.BLOCK_INTERNET in caps)
    }

    @Test
    fun `parses the connected device list after login`() = runTest {
        transport.deviceBody = """
            new USERDevice("d1","192\x2e168\x2e1\x2e14","60\x3a57\x3ac8\x3ab1\x3a3d\x3a42","SSID5","DHCP","","Online","WIFI","1\x3a13","Jorges\x2diPhone","1","1","0","","0","1"),null
        """.trimIndent()
        adapter.authenticate(credentials())

        val devices = (adapter.getConnectedDevices() as RouterResult.Success).value

        assertEquals(1, devices.size)
        assertEquals("Jorges-iPhone", devices.single().hostname)
        assertEquals("192.168.1.14", devices.single().ipAddress?.value)
    }

    @Test
    fun `access rules are empty while the filter is disabled`() = runTest {
        transport.filterBody = """var enableFilter = '0'; new stMacFilter("dom1","SSID1","","60\x3a57\x3ac8\x3ab1\x3a3d\x3a42")"""
        adapter.authenticate(credentials())

        assertEquals(emptyList<AccessRule>(), (adapter.getAccessRules() as RouterResult.Success).value)
    }

    @Test
    fun `access rules are read while the filter is enabled (deduped across bands)`() = runTest {
        transport.filterBody = """
            var enableFilter = '1';
            new stMacFilter("InternetGatewayDevice.X_HW_Security.WLANMacFilter.1","SSID1","","60\x3a57\x3ac8\x3ab1\x3a3d\x3a42")
            new stMacFilter("InternetGatewayDevice.X_HW_Security.WLANMacFilter.2","SSID5","iPhone","60\x3a57\x3ac8\x3ab1\x3a3d\x3a42")
        """.trimIndent()
        adapter.authenticate(credentials())

        val rules = (adapter.getAccessRules() as RouterResult.Success).value

        // Two stMacFilter entries (2.4 + 5 GHz) collapse to one WIFI_DENY rule for the MAC.
        assertEquals(listOf(AccessRule(mac, AccessRuleType.WIFI_DENY), AccessRule(mac, AccessRuleType.WIFI_DENY)), rules)
    }

    @Test
    fun `blocking wifi enables the blacklist and adds the mac on every band`() = runTest {
        adapter.authenticate(credentials())

        val result = adapter.addAccessRule(AccessRule(mac, AccessRuleType.WIFI_DENY))

        assertEquals(RouterResult.Success(Unit), result)
        assertTrue(transport.requests.any { it.path == HuaweiProtocol.WLAN_FILTER_SECURITY })
        val adds = transport.requests.filter { it.path == HuaweiProtocol.WLAN_FILTER_ADD }
        // The dropdown's option value is hyphenated; sending "SSID5" is silently ignored.
        assertEquals(setOf("SSID-1", "SSID-5"), adds.map { it.formBody!!["x.SSIDName"] }.toSet())
        assertTrue(adds.all { it.formBody!!["x.SourceMACAddress"] == mac.value && it.formBody!!["x.Enable"] == "1" })
    }

    @Test
    fun `block then unblock leaves no rule for the mac`() = runTest {
        adapter.authenticate(credentials())
        val rule = AccessRule(mac, AccessRuleType.WIFI_DENY)

        adapter.addAccessRule(rule)
        // Two band entries now exist for the MAC.
        assertEquals(2, (adapter.getAccessRules() as RouterResult.Success).value.size)

        val result = adapter.removeAccessRule(rule)

        assertEquals(RouterResult.Success(Unit), result)
        assertTrue((adapter.getAccessRules() as RouterResult.Success).value.isEmpty())
        assertTrue(transport.requests.any { it.path == HuaweiProtocol.WLAN_FILTER_DEL })
    }

    @Test
    fun `internet blocking is rejected because the ONT cannot do it`() = runTest {
        adapter.authenticate(credentials())

        val result = adapter.addAccessRule(AccessRule(mac, AccessRuleType.INTERNET_BLOCK))

        assertEquals(RouterResult.Failure(RouterError.Unsupported(setOf(RouterCapability.BLOCK_INTERNET))), result)
    }

    @Test
    fun `logout clears the session`() = runTest {
        adapter.authenticate(credentials())
        adapter.logout()

        assertEquals(RouterResult.Failure(RouterError.NotAuthenticated), adapter.getConnectedDevices())
    }
}
