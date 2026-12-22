package com.chori503.netpilot.di

import com.chori503.netpilot.domain.access.DetectRuleDriftUseCase
import com.chori503.netpilot.domain.access.ExecuteAccessActionUseCase
import com.chori503.netpilot.domain.access.ManagedRuleRepository
import com.chori503.netpilot.domain.access.PreviewAccessActionUseCase
import com.chori503.netpilot.domain.access.ProtectedDeviceSource
import com.chori503.netpilot.domain.access.SelfLockoutGuard
import com.chori503.netpilot.domain.activity.ActivityLogRepository
import com.chori503.netpilot.domain.devices.GetNetworkDevicesUseCase
import com.chori503.netpilot.domain.identification.DeviceIdentifier
import com.chori503.netpilot.domain.identification.OuiLookup
import com.chori503.netpilot.domain.network.LocalNetworkInfo
import com.chori503.netpilot.domain.router.ActiveRouterProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

/** The domain module is plain Kotlin without DI annotations, so its classes are wired here. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()

    @Provides
    fun provideDeviceIdentifier(ouiLookup: OuiLookup) = DeviceIdentifier(ouiLookup)

    @Provides
    fun provideLockoutGuard(localNetwork: LocalNetworkInfo, protectedDevices: ProtectedDeviceSource) =
        SelfLockoutGuard(localNetwork, protectedDevices)

    @Provides
    fun provideExecuteAccessAction(
        routerProvider: ActiveRouterProvider,
        guard: SelfLockoutGuard,
        managedRules: ManagedRuleRepository,
        activityLog: ActivityLogRepository,
        clock: Clock,
    ) = ExecuteAccessActionUseCase(routerProvider, guard, managedRules, activityLog, clock)

    @Provides
    fun providePreviewAccessAction(routerProvider: ActiveRouterProvider, guard: SelfLockoutGuard) =
        PreviewAccessActionUseCase(routerProvider, guard)

    @Provides
    fun provideGetNetworkDevices(
        routerProvider: ActiveRouterProvider,
        identifier: DeviceIdentifier,
        localNetwork: LocalNetworkInfo,
        protectedDevices: ProtectedDeviceSource,
        nicknames: com.chori503.netpilot.domain.devices.DeviceNicknameSource,
    ) = GetNetworkDevicesUseCase(routerProvider, identifier, localNetwork, protectedDevices, nicknames)

    @Provides
    fun provideDetectRuleDrift(routerProvider: ActiveRouterProvider, managedRules: ManagedRuleRepository) =
        DetectRuleDriftUseCase(routerProvider, managedRules)

    @Provides
    fun provideGetRouterInfo(routerProvider: ActiveRouterProvider) =
        com.chori503.netpilot.domain.overview.GetRouterInfoUseCase(routerProvider)
}
