package com.chori503.netpilot.domain.model

enum class RouterVendor { HUAWEI, TP_LINK, ZTE, MIKROTIK, ASUS, OTHER }

/** Identifies which adapter implementation can talk to a router. */
data class RouterModel(
    val vendor: RouterVendor,
    val model: String,
)

data class RouterInfo(
    val model: RouterModel,
    val firmwareVersion: String?,
    val hardwareVersion: String?,
    val serialNumber: String?,
    val uptimeSeconds: Long?,
)

/**
 * Credentials live only in memory while a session is being established.
 * The password is a [CharArray] so callers can wipe it with [clear] after use.
 */
class RouterCredentials(
    val username: String,
    private val password: CharArray,
) {
    fun password(): CharArray = password.copyOf()

    fun clear() = password.fill('\u0000')

    override fun toString(): String = "RouterCredentials(username=$username, password=***)"
}
