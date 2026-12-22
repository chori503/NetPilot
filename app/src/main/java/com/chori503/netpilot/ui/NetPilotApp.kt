package com.chori503.netpilot.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chori503.netpilot.R
import com.chori503.netpilot.feature.access.AccessRoute
import com.chori503.netpilot.feature.activity.ActivityLogRoute
import com.chori503.netpilot.feature.compatibility.CompatibilityRoute
import com.chori503.netpilot.feature.dashboard.DashboardRoute
import com.chori503.netpilot.feature.devices.DevicesRoute
import com.chori503.netpilot.feature.monitor.MonitorRoute
import com.chori503.netpilot.feature.protecteddevices.ProtectedDevicesRoute
import com.chori503.netpilot.feature.router.RouterRoute
import com.chori503.netpilot.feature.settings.RecoveryRoute
import com.chori503.netpilot.feature.settings.SettingsRoute
import com.chori503.netpilot.navigation.NestedDestination
import com.chori503.netpilot.navigation.NetPilotDestination

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetPilotApp(
    onForgetRouter: () -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val nested = NestedDestination.fromRoute(route)
    val current = nested?.parent ?: NetPilotDestination.fromRoute(route) ?: NetPilotDestination.DASHBOARD

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            NetPilotDestination.primary.forEach { destination ->
                item(
                    selected = destination == current,
                    onClick = { navController.navigateToTopLevel(destination) },
                    icon = { Icon(destination.icon, contentDescription = null) },
                    label = { Text(stringResource(destination.barLabelRes), maxLines = 1) },
                )
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(nested?.labelRes ?: current.labelRes)) },
                    navigationIcon = {
                        if (nested != null) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                            }
                        }
                    },
                    actions = {
                        NetPilotDestination.secondary.forEach { destination ->
                            IconButton(onClick = { navController.navigateToTopLevel(destination) }) {
                                Icon(destination.icon, contentDescription = stringResource(destination.labelRes))
                            }
                        }
                    },
                )
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = NetPilotDestination.DASHBOARD.route,
                modifier = Modifier.padding(padding),
            ) {
                composable(NetPilotDestination.DASHBOARD.route) {
                    DashboardRoute(
                        onOpenDevices = { navController.navigateToTopLevel(NetPilotDestination.DEVICES) },
                        onOpenAccess = { navController.navigateToTopLevel(NetPilotDestination.ACCESS_CONTROL) },
                    )
                }
                composable(NetPilotDestination.DEVICES.route) { DevicesRoute() }
                composable(NetPilotDestination.ACCESS_CONTROL.route) { AccessRoute() }
                composable(NetPilotDestination.NETWORK_MONITOR.route) { MonitorRoute() }
                composable(NetPilotDestination.ROUTER.route) {
                    RouterRoute(onOpenCompatibility = { navController.navigate(NestedDestination.COMPATIBILITY.route) })
                }
                composable(NetPilotDestination.ACTIVITY_LOG.route) { ActivityLogRoute() }
                composable(NetPilotDestination.SETTINGS.route) {
                    SettingsRoute(
                        onOpenProtectedDevices = { navController.navigate(NestedDestination.PROTECTED_DEVICES.route) },
                        onOpenRecovery = { navController.navigate(NestedDestination.RECOVERY.route) },
                        onForgetRouter = onForgetRouter,
                    )
                }
                composable(NestedDestination.PROTECTED_DEVICES.route) { ProtectedDevicesRoute() }
                composable(NestedDestination.RECOVERY.route) { RecoveryRoute() }
                composable(NestedDestination.COMPATIBILITY.route) { CompatibilityRoute() }
            }
        }
    }
}

private val NOT_YET_IMPLEMENTED = listOf(
    NetPilotDestination.DASHBOARD,
    NetPilotDestination.ACCESS_CONTROL,
    NetPilotDestination.NETWORK_MONITOR,
    NetPilotDestination.ROUTER,
)

private fun NavHostController.navigateToTopLevel(destination: NetPilotDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
