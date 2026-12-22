package com.chori503.netpilot.feature.protecteddevices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chori503.netpilot.domain.access.ProtectedDevice
import com.chori503.netpilot.domain.access.ProtectedDeviceRepository
import com.chori503.netpilot.domain.model.MacAddress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/** Validation result for the "add protected device" form. */
data class ProtectedDeviceInput(val label: String, val mac: String) {
    val labelError: Boolean get() = label.isBlank()
    val parsedMac: MacAddress? get() = MacAddress.parse(mac)?.takeUnless { it.isMulticast }
    val macError: Boolean get() = parsedMac == null
    val isValid: Boolean get() = !labelError && !macError
}

@HiltViewModel
class ProtectedDevicesViewModel @Inject constructor(
    private val repository: ProtectedDeviceRepository,
    private val clock: Clock,
) : ViewModel() {

    val devices: StateFlow<List<ProtectedDevice>?> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** Returns false when the input is invalid, so the dialog stays open showing errors. */
    fun add(input: ProtectedDeviceInput): Boolean {
        val mac = input.parsedMac ?: return false
        if (input.labelError) return false
        viewModelScope.launch {
            repository.save(ProtectedDevice(mac, input.label.trim(), Instant.now(clock)))
        }
        return true
    }

    fun remove(mac: MacAddress) {
        viewModelScope.launch { repository.remove(mac) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
