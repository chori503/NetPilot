package com.chori503.netpilot.core.data.mapper

import com.chori503.netpilot.core.data.db.ActivityLogEntity
import com.chori503.netpilot.core.data.db.ManagedRuleEntity
import com.chori503.netpilot.core.data.db.ProtectedDeviceEntity
import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.access.ProtectedDevice
import com.chori503.netpilot.domain.activity.ActivityEntry
import com.chori503.netpilot.domain.activity.ActivityOutcome
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.model.RouterModel
import com.chori503.netpilot.domain.model.RouterVendor
import com.chori503.netpilot.domain.router.RouterId
import java.time.Instant

/*
 * Rows that no longer map to the domain (e.g. an enum value removed in a later version) are
 * skipped instead of crashing the screen that reads them.
 */

internal fun ProtectedDevice.toEntity() = ProtectedDeviceEntity(mac.value, label, addedAt.toEpochMilli())

internal fun ProtectedDeviceEntity.toDomain(): ProtectedDevice? =
    MacAddress.parse(mac)?.let { ProtectedDevice(it, label, Instant.ofEpochMilli(addedAtEpochMs)) }

internal fun AccessRule.toEntity(router: RouterId, appliedAt: Instant) =
    ManagedRuleEntity(router.value, mac.value, type.name, appliedAt.toEpochMilli())

internal fun ManagedRuleEntity.toDomain(): AccessRule? {
    val mac = MacAddress.parse(mac) ?: return null
    val type = enumValueOrNull<AccessRuleType>(ruleType) ?: return null
    return AccessRule(mac, type)
}

internal fun ActivityEntry.toEntity() = ActivityLogEntity(
    timestamp = timestamp.toEpochMilli(),
    routerId = routerId?.value,
    routerVendor = router?.vendor?.name,
    routerModel = router?.model,
    action = action.name,
    targetMac = target.value,
    errorCode = (outcome as? ActivityOutcome.Failed)?.errorCode,
)

internal fun ActivityLogEntity.toDomain(): ActivityEntry? {
    val action = enumValueOrNull<AccessAction>(action) ?: return null
    val target = MacAddress.parse(targetMac) ?: return null
    val vendor = routerVendor?.let { enumValueOrNull<RouterVendor>(it) ?: RouterVendor.OTHER }
    return ActivityEntry(
        timestamp = Instant.ofEpochMilli(timestamp),
        routerId = routerId?.let(::RouterId),
        router = if (vendor != null && routerModel != null) RouterModel(vendor, routerModel) else null,
        action = action,
        target = target,
        outcome = errorCode?.let(ActivityOutcome::Failed) ?: ActivityOutcome.Confirmed,
    )
}

private inline fun <reified T : Enum<T>> enumValueOrNull(name: String): T? =
    enumValues<T>().firstOrNull { it.name == name }
