package com.chori503.netpilot.feature.compatibility

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.compatibility.RouterCompatibilityCatalog
import com.chori503.netpilot.domain.compatibility.RouterFeature
import com.chori503.netpilot.domain.compatibility.SupportLevel
import com.chori503.netpilot.domain.compatibility.SupportedRouter
import com.chori503.netpilot.feature.devices.ChipTone
import com.chori503.netpilot.feature.devices.StatusChip
import com.chori503.netpilot.feature.router.vendorLabel

@Composable
fun CompatibilityRoute() {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(stringResource(R.string.compat_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(RouterCompatibilityCatalog.entries) { router -> CompatibilityCard(router) }
        item {
            Text(stringResource(R.string.compat_request), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CompatibilityCard(router: SupportedRouter) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "${stringResource(router.vendor.vendorLabel())} ${router.model}",
                style = MaterialTheme.typography.titleMedium,
            )
            LevelBadge(router.level)
            router.note?.let { note ->
                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                router.features.sorted().forEach { feature ->
                    StatusChip(stringResource(feature.labelRes()), ChipTone.Primary)
                }
            }
        }
    }
}

@Composable
private fun LevelBadge(level: SupportLevel) {
    val (labelRes, tone) = when (level) {
        SupportLevel.TESTED -> R.string.compat_level_tested to ChipTone.Primary
        SupportLevel.EXPERIMENTAL -> R.string.compat_level_experimental to ChipTone.Neutral
        SupportLevel.PLANNED -> R.string.compat_level_planned to ChipTone.Neutral
    }
    Surface(color = androidx.compose.ui.graphics.Color.Transparent) {
        StatusChip(stringResource(labelRes), tone)
    }
}

@StringRes
private fun RouterFeature.labelRes(): Int = when (this) {
    RouterFeature.LIST_DEVICES -> R.string.compat_feature_list
    RouterFeature.BLOCK_WIFI -> R.string.compat_feature_wifi
    RouterFeature.BLOCK_INTERNET -> R.string.compat_feature_internet
    RouterFeature.BANDWIDTH_PRIORITY -> R.string.compat_feature_bandwidth
    RouterFeature.PARENTAL_CONTROL -> R.string.compat_feature_parental
}
