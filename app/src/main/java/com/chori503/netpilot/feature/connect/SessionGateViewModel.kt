package com.chori503.netpilot.feature.connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chori503.netpilot.core.network.RouterSessionManager
import com.chori503.netpilot.domain.connection.ForgetRouterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SessionState {
    data object Loading : SessionState
    data object Disconnected : SessionState
    data class Connected(val isSimulated: Boolean) : SessionState
}

@HiltViewModel
class SessionGateViewModel @Inject constructor(
    private val sessionManager: RouterSessionManager,
    private val forgetRouter: ForgetRouterUseCase,
) : ViewModel() {

    val state: StateFlow<SessionState> = combine(sessionManager.loaded, sessionManager.activeRouter) { loaded, router ->
        when {
            !loaded -> SessionState.Loading
            router == null -> SessionState.Disconnected
            else -> SessionState.Connected(router.isSimulated)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SessionState.Loading)

    fun forget() {
        viewModelScope.launch {
            sessionManager.disconnectDemo()
            forgetRouter()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
