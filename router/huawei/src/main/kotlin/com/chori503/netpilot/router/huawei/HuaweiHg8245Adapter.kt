package com.chori503.netpilot.router.huawei

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.model.RouterCredentials
import com.chori503.netpilot.domain.model.RouterInfo
import com.chori503.netpilot.domain.model.RouterModel
import com.chori503.netpilot.domain.model.RouterVendor
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.domain.router.RouterCapabilities
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Talks to a Huawei HG8245W5-6T (Claro El Salvador) over its web UI.
 *
 * Validated against the real unit (read path): token → login → device list → logout.
 *
 * Capabilities are reported from what this ONT actually does, not from the vendor menu:
 * - Its MAC filter drops the device entirely, so it cannot block Internet while keeping LAN;
 *   [RouterCapability.BLOCK_INTERNET] is therefore NOT reported — only [RouterCapability.DENY_WIFI].
 * - The write path (add/remove filter entry) is reverse-engineered; the use case confirms every
 *   change by re-reading [getAccessRules], so a wrong request surfaces as NotConfirmed, never as a
 *   false success.
 */
class HuaweiHg8245Adapter(
    private val transport: HttpTransport,
) : RouterAdapter {

    override val model = RouterModel(RouterVendor.HUAWEI, MODEL_NAME)

    private val mutex = Mutex()
    private var sessionCookie: String? = null

    override suspend fun authenticate(credentials: RouterCredentials): RouterResult<Unit> = mutex.withLock {
        val token = fetchToken() ?: return RouterError.Unreachable.asFailure()
        val password = credentials.password()
        val response = try {
            transport.execute(
                HttpRequest(
                    method = HttpRequest.Method.POST,
                    path = HuaweiProtocol.LOGIN_PATH,
                    headers = mapOf("Cookie" to HuaweiProtocol.PRE_LOGIN_COOKIE),
                    formBody = mapOf(
                        "UserName" to credentials.username,
                        "PassWord" to HuaweiProtocol.encodePassword(password),
                        "Language" to "english",
                        "x.X_HW_Token" to token,
                    ),
                ),
            )
        } catch (unreachable: TransportException) {
            return RouterError.Unreachable.asFailure()
        } finally {
            password.fill('\u0000')
        }

        val cookie = HuaweiProtocol.sessionCookie(response.setCookies())
        return if (cookie != null) {
            sessionCookie = cookie
            RouterResult.Success(Unit)
        } else {
            // The HG8245 re-serves the login page (no session cookie) on bad credentials or lockout.
            if (response.body.contains("errloginlock", ignoreCase = true)) {
                RouterError.LockedOut(retryAfterSeconds = LOCK_SECONDS).asFailure()
            } else {
                RouterError.InvalidCredentials.asFailure()
            }
        }
    }

    override suspend fun logout(): RouterResult<Unit> = mutex.withLock {
        val cookie = sessionCookie ?: return RouterResult.Success(Unit)
        runCatching { transport.execute(get(HuaweiProtocol.LOGOUT_PATH, cookie)) }
        sessionCookie = null
        RouterResult.Success(Unit)
    }

    override suspend fun getCapabilities(): RouterResult<RouterCapabilities> = RouterResult.Success(CAPABILITIES)

    override suspend fun getRouterInfo(): RouterResult<RouterInfo> = RouterResult.Success(
        RouterInfo(model, firmwareVersion = null, hardwareVersion = null, serialNumber = null, uptimeSeconds = null),
    )

    override suspend fun getConnectedDevices(): RouterResult<List<ConnectedDevice>> = authenticated { cookie ->
        val response = transport.execute(post(HuaweiProtocol.DEVICE_INFO_PATH, cookie))
        if (!response.isSuccessful || response.body.isUnauthenticated()) return@authenticated RouterError.NotAuthenticated.asFailure()
        val devices = UserDeviceParser.parse(response.body).map(UserDeviceParser::toConnectedDevice)
        RouterResult.Success(devices)
    }

    override suspend fun getAccessRules(): RouterResult<List<AccessRule>> = authenticated { cookie ->
        val response = transport.execute(get(HuaweiProtocol.WLAN_FILTER_PATH, cookie))
        if (!response.isSuccessful || response.body.isUnauthenticated()) return@authenticated RouterError.NotAuthenticated.asFailure()
        // Rules only take effect while filtering is enabled; a disabled filter means no active rules.
        val rules = if (WlanFilterParser.isEnabled(response.body)) {
            WlanFilterParser.rules(response.body).map { AccessRule(it.mac, AccessRuleType.WIFI_DENY) }
        } else {
            emptyList()
        }
        RouterResult.Success(rules)
    }

    /**
     * A WLAN MAC-filter entry is per-SSID, so a device is only blocked on the band whose SSID it
     * is listed under. To block it wherever it roams, the MAC is added on every SSID. Each write
     * uses a fresh token (the token is single-use). Confirmation is the caller's job, by
     * re-reading [getAccessRules]; an HTTP 200 the router silently ignores stays unconfirmed.
     */
    override suspend fun addAccessRule(rule: AccessRule): RouterResult<Unit> {
        if (rule.type != AccessRuleType.WIFI_DENY) {
            return RouterError.Unsupported(setOf(RouterCapability.BLOCK_INTERNET)).asFailure()
        }
        return authenticated { cookie ->
            enableBlacklist(cookie)
            var anyAccepted = false
            for (ssid in HuaweiProtocol.WLAN_SSIDS) {
                val token = fetchWriteToken(cookie) ?: continue
                val response = transport.execute(
                    HttpRequest(
                        method = HttpRequest.Method.POST,
                        path = HuaweiProtocol.WLAN_FILTER_ADD,
                        headers = mapOf("Cookie" to cookie),
                        formBody = mapOf(
                            "x.SourceMACAddress" to rule.mac.value,
                            "x.SSIDName" to ssid,
                            "x.DeviceName" to "NetPilot",
                            "x.Enable" to "1",
                            "x.X_HW_Token" to token,
                        ),
                    ),
                )
                if (response.isSuccessful) anyAccepted = true
            }
            if (anyAccepted) RouterResult.Success(Unit) else RouterError.NotConfirmed(rule, present = false).asFailure()
        }
    }

    override suspend fun removeAccessRule(rule: AccessRule): RouterResult<Unit> {
        if (rule.type != AccessRuleType.WIFI_DENY) {
            return RouterError.Unsupported(setOf(RouterCapability.BLOCK_INTERNET)).asFailure()
        }
        return authenticated { cookie ->
            // Remove every entry for this MAC (one per SSID it was blocked on). Re-read each time
            // because deleting one entry renumbers the remaining domains. The cap stops a runaway
            // loop if the router keeps reporting an entry it never actually deletes.
            repeat(MAX_DELETE_PASSES) {
                val domain = currentRuleDomains(cookie, rule.mac).firstOrNull() ?: return@authenticated RouterResult.Success(Unit)
                val token = fetchWriteToken(cookie) ?: return@authenticated RouterResult.Success(Unit)
                transport.execute(
                    HttpRequest(
                        method = HttpRequest.Method.POST,
                        path = HuaweiProtocol.WLAN_FILTER_DEL,
                        headers = mapOf("Cookie" to cookie),
                        formBody = mapOf(domain to "", "x.X_HW_Token" to token),
                    ),
                )
            }
            RouterResult.Success(Unit)
        }
    }

    // --- helpers -------------------------------------------------------------------------------

    /** Turns the blacklist on; adding an entry also enables it, so this is best-effort. */
    private suspend fun enableBlacklist(cookie: String) {
        val token = fetchWriteToken(cookie) ?: return
        transport.execute(
            HttpRequest(
                method = HttpRequest.Method.POST,
                path = HuaweiProtocol.WLAN_FILTER_SECURITY,
                headers = mapOf("Cookie" to cookie),
                formBody = mapOf("x.WlanMacFilterRight" to "1", "x.X_HW_Token" to token),
            ),
        )
    }

    private suspend fun currentRuleDomains(cookie: String, mac: MacAddress): List<String> {
        val response = transport.execute(get(HuaweiProtocol.WLAN_FILTER_PATH, cookie))
        return WlanFilterParser.rules(response.body).filter { it.mac == mac }.mapNotNull { it.domain }
    }

    /** Token for the login form. */
    private suspend fun fetchToken(): String? = fetchTokenFrom(HuaweiProtocol.TOKEN_PATH, cookie = null)

    /** Token for authenticated writes — a different endpoint than the login token. */
    private suspend fun fetchWriteToken(cookie: String): String? =
        fetchTokenFrom(HuaweiProtocol.WRITE_TOKEN_PATH, cookie)

    private suspend fun fetchTokenFrom(path: String, cookie: String?): String? = runCatching {
        val response = transport.execute(get(path, cookie))
        HuaweiProtocol.cleanToken(response.body).takeIf { it.isNotEmpty() }
    }.getOrNull()

    private suspend fun <T> authenticated(block: suspend (String) -> RouterResult<T>): RouterResult<T> =
        mutex.withLock {
            val cookie = sessionCookie ?: return RouterError.NotAuthenticated.asFailure()
            try {
                block(cookie)
            } catch (unreachable: TransportException) {
                RouterError.Unreachable.asFailure()
            }
        }

    private fun get(path: String, cookie: String?) = HttpRequest(
        method = HttpRequest.Method.GET,
        path = path,
        headers = cookie?.let { mapOf("Cookie" to it) }.orEmpty(),
    )

    private fun post(path: String, cookie: String) = HttpRequest(
        method = HttpRequest.Method.POST,
        path = path,
        headers = mapOf("Cookie" to cookie),
    )

    private fun String.isUnauthenticated(): Boolean =
        contains("top.location.replace", ignoreCase = true) && length < UNAUTH_BODY_MAX

    private fun <T> RouterError.asFailure(): RouterResult<T> = RouterResult.Failure(this)

    private companion object {
        const val MODEL_NAME = "HG8245W5-6T"
        const val LOCK_SECONDS = 60L
        const val UNAUTH_BODY_MAX = 1000

        /** One pass per possible band entry, plus margin; bounds the unblock delete loop. */
        const val MAX_DELETE_PASSES = 8

        val CAPABILITIES = RouterCapabilities(
            setOf(
                RouterCapability.READ_ROUTER_INFO,
                RouterCapability.LIST_CONNECTED_DEVICES,
                RouterCapability.READ_ACCESS_RULES,
                RouterCapability.DENY_WIFI,
            ),
        )
    }
}
