package com.chori503.netpilot.feature.connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chori503.netpilot.core.network.RouterSessionManager
import com.chori503.netpilot.di.DemoAdapter
import com.chori503.netpilot.domain.connection.ConnectRouterUseCase
import com.chori503.netpilot.domain.connection.RouterLoginInput
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.router.RouterAdapter
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Optional
import javax.inject.Inject

data class ConnectUiState(
    val host: String = "192.168.1.1",
    val username: String = "root",
    val password: String = "",
    val isConnecting: Boolean = false,
    val error: RouterError? = null,
    val hostError: Boolean = false,
) {
    val canSubmit: Boolean
        get() = !isConnecting && username.isNotBlank() && password.isNotEmpty()
}

@HiltViewModel
class ConnectRouterViewModel @Inject constructor(
    private val connectRouter: ConnectRouterUseCase,
    private val sessionManager: RouterSessionManager,
    @DemoAdapter private val demoAdapter: Optional<RouterAdapter>,
) : ViewModel() {

    private val _state = MutableStateFlow(ConnectUiState())
    val state: StateFlow<ConnectUiState> = _state.asStateFlow()

    /** The demo button only shows in debug builds, where the demo adapter is provided. */
    val demoAvailable: Boolean = demoAdapter.isPresent

    fun onHostChange(value: String) = _state.update { it.copy(host = value, hostError = false, error = null) }
    fun onUsernameChange(value: String) = _state.update { it.copy(username = value, error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun connect() {
        val current = _state.value
        val host = Ipv4Address.parse(current.host)
        if (host == null) {
            _state.update { it.copy(hostError = true) }
            return
        }
        _state.update { it.copy(isConnecting = true, error = null) }
        viewModelScope.launch {
            val input = RouterLoginInput(host, current.username.trim(), current.password.toCharArray())
            when (val result = connectRouter(input)) {
                is RouterResult.Success -> Unit // the session gate switches to the device list
                is RouterResult.Failure -> _state.update { it.copy(isConnecting = false, error = result.error) }
            }
        }
    }

    fun connectDemo() {
        demoAdapter.ifPresent(sessionManager::connectDemo)
    }
}
