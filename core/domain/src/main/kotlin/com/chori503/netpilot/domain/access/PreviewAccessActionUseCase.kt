package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.ActiveRouterProvider
import com.chori503.netpilot.domain.router.RouterCapability
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import com.chori503.netpilot.domain.router.flatMap

/** Non-blocking issues the user should see in the confirmation dialog before acting. */
enum class AccessWarning {
    /** Randomized MAC: the device may rotate it and escape the rule. */
    RANDOMIZED_MAC,

    /** The router does not list the device right now; the MAC may be mistyped or stale. */
    NOT_SEEN_BY_ROUTER,

    /** Denying Wi-Fi to a cable-connected device has no effect on it. */
    WIRED_DEVICE,

    /** The router already is in the requested state; the action would change nothing. */
    ALREADY_IN_EFFECT,
}

/**
 * Everything the confirmation dialog needs. [blockedBy] is set when the action would be refused
 * (self, gateway, protected device, identity unknown) so the UI can explain it up front instead
 * of letting the user confirm something that will fail.
 */
data class AccessActionPreview(
    val action: AccessAction,
    val target: MacAddress,
    val device: ConnectedDevice?,
    val blockedBy: RouterError?,
    val warnings: Set<AccessWarning>,
)

class PreviewAccessActionUseCase(
    private val routerProvider: ActiveRouterProvider,
    private val lockoutGuard: SelfLockoutGuard,
) {

    suspend operator fun invoke(action: AccessAction, target: MacAddress): RouterResult<AccessActionPreview> {
        val adapter = routerProvider.activeRouter()?.adapter
            ?: return RouterResult.Failure(RouterError.NotAuthenticated)

        return adapter.getCapabilities().flatMap { capabilities ->
            val missing = capabilities.missing(
                setOf(action.requiredCapability, RouterCapability.READ_ACCESS_RULES, RouterCapability.LIST_CONNECTED_DEVICES),
            )
            if (missing.isNotEmpty()) return@flatMap RouterResult.Failure(RouterError.Unsupported(missing))

            adapter.getConnectedDevices().flatMap { devices ->
                adapter.getAccessRules().flatMap { rules ->
                    RouterResult.Success(buildPreview(action, target, devices, rules))
                }
            }
        }
    }

    private suspend fun buildPreview(
        action: AccessAction,
        target: MacAddress,
        devices: List<ConnectedDevice>,
        rules: List<AccessRule>,
    ): AccessActionPreview {
        val device = devices.firstOrNull { it.mac == target }
        val guardResult = lockoutGuard.check(action, target, devices)
        val warnings = buildSet {
            if (action.isRestrictive && target.isLocallyAdministered) add(AccessWarning.RANDOMIZED_MAC)
            if (device == null) add(AccessWarning.NOT_SEEN_BY_ROUTER)
            if (action == AccessAction.DENY_WIFI && device?.medium == ConnectionMedium.Wired) {
                add(AccessWarning.WIRED_DEVICE)
            }
            if ((AccessRule(target, action.ruleType) in rules) == action.ruleShouldExistAfter) {
                add(AccessWarning.ALREADY_IN_EFFECT)
            }
        }
        return AccessActionPreview(
            action = action,
            target = target,
            device = device,
            blockedBy = (guardResult as? RouterResult.Failure)?.error,
            warnings = warnings,
        )
    }
}
