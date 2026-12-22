package com.chori503.netpilot.feature.activity

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.PublicOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.activity.ActivityEntry
import com.chori503.netpilot.domain.activity.ActivityLogRepository
import com.chori503.netpilot.domain.activity.ActivityOutcome
import com.chori503.netpilot.feature.devices.ChipTone
import com.chori503.netpilot.feature.devices.StatusChip
import com.chori503.netpilot.feature.devices.labelRes
import com.chori503.netpilot.ui.components.StateMessage
import com.chori503.netpilot.ui.errorCodeMessageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject

sealed interface ActivityLogUiState {
    data object Loading : ActivityLogUiState
    data class Loaded(val entries: List<ActivityEntry>) : ActivityLogUiState
}

@HiltViewModel
class ActivityLogViewModel @Inject constructor(repository: ActivityLogRepository) : ViewModel() {
    val state: StateFlow<ActivityLogUiState> = repository.observeRecent(MAX_ENTRIES)
        .map<List<ActivityEntry>, ActivityLogUiState> { ActivityLogUiState.Loaded(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ActivityLogUiState.Loading)

    private companion object {
        const val MAX_ENTRIES = 200
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

@Composable
fun ActivityLogRoute(viewModel: ActivityLogViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        ActivityLogUiState.Loading -> Unit
        is ActivityLogUiState.Loaded -> if (current.entries.isEmpty()) {
            StateMessage(
                title = stringResource(R.string.activity_empty_title),
                body = stringResource(R.string.activity_empty_body),
                icon = Icons.Outlined.History,
            )
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(current.entries) { ActivityRow(it) }
            }
        }
    }
}

private val TIME_FORMAT = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

@Composable
private fun ActivityRow(entry: ActivityEntry) {
    val failed = entry.outcome as? ActivityOutcome.Failed
    ListItem(
        leadingContent = {
            Icon(
                entry.action.icon(),
                contentDescription = null,
                tint = if (failed != null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            )
        },
        headlineContent = { Text("${stringResource(entry.action.labelRes())} · ${entry.target.value}") },
        supportingContent = {
            Column {
                Text(TIME_FORMAT.format(entry.timestamp.atZone(ZoneId.systemDefault())))
                if (failed != null) {
                    Text(stringResource(errorCodeMessageRes(failed.errorCode)), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        trailingContent = {
            if (failed != null) {
                StatusChip(stringResource(R.string.activity_failed), ChipTone.Error)
            } else {
                StatusChip(stringResource(R.string.activity_confirmed), ChipTone.Primary)
            }
        },
    )
}

private fun AccessAction.icon() = when (this) {
    AccessAction.BLOCK_INTERNET -> Icons.Outlined.PublicOff
    AccessAction.UNBLOCK_INTERNET -> Icons.Outlined.Public
    AccessAction.DENY_WIFI -> Icons.Outlined.WifiOff
    AccessAction.ALLOW_WIFI -> Icons.Outlined.Wifi
}
