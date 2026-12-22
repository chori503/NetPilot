package com.chori503.netpilot.feature.protecteddevices

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectedDeviceInputTest {

    @Test
    fun `valid input`() {
        assertTrue(ProtectedDeviceInput("PC", "a4-5e-60-0b-1c-2d").isValid)
    }

    @Test
    fun `blank label, bad MAC and multicast MAC are rejected`() {
        assertTrue(ProtectedDeviceInput(" ", "A4:5E:60:0B:1C:2D").labelError)
        assertTrue(ProtectedDeviceInput("PC", "A4:5E:60").macError)
        assertTrue(ProtectedDeviceInput("PC", "01:00:5E:00:00:FB").macError)
        assertFalse(ProtectedDeviceInput("PC", "01:00:5E:00:00:FB").isValid)
    }
}
