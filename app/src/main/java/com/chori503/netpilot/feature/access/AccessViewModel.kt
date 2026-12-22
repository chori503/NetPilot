package com.chori503.netpilot.feature.access

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.access.DetectRuleDriftUseCase
import com.chori503.netpilot.domain.access.ExecuteAccessActionUseCase
import com.chori503.netpilot.domain.devices.GetNetworkDevicesUseCase
import com.chori503.netpilot.domain.devices.NetworkDevice
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccessUiState(
    val isLoading: Boolean = true,
    val blocked: List<NetworkDevice> = emptyList(),
    val missingRuleCount: Int = 0,
    val loadError: RouterError? = null,
    val runningFor: MacAddress? = null,
) {
    val hasNoRouter: Boolean get() = loadError == RouterError.NotAuthenticated
}

sealed interface AccessEvent {
    data class Unblocked(val name: String) : AccessEvent
    data class Failed(val error: RouterError) : AccessEvent
}

@HiltViewModel
class AccessViewModel @Inject constructor(
    private val getNetworkDevices: GetNetworkDevicesUseCase,
    private val executeAccessAction: ExecuteAccessActionUseCase,
    private val detectDrift: DetectRuleDriftUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(AccessUiState())
    val state: StateFlow<AccessUiState> = _state.asStateFlow()

    private val _events = Channel<AccessEvent>(Channel.BUFFERED)
    val events: Flow<AccessEvent> = _events.receiveAsFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            when (val result = getNetworkDevices()) {
                is RouterResult.Success -> _state.update {
                    it.copy(
                        isLoading = false,
                        blocked = result.value.devices.filter { device -> device.activeRules.isNotEmpty() },
                        loadError = null,
                    )
                }
                is RouterResult.Failure -> _state.update { it.copy(isLoading = false, loadError = result.error) }
            }
            when (val drift = detectDrift()) {
                is RouterResult.Success -> _state.update { it.copy(missingRuleCount = drift.value.missing.size) }
                is RouterResult.Failure -> Unit
            }
        }
    }

    fun unblock(device: NetworkDevice, name: String) {
        if (_state.value.runningFor != null) return
        val action = when {
            AccessRuleType.WIFI_DENY in device.activeRules -> AccessAction.ALLOW_WIFI
            else -> AccessAction.UNBLOCK_INTERNET
        }
        viewModelScope.launch {
            _state.update { it.copy(runningFor = device.connection.mac) }
            val result = executeAccessAction(action, device.connection.mac)
            _state.update { it.copy(runningFor = null) }
            when (result) {
                is RouterResult.Success -> _events.send(AccessEvent.Unblocked(name))
                is RouterResult.Failure -> _events.send(AccessEvent.Failed(result.error))
            }
            refresh()
        }
    }
}
