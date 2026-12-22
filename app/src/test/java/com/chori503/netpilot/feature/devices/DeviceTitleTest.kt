package com.chori503.netpilot.feature.devices

import com.chori503.netpilot.domain.identification.Confidence
import com.chori503.netpilot.domain.identification.DeviceIdentity
import com.chori503.netpilot.domain.identification.DeviceType
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceTitleTest {

    private fun identity(brand: String?, model: String?) =
        DeviceIdentity(null, brand, model, DeviceType.PHONE, Confidence.HIGH, hasRandomizedMac = false)

    @Test
    fun `brand and model are combined without repeating the brand`() {
        assertEquals("Samsung Galaxy S23", deviceTitle(identity("Samsung", "Galaxy S23"), "host", "Celular"))
        assertEquals("Nintendo Switch", deviceTitle(identity("Nintendo", "Nintendo Switch"), null, "Consola"))
    }

    @Test
    fun `falls back to hostname, then type and brand, then type`() {
        assertEquals("mi-equipo", deviceTitle(identity("Apple", null), "mi-equipo", "Computadora"))
        assertEquals("Consola Nintendo", deviceTitle(identity("Nintendo", null), null, "Consola"))
        assertEquals("Celular (probable)", deviceTitle(identity(null, null), "  ", "Celular (probable)"))
    }

    @Test
    fun `factory-default hostnames are replaced by type and brand`() {
        assertEquals("Televisor LG", deviceTitle(identity("LG", null), "LGwebOSTV", "Televisor"))
        assertEquals("Celular", deviceTitle(identity(null, null), "android-7f3a91c2d4e5b6a8", "Celular"))
        assertEquals("DESKTOP-7H2K9QL", deviceTitle(identity(null, null), "DESKTOP-7H2K9QL", "Computadora"))
    }
}
