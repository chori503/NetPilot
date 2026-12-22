package com.chori503.netpilot.feature.devices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.style.TextOverflow
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.devices.NetworkDevice
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.ui.components.icon

@Composable
fun DeviceRow(device: NetworkDevice, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val title = deviceTitle(device)
    val connection = device.connection
    val subtitle = listOfNotNull(
        connection.hostname?.takeIf { it != title },
        connection.ipAddress?.value,
        device.identity.vendor?.takeIf { device.identity.brand == null },
    ).joinToString(" · ")

    ListItem(
        modifier = modifier.clickable(onClick = onClick).semantics(mergeDescendants = true) {},
        leadingContent = { DeviceAvatar(device) },
        headlineContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                if (subtitle.isNotEmpty()) Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                DeviceChips(device)
            }
        },
    )
}

@Composable
fun DeviceAvatar(device: NetworkDevice, modifier: Modifier = Modifier) {
    val restricted = device.activeRules.isNotEmpty()
    val container = when {
        restricted -> MaterialTheme.colorScheme.errorContainer
        device.connection.isOnline -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when {
        restricted -> MaterialTheme.colorScheme.onErrorContainer
        device.connection.isOnline -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = CircleShape, color = container, contentColor = content, modifier = modifier.size(44.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(device.identity.type.icon, contentDescription = typeLabel(device.identity))
        }
    }
}

@Composable
private fun DeviceChips(device: NetworkDevice) {
    val chips = buildList {
        if (device.isThisPhone) add(stringResource(R.string.device_chip_this_phone) to ChipTone.Primary)
        if (AccessRuleType.INTERNET_BLOCK in device.activeRules) add(stringResource(R.string.device_chip_no_internet) to ChipTone.Error)
        if (AccessRuleType.WIFI_DENY in device.activeRules) add(stringResource(R.string.device_chip_wifi_denied) to ChipTone.Error)
        if (device.isProtected) add(stringResource(R.string.device_chip_protected) to ChipTone.Primary)
        if (!device.connection.isOnline) add(stringResource(R.string.device_chip_offline) to ChipTone.Neutral)
        if (device.identity.hasRandomizedMac) add(stringResource(R.string.device_chip_private_mac) to ChipTone.Neutral)
    }
    if (chips.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(top = 4.dp),
    ) {
        chips.forEach { (label, tone) -> StatusChip(label, tone) }
    }
}

enum class ChipTone { Primary, Error, Neutral }

@Composable
fun StatusChip(label: String, tone: ChipTone) {
    val (container, content) = when (tone) {
        ChipTone.Primary -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ChipTone.Error -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        ChipTone.Neutral -> Color.Transparent to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = container,
        contentColor = content,
        border = if (tone == ChipTone.Neutral) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}
