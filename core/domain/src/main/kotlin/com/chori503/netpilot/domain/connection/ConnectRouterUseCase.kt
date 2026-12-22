package com.chori503.netpilot.domain.connection

import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult

/**
 * Validates the entered credentials against the real router before saving them, so a wrong
 * password is reported immediately instead of being stored and failing silently later.
 *
 * On success the password is encrypted and persisted; on failure nothing is stored.
 */
class ConnectRouterUseCase(
    private val adapterProvider: RouterAdapterProvider,
    private val store: RouterConnectionStore,
) {

    suspend operator fun invoke(input: RouterLoginInput): RouterResult<Unit> {
        val adapter = adapterProvider.adapterFor(input.host, input.vendor)
        val credentials = input.credentials()
        val result = try {
            adapter.authenticate(credentials)
        } finally {
            credentials.clear()
        }

        return when (result) {
            is RouterResult.Failure -> result
            is RouterResult.Success -> {
                store.save(input.registration(), input.password)
                adapter.logout()
                RouterResult.Success(Unit)
            }
        }
    }
}

/** Removes the saved router and its stored password. */
class ForgetRouterUseCase(private val store: RouterConnectionStore) {
    suspend operator fun invoke() = store.clear()
}
