package com.chori503.netpilot.router.huawei

import java.util.Base64

/**
 * Endpoints and encodings of the HG8245W5-6T web UI, reverse-engineered and validated against a
 * real unit (Claro AMCLARO firmware, 2026-11-26). See docs/research/huawei-hg8245w5-6t.md.
 */
internal object HuaweiProtocol {
    /** Token for the LOGIN form only. */
    const val TOKEN_PATH = "/asp/GetRandCount.asp"

    /**
     * Token for authenticated WRITE operations (add/set/del). These are rejected (HTTP 200, no
     * effect) when signed with a GetRandCount token — they require a token from this endpoint,
     * the one the web UI's `onttoken` is seeded from. Confirmed live 2026-11-27.
     */
    const val WRITE_TOKEN_PATH = "/html/ssmp/common/GetRandToken.asp"

    const val LOGIN_PATH = "/login.cgi"
    const val LOGOUT_PATH = "/logout.cgi?RequestFile=html/logout.html"
    const val DEVICE_INFO_PATH = "/html/bbsp/common/GetLanUserDevInfo.asp"
    const val WLAN_FILTER_PATH = "/html/bbsp/wlanmacfilter/wlanmacfilter.asp"

    // The web UI posts these relative to the filter page, so they resolve under its directory,
    // NOT the server root. Posting to /add.cgi returns 200 but is silently ignored (confirmed
    // live 2026-11-27 by capturing the browser's own request).
    private const val WLAN_DIR = "/html/bbsp/wlanmacfilter/"
    const val WLAN_FILTER_ADD = "${WLAN_DIR}add.cgi?x=InternetGatewayDevice.X_HW_Security.WLANMacFilter&RequestFile=html/bbsp/wlanmacfilter/wlanmacfilter.asp"
    const val WLAN_FILTER_SECURITY = "${WLAN_DIR}set.cgi?x=InternetGatewayDevice.X_HW_Security&RequestFile=html/bbsp/wlanmacfilter/wlanmacfilter.asp"
    const val WLAN_FILTER_DEL = "${WLAN_DIR}del.cgi?x=InternetGatewayDevice.X_HW_Security.WLANMacFilter&RequestFile=html/bbsp/wlanmacfilter/wlanmacfilter.asp"

    /**
     * SSID values posted when adding a filter entry — the dropdown's option VALUE is `SSID-1` /
     * `SSID-5` (with a hyphen), even though it DISPLAYS and STORES them as `SSID1` / `SSID5`.
     * Sending `SSID5` makes add.cgi answer 200 and silently do nothing (confirmed live). A
     * WLAN MAC-filter entry is per-SSID, so blocking adds one per band to cover roaming.
     * SSID-1 = 2.4 GHz, SSID-5 = 5 GHz on this model.
     */
    val WLAN_SSIDS = listOf("SSID-1", "SSID-5")

    /** Cookie the browser sets before posting the login form. */
    const val PRE_LOGIN_COOKIE = "Cookie=body:Language:english:id=-1;path=/"

    /** The router returns the token with a UTF-8 BOM; it must be stripped before use. */
    fun cleanToken(raw: String): String = raw.trim().removePrefix("﻿").trim()

    fun encodePassword(password: CharArray): String {
        val bytes = String(password).toByteArray(Charsets.UTF_8)
        return try {
            Base64.getEncoder().encodeToString(bytes)
        } finally {
            bytes.fill(0)
        }
    }

    /**
     * A successful login sets a `Cookie=sid=...;...id=N` cookie with a non-negative session id.
     * The pre-login cookie carries `id=-1`, so that one does not count.
     */
    fun sessionCookie(setCookies: List<String>): String? =
        setCookies.map { it.substringBefore(';') }
            .firstOrNull { it.contains("sid=") && !it.contains("id=-1") }
}
