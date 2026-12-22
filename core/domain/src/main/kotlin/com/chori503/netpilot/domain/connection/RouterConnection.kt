package com.chori503.netpilot.domain.connection

import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.model.RouterCredentials
import com.chori503.netpilot.domain.model.RouterVendor
import com.chori503.netpilot.domain.router.RouterAdapter
import kotlinx.coroutines.flow.Flow

/** Non-secret description of the router the user connected to. The password is never part of it. */
data class RouterRegistration(
    val host: Ipv4Address,
    val username: String,
    val vendor: RouterVendor,
)

/**
 * Persists the router the user connected to. The password is encrypted at rest (Android Keystore)
 * and kept apart from the ordinary database; this store is the only place it lives.
 */
interface RouterConnectionStore {
    /** Emits the current registration, or null when no router is configured. */
    fun observe(): Flow<RouterRegistration?>

    suspend fun current(): RouterRegistration?

    /** Encrypts and stores the password; [password] is the caller's to clear afterwards. */
    suspend fun save(registration: RouterRegistration, password: CharArray)

    /** Decrypts the stored password, or null if none. The caller must clear the returned array. */
    suspend fun loadPassword(): CharArray?

    /** Removes the registration and wipes the stored secret. */
    suspend fun clear()
}

/** Builds the vendor-specific adapter for a router reachable at [registration]'s host. */
fun interface RouterAdapterProvider {
    fun adapterFor(host: Ipv4Address, vendor: RouterVendor): RouterAdapter
}

/** The credentials entered on the login screen, before they are validated or stored. */
class RouterLoginInput(
    val host: Ipv4Address,
    val username: String,
    val password: CharArray,
    val vendor: RouterVendor = RouterVendor.HUAWEI,
) {
    fun credentials() = RouterCredentials(username, password.copyOf())

    fun registration() = RouterRegistration(host, username, vendor)
}
