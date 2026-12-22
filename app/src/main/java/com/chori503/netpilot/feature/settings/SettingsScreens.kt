package com.chori503.netpilot.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chori503.netpilot.R

@Composable
fun SettingsRoute(
    onOpenProtectedDevices: () -> Unit,
    onOpenRecovery: () -> Unit,
    onForgetRouter: () -> Unit,
) {
    var confirmForget by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ListItem(
            modifier = Modifier.clickable(onClick = onOpenProtectedDevices),
            leadingContent = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null) },
            headlineContent = { Text(stringResource(R.string.nav_protected_devices)) },
            supportingContent = { Text(stringResource(R.string.settings_protected_summary)) },
        )
        ListItem(
            modifier = Modifier.clickable(onClick = onOpenRecovery),
            leadingContent = { Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null) },
            headlineContent = { Text(stringResource(R.string.nav_recovery)) },
            supportingContent = { Text(stringResource(R.string.settings_recovery_summary)) },
        )
        ListItem(
            modifier = Modifier.clickable { confirmForget = true },
            leadingContent = {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            headlineContent = { Text(stringResource(R.string.connect_forget), color = MaterialTheme.colorScheme.error) },
        )
    }

    if (confirmForget) {
        AlertDialog(
            onDismissRequest = { confirmForget = false },
            title = { Text(stringResource(R.string.connect_forget_title)) },
            text = { Text(stringResource(R.string.connect_forget_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmForget = false
                    onForgetRouter()
                }) { Text(stringResource(R.string.connect_forget)) }
            },
            dismissButton = { TextButton(onClick = { confirmForget = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
fun RecoveryRoute() {
    val steps = listOf(R.string.recovery_step_1, R.string.recovery_step_2, R.string.recovery_step_3, R.string.recovery_step_4)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.recovery_intro), style = MaterialTheme.typography.bodyLarge)
        steps.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${index + 1}.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(step), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
