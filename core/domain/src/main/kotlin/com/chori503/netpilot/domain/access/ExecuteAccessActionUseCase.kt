package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.activity.ActivityEntry
import com.chori503.netpilot.domain.activity.ActivityLogRepository
import com.chori503.netpilot.domain.activity.ActivityOutcome
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.ActiveRouter
import com.chori503.netpilot.domain.router.ActiveRouterProvider
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import com.chori503.netpilot.domain.router.code
import com.chori503.netpilot.domain.router.flatMap
import kotlinx.coroutines.delay
import java.time.Clock
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Routers often apply filter changes asynchronously (the config is committed to flash and the
 * filter reloaded), so the rule list is polled a few times before declaring failure.
 */
data class VerificationPolicy(
    val attempts: Int = 3,
    val interval: Duration = 1.seconds,
) {
    init {
        require(attempts >= 1) { "At least one verification attempt is required" }
    }
}

/**
 * Applies an access-control change and only reports success once the router's own rule list
 * reflects it:
 * validate → check capabilities → lockout guard → execute → re-read state → confirm →
 * remember managed rule → record in history.
 *
 * Undo is the same call with [AccessAction.inverse].
 */
class ExecuteAccessActionUseCase(
    private val routerProvider: ActiveRouterProvider,
    private val lockoutGuard: SelfLockoutGuard,
    private val managedRules: ManagedRuleRepository,
    private val activityLog: ActivityLogRepository,
    private val clock: Clock,
    private val verification: VerificationPolicy = VerificationPolicy(),
) {

    suspend operator fun invoke(action: AccessAction, target: MacAddress): RouterResult<Unit> {
        val router = routerProvider.activeRouter()
        val result = if (router == null) {
            RouterResult.Failure(RouterError.NotAuthenticated)
        } else {
            execute(router, action, target)
        }
        activityLog.record(
            ActivityEntry(
                timestamp = Instant.now(clock),
                routerId = router?.id,
                router = router?.adapter?.model,
                action = action,
                target = target,
                outcome = result.toOutcome(),
            ),
        )
        return result
    }

    private suspend fun execute(router: ActiveRouter, action: AccessAction, target: MacAddress): RouterResult<Unit> {
        if (target.isMulticast) {
            return RouterResult.Failure(RouterError.InvalidArgument("Multicast MAC cannot be a device"))
        }
        val adapter = router.adapter
        val rule = AccessRule(target, action.ruleType)
        return requireCapabilities(adapter, action)
            .flatMap { checkLockout(adapter, action, target) }
            .flatMap {
                if (action.ruleShouldExistAfter) adapter.addAccessRule(rule) else adapter.removeAccessRule(rule)
            }
            .flatMap { confirm(adapter, rule, action.ruleShouldExistAfter) }
            .flatMap {
                if (action.ruleShouldExistAfter) {
                    managedRules.markApplied(router.id, rule)
                } else {
                    managedRules.markRemoved(router.id, rule)
                }
                RouterResult.Success(Unit)
            }
    }

    /**
     * Reading rules is required so the change can be confirmed; restrictive actions also need the
     * device list so the lockout guard can identify this phone.
     */
    private suspend fun requireCapabilities(adapter: RouterAdapter, action: AccessAction): RouterResult<Unit> =
        adapter.getCapabilities().flatMap { capabilities ->
            val required = buildSet {
                add(action.requiredCapability)
                add(RouterCapability.READ_ACCESS_RULES)
                if (action.isRestrictive) add(RouterCapability.LIST_CONNECTED_DEVICES)
            }
            val missing = capabilities.missing(required)
            if (missing.isEmpty()) {
                RouterResult.Success(Unit)
            } else {
                RouterResult.Failure(RouterError.Unsupported(missing))
            }
        }

    private suspend fun checkLockout(adapter: RouterAdapter, action: AccessAction, target: MacAddress): RouterResult<Unit> {
        if (!action.isRestrictive) return RouterResult.Success(Unit)
        return adapter.getConnectedDevices().flatMap { devices -> lockoutGuard.check(action, target, devices) }
    }

    private suspend fun confirm(adapter: RouterAdapter, rule: AccessRule, shouldExist: Boolean): RouterResult<Unit> {
        var present = !shouldExist
        repeat(verification.attempts) { attempt ->
            if (attempt > 0) delay(verification.interval)
            when (val rules = adapter.getAccessRules()) {
                is RouterResult.Failure -> return rules
                is RouterResult.Success -> {
                    present = rule in rules.value
                    if (present == shouldExist) return RouterResult.Success(Unit)
                }
            }
        }
        return RouterResult.Failure(RouterError.NotConfirmed(expected = rule, present = present))
    }

    private fun RouterResult<Unit>.toOutcome(): ActivityOutcome = when (this) {
        is RouterResult.Success -> ActivityOutcome.Confirmed
        is RouterResult.Failure -> ActivityOutcome.Failed(error.code)
    }
}
