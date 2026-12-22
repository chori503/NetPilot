package com.chori503.netpilot.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chori503.netpilot.feature.connect.ConnectRouterRoute
import com.chori503.netpilot.feature.connect.SessionGateViewModel
import com.chori503.netpilot.feature.connect.SessionState

/**
 * Chooses between the connect screen and the main app based on whether a router is configured.
 * While the saved session is still being read it shows a loader, so a connected router never
 * flashes the login screen on launch.
 */
@Composable
fun NetPilotRoot(viewModel: SessionGateViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Surface(modifier = Modifier.fillMaxSize()) {
        when (state) {
            SessionState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            SessionState.Disconnected -> ConnectRouterRoute()
            is SessionState.Connected -> NetPilotApp(onForgetRouter = viewModel::forget)
        }
    }
}
