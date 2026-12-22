package com.chori503.netpilot.core.security

import com.chori503.netpilot.domain.connection.RouterConnectionStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SecurityModule {
    @Binds
    abstract fun bindRouterConnectionStore(impl: EncryptedRouterConnectionStore): RouterConnectionStore
}
