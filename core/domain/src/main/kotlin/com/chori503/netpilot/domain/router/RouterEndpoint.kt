package com.chori503.netpilot.domain.router

import com.chori503.netpilot.domain.model.Ipv4Address

/**
 * Where a router's admin interface is reached. Cleartext HTTP is an explicit, per-router
 * choice because some ISP ONTs only serve their UI over HTTP on the LAN.
 */
data class RouterEndpoint(
    val host: Ipv4Address,
    val scheme: Scheme,
    val port: Int = scheme.defaultPort,
) {
    init {
        require(host.isPrivate) { "Router administration is restricted to private LAN addresses" }
        require(port in VALID_PORTS) { "Invalid port: $port" }
    }

    enum class Scheme(val defaultPort: Int) { HTTPS(443), HTTP(80) }

    private companion object {
        val VALID_PORTS = 1..65_535
    }
}
