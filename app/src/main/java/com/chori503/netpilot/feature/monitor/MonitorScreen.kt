package com.chori503.netpilot.feature.monitor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.model.WifiBand
import com.chori503.netpilot.domain.monitor.NetworkStats
import com.chori503.netpilot.domain.monitor.SignalQuality
import com.chori503.netpilot.ui.components.DistributionRow
import com.chori503.netpilot.ui.components.StatTile
import com.chori503.netpilot.ui.components.StateMessage

@Composable
fun MonitorRoute(viewModel: MonitorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val stats = state.stats
    when {
        state.hasNoRouter -> StateMessage(
            title = stringResource(R.string.devices_no_router_title),
            body = stringResource(R.string.devices_no_router_body),
        )
        stats == null || stats.total == 0 -> if (!state.isLoading) {
            StateMessage(title = stringResource(R.string.monitor_section_devices), body = stringResource(R.string.monitor_empty))
        }
        else -> MonitorContent(stats)
    }
}

@Composable
private fun MonitorContent(stats: NetworkStats) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(stats.online.toString(), stringResource(R.string.monitor_stat_online), Modifier.weight(1f))
            StatTile(stats.offline.toString(), stringResource(R.string.monitor_stat_offline), Modifier.weight(1f))
            StatTile(stats.blocked.toString(), stringResource(R.string.monitor_stat_blocked), Modifier.weight(1f), emphasize = stats.blocked > 0)
        }

        Section(stringResource(R.string.monitor_section_connection)) {
            DistributionRow(stringResource(R.string.monitor_wired), stats.wired, stats.total)
            DistributionRow(stringResource(R.string.monitor_wireless), stats.wireless, stats.total)
            DistributionRow(stringResource(R.string.monitor_private_mac), stats.randomizedMac, stats.total)
        }

        if (stats.byBand.isNotEmpty()) {
            Section(stringResource(R.string.monitor_section_bands)) {
                stats.byBand.toSortedMap().forEach { (band, count) ->
                    DistributionRow(stringResource(band.labelRes()), count, stats.wireless)
                }
            }
        }

        if (stats.bySignal.isNotEmpty()) {
            Section(stringResource(R.string.monitor_section_signal)) {
                listOf(SignalQuality.STRONG, SignalQuality.MEDIUM, SignalQuality.WEAK, SignalQuality.UNKNOWN).forEach { quality ->
                    val count = stats.bySignal[quality] ?: 0
                    if (count > 0) DistributionRow(stringResource(quality.labelRes()), count, stats.wireless)
                }
            }
        }

        Text(
            stringResource(R.string.monitor_no_traffic_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) { content() }
        }
    }
}

private fun WifiBand.labelRes() = when (this) {
    WifiBand.GHZ_2_4 -> R.string.monitor_band_24
    WifiBand.GHZ_5 -> R.string.monitor_band_5
    WifiBand.GHZ_6 -> R.string.monitor_band_6
}

private fun SignalQuality.labelRes() = when (this) {
    SignalQuality.STRONG -> R.string.monitor_signal_strong
    SignalQuality.MEDIUM -> R.string.monitor_signal_medium
    SignalQuality.WEAK -> R.string.monitor_signal_weak
    SignalQuality.UNKNOWN -> R.string.monitor_signal_unknown
}
