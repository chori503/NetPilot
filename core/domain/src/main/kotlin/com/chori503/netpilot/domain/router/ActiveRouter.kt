package com.chori503.netpilot.domain.router

/** Identity of a router registered in NetPilot. Rules and history are scoped by it. */
@JvmInline
value class RouterId(val value: Long)

/**
 * @property isSimulated true for the debug-only demo router; the UI must label its data as
 *   simulated so it is never mistaken for a real network.
 */
data class ActiveRouter(
    val id: RouterId,
    val adapter: RouterAdapter,
    val isSimulated: Boolean = false,
)

/** Provides the router the user is currently managing, if an authenticated session exists. */
fun interface ActiveRouterProvider {
    fun activeRouter(): ActiveRouter?
}
