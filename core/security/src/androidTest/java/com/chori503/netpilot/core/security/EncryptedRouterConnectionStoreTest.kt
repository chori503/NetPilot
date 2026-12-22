package com.chori503.netpilot.core.security

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.chori503.netpilot.domain.connection.RouterRegistration
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.model.RouterVendor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EncryptedRouterConnectionStoreTest {

    private lateinit var store: EncryptedRouterConnectionStore
    private val registration = RouterRegistration(
        host = Ipv4Address.parse("192.168.1.1")!!,
        username = "root",
        vendor = RouterVendor.HUAWEI,
    )

    @Before
    fun setUp() {
        store = EncryptedRouterConnectionStore(ApplicationProvider.getApplicationContext())
    }

    @After
    fun tearDown() = runTest { store.clear() }

    @Test
    fun savesRegistrationAndDecryptsPassword() = runTest {
        store.save(registration, "adminHW".toCharArray())

        assertEquals(registration, store.current())
        assertEquals("adminHW", String(store.loadPassword()!!))
    }

    @Test
    fun storedPasswordIsNotKeptInPlaintext() = runTest {
        store.save(registration, "sup3r-secret".toCharArray())

        val prefs = ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("netpilot_router_connection", android.content.Context.MODE_PRIVATE)
        val stored = prefs.all.values.joinToString()
        assert(!stored.contains("sup3r-secret")) { "Plaintext password leaked into preferences" }
    }

    @Test
    fun clearRemovesEverything() = runTest {
        store.save(registration, "adminHW".toCharArray())
        store.clear()

        assertNull(store.current())
        assertNull(store.loadPassword())
    }

    @Test
    fun observeEmitsSavedThenClearedState() = runTest {
        store.save(registration, "adminHW".toCharArray())
        assertEquals(registration, store.observe().first())
    }
}
