package com.chori503.netpilot.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.chori503.netpilot.R

/**
 * Primary destinations appear in the adaptive navigation bar/rail. Five is the Material limit
 * for a bottom bar, so Blacklist/Whitelist lives inside Access Control and the activity log and
 * settings are secondary destinations reached from the top app bar.
 */
enum class NetPilotDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val isPrimary: Boolean,
    /** Label for the navigation bar, where long words would wrap; defaults to [labelRes]. */
    @param:StringRes val barLabelRes: Int = labelRes,
) {
    DASHBOARD("dashboard", R.string.nav_dashboard, Icons.Outlined.Dashboard, isPrimary = true),
    DEVICES("devices", R.string.nav_devices, Icons.Outlined.Devices, isPrimary = true, barLabelRes = R.string.nav_devices_short),
    ACCESS_CONTROL("access_control", R.string.nav_access_control, Icons.Outlined.Security, isPrimary = true),
    NETWORK_MONITOR("network_monitor", R.string.nav_network_monitor, Icons.Outlined.MonitorHeart, isPrimary = true),
    ROUTER("router", R.string.nav_router, Icons.Outlined.Router, isPrimary = true),
    ACTIVITY_LOG("activity_log", R.string.nav_activity_log, Icons.Outlined.History, isPrimary = false),
    SETTINGS("settings", R.string.nav_settings, Icons.Outlined.Settings, isPrimary = false),
    ;

    companion object {
        val primary = entries.filter { it.isPrimary }
        val secondary = entries.filterNot { it.isPrimary }

        fun fromRoute(route: String?): NetPilotDestination? = entries.firstOrNull { it.route == route }
    }
}

/** Screens below a top-level destination; they show a back arrow instead of the bar selection. */
enum class NestedDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val parent: NetPilotDestination,
) {
    PROTECTED_DEVICES("settings/protected_devices", R.string.nav_protected_devices, NetPilotDestination.SETTINGS),
    RECOVERY("settings/recovery", R.string.nav_recovery, NetPilotDestination.SETTINGS),
    COMPATIBILITY("router/compatibility", R.string.nav_compatibility, NetPilotDestination.ROUTER),
    ;

    companion object {
        fun fromRoute(route: String?): NestedDestination? = entries.firstOrNull { it.route == route }
    }
}
