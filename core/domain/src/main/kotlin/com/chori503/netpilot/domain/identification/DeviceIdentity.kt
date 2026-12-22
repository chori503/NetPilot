package com.chori503.netpilot.domain.identification

enum class DeviceType {
    PHONE,
    TABLET,
    COMPUTER,
    TV,
    STREAMING_DEVICE,
    GAME_CONSOLE,
    SMART_SPEAKER,
    CAMERA,
    PRINTER,
    WEARABLE,
    NETWORK_EQUIPMENT,
    SMART_HOME,
    UNKNOWN,
}

/** How the type was inferred. The UI marks anything below [HIGH] as "probable". */
enum class Confidence { HIGH, MEDIUM, LOW }

/**
 * Best-effort identity of a device. Nothing here is authoritative:
 * - [vendor] comes from the IEEE OUI registry and names the maker of the network chip, which is
 *   not always the device brand (e.g. an Intel Wi-Fi card inside a Dell laptop).
 * - [model] can only be read from the hostname the device announces; a MAC never encodes it.
 * - Randomized MACs carry no vendor at all.
 */
data class DeviceIdentity(
    val vendor: String?,
    val brand: String?,
    val model: String?,
    val type: DeviceType,
    val confidence: Confidence,
    val hasRandomizedMac: Boolean,
) {
    companion object {
        val UNKNOWN = DeviceIdentity(null, null, null, DeviceType.UNKNOWN, Confidence.LOW, hasRandomizedMac = false)
    }
}
