package com.chori503.netpilot.domain.compatibility

import com.chori503.netpilot.domain.model.RouterVendor

enum class SupportLevel {
    /** Verified end to end against a real unit. */
    TESTED,

    /** Implemented from the protocol but not yet verified on hardware. */
    EXPERIMENTAL,

    /** On the roadmap; not implemented yet. */
    PLANNED,
}

/** User-facing feature a router may or may not support. */
enum class RouterFeature {
    LIST_DEVICES,
    BLOCK_WIFI,
    BLOCK_INTERNET,
    BANDWIDTH_PRIORITY,
    PARENTAL_CONTROL,
}

data class SupportedRouter(
    val vendor: RouterVendor,
    val model: String,
    val level: SupportLevel,
    /** Features confirmed (TESTED) or expected (others) to work. */
    val features: Set<RouterFeature>,
    /** Short note, e.g. the ISP the unit was tested with. */
    val note: String? = null,
)

/**
 * Which routers NetPilot can manage and what each one supports. Honest about status: only what
 * has been verified is [SupportLevel.TESTED]. The order follows the integration priority.
 *
 * The tested Huawei entry reflects what its web UI actually exposes (full menu inspected): Wi-Fi
 * blocking and parental control yes; per-device bandwidth priority (QoS) and internet-only
 * blocking are absent on the Claro firmware.
 */
object RouterCompatibilityCatalog {

    val entries: List<SupportedRouter> = listOf(
        SupportedRouter(
            vendor = RouterVendor.HUAWEI,
            model = "HG8245W5-6T",
            level = SupportLevel.TESTED,
            features = setOf(RouterFeature.LIST_DEVICES, RouterFeature.BLOCK_WIFI, RouterFeature.PARENTAL_CONTROL),
            note = "Claro El Salvador. Sin QoS ni bloqueo solo-Internet en este firmware.",
        ),
        SupportedRouter(
            vendor = RouterVendor.HUAWEI,
            model = "Otros EchoLife HG8xxx",
            level = SupportLevel.EXPERIMENTAL,
            features = setOf(RouterFeature.LIST_DEVICES, RouterFeature.BLOCK_WIFI),
            note = "Mismo panel web; varía por firmware del ISP.",
        ),
        SupportedRouter(
            vendor = RouterVendor.TP_LINK,
            model = "Archer / EX / Deco",
            level = SupportLevel.PLANNED,
            features = setOf(RouterFeature.LIST_DEVICES, RouterFeature.BLOCK_WIFI, RouterFeature.BANDWIDTH_PRIORITY, RouterFeature.PARENTAL_CONTROL),
        ),
        SupportedRouter(
            vendor = RouterVendor.ZTE,
            model = "F6xx / H1xx",
            level = SupportLevel.PLANNED,
            features = setOf(RouterFeature.LIST_DEVICES, RouterFeature.BLOCK_WIFI, RouterFeature.PARENTAL_CONTROL),
        ),
        SupportedRouter(
            vendor = RouterVendor.MIKROTIK,
            model = "RouterOS",
            level = SupportLevel.PLANNED,
            features = setOf(RouterFeature.LIST_DEVICES, RouterFeature.BLOCK_WIFI, RouterFeature.BLOCK_INTERNET, RouterFeature.BANDWIDTH_PRIORITY),
        ),
        SupportedRouter(
            vendor = RouterVendor.ASUS,
            model = "RT / ZenWiFi",
            level = SupportLevel.PLANNED,
            features = setOf(RouterFeature.LIST_DEVICES, RouterFeature.BLOCK_WIFI, RouterFeature.BANDWIDTH_PRIORITY, RouterFeature.PARENTAL_CONTROL),
        ),
    )

    fun tested(): List<SupportedRouter> = entries.filter { it.level == SupportLevel.TESTED }
}
