package com.chori503.netpilot.domain.model

/**
 * The two access-control features are deliberately separate types: a router may support one
 * without the other, and they are enforced by different mechanisms (routing filter vs. WLAN
 * association filter).
 */
enum class AccessRuleType {
    /** Device keeps LAN connectivity but cannot reach the Internet. */
    INTERNET_BLOCK,

    /** Device is dropped from Wi-Fi and the router refuses to re-associate it. */
    WIFI_DENY,
}

/** A rule as it is currently stored and enforced by the router, not by the app. */
data class AccessRule(
    val mac: MacAddress,
    val type: AccessRuleType,
)
