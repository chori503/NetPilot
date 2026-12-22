package com.chori503.netpilot.di

import com.chori503.netpilot.core.network.JdkHttpTransport
import com.chori503.netpilot.core.network.RouterSessionManager
import com.chori503.netpilot.domain.connection.ConnectRouterUseCase
import com.chori503.netpilot.domain.connection.ForgetRouterUseCase
import com.chori503.netpilot.domain.connection.RouterAdapterProvider
import com.chori503.netpilot.domain.connection.RouterConnectionStore
import com.chori503.netpilot.domain.router.ActiveRouterProvider
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.router.huawei.HuaweiHg8245Adapter
import dagger.BindsOptionalOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

/** Marks the debug-only simulated adapter, injected as an Optional so release omits it. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DemoAdapter

@Module
@InstallIn(SingletonComponent::class)
object RouterModule {

    @Provides
    @Singleton
    fun provideAdapterProvider(): RouterAdapterProvider = RouterAdapterProvider { host, vendor ->
        when (vendor) {
            // Only Huawei is implemented today; other vendors fall back to the same adapter so the
            // user still gets a clear capability/auth error rather than a crash.
            else -> HuaweiHg8245Adapter(JdkHttpTransport(baseUrl = "http://${host.value}"))
        }
    }

    @Provides
    @Singleton
    @AppScope
    fun provideAppScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun provideSessionManager(
        store: RouterConnectionStore,
        adapterProvider: RouterAdapterProvider,
        @AppScope scope: CoroutineScope,
    ): RouterSessionManager = RouterSessionManager(store, adapterProvider, scope)

    @Provides
    fun provideActiveRouterProvider(manager: RouterSessionManager): ActiveRouterProvider = manager

    @Provides
    fun provideConnectRouter(adapterProvider: RouterAdapterProvider, store: RouterConnectionStore) =
        ConnectRouterUseCase(adapterProvider, store)

    @Provides
    fun provideForgetRouter(store: RouterConnectionStore) = ForgetRouterUseCase(store)
}

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppScope

@Module
@InstallIn(SingletonComponent::class)
abstract class DemoAdapterModule {
    /** Present only in debug (see src/debug DemoModule); absent in release. */
    @BindsOptionalOf
    @DemoAdapter
    abstract fun demoAdapter(): RouterAdapter
}
