package com.chori503.netpilot.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Ipv4AddressTest {

    @Test
    fun `parses valid addresses`() {
        assertEquals("192.168.100.1", Ipv4Address.parse(" 192.168.100.1 ")?.value)
        assertEquals("0.0.0.0", Ipv4Address.parse("0.0.0.0")?.value)
    }

    @Test
    fun `rejects malformed input`() {
        listOf("", "192.168.1", "192.168.1.1.1", "256.1.1.1", "192.168.01.1", "a.b.c.d", "192.168.1.-1", "1234.1.1.1")
            .forEach { assertNull("Expected null for '$it'", Ipv4Address.parse(it)) }
    }

    @Test
    fun `classifies RFC 1918 ranges`() {
        listOf("10.0.0.1", "172.16.0.1", "172.31.255.254", "192.168.100.1")
            .forEach { assertTrue(it, Ipv4Address.parse(it)!!.isPrivate) }
        listOf("8.8.8.8", "172.15.0.1", "172.32.0.1", "192.169.0.1")
            .forEach { assertFalse(it, Ipv4Address.parse(it)!!.isPrivate) }
    }
}
