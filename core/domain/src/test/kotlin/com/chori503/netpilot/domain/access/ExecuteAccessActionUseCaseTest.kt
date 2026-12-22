package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.access.TestDevices.devices
import com.chori503.netpilot.domain.access.TestDevices.phoneMac
import com.chori503.netpilot.domain.access.TestDevices.routerId
import com.chori503.netpilot.domain.activity.ActivityOutcome
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ExecuteAccessActionUseCaseTest {

    private val target = TestDevices.otherMac
    private val now = Instant.parse("2026-11-26T18:00:00Z")
    private val log = RecordingActivityLog()
    private val managed = InMemoryManagedRules()

    private fun useCase(adapter: RouterAdapter?, attempts: Int = 3) = ExecuteAccessActionUseCase(
        routerProvider = { adapter?.let(TestDevices::active) },
        lockoutGuard = TestDevices.guard(),
        managedRules = managed,
        activityLog = log,
        clock = Clock.fixed(now, ZoneOffset.UTC),
        verification = VerificationPolicy(attempts = attempts),
    )

    @Test
    fun `block is confirmed once the rule appears and is remembered as managed`() = runTest {
        val router = FakeRouterAdapter(devices = devices)
        val rule = AccessRule(target, AccessRuleType.INTERNET_BLOCK)

        val result = useCase(router)(AccessAction.BLOCK_INTERNET, target)

        assertEquals(RouterResult.Success(Unit), result)
        assertEquals(listOf("add" to rule), router.mutations)
        assertEquals(setOf(rule), managed.rulesFor(routerId))
        assertEquals(ActivityOutcome.Confirmed, log.single().outcome)
        assertEquals(routerId, log.single().routerId)
        assertEquals(now, log.single().timestamp)
    }

    @Test
    fun `undo through the inverse action removes the rule and forgets it`() = runTest {
        val router = FakeRouterAdapter(devices = devices)
        val useCase = useCase(router)

        useCase(AccessAction.DENY_WIFI, target)
        val undo = useCase(AccessAction.DENY_WIFI.inverse, target)

        assertEquals(RouterResult.Success(Unit), undo)
        assertTrue(managed.rulesFor(routerId).isEmpty())
        assertEquals(listOf("add", "remove"), router.mutations.map { it.first })
    }

    @Test
    fun `accepted request that the router never applies is reported as not confirmed`() = runTest {
        val router = FakeRouterAdapter(devices = devices, ignoresChanges = true)

        val result = useCase(router, attempts = 3)(AccessAction.DENY_WIFI, target)

        val expected = RouterError.NotConfirmed(AccessRule(target, AccessRuleType.WIFI_DENY), present = false)
        assertEquals(RouterResult.Failure(expected), result)
        assertEquals(3, router.ruleReads)
        assertTrue(managed.rulesFor(routerId).isEmpty())
        assertEquals(ActivityOutcome.Failed("NotConfirmed"), log.single().outcome)
    }

    @Test
    fun `asynchronously applied change is confirmed within the retry budget`() = runTest {
        val router = FakeRouterAdapter(devices = devices, pendingReadsBeforeApply = 2)

        val result = useCase(router, attempts = 3)(AccessAction.BLOCK_INTERNET, target)

        assertEquals(RouterResult.Success(Unit), result)
        assertEquals(3, router.ruleReads)
    }

    @Test
    fun `missing capability fails without touching the router`() = runTest {
        val router = FakeRouterAdapter(devices = devices, capabilities = setOf(RouterCapability.READ_ACCESS_RULES))

        val result = useCase(router)(AccessAction.BLOCK_INTERNET, target)

        val missing = setOf(RouterCapability.BLOCK_INTERNET, RouterCapability.LIST_CONNECTED_DEVICES)
        assertEquals(RouterResult.Failure(RouterError.Unsupported(missing)), result)
        assertTrue(router.mutations.isEmpty())
        assertEquals(ActivityOutcome.Failed("Unsupported"), log.single().outcome)
    }

    @Test
    fun `action is refused when the result could not be verified`() = runTest {
        val router = FakeRouterAdapter(
            devices = devices,
            capabilities = setOf(RouterCapability.BLOCK_INTERNET, RouterCapability.LIST_CONNECTED_DEVICES),
        )

        val result = useCase(router)(AccessAction.BLOCK_INTERNET, target)

        assertEquals(RouterResult.Failure(RouterError.Unsupported(setOf(RouterCapability.READ_ACCESS_RULES))), result)
        assertTrue(router.mutations.isEmpty())
    }

    @Test
    fun `router error during mutation is propagated and logged`() = runTest {
        val router = FakeRouterAdapter(devices = devices, mutationError = RouterError.SessionInUse)

        val result = useCase(router)(AccessAction.BLOCK_INTERNET, target)

        assertEquals(RouterResult.Failure(RouterError.SessionInUse), result)
        assertEquals(0, router.ruleReads)
        assertEquals(ActivityOutcome.Failed("SessionInUse"), log.single().outcome)
    }

    @Test
    fun `error while re-reading state is propagated`() = runTest {
        val router = FakeRouterAdapter(devices = devices, readError = RouterError.Unreachable)

        assertEquals(RouterResult.Failure(RouterError.Unreachable), useCase(router)(AccessAction.BLOCK_INTERNET, target))
    }

    @Test
    fun `multicast target is rejected before contacting the router`() = runTest {
        val router = FakeRouterAdapter(devices = devices)

        val result = useCase(router)(AccessAction.BLOCK_INTERNET, MacAddress.parse("01:00:5E:00:00:FB")!!)

        assertTrue((result as RouterResult.Failure).error is RouterError.InvalidArgument)
        assertTrue(router.mutations.isEmpty())
    }

    @Test
    fun `blocking this phone is refused before touching the router and is logged`() = runTest {
        val router = FakeRouterAdapter(devices = devices)

        val result = useCase(router)(AccessAction.DENY_WIFI, phoneMac)

        assertEquals(RouterResult.Failure(RouterError.WouldLockOutSelf(phoneMac)), result)
        assertTrue(router.mutations.isEmpty())
        assertEquals(ActivityOutcome.Failed("WouldLockOutSelf"), log.single().outcome)
    }

    @Test
    fun `this phone can always lift a rule applied to itself`() = runTest {
        val rule = AccessRule(phoneMac, AccessRuleType.INTERNET_BLOCK)
        val router = FakeRouterAdapter(devices = devices, initialRules = setOf(rule))

        assertEquals(RouterResult.Success(Unit), useCase(router)(AccessAction.UNBLOCK_INTERNET, phoneMac))
    }

    @Test
    fun `no active router session fails and is still logged`() = runTest {
        val result = useCase(adapter = null)(AccessAction.BLOCK_INTERNET, target)

        assertEquals(RouterResult.Failure(RouterError.NotAuthenticated), result)
        assertEquals(null, log.single().routerId)
    }
}
