package com.chori503.netpilot.domain.identification

import com.chori503.netpilot.domain.model.MacAddress

/** Resolves the registered vendor of a MAC's OUI. Returns null for unknown or randomized MACs. */
fun interface OuiLookup {
    suspend fun vendorFor(mac: MacAddress): String?
}

/**
 * Combines the OUI vendor and the announced hostname into a [DeviceIdentity].
 * The hostname wins for type and model (it is device-specific); the vendor fills the brand and,
 * for single-category makers (e.g. Nintendo), the type.
 */
class DeviceIdentifier(private val ouiLookup: OuiLookup) {

    suspend fun identify(mac: MacAddress, hostname: String?): DeviceIdentity {
        val randomized = mac.isLocallyAdministered
        val vendor = if (randomized) null else ouiLookup.vendorFor(mac)
        val vendorRule = vendor?.lowercase()?.let { name -> VENDOR_RULES.firstOrNull { it.keyword in name } }
        val hostnameMatch = hostname?.takeIf(String::isNotBlank)?.let(::matchHostname)

        val brand = hostnameMatch?.rule?.brand ?: vendorRule?.brand
        return when {
            hostnameMatch != null -> DeviceIdentity(
                vendor = vendor,
                brand = brand,
                model = hostnameMatch.model,
                type = hostnameMatch.rule.type,
                confidence = Confidence.HIGH,
                hasRandomizedMac = randomized,
            )
            vendorRule != null && vendorRule.type != DeviceType.UNKNOWN -> DeviceIdentity(
                vendor = vendor,
                brand = brand,
                model = null,
                type = vendorRule.type,
                confidence = vendorRule.confidence,
                hasRandomizedMac = false,
            )
            // iOS 14+ and Android 10+ randomize the MAC by default; laptops rarely do.
            randomized -> DeviceIdentity(null, null, null, DeviceType.PHONE, Confidence.LOW, hasRandomizedMac = true)
            else -> DeviceIdentity(vendor, brand, null, DeviceType.UNKNOWN, Confidence.LOW, hasRandomizedMac = false)
        }
    }

    private data class HostnameMatch(val rule: HostnameRule, val model: String?)

    private fun matchHostname(hostname: String): HostnameMatch? {
        for (rule in HOSTNAME_RULES) {
            val match = rule.pattern.find(hostname) ?: continue
            val model = rule.model ?: modelGroup(match)?.let(::prettifyModel)
            return HostnameMatch(rule, model)
        }
        return null
    }

    private fun modelGroup(match: MatchResult): String? =
        runCatching { match.groups["model"]?.value }.getOrNull()

    private fun prettifyModel(raw: String): String =
        raw.split('-', '_', ' ')
            .filter(String::isNotEmpty)
            .joinToString(" ") { part -> part.replaceFirstChar(Char::uppercaseChar) }
}
