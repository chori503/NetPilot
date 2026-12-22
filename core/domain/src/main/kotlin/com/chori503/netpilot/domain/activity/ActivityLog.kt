package com.chori503.netpilot.domain.activity

import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.model.RouterModel
import com.chori503.netpilot.domain.router.RouterId
import kotlinx.coroutines.flow.Flow
import java.time.Instant

data class ActivityEntry(
    val timestamp: Instant,
    val routerId: RouterId?,
    val router: RouterModel?,
    val action: AccessAction,
    val target: MacAddress,
    val outcome: ActivityOutcome,
)

sealed interface ActivityOutcome {
    data object Confirmed : ActivityOutcome

    /**
     * [errorCode] is a stable identifier (e.g. `NotConfirmed`), never a raw exception message,
     * which could carry tokens or URLs with credentials.
     */
    data class Failed(val errorCode: String) : ActivityOutcome
}

interface ActivityLogRepository {
    /**
     * Implementations must not throw: by the time an entry is recorded the router has already
     * been changed, and a storage failure must not be reported to the user as a router failure.
     */
    suspend fun record(entry: ActivityEntry)

    /** Most recent first. */
    fun observeRecent(limit: Int): Flow<List<ActivityEntry>>
}
