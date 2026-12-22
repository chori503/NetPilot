package com.chori503.netpilot.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chori503.netpilot.domain.devices.GetNetworkDevicesUseCase
import com.chori503.netpilot.domain.devices.NetworkSnapshot
import com.chori503.netpilot.domain.model.RouterModel
import com.chori503.netpilot.domain.overview.GetRouterInfoUseCase
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val model: RouterModel? = null,
    val firmware: String? = null,
    val snapshot: NetworkSnapshot? = null,
    val error: RouterError? = null,
) {
    val online: Int get() = snapshot?.devices?.count { it.connection.isOnline } ?: 0
    val total: Int get() = snapshot?.devices?.size ?: 0
    val blocked: Int get() = snapshot?.devices?.count { it.activeRules.isNotEmpty() } ?: 0
    val isSimulated: Boolean get() = snapshot?.isSimulated == true
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getNetworkDevices: GetNetworkDevicesUseCase,
    private val getRouterInfo: GetRouterInfoUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            when (val info = getRouterInfo()) {
                is RouterResult.Success -> _state.update { it.copy(model = info.value.model, firmware = info.value.firmwareVersion) }
                is RouterResult.Failure -> Unit
            }
            when (val devices = getNetworkDevices()) {
                is RouterResult.Success -> _state.update { it.copy(isLoading = false, snapshot = devices.value, error = null) }
                is RouterResult.Failure -> _state.update { it.copy(isLoading = false, error = devices.error) }
            }
        }
    }
}
