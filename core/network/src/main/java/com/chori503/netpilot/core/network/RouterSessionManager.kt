package com.chori503.netpilot.core.network

import com.chori503.netpilot.domain.connection.RouterAdapterProvider
import com.chori503.netpilot.domain.connection.RouterConnectionStore
import com.chori503.netpilot.domain.connection.RouterRegistration
import com.chori503.netpilot.domain.model.RouterCredentials
import com.chori503.netpilot.domain.router.ActiveRouter
import com.chori503.netpilot.domain.router.ActiveRouterProvider
import com.chori503.netpilot.domain.router.RouterId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Single source of truth for the router session. It builds the real adapter from whatever the
 * user saved in the secure store, and exposes it both as an observable state (for the UI gate
 * that shows the login screen when nothing is connected) and as the synchronous
 * [ActiveRouterProvider] the use cases depend on.
 *
 * A debug-only in-memory demo session takes precedence when set, so the app can run on an
 * emulator with no real router.
 */
class RouterSessionManager(
    private val store: RouterConnectionStore,
    private val adapterProvider: RouterAdapterProvider,
    scope: CoroutineScope,
) : ActiveRouterProvider {

    private val fromStore = MutableStateFlow<ActiveRouter?>(null)
    private val demoOverride = MutableStateFlow<ActiveRouter?>(null)

    private val _activeRouter = MutableStateFlow<ActiveRouter?>(null)
    val activeRouter: StateFlow<ActiveRouter?> = _activeRouter

    /** False until the saved registration has been read once, so the UI can show a loading gate
     *  instead of flashing the login screen over an already-connected router. */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded

    init {
        store.observe()
            .onEach { registration ->
                fromStore.value = registration?.let(::buildRealRouter)
                _loaded.value = true
            }
            .launchIn(scope)
        combine(demoOverride, fromStore) { demo, real -> demo ?: real }
            .onEach { _activeRouter.value = it }
            .launchIn(scope)
    }

    override fun activeRouter(): ActiveRouter? = _activeRouter.value

    /** Debug-only: run against a simulated router without saving anything. */
    fun connectDemo(adapter: com.chori503.netpilot.domain.router.RouterAdapter) {
        demoOverride.value = ActiveRouter(DEMO_ROUTER_ID, adapter, isSimulated = true)
        _loaded.value = true
    }

    fun disconnectDemo() {
        demoOverride.value = null
    }

    private fun buildRealRouter(registration: RouterRegistration): ActiveRouter {
        val adapter = AutoLoginRouterAdapter(
            delegate = adapterProvider.adapterFor(registration.host, registration.vendor),
            credentials = {
                store.loadPassword()?.let { password -> RouterCredentials(registration.username, password) }
            },
        )
        return ActiveRouter(REAL_ROUTER_ID, adapter, isSimulated = false)
    }

    private companion object {
        val REAL_ROUTER_ID = RouterId(1)
        val DEMO_ROUTER_ID = RouterId(-1)
    }
}
