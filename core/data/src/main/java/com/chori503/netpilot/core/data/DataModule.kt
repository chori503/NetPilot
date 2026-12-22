package com.chori503.netpilot.core.data

import android.content.Context
import androidx.room.Room
import com.chori503.netpilot.core.data.db.ActivityLogDao
import com.chori503.netpilot.core.data.db.DeviceNicknameDao
import com.chori503.netpilot.core.data.db.ManagedRuleDao
import com.chori503.netpilot.core.data.db.NetPilotDatabase
import com.chori503.netpilot.core.data.db.ProtectedDeviceDao
import com.chori503.netpilot.core.data.identification.AssetOuiLookup
import com.chori503.netpilot.core.data.repository.RoomActivityLogRepository
import com.chori503.netpilot.core.data.repository.RoomDeviceNicknameRepository
import com.chori503.netpilot.core.data.repository.RoomManagedRuleRepository
import com.chori503.netpilot.core.data.repository.RoomProtectedDeviceRepository
import com.chori503.netpilot.domain.access.ManagedRuleRepository
import com.chori503.netpilot.domain.access.ProtectedDeviceRepository
import com.chori503.netpilot.domain.access.ProtectedDeviceSource
import com.chori503.netpilot.domain.activity.ActivityLogRepository
import com.chori503.netpilot.domain.devices.DeviceNicknameRepository
import com.chori503.netpilot.domain.devices.DeviceNicknameSource
import com.chori503.netpilot.domain.identification.OuiLookup
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NetPilotDatabase =
        Room.databaseBuilder(context, NetPilotDatabase::class.java, NetPilotDatabase.NAME)
            .addMigrations(NetPilotDatabase.MIGRATION_1_2)
            .build()

    @Provides
    fun provideProtectedDeviceDao(db: NetPilotDatabase): ProtectedDeviceDao = db.protectedDeviceDao()

    @Provides
    fun provideDeviceNicknameDao(db: NetPilotDatabase): DeviceNicknameDao = db.deviceNicknameDao()

    @Provides
    fun provideManagedRuleDao(db: NetPilotDatabase): ManagedRuleDao = db.managedRuleDao()

    @Provides
    fun provideActivityLogDao(db: NetPilotDatabase): ActivityLogDao = db.activityLogDao()
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindProtectedDevices(impl: RoomProtectedDeviceRepository): ProtectedDeviceRepository

    @Binds
    abstract fun bindProtectedDeviceSource(impl: ProtectedDeviceRepository): ProtectedDeviceSource

    @Binds
    @Singleton
    abstract fun bindDeviceNicknames(impl: RoomDeviceNicknameRepository): DeviceNicknameRepository

    @Binds
    abstract fun bindDeviceNicknameSource(impl: DeviceNicknameRepository): DeviceNicknameSource

    @Binds
    @Singleton
    abstract fun bindManagedRules(impl: RoomManagedRuleRepository): ManagedRuleRepository

    @Binds
    @Singleton
    abstract fun bindActivityLog(impl: RoomActivityLogRepository): ActivityLogRepository

    @Binds
    abstract fun bindOuiLookup(impl: AssetOuiLookup): OuiLookup
}
