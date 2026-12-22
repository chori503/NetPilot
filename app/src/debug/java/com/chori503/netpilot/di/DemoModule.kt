package com.chori503.netpilot.di

import com.chori503.netpilot.domain.network.LocalNetworkInfo
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.router.demo.DemoRouterAdapter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Debug-only: makes the simulated router available to the login screen's "demo" button. */
@Module
@InstallIn(SingletonComponent::class)
object DemoModule {
    @Provides
    @DemoAdapter
    fun provideDemoAdapter(localNetwork: LocalNetworkInfo): RouterAdapter = DemoRouterAdapter(localNetwork)
}
