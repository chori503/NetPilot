package com.chori503.netpilot.feature.devices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.access.AccessActionPreview
import com.chori503.netpilot.domain.access.AccessWarning
import com.chori503.netpilot.ui.messageRes

/**
 * Confirmation for a critical action. When the preview says the action would be refused, the
 * dialog explains why and offers no confirm button.
 */
@Composable
fun ConfirmActionDialog(
    preview: AccessActionPreview,
    deviceName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val blockedBy = preview.blockedBy
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(if (blockedBy != null) Icons.Outlined.Block else Icons.Outlined.WarningAmber, contentDescription = null) },
        title = {
            Text(
                if (blockedBy != null) {
                    stringResource(R.string.confirm_not_allowed_title)
                } else {
                    stringResource(preview.action.confirmTitleRes(), deviceName)
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (blockedBy != null) {
                    Text(stringResource(blockedBy.messageRes()))
                } else {
                    Text(stringResource(preview.action.confirmBodyRes()))
                    preview.warnings.forEach { warning -> WarningLine(stringResource(warning.messageRes())) }
                }
            }
        },
        confirmButton = {
            if (blockedBy != null) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_understood)) }
            } else {
                TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_confirm)) }
            }
        },
        dismissButton = if (blockedBy != null) {
            null
        } else {
            { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
        },
    )
}

@Composable
private fun WarningLine(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun AccessAction.confirmTitleRes(): Int = when (this) {
    AccessAction.BLOCK_INTERNET -> R.string.confirm_title_block_internet
    AccessAction.UNBLOCK_INTERNET -> R.string.confirm_title_unblock_internet
    AccessAction.DENY_WIFI -> R.string.confirm_title_deny_wifi
    AccessAction.ALLOW_WIFI -> R.string.confirm_title_allow_wifi
}

private fun AccessAction.confirmBodyRes(): Int = when (this) {
    AccessAction.BLOCK_INTERNET -> R.string.confirm_body_block_internet
    AccessAction.UNBLOCK_INTERNET -> R.string.confirm_body_unblock_internet
    AccessAction.DENY_WIFI -> R.string.confirm_body_deny_wifi
    AccessAction.ALLOW_WIFI -> R.string.confirm_body_allow_wifi
}

private fun AccessWarning.messageRes(): Int = when (this) {
    AccessWarning.RANDOMIZED_MAC -> R.string.warning_randomized_mac
    AccessWarning.NOT_SEEN_BY_ROUTER -> R.string.warning_not_seen
    AccessWarning.WIRED_DEVICE -> R.string.warning_wired
    AccessWarning.ALREADY_IN_EFFECT -> R.string.warning_already_in_effect
}
