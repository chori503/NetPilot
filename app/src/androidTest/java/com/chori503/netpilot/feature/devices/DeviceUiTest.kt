package com.chori503.netpilot.feature.devices

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.access.AccessActionPreview
import com.chori503.netpilot.domain.access.AccessWarning
import com.chori503.netpilot.domain.devices.NetworkDevice
import com.chori503.netpilot.domain.identification.Confidence
import com.chori503.netpilot.domain.identification.DeviceIdentity
import com.chori503.netpilot.domain.identification.DeviceType
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.ConnectedDevice
import com.chori503.netpilot.domain.model.ConnectionMedium
import com.chori503.netpilot.domain.model.DiscoverySource
import com.chori503.netpilot.domain.model.Ipv4Address
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.ui.theme.NetPilotTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val mac = MacAddress.parse("00:09:BF:4A:21:7C")!!

    private fun device(isThisPhone: Boolean = false, rules: Set<AccessRuleType> = emptySet()) = NetworkDevice(
        connection = ConnectedDevice(
            mac = mac,
            ipAddress = Ipv4Address.parse("192.168.100.30"),
            hostname = null,
            medium = ConnectionMedium.Wireless(band = null, signalDbm = null),
            isOnline = true,
            sources = setOf(DiscoverySource.ROUTER),
        ),
        identity = DeviceIdentity("Nintendo", "Nintendo", null, DeviceType.GAME_CONSOLE, Confidence.HIGH, false),
        activeRules = rules,
        isThisPhone = isThisPhone,
        isProtected = false,
    )

    /** The bottom sheet lives in its own window and animates in; wait until it is composed. */
    @OptIn(ExperimentalTestApi::class)
    private fun awaitText(text: String) = compose.waitUntilAtLeastOneExists(hasText(text), timeoutMillis = 5_000)

    @Test
    fun blockButtonsAreDisabledForThisPhoneButUnblockStaysAvailable() {
        compose.setContent {
            NetPilotTheme {
                DeviceDetailSheet(
                    device = device(isThisPhone = true, rules = setOf(AccessRuleType.INTERNET_BLOCK)),
                    capabilities = null,
                    runningAction = null,
                    onAction = {},
                    onProtectedChange = {},
                    onDismiss = {},
                )
            }
        }

        awaitText("Restaurar Internet")
        compose.onNodeWithText("Restaurar Internet").assertIsEnabled()
        compose.onNodeWithText("Bloquear Wi-Fi").assertIsNotEnabled()
    }

    @Test
    fun actionButtonReportsTheActionForOtherDevices() {
        var requested: AccessAction? = null
        compose.setContent {
            NetPilotTheme {
                DeviceDetailSheet(
                    device = device(),
                    capabilities = null,
                    runningAction = null,
                    onAction = { requested = it },
                    onProtectedChange = {},
                    onDismiss = {},
                )
            }
        }

        awaitText("Bloquear Internet")
        compose.onNodeWithText("Bloquear Internet").performClick()

        assertEquals(AccessAction.BLOCK_INTERNET, requested)
    }

    @Test
    fun refusedActionShowsReasonAndNoConfirmButton() {
        compose.setContent {
            NetPilotTheme {
                ConfirmActionDialog(
                    preview = AccessActionPreview(AccessAction.DENY_WIFI, mac, null, RouterError.WouldLockOutSelf(mac), emptySet()),
                    deviceName = "Celular",
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }

        compose.onNodeWithText("Acción no permitida").assertIsDisplayed()
        compose.onNodeWithText("Es este teléfono: bloquearlo te dejaría sin acceso al router.").assertIsDisplayed()
        compose.onNodeWithText("Confirmar").assertDoesNotExist()
    }

    @Test
    fun warningsAreListedBeforeConfirming() {
        var confirmed = false
        compose.setContent {
            NetPilotTheme {
                ConfirmActionDialog(
                    preview = AccessActionPreview(
                        AccessAction.BLOCK_INTERNET,
                        mac,
                        null,
                        blockedBy = null,
                        warnings = setOf(AccessWarning.RANDOMIZED_MAC),
                    ),
                    deviceName = "Consola Nintendo",
                    onConfirm = { confirmed = true },
                    onDismiss = {},
                )
            }
        }

        compose.onNodeWithText("Usa una MAC privada: si la cambia, el bloqueo dejará de aplicarse.").assertIsDisplayed()
        compose.onNodeWithText("Confirmar").performClick()
        assertEquals(true, confirmed)
    }
}
