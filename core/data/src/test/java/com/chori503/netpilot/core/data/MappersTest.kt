package com.chori503.netpilot.core.data

import com.chori503.netpilot.core.data.db.ActivityLogEntity
import com.chori503.netpilot.core.data.db.ManagedRuleEntity
import com.chori503.netpilot.core.data.mapper.toDomain
import com.chori503.netpilot.core.data.mapper.toEntity
import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.access.ProtectedDevice
import com.chori503.netpilot.domain.activity.ActivityEntry
import com.chori503.netpilot.domain.activity.ActivityOutcome
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.model.RouterModel
import com.chori503.netpilot.domain.model.RouterVendor
import com.chori503.netpilot.domain.router.RouterId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class MappersTest {

    private val mac = MacAddress.parse("A4:5E:60:0B:1C:2D")!!
    private val instant = Instant.parse("2026-11-26T18:00:00Z")

    @Test
    fun `activity entry round-trips for both outcomes`() {
        listOf(ActivityOutcome.Confirmed, ActivityOutcome.Failed("NotConfirmed")).forEach { outcome ->
            val entry = ActivityEntry(
                timestamp = instant,
                routerId = RouterId(7),
                router = RouterModel(RouterVendor.HUAWEI, "HG8245W5-6T"),
                action = AccessAction.DENY_WIFI,
                target = mac,
                outcome = outcome,
            )
            assertEquals(entry, entry.toEntity().toDomain())
        }
    }

    @Test
    fun `activity entry without router round-trips`() {
        val entry = ActivityEntry(instant, null, null, AccessAction.BLOCK_INTERNET, mac, ActivityOutcome.Failed("NotAuthenticated"))

        assertEquals(entry, entry.toEntity().toDomain())
    }

    @Test
    fun `unknown enum values are skipped instead of crashing`() {
        val row = ActivityLogEntity(1, 0, null, null, null, "REMOVED_ACTION", mac.value, null)

        assertNull(row.toDomain())
        assertNull(ManagedRuleEntity(1, mac.value, "REMOVED_TYPE", 0).toDomain())
    }

    @Test
    fun `managed rule and protected device round-trip`() {
        val rule = AccessRule(mac, AccessRuleType.INTERNET_BLOCK)
        assertEquals(rule, rule.toEntity(RouterId(1), instant).toDomain())

        val device = ProtectedDevice(mac, "PC de Jorge", instant)
        assertEquals(device, device.toEntity().toDomain())
    }
}
