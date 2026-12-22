package com.chori503.netpilot.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.model.RouterModel
import com.chori503.netpilot.feature.router.vendorLabel
import com.chori503.netpilot.ui.components.StatTile

@Composable
fun DashboardRoute(
    onOpenDevices: () -> Unit,
    onOpenAccess: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RouterCard(state.model, state.firmware, state.isSimulated)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                state.online.toString(),
                stringResource(R.string.dashboard_stat_online),
                Modifier.weight(1f),
                onClick = onOpenDevices,
            )
            StatTile(
                state.total.toString(),
                stringResource(R.string.dashboard_stat_total),
                Modifier.weight(1f),
                onClick = onOpenDevices,
            )
            StatTile(
                state.blocked.toString(),
                stringResource(R.string.dashboard_stat_blocked),
                Modifier.weight(1f),
                emphasize = state.blocked > 0,
                onClick = onOpenAccess,
            )
        }
        OutlinedButton(onClick = onOpenDevices, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.dashboard_see_devices))
        }
        OutlinedButton(onClick = onOpenAccess, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.dashboard_see_access))
        }
    }
}

@Composable
private fun RouterCard(model: RouterModel?, firmware: String?, isSimulated: Boolean) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Router, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(stringResource(R.string.dashboard_router_card), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = model?.let { "${stringResource(it.vendor.vendorLabel())} ${it.model}" } ?: stringResource(R.string.dashboard_unknown_router),
                    style = MaterialTheme.typography.titleLarge,
                )
                if (firmware != null) {
                    Text(stringResource(R.string.dashboard_firmware, firmware), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isSimulated) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                        Text(stringResource(R.string.router_simulated), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }
    }
}
