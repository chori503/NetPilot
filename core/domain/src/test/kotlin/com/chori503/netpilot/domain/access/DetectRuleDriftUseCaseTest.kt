package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.access.TestDevices.otherMac
import com.chori503.netpilot.domain.access.TestDevices.routerId
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectRuleDriftUseCaseTest {

    private val kept = AccessRule(otherMac, AccessRuleType.INTERNET_BLOCK)
    private val lost = AccessRule(MacAddress.parse("A4:5E:60:00:00:77")!!, AccessRuleType.WIFI_DENY)
    private val foreign = AccessRule(MacAddress.parse("A4:5E:60:00:00:88")!!, AccessRuleType.INTERNET_BLOCK)

    private fun detect(adapter: RouterAdapter?, managed: Set<AccessRule>) = DetectRuleDriftUseCase(
        routerProvider = { adapter?.let(TestDevices::active) },
        managedRules = InMemoryManagedRules(mapOf(routerId to managed)),
    )

    @Test
    fun `reports rules that disappeared and rules NetPilot did not create`() = runTest {
        val router = FakeRouterAdapter(initialRules = setOf(kept, foreign))

        val drift = (detect(router, managed = setOf(kept, lost))() as RouterResult.Success).value

        assertEquals(setOf(lost), drift.missing)
        assertEquals(setOf(foreign), drift.unmanaged)
        assertTrue(drift.hasMissingRules)
    }

    @Test
    fun `no drift when router matches managed rules`() = runTest {
        val router = FakeRouterAdapter(initialRules = setOf(kept))

        val drift = (detect(router, managed = setOf(kept))() as RouterResult.Success).value

        assertFalse(drift.hasMissingRules)
        assertTrue(drift.unmanaged.isEmpty())
    }

    @Test
    fun `requires the ability to read rules`() = runTest {
        val router = FakeRouterAdapter(capabilities = setOf(RouterCapability.BLOCK_INTERNET))

        assertEquals(
            RouterResult.Failure(RouterError.Unsupported(setOf(RouterCapability.READ_ACCESS_RULES))),
            detect(router, managed = setOf(kept))(),
        )
    }

    @Test
    fun `fails without session`() = runTest {
        assertEquals(RouterResult.Failure(RouterError.NotAuthenticated), detect(null, emptySet())())
    }
}
