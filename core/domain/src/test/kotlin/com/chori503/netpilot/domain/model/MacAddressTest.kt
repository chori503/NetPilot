package com.chori503.netpilot.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MacAddressTest {

    @Test
    fun `parses colon, dash and bare forms to canonical uppercase`() {
        val expected = "A4:5E:60:0B:1C:2D"
        assertEquals(expected, MacAddress.parse("a4:5e:60:0b:1c:2d")?.value)
        assertEquals(expected, MacAddress.parse("A4-5E-60-0B-1C-2D")?.value)
        assertEquals(expected, MacAddress.parse(" a45e600b1c2d ")?.value)
    }

    @Test
    fun `rejects malformed input`() {
        listOf("", "A4:5E:60:0B:1C", "A4:5E:60:0B:1C:2D:00", "G4:5E:60:0B:1C:2D", "A45E600B1C2", "A4:5E-60:0B:1C:2")
            .forEach { assertNull("Expected null for '$it'", MacAddress.parse(it)) }
    }

    @Test
    fun `rejects all-zero address`() {
        assertNull(MacAddress.parse("00:00:00:00:00:00"))
    }

    @Test
    fun `detects randomized (locally administered) addresses`() {
        assertTrue(MacAddress.parse("DA:A1:19:00:00:01")!!.isLocallyAdministered)
        assertFalse(MacAddress.parse("A4:5E:60:0B:1C:2D")!!.isLocallyAdministered)
    }

    @Test
    fun `detects multicast addresses`() {
        assertTrue(MacAddress.parse("01:00:5E:00:00:FB")!!.isMulticast)
        assertFalse(MacAddress.parse("A4:5E:60:0B:1C:2D")!!.isMulticast)
    }

    @Test
    fun `exposes OUI prefix`() {
        assertEquals("A4:5E:60", MacAddress.parse("a4:5e:60:0b:1c:2d")!!.oui)
    }
}
