package com.chori503.netpilot.feature.protecteddevices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.access.ProtectedDevice
import com.chori503.netpilot.ui.components.StateMessage

@Composable
fun ProtectedDevicesRoute(viewModel: ProtectedDevicesViewModel = hiltViewModel()) {
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var pendingRemoval by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_add)) },
            )
        },
    ) { padding ->
        val list = devices ?: return@Scaffold
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(
                stringResource(R.string.protected_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
            if (list.isEmpty()) {
                StateMessage(
                    title = stringResource(R.string.nav_protected_devices),
                    body = stringResource(R.string.protected_empty),
                    icon = Icons.Outlined.VerifiedUser,
                )
            } else {
                LazyColumn {
                    items(list, key = { it.mac.value }) { device ->
                        ProtectedRow(device, onRemove = { pendingRemoval = device.mac.value })
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddProtectedDeviceDialog(
            onSave = { input -> if (viewModel.add(input)) showAdd = false },
            onDismiss = { showAdd = false },
        )
    }
    pendingRemoval?.let { macValue ->
        val device = devices?.firstOrNull { it.mac.value == macValue }
        if (device == null) {
            pendingRemoval = null
        } else {
            AlertDialog(
                onDismissRequest = { pendingRemoval = null },
                title = { Text(stringResource(R.string.protected_remove_title, device.label)) },
                text = { Text(stringResource(R.string.protected_remove_body)) },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.remove(device.mac)
                        pendingRemoval = null
                    }) { Text(stringResource(R.string.action_delete)) }
                },
                dismissButton = { TextButton(onClick = { pendingRemoval = null }) { Text(stringResource(R.string.action_cancel)) } },
            )
        }
    }
}

@Composable
private fun ProtectedRow(device: ProtectedDevice, onRemove: () -> Unit) {
    ListItem(
        leadingContent = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        headlineContent = { Text(device.label) },
        supportingContent = { Text(device.mac.value) },
        trailingContent = {
            IconButton(onClick = onRemove) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_delete))
            }
        },
    )
}

@Composable
private fun AddProtectedDeviceDialog(onSave: (ProtectedDeviceInput) -> Unit, onDismiss: () -> Unit) {
    var label by rememberSaveable { mutableStateOf("") }
    var mac by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val input = ProtectedDeviceInput(label, mac)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.protected_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.protected_field_label)) },
                    isError = submitted && input.labelError,
                    supportingText = if (submitted && input.labelError) {
                        { Text(stringResource(R.string.protected_error_label)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = mac,
                    onValueChange = { mac = it },
                    label = { Text(stringResource(R.string.protected_field_mac)) },
                    placeholder = { Text(stringResource(R.string.protected_field_mac_hint)) },
                    isError = submitted && input.macError,
                    supportingText = if (submitted && input.macError) {
                        { Text(stringResource(R.string.protected_error_mac)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                submitted = true
                onSave(input)
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
