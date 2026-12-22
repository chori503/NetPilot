package com.chori503.netpilot.router.huawei

/**
 * Scripts HTTP responses by path and records the requests made, so the adapter's protocol can be
 * verified without a router. Mirrors the real HG8245 handshake: a BOM-prefixed token, a login
 * that sets a session cookie, and device/filter pages.
 *
 * The WLAN filter is stateful: add.cgi appends an entry, del.cgi removes it by domain, and the
 * filter page renders the current entries as `new stMacFilter(...)`, like the real unit.
 */
class FakeTransport : HttpTransport {
    val requests = mutableListOf<HttpRequest>()
    var token: String = "﻿19d471fafef80aa19060aa050cd84517"
    var loginSucceeds: Boolean = true
    var loginBody: String = WAITING_PAGE
    var deviceBody: String = ""
    var reachable: Boolean = true

    /** When set, getAccessRules reads from this fixed body instead of the stateful store. */
    var filterBody: String? = null
    var filterEnabled: Boolean = false

    private data class Entry(val domain: String, val ssid: String, val mac: String)
    private val entries = mutableListOf<Entry>()
    private var nextDomainIndex = 1

    private val sessionCookie = "Cookie=sid=0430910a2c4d2c8f;Language:english;id=1"

    override suspend fun execute(request: HttpRequest): HttpResponse {
        if (!reachable) throw TransportException("unreachable")
        requests += request
        return when {
            request.path == HuaweiProtocol.TOKEN_PATH -> ok(token)
            request.path == HuaweiProtocol.WRITE_TOKEN_PATH -> ok("a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6")
            request.path == HuaweiProtocol.LOGIN_PATH -> {
                val cookies = if (loginSucceeds) listOf("$sessionCookie;path=/;HttpOnly") else emptyList()
                HttpResponse(200, mapOf("Set-Cookie" to cookies), loginBody)
            }
            request.path == HuaweiProtocol.DEVICE_INFO_PATH -> ok(deviceBody)
            request.path == HuaweiProtocol.WLAN_FILTER_PATH -> ok(filterBody ?: renderFilterPage())
            request.path == HuaweiProtocol.WLAN_FILTER_SECURITY -> { filterEnabled = true; ok("") }
            request.path == HuaweiProtocol.WLAN_FILTER_ADD -> { applyAdd(request); ok("") }
            request.path == HuaweiProtocol.WLAN_FILTER_DEL -> { applyDel(request); ok("") }
            else -> ok("")
        }
    }

    fun loggedIn(): Boolean = requests.any { it.path == HuaweiProtocol.LOGIN_PATH }

    private fun applyAdd(request: HttpRequest) {
        val mac = request.formBody?.get("x.SourceMACAddress") ?: return
        val ssid = request.formBody["x.SSIDName"] ?: "SSID1"
        entries += Entry("InternetGatewayDevice.X_HW_Security.WLANMacFilter.${nextDomainIndex++}", ssid, mac)
        filterEnabled = true
    }

    private fun applyDel(request: HttpRequest) {
        val domain = request.formBody?.keys?.firstOrNull { it != "x.X_HW_Token" } ?: return
        entries.removeAll { it.domain == domain }
    }

    private fun renderFilterPage(): String = buildString {
        append("var enableFilter = '${if (filterEnabled) 1 else 0}';\n")
        entries.forEach { e ->
            val escMac = e.mac.replace(":", "\\x3a")
            append("""new stMacFilter("${e.domain}","${e.ssid}","","$escMac")""").append('\n')
        }
    }

    private fun ok(body: String) = HttpResponse(200, emptyMap(), body)

    private companion object {
        const val WAITING_PAGE = "<html><head><title>Waiting...</title><script>top.location.replace('/');</script></head><body></body></html>"
    }
}
