package com.chori503.netpilot.feature.devices

import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.access.ExecuteAccessActionUseCase
import com.chori503.netpilot.domain.access.ManagedRuleRepository
import com.chori503.netpilot.domain.access.PreviewAccessActionUseCase
import com.chori503.netpilot.domain.access.ProtectedDevice
import com.chori503.netpilot.domain.access.ProtectedDeviceRepository
import com.chori503.netpilot.domain.access.SelfLockoutGuard
import com.chori503.netpilot.domain.activity.ActivityEntry
import com.chori503.netpilot.domain.activity.ActivityLogRepository
import com.chori503.netpilot.domain.activity.ActivityOutcome
import com.chori503.netpilot.domain.devices.DeviceNickname
import com.chori503.netpilot.domain.devices.DeviceNicknameRepository
import com.chori503.netpilot.domain.devices.GetNetworkDevicesUseCase
import com.chori503.netpilot.domain.identification.DeviceIdentifier
import com.chori503.netpilot.domain.identification.DeviceType
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.network.LanSnapshot
import com.chori503.netpilot.domain.router.ActiveRouter
import com.chori503.netpilot.domain.router.ActiveRouterProvider
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterId
import com.chori503.netpilot.router.demo.DemoRouterAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
class DevicesViewModelTest {

    private val lan = LanSnapshot(Ipv4Address.parse("10.0.2.16")!!, 24, Ipv4Address.parse("10.0.2.2"))
    private val clock = Clock.fixed(Instant.parse("2026-11-26T18:00:00Z"), ZoneOffset.UTC)
    private val protectedRepo = InMemoryProtectedDevices()
    private val managed = InMemoryManagedRules()
    private val log = InMemoryActivityLog()
    private val nintendoMac = MacAddress.parse("00:09:BF:4A:21:7C")!!

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val nicknameRepo = InMemoryNicknames()

    private fun viewModel(provider: ActiveRouterProvider): DevicesViewModel {
        val guard = SelfLockoutGuard({ lan }, protectedRepo)
        val identifier = DeviceIdentifier { mac -> if (mac.oui == "00:09:BF") "Nintendo" else null }
        return DevicesViewModel(
            getNetworkDevices = GetNetworkDevicesUseCase(provider, identifier, { lan }, protectedRepo, nicknameRepo),
            previewAccessAction = PreviewAccessActionUseCase(provider, guard),
            executeAccessAction = ExecuteAccessActionUseCase(provider, guard, managed, log, clock),
            protectedDevices = protectedRepo,
            nicknames = nicknameRepo,
            clock = clock,
        )
    }

    private fun demoProvider(): ActiveRouterProvider {
        val router = ActiveRouter(RouterId(-1), DemoRouterAdapter({ lan }, applyDelay = Duration.ZERO), isSimulated = true)
        return ActiveRouterProvider { router }
    }

    @Test
    fun `loads devices with identity and flags simulated data`() = runTest {
        val state = viewModel(demoProvider()).state.value

        val snapshot = state.snapshot!!
        assertTrue(snapshot.isSimulated)
        assertTrue(snapshot.devices.first().isThisPhone)
        assertEquals(DeviceType.GAME_CONSOLE, snapshot.devices.first { it.connection.mac == nintendoMac }.identity.type)
    }

    @Test
    fun `block, verify, and undo through the full flow`() = runTest {
        val vm = viewModel(demoProvider())

        vm.requestAction(AccessAction.BLOCK_INTERNET, nintendoMac)
        assertNull(vm.state.value.pendingConfirmation!!.blockedBy)
        vm.confirmAction()

        val applied = vm.events.first() as DevicesEvent.ActionApplied
        assertEquals(AccessAction.BLOCK_INTERNET, applied.action)
        val blocked = vm.state.value.snapshot!!.devices.first { it.connection.mac == nintendoMac }
        assertEquals(setOf(AccessRuleType.INTERNET_BLOCK), blocked.activeRules)

        vm.undo(applied)

        assertEquals(AccessAction.UNBLOCK_INTERNET, (vm.events.first() as DevicesEvent.ActionApplied).action)
        assertTrue(vm.state.value.snapshot!!.devices.first { it.connection.mac == nintendoMac }.activeRules.isEmpty())
        assertEquals(2, log.entries.value.count { it.outcome == ActivityOutcome.Confirmed })
    }

