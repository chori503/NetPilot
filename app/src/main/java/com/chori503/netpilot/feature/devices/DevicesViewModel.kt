package com.chori503.netpilot.feature.devices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.access.AccessActionPreview
import com.chori503.netpilot.domain.access.ExecuteAccessActionUseCase
import com.chori503.netpilot.domain.access.PreviewAccessActionUseCase
import com.chori503.netpilot.domain.access.ProtectedDevice
import com.chori503.netpilot.domain.access.ProtectedDeviceRepository
import com.chori503.netpilot.domain.devices.DeviceNicknameRepository
import com.chori503.netpilot.domain.devices.GetNetworkDevicesUseCase
import com.chori503.netpilot.domain.devices.NetworkDevice
import com.chori503.netpilot.domain.devices.NetworkSnapshot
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
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

data class DevicesUiState(
    val isLoading: Boolean = true,
    val snapshot: NetworkSnapshot? = null,
    val loadError: RouterError? = null,
    val selectedMac: MacAddress? = null,
    val pendingConfirmation: AccessActionPreview? = null,
    val runningAction: AccessAction? = null,
) {
    val selectedDevice: NetworkDevice?
        get() = snapshot?.devices?.firstOrNull { it.connection.mac == selectedMac }

    val hasNoRouter: Boolean
        get() = loadError == RouterError.NotAuthenticated
}

sealed interface DevicesEvent {
    /** [action] was confirmed by the router; offering [AccessAction.inverse] as undo. */
    data class ActionApplied(val action: AccessAction, val target: MacAddress) : DevicesEvent
    data class ActionFailed(val error: RouterError) : DevicesEvent
}

@HiltViewModel
class DevicesViewModel @Inject constructor(
    private val getNetworkDevices: GetNetworkDevicesUseCase,
    private val previewAccessAction: PreviewAccessActionUseCase,
    private val executeAccessAction: ExecuteAccessActionUseCase,
    private val protectedDevices: ProtectedDeviceRepository,
    private val nicknames: DeviceNicknameRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(DevicesUiState())
    val state: StateFlow<DevicesUiState> = _state.asStateFlow()

    private val _events = Channel<DevicesEvent>(Channel.BUFFERED)
    val events: Flow<DevicesEvent> = _events.receiveAsFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            when (val result = getNetworkDevices()) {
                is RouterResult.Success -> _state.update {
                    it.copy(isLoading = false, snapshot = result.value, loadError = null)
                }
                is RouterResult.Failure -> _state.update { it.copy(isLoading = false, loadError = result.error) }
            }
        }
    }

    fun selectDevice(mac: MacAddress?) = _state.update { it.copy(selectedMac = mac) }

    /** Step 1: build the preview so the dialog can show warnings or why the action is refused. */
    fun requestAction(action: AccessAction, target: MacAddress) {
        if (_state.value.runningAction != null) return
        viewModelScope.launch {
            when (val preview = previewAccessAction(action, target)) {
                is RouterResult.Success -> _state.update { it.copy(pendingConfirmation = preview.value) }
                is RouterResult.Failure -> _events.send(DevicesEvent.ActionFailed(preview.error))
            }
        }
    }

    fun dismissConfirmation() = _state.update { it.copy(pendingConfirmation = null) }

    /** Step 2: the user confirmed; apply, verify and report. */
    fun confirmAction() {
        val preview = _state.value.pendingConfirmation ?: return
        if (preview.blockedBy != null) {
            dismissConfirmation()
            return
        }
        _state.update { it.copy(pendingConfirmation = null) }
        run(preview.action, preview.target)
    }

    fun undo(event: DevicesEvent.ActionApplied) = run(event.action.inverse, event.target)

    /** Saves (or, when blank, clears) the user's name for a device, then refreshes the list. */
    fun setNickname(mac: MacAddress, name: String) {
        viewModelScope.launch {
            nicknames.setNickname(mac, name)
            refresh()
        }
    }

    fun setProtected(device: NetworkDevice, protected: Boolean) {
        viewModelScope.launch {
            val mac = device.connection.mac
            if (protected) {
                val label = device.connection.hostname ?: device.identity.brand ?: mac.value
                protectedDevices.save(ProtectedDevice(mac, label, Instant.now(clock)))
            } else {
                protectedDevices.remove(mac)
            }
            refresh()
        }
    }

    private fun run(action: AccessAction, target: MacAddress) {
        if (_state.value.runningAction != null) return
        viewModelScope.launch {
            _state.update { it.copy(runningAction = action) }
            val result = executeAccessAction(action, target)
            // Close the detail sheet on success so the "Undo" snackbar is visible.
            val succeeded = result is RouterResult.Success
            _state.update { it.copy(runningAction = null, selectedMac = if (succeeded) null else it.selectedMac) }
            when (result) {
                is RouterResult.Success -> _events.send(DevicesEvent.ActionApplied(action, target))
                is RouterResult.Failure -> _events.send(DevicesEvent.ActionFailed(result.error))
            }
            refresh()
        }
    }
}
