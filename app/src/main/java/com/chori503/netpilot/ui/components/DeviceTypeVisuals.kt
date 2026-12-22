package com.chori503.netpilot.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DeviceUnknown
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.TabletAndroid
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.ui.graphics.vector.ImageVector
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.identification.DeviceType

val DeviceType.icon: ImageVector
    get() = when (this) {
        DeviceType.PHONE -> Icons.Outlined.Smartphone
        DeviceType.TABLET -> Icons.Outlined.TabletAndroid
        DeviceType.COMPUTER -> Icons.Outlined.Computer
        DeviceType.TV -> Icons.Outlined.Tv
        DeviceType.STREAMING_DEVICE -> Icons.Outlined.Cast
        DeviceType.GAME_CONSOLE -> Icons.Outlined.SportsEsports
        DeviceType.SMART_SPEAKER -> Icons.Outlined.Speaker
        DeviceType.CAMERA -> Icons.Outlined.Videocam
        DeviceType.PRINTER -> Icons.Outlined.Print
        DeviceType.WEARABLE -> Icons.Outlined.Watch
        DeviceType.NETWORK_EQUIPMENT -> Icons.Outlined.Router
        DeviceType.SMART_HOME -> Icons.Outlined.Lightbulb
        DeviceType.UNKNOWN -> Icons.Outlined.DeviceUnknown
    }

@get:StringRes
val DeviceType.labelRes: Int
    get() = when (this) {
        DeviceType.PHONE -> R.string.device_type_phone
        DeviceType.TABLET -> R.string.device_type_tablet
        DeviceType.COMPUTER -> R.string.device_type_computer
        DeviceType.TV -> R.string.device_type_tv
        DeviceType.STREAMING_DEVICE -> R.string.device_type_streaming
        DeviceType.GAME_CONSOLE -> R.string.device_type_game_console
        DeviceType.SMART_SPEAKER -> R.string.device_type_smart_speaker
        DeviceType.CAMERA -> R.string.device_type_camera
        DeviceType.PRINTER -> R.string.device_type_printer
        DeviceType.WEARABLE -> R.string.device_type_wearable
        DeviceType.NETWORK_EQUIPMENT -> R.string.device_type_network
        DeviceType.SMART_HOME -> R.string.device_type_smart_home
        DeviceType.UNKNOWN -> R.string.device_type_unknown
    }
