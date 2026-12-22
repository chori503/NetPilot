package com.chori503.netpilot.domain.router

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.RouterCredentials
import com.chori503.netpilot.domain.model.RouterInfo
import com.chori503.netpilot.domain.model.RouterModel

/**
 * Vendor-specific gateway to a router's administrative interface (Adapter pattern).
 *
 * Contract for implementations:
 * - Operations whose capability is not in [getCapabilities] return [RouterError.Unsupported].
 * - Mutating operations only send the change; confirming it is the caller's job, done by
 *   re-reading [getAccessRules]. An accepted HTTP request is not proof of success.
 * - Rules must be persisted by the router itself so they survive the app being closed.
 * - Credentials and session tokens must never be logged.
 */
interface RouterAdapter {
    val model: RouterModel

    suspend fun authenticate(credentials: RouterCredentials): RouterResult<Unit>

    suspend fun logout(): RouterResult<Unit>

    suspend fun getCapabilities(): RouterResult<RouterCapabilities>

    suspend fun getRouterInfo(): RouterResult<RouterInfo>

    suspend fun getConnectedDevices(): RouterResult<List<ConnectedDevice>>

    suspend fun getAccessRules(): RouterResult<List<AccessRule>>

    suspend fun addAccessRule(rule: AccessRule): RouterResult<Unit>

    suspend fun removeAccessRule(rule: AccessRule): RouterResult<Unit>
}

/** Creates the adapter matching a router model (Factory pattern). */
interface RouterAdapterFactory {
    val supportedModels: Set<RouterModel>

    fun create(model: RouterModel, endpoint: RouterEndpoint): RouterAdapter?
}
