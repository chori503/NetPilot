package com.chori503.netpilot.domain.model

/**
 * Hardware address in canonical `AA:BB:CC:DD:EE:FF` form.
 *
 * Every access rule is keyed by MAC, so parsing is strict: one malformed value would produce a
 * rule the router silently ignores or rejects.
 */
@JvmInline
value class MacAddress private constructor(val value: String) {

    /**
     * Android 10+, iOS 14+ and Windows randomize the MAC per network (and may rotate it).
     * A rule keyed on a randomized MAC stops matching when the device rotates its address, so
     * the UI must warn before the user relies on it as a persistent block.
     */
    val isLocallyAdministered: Boolean
        get() = firstOctet() and LOCALLY_ADMINISTERED_BIT != 0

    val isMulticast: Boolean
        get() = firstOctet() and MULTICAST_BIT != 0

    /** First three octets, used to look up the vendor (OUI). Meaningless for randomized MACs. */
    val oui: String
        get() = value.substring(0, OUI_LENGTH)

    private fun firstOctet(): Int = value.substring(0, 2).toInt(HEX_RADIX)

    override fun toString(): String = value

    companion object {
        private const val OCTET_COUNT = 6
        private const val HEX_RADIX = 16
        private const val OUI_LENGTH = 8
        private const val LOCALLY_ADMINISTERED_BIT = 0x02
        private const val MULTICAST_BIT = 0x01
        private val HEX_OCTET = Regex("[0-9A-Fa-f]{2}")
        private val SEPARATORS = charArrayOf(':', '-')

        /** Accepts `:`/`-` separated or bare 12-digit forms. Returns null for anything else. */
        fun parse(raw: String): MacAddress? {
            val trimmed = raw.trim()
            val octets = if (trimmed.any { it in SEPARATORS }) {
                trimmed.split(*SEPARATORS)
            } else {
                trimmed.chunked(2)
            }
            if (octets.size != OCTET_COUNT || !octets.all { HEX_OCTET.matches(it) }) return null
            val canonical = octets.joinToString(":") { it.uppercase() }
            if (canonical == "00:00:00:00:00:00") return null
            return MacAddress(canonical)
        }
    }
}
