package com.chori503.netpilot.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Holds no secrets: credentials are stored separately, encrypted with Android Keystore. */
@Database(
    entities = [
        ProtectedDeviceEntity::class,
        DeviceNicknameEntity::class,
        ManagedRuleEntity::class,
        ActivityLogEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class NetPilotDatabase : RoomDatabase() {
    abstract fun protectedDeviceDao(): ProtectedDeviceDao
    abstract fun deviceNicknameDao(): DeviceNicknameDao
    abstract fun managedRuleDao(): ManagedRuleDao
    abstract fun activityLogDao(): ActivityLogDao

    companion object {
        const val NAME = "netpilot.db"

        /** Adds the device_nicknames table; existing data (protected devices, history) is kept. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `device_nicknames` " +
                        "(`mac` TEXT NOT NULL, `nickname` TEXT NOT NULL, PRIMARY KEY(`mac`))",
                )
            }
        }
    }
}
