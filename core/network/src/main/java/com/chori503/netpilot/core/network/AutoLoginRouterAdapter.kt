package com.chori503.netpilot.core.network

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.RouterCredentials
import com.chori503.netpilot.domain.model.RouterInfo
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.domain.router.RouterCapabilities
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Wraps a [RouterAdapter] so the session is established lazily and transparently: any operation
 * that comes back [RouterError.NotAuthenticated] triggers a single login and one retry.
 *
 * This lets the synchronous ActiveRouterProvider hand out a router before login has happened; the
 * first real call authenticates. A failed login is returned as-is (no retry storm), which matters
 * on the HG8245 where three failures lock the account for a minute.
 *
 * @param credentials produced on demand (decrypted from the secure store) so the password is not
 *   held longer than a login needs; null means no stored credentials, surfaced as NotAuthenticated.
 */
class AutoLoginRouterAdapter(
    private val delegate: RouterAdapter,
    private val credentials: suspend () -> RouterCredentials?,
) : RouterAdapter {

    override val model get() = delegate.model

    private val loginMutex = Mutex()

    override suspend fun authenticate(credentials: RouterCredentials) = delegate.authenticate(credentials)

    override suspend fun logout() = delegate.logout()

    override suspend fun getCapabilities() = delegate.getCapabilities()

    override suspend fun getRouterInfo() = withSession { delegate.getRouterInfo() }

    override suspend fun getConnectedDevices() = withSession { delegate.getConnectedDevices() }

    override suspend fun getAccessRules() = withSession { delegate.getAccessRules() }

    override suspend fun addAccessRule(rule: AccessRule) = withSession { delegate.addAccessRule(rule) }

    override suspend fun removeAccessRule(rule: AccessRule) = withSession { delegate.removeAccessRule(rule) }

    private suspend fun <T> withSession(operation: suspend () -> RouterResult<T>): RouterResult<T> {
        val first = operation()
        if (first !is RouterResult.Failure || first.error != RouterError.NotAuthenticated) return first

        val login = login()
        if (login is RouterResult.Failure) return RouterResult.Failure(login.error)
        return operation()
    }

    private suspend fun login(): RouterResult<Unit> = loginMutex.withLock {
        val creds = credentials() ?: return RouterResult.Failure(RouterError.NotAuthenticated)
        try {
            delegate.authenticate(creds)
        } finally {
            creds.clear()
        }
    }
}
