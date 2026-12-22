package com.chori503.netpilot.core.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import com.chori503.netpilot.domain.connection.RouterConnectionStore
import com.chori503.netpilot.domain.connection.RouterRegistration
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.model.RouterVendor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores the router registration. The password is encrypted with a Keystore-backed key
 * ([KeystoreSecretCipher]) and only the ciphertext is written to preferences; the host, username
 * and vendor are non-secret. This file is the single home of the router password.
 */
@Singleton
class EncryptedRouterConnectionStore @Inject constructor(
    @param:ApplicationContext context: Context,
) : RouterConnectionStore {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val cipher = KeystoreSecretCipher(KEY_ALIAS)

    override fun observe(): Flow<RouterRegistration?> = callbackFlow {
        trySend(readRegistration())
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(readRegistration()) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate()

    override suspend fun current(): RouterRegistration? = readRegistration()

    override suspend fun save(registration: RouterRegistration, password: CharArray) {
        val bytes = password.toByteArrayUtf8()
        val blob = try {
            cipher.encrypt(bytes)
        } finally {
            bytes.fill(0)
        }
        prefs.edit()
            .putString(KEY_HOST, registration.host.value)
            .putString(KEY_USER, registration.username)
            .putString(KEY_VENDOR, registration.vendor.name)
            .putString(KEY_PASS, Base64.encodeToString(blob, Base64.NO_WRAP))
            .commit()
    }

    override suspend fun loadPassword(): CharArray? {
        val encoded = prefs.getString(KEY_PASS, null) ?: return null
        val plaintext = cipher.decrypt(Base64.decode(encoded, Base64.NO_WRAP)) ?: return null
        return try {
            String(plaintext, Charsets.UTF_8).toCharArray()
        } finally {
            plaintext.fill(0)
        }
    }

    override suspend fun clear() {
        prefs.edit().clear().commit()
    }

    private fun readRegistration(): RouterRegistration? {
        val host = prefs.getString(KEY_HOST, null)?.let(Ipv4Address::parse) ?: return null
        val username = prefs.getString(KEY_USER, null) ?: return null
        val vendor = prefs.getString(KEY_VENDOR, null)
            ?.let { name -> RouterVendor.entries.firstOrNull { it.name == name } }
            ?: RouterVendor.OTHER
        return RouterRegistration(host, username, vendor)
    }

    private fun CharArray.toByteArrayUtf8(): ByteArray = String(this).toByteArray(Charsets.UTF_8)

    private companion object {
        const val PREFS = "netpilot_router_connection"
        const val KEY_ALIAS = "netpilot_router_credential_key"
        const val KEY_HOST = "host"
        const val KEY_USER = "username"
        const val KEY_VENDOR = "vendor"
        const val KEY_PASS = "password_blob"
    }
}
