package com.chori503.netpilot.domain.compatibility

import com.chori503.netpilot.domain.model.RouterVendor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterCompatibilityCatalogTest {

    @Test
    fun `the tested unit is the Claro Huawei`() {
        val tested = RouterCompatibilityCatalog.tested()
        assertEquals(1, tested.size)
        assertEquals(RouterVendor.HUAWEI, tested.single().vendor)
        assertEquals("HG8245W5-6T", tested.single().model)
    }

    @Test
    fun `every priority vendor is listed`() {
        val vendors = RouterCompatibilityCatalog.entries.map { it.vendor }.toSet()
        listOf(RouterVendor.HUAWEI, RouterVendor.TP_LINK, RouterVendor.ZTE, RouterVendor.MIKROTIK, RouterVendor.ASUS)
            .forEach { assertTrue("$it missing", it in vendors) }
    }
}
