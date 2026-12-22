package com.chori503.netpilot.domain.access

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.router.RouterId

/**
 * Rules NetPilot applied and confirmed on each router. The router stays the source of truth for
 * enforcement; this record only lets the app notice when a rule disappears (e.g. after a
 * firmware update or a factory reset pushed by the ISP).
 */
interface ManagedRuleRepository {
    suspend fun rulesFor(router: RouterId): Set<AccessRule>

    suspend fun markApplied(router: RouterId, rule: AccessRule)

    suspend fun markRemoved(router: RouterId, rule: AccessRule)
}
