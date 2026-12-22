package com.chori503.netpilot.domain.overview

import com.chori503.netpilot.domain.model.RouterInfo
import com.chori503.netpilot.domain.router.ActiveRouterProvider
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult

/** Reads the active router's identity (model, firmware when available). */
class GetRouterInfoUseCase(private val routerProvider: ActiveRouterProvider) {

    suspend operator fun invoke(): RouterResult<RouterInfo> {
        val router = routerProvider.activeRouter() ?: return RouterResult.Failure(RouterError.NotAuthenticated)
        return router.adapter.getRouterInfo()
    }
}
