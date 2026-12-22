package com.chori503.netpilot.feature.router

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chori503.netpilot.domain.devices.GetNetworkDevicesUseCase
import com.chori503.netpilot.domain.model.RouterModel
import com.chori503.netpilot.domain.overview.GetRouterInfoUseCase
import com.chori503.netpilot.domain.router.RouterCapabilities
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RouterUiState(
    val isLoading: Boolean = true,
    val model: RouterModel? = null,
    val firmware: String? = null,
    val capabilities: RouterCapabilities = RouterCapabilities.NONE,
    val isSimulated: Boolean = false,
    val error: RouterError? = null,
) {
    val hasNoRouter: Boolean get() = error == RouterError.NotAuthenticated
}

@HiltViewModel
class RouterViewModel @Inject constructor(
    private val getRouterInfo: GetRouterInfoUseCase,
    private val getNetworkDevices: GetNetworkDevicesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(RouterUiState())
    val state: StateFlow<RouterUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            when (val info = getRouterInfo()) {
                is RouterResult.Success -> _state.update { it.copy(model = info.value.model, firmware = info.value.firmwareVersion) }
                is RouterResult.Failure -> _state.update { it.copy(error = info.error) }
            }
            // Capabilities and simulated flag come from the device snapshot.
            when (val snapshot = getNetworkDevices()) {
                is RouterResult.Success -> _state.update {
                    it.copy(isLoading = false, capabilities = snapshot.value.capabilities, isSimulated = snapshot.value.isSimulated, error = null)
                }
                is RouterResult.Failure -> _state.update { it.copy(isLoading = false) }
            }
        }
    }
}
