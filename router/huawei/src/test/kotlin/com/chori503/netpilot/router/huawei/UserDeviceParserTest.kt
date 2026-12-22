package com.chori503.netpilot.router.huawei

import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.WifiBand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserDeviceParserTest {

    // Same shape as the real GetLanUserDevInfo.asp payload (field order, \xHH escaping, trailing
    // null, duplicate MAC across bands). Values are synthetic.
    private val payload = """
        function USERDevice(Domain,IpAddr,MacAddr,Port,IpType,DevType,DevStatus,PortType,Time,HostName,IPv4Enabled,IPv6Enabled,DeviceType,UserDevAlias,UserSpecifiedDeviceType,LeaseTimeRemaining){}
        var UserDevInfo = new Array(
        new USERDevice("IGD.LANDevice.1.X_HW_UserDev.1","192\x2e168\x2e1\x2e14","60\x3a57\x3ac8\x3ab1\x3a3d\x3a42","SSID5","DHCP","","Online","WIFI","1\x3a13","Jorges\x2diPhone","1","1","0","","0","81995"),
        new USERDevice("IGD.LANDevice.1.X_HW_UserDev.4","192\x2e168\x2e1\x2e5","60\x3aff\x3a9e\x3ab0\x3a5c\x3a71","SSID1","DHCP","chromeos","Offline","WIFI","0\x3a33","","1","1","0","PC\x20Dani\x20ChromeOS","3","84127"),
        new USERDevice("IGD.LANDevice.1.X_HW_UserDev.14","192\x2e168\x2e1\x2e34","68\x3a28\x3a6c\x3ad3\x3a3c\x3ac5","LAN1","DHCP","PS5","Offline","LAN","59\x3a36","","1","1","0","","0","0"),
        new USERDevice("IGD.LANDevice.1.X_HW_UserDev.20","192\x2e168\x2e1\x2e14","60\x3a57\x3ac8\x3ab1\x3a3d\x3a42","SSID1","DHCP","","Offline","WIFI","1\x3a13","Jorges\x2diPhone","1","1","0","","0","0"),
        null)
    """.trimIndent()

    private val parsed = UserDeviceParser.parse(payload)

    @Test
    fun `decodes ip, mac, hostname and online status`() {
        val iphone = parsed.first { it.hostname == "Jorges-iPhone" }
        assertEquals("192.168.1.14", iphone.ip?.value)
        assertEquals("60:57:C8:B1:3D:42", iphone.mac.value)
        assertTrue(iphone.online)
    }

    @Test
    fun `uses the user alias when the hostname is blank`() {
        val device = UserDeviceParser.toConnectedDevice(parsed.first { it.ip?.value == "192.168.1.5" })
        assertEquals("PC Dani ChromeOS", device.hostname)
        assertFalse(device.isOnline)
    }

    @Test
    fun `maps ssid to wifi band and LAN port to wired`() {
        val wifi = UserDeviceParser.toConnectedDevice(parsed.first { it.hostname == "Jorges-iPhone" })
        assertEquals(ConnectionMedium.Wireless(WifiBand.GHZ_5, null), wifi.medium)

        val wired = UserDeviceParser.toConnectedDevice(parsed.first { it.ip?.value == "192.168.1.34" })
        assertEquals(ConnectionMedium.Wired, wired.medium)
    }

    @Test
    fun `collapses the same MAC on two bands into the online entry`() {
        val entries = parsed.filter { it.mac.value == "60:57:C8:B1:3D:42" }
        assertEquals(1, entries.size)
        assertTrue(entries.single().online)
    }

    @Test
    fun `ignores the trailing null entry`() {
        assertEquals(3, parsed.size)
        assertNull(parsed.firstOrNull { it.hostname == null && it.alias == null && it.ip == null })
    }
}
