package com.chori503.netpilot.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.InetAddress

class LanSnapshotResolverTest {

    private fun ip(literal: String): InetAddress = InetAddress.getByName(literal)

    @Test
    fun `picks the private IPv4 address and default gateway`() {
        val snapshot = LanSnapshotResolver.resolve(
            addresses = listOf(
                InterfaceAddress(ip("fe80::1"), 64),
                InterfaceAddress(ip("192.168.100.20"), 24),
            ),
            defaultGateways = listOf(ip("fe80::2"), ip("192.168.100.1")),
        )!!

        assertEquals("192.168.100.20", snapshot.deviceIp.value)
        assertEquals(24, snapshot.prefixLength)
        assertEquals("192.168.100.1", snapshot.gateway?.value)
    }

    @Test
    fun `ignores link-local and public addresses`() {
        val snapshot = LanSnapshotResolver.resolve(
            addresses = listOf(
                InterfaceAddress(ip("169.254.10.2"), 16),
                InterfaceAddress(ip("8.8.8.8"), 32),
            ),
            defaultGateways = emptyList(),
        )

        assertNull(snapshot)
    }

    @Test
    fun `gateway is optional`() {
        val snapshot = LanSnapshotResolver.resolve(
            addresses = listOf(InterfaceAddress(ip("10.0.2.16"), 24)),
            defaultGateways = listOf(ip("0.0.0.0")),
        )!!

        assertEquals("10.0.2.16", snapshot.deviceIp.value)
        assertNull(snapshot.gateway)
    }
}
