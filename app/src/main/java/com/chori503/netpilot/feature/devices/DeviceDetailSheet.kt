package com.chori503.netpilot.feature.devices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.devices.NetworkDevice
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.router.RouterCapabilities
import com.chori503.netpilot.domain.router.RouterCapability

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDetailSheet(
    device: NetworkDevice,
    capabilities: RouterCapabilities?,
    runningAction: AccessAction?,
    onAction: (AccessAction) -> Unit,
    onProtectedChange: (Boolean) -> Unit,
    onNicknameChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    // Fully expanded: a half-open sheet hid the action buttons and Back only collapsed it.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Header(device)
            NicknameField(device, onNicknameChange)
            DetailRows(device)
            HorizontalDivider()
            if (device.isThisPhone) {
                Text(
                    stringResource(R.string.device_this_phone_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Actions(device, capabilities, runningAction, onAction)
            ProtectToggle(device, onProtectedChange)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Header(device: NetworkDevice) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        DeviceAvatar(device, Modifier.size(56.dp))
        Column {
            Text(deviceTitle(device), style = MaterialTheme.typography.titleLarge)
            Text(typeLabel(device.identity), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NicknameField(device: NetworkDevice, onNicknameChange: (String) -> Unit) {
    // Keyed by MAC so switching devices resets the field to that device's saved nickname.
    var text by rememberSaveable(device.connection.mac.value) { mutableStateOf(device.nickname.orEmpty()) }
    val saved = device.nickname.orEmpty()
    val changed = text.trim() != saved.trim()

    OutlinedTextField(
        value = text,
        onValueChange = { text = it.take(NICKNAME_MAX_LEN) },
        label = { Text(stringResource(R.string.device_nickname_label)) },
        placeholder = { Text(stringResource(R.string.device_nickname_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (changed) onNicknameChange(text) }),
        trailingIcon = {
            if (changed) {
                TextButton(onClick = { onNicknameChange(text) }) { Text(stringResource(R.string.action_save)) }
            } else if (text.isNotEmpty()) {
                IconButton(onClick = { text = ""; onNicknameChange("") }) {
                    Icon(Icons.Outlined.Clear, contentDescription = stringResource(R.string.device_nickname_clear))
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DetailRows(device: NetworkDevice) {
    val identity = device.identity
    val connection = device.connection
    val unknown = stringResource(R.string.device_detail_unknown)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DetailRow(stringResource(R.string.device_detail_brand), identity.brand ?: unknown)
        DetailRow(stringResource(R.string.device_detail_model), identity.model ?: stringResource(R.string.device_detail_model_unknown))
        DetailRow(stringResource(R.string.device_detail_vendor), identity.vendor ?: unknown)
        DetailRow(stringResource(R.string.device_detail_hostname), connection.hostname ?: unknown)
        DetailRow(stringResource(R.string.device_detail_ip), connection.ipAddress?.value ?: unknown)
        DetailRow(stringResource(R.string.device_detail_mac), connection.mac.value)
        DetailRow(stringResource(R.string.device_detail_connection), connectionLabel(connection.medium))
        if (identity.hasRandomizedMac) {
            Text(
                stringResource(R.string.device_detail_private_mac_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.size(16.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Actions(
    device: NetworkDevice,
    capabilities: RouterCapabilities?,
    runningAction: AccessAction?,
    onAction: (AccessAction) -> Unit,
) {
    val internetBlocked = AccessRuleType.INTERNET_BLOCK in device.activeRules
    val wifiDenied = AccessRuleType.WIFI_DENY in device.activeRules
    val internetAction = if (internetBlocked) AccessAction.UNBLOCK_INTERNET else AccessAction.BLOCK_INTERNET
    val wifiAction = if (wifiDenied) AccessAction.ALLOW_WIFI else AccessAction.DENY_WIFI

    // Blocking this phone is refused by the domain guard anyway; disabling the button avoids
    // offering an action that can only fail. Lifting a rule on itself stays available.
    val canRestrict = !device.isThisPhone

    if (capabilities == null || RouterCapability.BLOCK_INTERNET in capabilities) {
        ActionButton(internetAction, runningAction, onAction, allowed = canRestrict || !internetAction.isRestrictive)
    }
    if (capabilities == null || RouterCapability.DENY_WIFI in capabilities) {
        ActionButton(wifiAction, runningAction, onAction, allowed = canRestrict || !wifiAction.isRestrictive)
    }
}

@Composable
private fun ActionButton(
    action: AccessAction,
    runningAction: AccessAction?,
    onAction: (AccessAction) -> Unit,
    allowed: Boolean,
) {
    val busy = runningAction != null || !allowed
    val label = if (runningAction == action) stringResource(R.string.device_action_running) else stringResource(action.labelRes())
    val content: @Composable () -> Unit = {
        if (runningAction == action) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.size(8.dp))
        }
        Text(label)
    }
    if (action.isRestrictive) {
        Button(
            onClick = { onAction(action) },
            enabled = !busy,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) { content() }
    } else {
        OutlinedButton(onClick = { onAction(action) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
private fun ProtectToggle(device: NetworkDevice, onProtectedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { role = Role.Switch },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(R.string.device_protect_toggle), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = device.isProtected, onCheckedChange = onProtectedChange)
    }
}

fun AccessAction.labelRes(): Int = when (this) {
    AccessAction.BLOCK_INTERNET -> R.string.device_action_block_internet
    AccessAction.UNBLOCK_INTERNET -> R.string.device_action_unblock_internet
    AccessAction.DENY_WIFI -> R.string.device_action_deny_wifi
    AccessAction.ALLOW_WIFI -> R.string.device_action_allow_wifi
}

private const val NICKNAME_MAX_LEN = 40
