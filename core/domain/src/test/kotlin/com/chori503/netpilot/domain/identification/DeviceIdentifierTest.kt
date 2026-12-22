package com.chori503.netpilot.domain.identification

import com.chori503.netpilot.domain.model.MacAddress
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceIdentifierTest {

    // Real IEEE MA-L assignments, as found in the bundled registry.
    private val registry = mapOf(
        "00:09:BF" to "Nintendo",
        "00:03:93" to "Apple",
        "00:00:F0" to "Samsung Electronics",
        "00:04:1F" to "Sony Interactive Entertainment",
        "00:BC:99" to "Hangzhou Hikvision Digital Technology",
        "00:12:F0" to "Intel Corporate",
        "00:4B:12" to "Espressif",
    )
    private val identifier = DeviceIdentifier { mac -> registry[mac.oui] }

    private fun mac(oui: String) = MacAddress.parse("$oui:10:20:30")!!

    @Test
    fun `single-category vendor determines the type`() = runTest {
        val identity = identifier.identify(mac("00:09:BF"), hostname = null)

        assertEquals(DeviceType.GAME_CONSOLE, identity.type)
        assertEquals("Nintendo", identity.brand)
        assertEquals(Confidence.HIGH, identity.confidence)
        assertNull(identity.model)
    }

    @Test
    fun `hostname provides type and model for multi-category brands`() = runTest {
        val identity = identifier.identify(mac("00:00:F0"), hostname = "Galaxy-S23-Ultra")

        assertEquals(DeviceType.PHONE, identity.type)
        assertEquals("Samsung", identity.brand)
        assertEquals("Galaxy S23 Ultra", identity.model)
        assertEquals("Samsung Electronics", identity.vendor)
    }

    @Test
    fun `multi-category brand without hostname keeps brand but unknown type`() = runTest {
        val identity = identifier.identify(mac("00:03:93"), hostname = null)

        assertEquals("Apple", identity.brand)
        assertEquals(DeviceType.UNKNOWN, identity.type)
    }

    @Test
    fun `randomized MAC without hostname is a probable phone with no vendor`() = runTest {
        val identity = identifier.identify(MacAddress.parse("DA:A1:19:00:00:01")!!, hostname = null)

        assertEquals(DeviceType.PHONE, identity.type)
        assertEquals(Confidence.LOW, identity.confidence)
        assertTrue(identity.hasRandomizedMac)
        assertNull(identity.vendor)
    }

    @Test
    fun `randomized MAC with hostname is identified from the hostname`() = runTest {
        val identity = identifier.identify(MacAddress.parse("DA:A1:19:00:00:01")!!, hostname = "Jorges-iPhone")

        assertEquals(DeviceType.PHONE, identity.type)
        assertEquals("Apple", identity.brand)
        assertEquals("iPhone", identity.model)
        assertTrue(identity.hasRandomizedMac)
    }

    @Test
    fun `common hostnames map to the expected types`() = runTest {
        val expectations = mapOf(
            "iPad-de-Ana" to DeviceType.TABLET,
            "DESKTOP-7H2K9QL" to DeviceType.COMPUTER,
            "MacBook-Pro" to DeviceType.COMPUTER,
            "PS5-123" to DeviceType.GAME_CONSOLE,
            "XBOX" to DeviceType.GAME_CONSOLE,
            "Chromecast" to DeviceType.STREAMING_DEVICE,
            "LGwebOSTV" to DeviceType.TV,
            "Living-Room-TV" to DeviceType.TV,
            "Echo-Dot" to DeviceType.SMART_SPEAKER,
            "BRN3C2AF4E1D2" to DeviceType.PRINTER,
            "esp-a1b2c3" to DeviceType.SMART_HOME,
            "android-5f3c9a1b2d" to DeviceType.PHONE,
            "Galaxy-Watch5" to DeviceType.WEARABLE,
        )
        expectations.forEach { (hostname, type) ->
            assertEquals(hostname, type, identifier.identify(mac("00:12:F0"), hostname).type)
        }
    }

    @Test
    fun `playstation model is read from the hostname`() = runTest {
        val identity = identifier.identify(mac("00:04:1F"), hostname = "PS5-Sala")

        assertEquals("PS5", identity.model)
        assertEquals("Sony", identity.brand)
    }

    @Test
    fun `chip vendor suggests a computer without claiming a brand`() = runTest {
        val identity = identifier.identify(mac("00:12:F0"), hostname = null)

        assertEquals(DeviceType.COMPUTER, identity.type)
        assertEquals(Confidence.LOW, identity.confidence)
        assertNull(identity.brand)
        assertEquals("Intel Corporate", identity.vendor)
    }

    @Test
    fun `camera and smart home vendors are recognised`() = runTest {
        assertEquals(DeviceType.CAMERA, identifier.identify(mac("00:BC:99"), null).type)
        assertEquals(DeviceType.SMART_HOME, identifier.identify(mac("00:4B:12"), null).type)
    }

    @Test
    fun `unknown vendor and hostname yield unknown`() = runTest {
        val identity = identifier.identify(MacAddress.parse("00:11:22:33:44:55")!!, hostname = "  ")

        assertEquals(DeviceType.UNKNOWN, identity.type)
        assertNull(identity.brand)
    }
}
