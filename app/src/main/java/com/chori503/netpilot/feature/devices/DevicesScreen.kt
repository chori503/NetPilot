package com.chori503.netpilot.feature.devices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.devices.NetworkDevice
import com.chori503.netpilot.domain.devices.NetworkSnapshot
import com.chori503.netpilot.ui.components.StateMessage
import com.chori503.netpilot.ui.components.labelRes
import com.chori503.netpilot.ui.messageRes

@Composable
fun DevicesRoute(viewModel: DevicesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is DevicesEvent.ActionApplied -> {
                    val name = viewModel.state.value.snapshot?.devices
                        ?.firstOrNull { it.connection.mac == event.target }
                        ?.let { deviceTitle(it.identity, it.connection.hostname, context.getString(it.identity.type.labelRes)) }
                        ?: event.target.value
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(event.action.resultRes(), name),
                        actionLabel = context.getString(R.string.action_undo),
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undo(event)
                }
                is DevicesEvent.ActionFailed -> snackbarHostState.showSnackbar(
                    message = context.getString(event.error.messageRes()),
                    duration = SnackbarDuration.Long,
                )
            }
        }
    }

    DevicesScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::refresh,
        onSelect = { viewModel.selectDevice(it.connection.mac) },
    )

    state.selectedDevice?.let { device ->
        DeviceDetailSheet(
            device = device,
            capabilities = state.snapshot?.capabilities,
            runningAction = state.runningAction,
            onAction = { action -> viewModel.requestAction(action, device.connection.mac) },
            onProtectedChange = { viewModel.setProtected(device, it) },
            onNicknameChange = { viewModel.setNickname(device.connection.mac, it) },
            onDismiss = { viewModel.selectDevice(null) },
        )
    }
    state.pendingConfirmation?.let { preview ->
        val device = state.snapshot?.devices?.firstOrNull { it.connection.mac == preview.target }
        ConfirmActionDialog(
            preview = preview,
            deviceName = device?.let { deviceTitle(it) } ?: preview.target.value,
            onConfirm = viewModel::confirmAction,
            onDismiss = viewModel::dismissConfirmation,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    state: DevicesUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onSelect: (NetworkDevice) -> Unit,
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        val modifier = Modifier.padding(padding).fillMaxSize()
        val snapshot = state.snapshot
        when {
            state.hasNoRouter -> StateMessage(
                title = stringResource(R.string.devices_no_router_title),
                body = stringResource(R.string.devices_no_router_body),
                icon = Icons.Outlined.Router,
                modifier = modifier,
            )
            snapshot == null && state.isLoading -> Row(modifier, Arrangement.Center, Alignment.CenterVertically) {
                CircularProgressIndicator()
            }
            snapshot == null -> StateMessage(
                title = stringResource(R.string.devices_error_title),
                body = state.loadError?.let { stringResource(it.messageRes()) },
                icon = Icons.Outlined.ErrorOutline,
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRefresh,
                modifier = modifier,
            )
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = modifier) {
                DeviceList(snapshot, onSelect)
            }
        }
    }
}

@Composable
private fun DeviceList(snapshot: NetworkSnapshot, onSelect: (NetworkDevice) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        if (snapshot.isSimulated) {
            item(key = "simulated") { SimulatedBanner() }
        }
        item(key = "count") {
            Text(
                text = stringResource(
                    R.string.devices_count,
                    snapshot.devices.count { it.connection.isOnline },
                    snapshot.devices.size,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (snapshot.devices.isEmpty()) {
            item(key = "empty") {
                Text(stringResource(R.string.devices_empty), modifier = Modifier.padding(16.dp))
            }
        }
        items(snapshot.devices, key = { it.connection.mac.value }) { device ->
            DeviceRow(device = device, onClick = { onSelect(device) })
        }
    }
}

@Composable
private fun SimulatedBanner() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Info, contentDescription = null)
            Text(stringResource(R.string.devices_simulated_banner), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

fun AccessAction.resultRes(): Int = when (this) {
    AccessAction.BLOCK_INTERNET -> R.string.result_block_internet
    AccessAction.UNBLOCK_INTERNET -> R.string.result_unblock_internet
    AccessAction.DENY_WIFI -> R.string.result_deny_wifi
    AccessAction.ALLOW_WIFI -> R.string.result_allow_wifi
}
