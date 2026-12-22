package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.RouterCredentials
import com.chori503.netpilot.domain.model.RouterInfo
import com.chori503.netpilot.domain.model.RouterModel
import com.chori503.netpilot.domain.model.RouterVendor
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.domain.router.RouterCapabilities
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult

/**
 * In-memory router used to exercise the access-control flow without hardware.
 *
 * @param pendingReadsBeforeApply number of rule reads that still return the old state after a
 *   change, emulating routers that apply filters asynchronously.
 * @param ignoresChanges emulates a router that answers HTTP 200 but never applies the change.
 */
class FakeRouterAdapter(
    capabilities: Set<RouterCapability> = RouterCapability.entries.toSet(),
    initialRules: Set<AccessRule> = emptySet(),
    private val devices: List<ConnectedDevice> = emptyList(),
    private val pendingReadsBeforeApply: Int = 0,
    private val ignoresChanges: Boolean = false,
    var mutationError: RouterError? = null,
    var readError: RouterError? = null,
) : RouterAdapter {

    override val model = RouterModel(RouterVendor.HUAWEI, "FAKE")

    private val capabilities = RouterCapabilities(capabilities)
    private val rules = initialRules.toMutableSet()
    private var pendingChange: (() -> Unit)? = null
    private var readsUntilApply = 0

    val mutations = mutableListOf<Pair<String, AccessRule>>()
    var ruleReads = 0
        private set

    override suspend fun authenticate(credentials: RouterCredentials) = RouterResult.Success(Unit)

    override suspend fun logout() = RouterResult.Success(Unit)

    override suspend fun getCapabilities() = RouterResult.Success(capabilities)

    override suspend fun getRouterInfo(): RouterResult<RouterInfo> = unsupported(RouterCapability.READ_ROUTER_INFO)

    override suspend fun getConnectedDevices(): RouterResult<List<ConnectedDevice>> =
        if (RouterCapability.LIST_CONNECTED_DEVICES in capabilities) {
            RouterResult.Success(devices)
        } else {
            unsupported(RouterCapability.LIST_CONNECTED_DEVICES)
        }

    override suspend fun getAccessRules(): RouterResult<List<AccessRule>> {
        ruleReads++
        readError?.let { return RouterResult.Failure(it) }
        if (pendingChange != null) {
            if (readsUntilApply == 0) {
                pendingChange?.invoke()
                pendingChange = null
            } else {
                readsUntilApply--
            }
        }
        return RouterResult.Success(rules.toList())
    }

    override suspend fun addAccessRule(rule: AccessRule) = mutate("add", rule) { rules += rule }

    override suspend fun removeAccessRule(rule: AccessRule) = mutate("remove", rule) { rules -= rule }

    private fun mutate(kind: String, rule: AccessRule, change: () -> Unit): RouterResult<Unit> {
        mutations += kind to rule
        mutationError?.let { return RouterResult.Failure(it) }
        if (!ignoresChanges) {
            pendingChange = change
            readsUntilApply = pendingReadsBeforeApply
        }
        return RouterResult.Success(Unit)
    }

    private fun unsupported(capability: RouterCapability) =
        RouterResult.Failure(RouterError.Unsupported(setOf(capability)))
}
