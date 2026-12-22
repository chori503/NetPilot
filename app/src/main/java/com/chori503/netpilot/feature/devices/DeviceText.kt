package com.chori503.netpilot.feature.devices

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.devices.NetworkDevice
import com.chori503.netpilot.domain.identification.Confidence
import com.chori503.netpilot.domain.identification.DeviceIdentity
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.WifiBand
import com.chori503.netpilot.ui.components.labelRes

/** Factory-default hostnames that identify nothing to a person ("android-7f3a…", "LGwebOSTV"). */
private val GENERIC_HOSTNAME = Regex(
    "^(android[-_][0-9a-f]{6,}|lgwebostv|esp[-_][0-9a-f]{4,}|brn[0-9a-f]{6,}|hp[0-9a-f]{6})$",
    RegexOption.IGNORE_CASE,
)

/**
 * Display name priority: brand + model > meaningful hostname > "type brand" > type.
 * Kept as a pure function so the rules are unit-testable.
 */
fun deviceTitle(identity: DeviceIdentity, hostname: String?, typeLabel: String): String {
    val brand = identity.brand
    val model = identity.model
    return when {
        model != null && brand != null && !model.startsWith(brand, ignoreCase = true) -> "$brand $model"
        model != null -> model
        !hostname.isNullOrBlank() && !GENERIC_HOSTNAME.matches(hostname) -> hostname
        brand != null -> "$typeLabel $brand"
        else -> typeLabel
    }
}

@Composable
fun typeLabel(identity: DeviceIdentity): String {
    val base = stringResource(identity.type.labelRes)
    return if (identity.confidence == Confidence.HIGH) base else stringResource(R.string.device_type_probable, base)
}

@Composable
fun deviceTitle(device: NetworkDevice): String =
    device.nickname?.takeIf { it.isNotBlank() }
        ?: deviceTitle(device.identity, device.connection.hostname, typeLabel(device.identity))

@Composable
fun connectionLabel(medium: ConnectionMedium): String = when (medium) {
    ConnectionMedium.Wired -> stringResource(R.string.device_connection_wired)
    ConnectionMedium.Unknown -> stringResource(R.string.device_connection_unknown)
    is ConnectionMedium.Wireless -> {
        val band = medium.band?.label()
        when {
            band != null && medium.signalDbm != null -> stringResource(R.string.device_connection_wifi_signal, band, medium.signalDbm!!)
            band != null -> stringResource(R.string.device_connection_wifi_band, band)
            else -> stringResource(R.string.device_connection_wifi)
        }
    }
}

private fun WifiBand.label(): String = when (this) {
    WifiBand.GHZ_2_4 -> "2.4 GHz"
    WifiBand.GHZ_5 -> "5 GHz"
    WifiBand.GHZ_6 -> "6 GHz"
}
