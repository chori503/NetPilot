package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.router.ActiveRouterProvider
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import com.chori503.netpilot.domain.router.flatMap

/**
 * @property missing rules NetPilot applied that are no longer on the router: the blocked device
 *   has regained access without the user knowing.
 * @property unmanaged rules on the router that NetPilot did not create (e.g. added from the web
 *   UI). Informational; they can be adopted.
 */
data class RuleDrift(
    val missing: Set<AccessRule>,
    val unmanaged: Set<AccessRule>,
) {
    val hasMissingRules: Boolean
        get() = missing.isNotEmpty()
}

class DetectRuleDriftUseCase(
    private val routerProvider: ActiveRouterProvider,
    private val managedRules: ManagedRuleRepository,
) {

    suspend operator fun invoke(): RouterResult<RuleDrift> {
        val router = routerProvider.activeRouter()
            ?: return RouterResult.Failure(RouterError.NotAuthenticated)

        return router.adapter.getCapabilities().flatMap { capabilities ->
            if (RouterCapability.READ_ACCESS_RULES !in capabilities) {
                return@flatMap RouterResult.Failure(RouterError.Unsupported(setOf(RouterCapability.READ_ACCESS_RULES)))
            }
            router.adapter.getAccessRules().flatMap { rules ->
                val actual = rules.toSet()
                val expected = managedRules.rulesFor(router.id)
                RouterResult.Success(RuleDrift(missing = expected - actual, unmanaged = actual - expected))
            }
        }
    }
}
