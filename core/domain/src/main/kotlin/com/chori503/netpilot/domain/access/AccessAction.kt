package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.router.RouterCapability

enum class AccessAction(
    val ruleType: AccessRuleType,
    val requiredCapability: RouterCapability,
    val ruleShouldExistAfter: Boolean,
) {
    BLOCK_INTERNET(AccessRuleType.INTERNET_BLOCK, RouterCapability.BLOCK_INTERNET, ruleShouldExistAfter = true),
    UNBLOCK_INTERNET(AccessRuleType.INTERNET_BLOCK, RouterCapability.BLOCK_INTERNET, ruleShouldExistAfter = false),
    DENY_WIFI(AccessRuleType.WIFI_DENY, RouterCapability.DENY_WIFI, ruleShouldExistAfter = true),
    ALLOW_WIFI(AccessRuleType.WIFI_DENY, RouterCapability.DENY_WIFI, ruleShouldExistAfter = false),
    ;

    /** Adding a block rule restricts access; removing one can never lock anyone out. */
    val isRestrictive: Boolean
        get() = ruleShouldExistAfter

    /** The action that undoes this one. */
    val inverse: AccessAction
        get() = when (this) {
            BLOCK_INTERNET -> UNBLOCK_INTERNET
            UNBLOCK_INTERNET -> BLOCK_INTERNET
            DENY_WIFI -> ALLOW_WIFI
            ALLOW_WIFI -> DENY_WIFI
        }
}
