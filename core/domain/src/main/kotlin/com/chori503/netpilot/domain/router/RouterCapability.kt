package com.chori503.netpilot.domain.router

/**
 * Operations a concrete router/firmware combination has been verified to support.
 *
 * Adapters report capabilities from what they detect at runtime (model, firmware, account
 * privilege level), never from what the vendor documentation promises.
 */
enum class RouterCapability {
    READ_ROUTER_INFO,
    LIST_CONNECTED_DEVICES,
    READ_ACCESS_RULES,
    BLOCK_INTERNET,
    DENY_WIFI,
    TRAFFIC_STATISTICS,

    /** Per-device bandwidth limit / priority (QoS). Many ISP ONTs, incl. the HG8245W5-6T on
     *  Claro firmware, remove this; TP-Link/ASUS/MikroTik typically keep it. */
    LIMIT_BANDWIDTH,
}

data class RouterCapabilities(val supported: Set<RouterCapability>) {

    operator fun contains(capability: RouterCapability): Boolean = capability in supported

    fun missing(required: Set<RouterCapability>): Set<RouterCapability> = required - supported

    companion object {
        val NONE = RouterCapabilities(emptySet())
    }
}
