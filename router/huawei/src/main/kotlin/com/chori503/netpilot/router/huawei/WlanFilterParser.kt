package com.chori503.netpilot.router.huawei

import com.chori503.netpilot.domain.model.MacAddress

/** A WLAN MAC-filter entry as stored on the router, with the domain needed to delete it. */
internal data class WlanFilterRule(
    val mac: MacAddress,
    val ssid: String?,
    val domain: String?,
)

/**
 * Parses the WLAN MAC filter state from `wlanmacfilter.asp`:
 * - `var enableFilter = '0';` → whether filtering is active.
 * - `new stMacFilter(domain, SSIDName, DeviceName, MACAddress)` → the configured entries, with
 *   every argument JS-escaped (`\xHH`). Field order confirmed live against the real unit.
 *
 * The domain (first arg, e.g. `InternetGatewayDevice.X_HW_Security.WLANMacFilter.2`) is what the
 * delete request targets.
 */
internal object WlanFilterParser {

    private val ENABLE = Regex("""var\s+enableFilter\s*=\s*'(\d+)'""")
    private val ENTRY = Regex(
        """new\s+stMacFilter\(\s*"((?:[^"\\]|\\.)*)"\s*,\s*"((?:[^"\\]|\\.)*)"\s*,\s*"((?:[^"\\]|\\.)*)"\s*,\s*"((?:[^"\\]|\\.)*)"\s*\)""",
    )

    fun isEnabled(body: String): Boolean = ENABLE.find(body)?.groupValues?.get(1) == "1"

    fun rules(body: String): List<WlanFilterRule> =
        ENTRY.findAll(body).mapNotNull { match ->
            val domain = JsEscape.decode(match.groupValues[1]).ifBlank { null }
            val ssid = JsEscape.decode(match.groupValues[2]).ifBlank { null }
            val mac = MacAddress.parse(JsEscape.decode(match.groupValues[4])) ?: return@mapNotNull null
            WlanFilterRule(mac = mac, ssid = ssid, domain = domain)
        }.toList()
}