    @Test
    fun `blocking this phone is explained and never executed`() = runTest {
        val vm = viewModel(demoProvider())
        val phone = vm.state.value.snapshot!!.devices.first { it.isThisPhone }.connection.mac

        vm.requestAction(AccessAction.DENY_WIFI, phone)

        assertEquals(RouterError.WouldLockOutSelf(phone), vm.state.value.pendingConfirmation!!.blockedBy)
        vm.confirmAction()
        assertNull(vm.state.value.pendingConfirmation)
        assertTrue(log.entries.value.isEmpty())
    }

    @Test
    fun `protecting a device refreshes the list`() = runTest {
        val vm = viewModel(demoProvider())
        val device = vm.state.value.snapshot!!.devices.first { it.connection.mac == nintendoMac }

        vm.setProtected(device, protected = true)

        assertTrue(vm.state.value.snapshot!!.devices.first { it.connection.mac == nintendoMac }.isProtected)
    }

    @Test
    fun `without a router the no-router state is shown`() = runTest {
        assertTrue(viewModel { null }.state.value.hasNoRouter)
    }

    @Test
    fun `setting a nickname stores it and shows it as the device title`() = runTest {
        val vm = viewModel(demoProvider())

        vm.setNickname(nintendoMac, "Switch de la sala")

        assertEquals("Switch de la sala", vm.state.value.snapshot!!.devices.first { it.connection.mac == nintendoMac }.nickname)
        assertEquals("Switch de la sala", nicknameRepo.nicknames()[nintendoMac])
    }

    private class InMemoryProtectedDevices : ProtectedDeviceRepository {
        private val devices = MutableStateFlow<Map<MacAddress, ProtectedDevice>>(emptyMap())
        override fun observeAll(): Flow<List<ProtectedDevice>> = devices.map { it.values.toList() }
        override suspend fun protectedMacs(): Set<MacAddress> = devices.value.keys
        override suspend fun save(device: ProtectedDevice) {
            devices.value = devices.value + (device.mac to device)
        }
        override suspend fun remove(mac: MacAddress) {
            devices.value = devices.value - mac
        }
    }

    private class InMemoryNicknames : DeviceNicknameRepository {
        private val names = MutableStateFlow<Map<MacAddress, String>>(emptyMap())
        override fun observeAll(): Flow<List<DeviceNickname>> = names.map { m -> m.map { DeviceNickname(it.key, it.value) } }
        override suspend fun nicknames(): Map<MacAddress, String> = names.value
        override suspend fun setNickname(mac: MacAddress, name: String) {
            names.value = if (name.isBlank()) names.value - mac else names.value + (mac to name.trim())
        }
        override suspend fun clear(mac: MacAddress) {
            names.value = names.value - mac
        }
    }

    private class InMemoryManagedRules : ManagedRuleRepository {
        private val rules = mutableMapOf<RouterId, MutableSet<AccessRule>>()
        override suspend fun rulesFor(router: RouterId): Set<AccessRule> = rules[router].orEmpty()
        override suspend fun markApplied(router: RouterId, rule: AccessRule) {
            rules.getOrPut(router) { mutableSetOf() } += rule
        }
        override suspend fun markRemoved(router: RouterId, rule: AccessRule) {
            rules[router]?.remove(rule)
        }
    }

    private class InMemoryActivityLog : ActivityLogRepository {
        val entries = MutableStateFlow<List<ActivityEntry>>(emptyList())
        override suspend fun record(entry: ActivityEntry) {
            entries.value = entries.value + entry
        }
        override fun observeRecent(limit: Int): Flow<List<ActivityEntry>> = entries
    }
}
