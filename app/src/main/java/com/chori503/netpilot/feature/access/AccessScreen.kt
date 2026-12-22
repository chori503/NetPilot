package com.chori503.netpilot.feature.access

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.devices.NetworkDevice
import com.chori503.netpilot.feature.devices.DeviceAvatar
import com.chori503.netpilot.feature.devices.deviceTitle
import com.chori503.netpilot.ui.components.StateMessage
import com.chori503.netpilot.ui.messageRes

@Composable
fun AccessRoute(viewModel: AccessViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is AccessEvent.Unblocked -> context.getString(R.string.access_result_unblocked, event.name)
                is AccessEvent.Failed -> context.getString(event.error.messageRes())
            }
            snackbar.showSnackbar(message)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        val modifier = Modifier.padding(padding).fillMaxSize()
        when {
            state.hasNoRouter -> StateMessage(
                title = stringResource(R.string.devices_no_router_title),
                body = stringResource(R.string.devices_no_router_body),
                modifier = modifier,
            )
            !state.isLoading && state.blocked.isEmpty() -> StateMessage(
                title = stringResource(R.string.access_empty_title),
                body = stringResource(R.string.access_empty_body),
                icon = Icons.Outlined.Block,
                modifier = modifier,
            )
            else -> LazyColumn(modifier) {
                if (state.missingRuleCount > 0) {
                    item { DriftWarning(state.missingRuleCount) }
                }
                items(state.blocked, key = { it.connection.mac.value }) { device ->
                    val name = deviceTitle(device)
                    BlockedRow(
                        device = device,
                        isRunning = state.runningFor == device.connection.mac,
                        name = name,
                        onUnblock = { viewModel.unblock(device, name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DriftWarning(count: Int) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
        modifier = Modifier.fillMaxWidth().padding(16.dp),
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null)
            Text(stringResource(R.string.access_drift_warning, count), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun BlockedRow(device: NetworkDevice, isRunning: Boolean, name: String, onUnblock: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DeviceAvatar(device)
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            val subtitle = if (device.connection.isOnline) {
                device.connection.mac.value
            } else {
                "${device.connection.mac.value} · ${stringResource(R.string.access_offline)}"
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(onClick = onUnblock, enabled = !isRunning) {
            if (isRunning) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Text(stringResource(R.string.access_unblock))
            }
        }
    }
}
