package com.chori503.netpilot.feature.router

import androidx.annotation.StringRes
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
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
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
import com.chori503.netpilot.domain.model.RouterVendor
import com.chori503.netpilot.domain.router.RouterCapabilities
import com.chori503.netpilot.domain.router.RouterCapability

@StringRes
fun RouterVendor.vendorLabel(): Int = when (this) {
    RouterVendor.HUAWEI -> R.string.vendor_huawei
    RouterVendor.TP_LINK -> R.string.vendor_tplink
    RouterVendor.ZTE -> R.string.vendor_zte
    RouterVendor.MIKROTIK -> R.string.vendor_mikrotik
    RouterVendor.ASUS -> R.string.vendor_asus
    RouterVendor.OTHER -> R.string.vendor_other
}

@Composable
fun RouterRoute(onOpenCompatibility: () -> Unit, viewModel: RouterViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow(stringResource(R.string.router_brand), state.model?.vendor?.let { stringResource(it.vendorLabel()) } ?: "—")
                InfoRow(stringResource(R.string.router_model), state.model?.model ?: "—")
                InfoRow(stringResource(R.string.router_firmware), state.firmware ?: stringResource(R.string.router_firmware_unknown))
            }
        }

        Text(stringResource(R.string.router_features_title), style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 8.dp)) {
                FeatureRows(state.capabilities)
            }
        }

        if (state.model?.vendor == RouterVendor.HUAWEI && RouterCapability.LIMIT_BANDWIDTH !in state.capabilities) {
            Text(
                stringResource(R.string.router_bandwidth_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedButton(onClick = onOpenCompatibility, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.router_open_compatibility))
        }
    }
}

@Composable
private fun FeatureRows(capabilities: RouterCapabilities) {
    val features = listOf(
        R.string.router_feature_list_devices to RouterCapability.LIST_CONNECTED_DEVICES,
        R.string.router_feature_block_wifi to RouterCapability.DENY_WIFI,
        R.string.router_feature_block_internet to RouterCapability.BLOCK_INTERNET,
        R.string.router_feature_bandwidth to RouterCapability.LIMIT_BANDWIDTH,
        R.string.router_feature_read_rules to RouterCapability.READ_ACCESS_RULES,
    )
    features.forEachIndexed { index, (labelRes, capability) ->
        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        FeatureRow(stringResource(labelRes), capability in capabilities)
    }
}

@Composable
private fun FeatureRow(label: String, supported: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (supported) Icons.Outlined.CheckCircle else Icons.Outlined.Cancel,
            contentDescription = null,
            tint = if (supported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(22.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(if (supported) R.string.router_feature_supported else R.string.router_feature_unsupported),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
