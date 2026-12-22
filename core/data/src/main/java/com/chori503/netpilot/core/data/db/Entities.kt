package com.chori503.netpilot.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "protected_devices")
data class ProtectedDeviceEntity(
    @PrimaryKey val mac: String,
    val label: String,
    @ColumnInfo(name = "added_at") val addedAtEpochMs: Long,
)

@Entity(tableName = "device_nicknames")
data class DeviceNicknameEntity(
    @PrimaryKey val mac: String,
    val nickname: String,
)

@Entity(tableName = "managed_rules", primaryKeys = ["router_id", "mac", "rule_type"])
data class ManagedRuleEntity(
    @ColumnInfo(name = "router_id") val routerId: Long,
    val mac: String,
    @ColumnInfo(name = "rule_type") val ruleType: String,
    @ColumnInfo(name = "applied_at") val appliedAtEpochMs: Long,
)

/** Enum values are stored by name so reordering enums never corrupts history. */
@Entity(tableName = "activity_log", indices = [Index("timestamp")])
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    @ColumnInfo(name = "router_id") val routerId: Long?,
    @ColumnInfo(name = "router_vendor") val routerVendor: String?,
    @ColumnInfo(name = "router_model") val routerModel: String?,
    val action: String,
    @ColumnInfo(name = "target_mac") val targetMac: String,
    /** Null when the action was confirmed. */
    @ColumnInfo(name = "error_code") val errorCode: String?,
)
