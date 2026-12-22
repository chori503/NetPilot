package com.chori503.netpilot.feature.monitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chori503.netpilot.domain.devices.GetNetworkDevicesUseCase
import com.chori503.netpilot.domain.monitor.NetworkStats
import com.chori503.netpilot.domain.monitor.NetworkStatsCalculator
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.RouterResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MonitorUiState(
    val isLoading: Boolean = true,
    val stats: NetworkStats? = null,
    val isSimulated: Boolean = false,
    val error: RouterError? = null,
) {
    val hasNoRouter: Boolean get() = error == RouterError.NotAuthenticated
}

@HiltViewModel
class MonitorViewModel @Inject constructor(
    private val getNetworkDevices: GetNetworkDevicesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(MonitorUiState())
    val state: StateFlow<MonitorUiState> = _state.asStateFlow()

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
                        stats = NetworkStatsCalculator.of(result.value.devices),
                        isSimulated = result.value.isSimulated,
                        error = null,
                    )
                }
                is RouterResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }
}
