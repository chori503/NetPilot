package com.chori503.netpilot.core.network

import com.chori503.netpilot.domain.network.LocalNetworkInfo
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class NetworkModule {
    @Binds
    abstract fun bindLocalNetworkInfo(impl: AndroidLocalNetworkInfo): LocalNetworkInfo
}
