package com.chori503.netpilot.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.chori503.netpilot.domain.network.LanSnapshot
import com.chori503.netpilot.domain.network.LocalNetworkInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads the phone's address on the Wi-Fi/Ethernet network.
 *
 * It scans every network instead of using `activeNetwork`: when the router has no Internet the
 * system makes mobile data the active network, yet the Wi-Fi LAN is exactly the one we need.
 */
@Singleton
class AndroidLocalNetworkInfo @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : LocalNetworkInfo {

    private val connectivity: ConnectivityManager?
        get() = context.getSystemService(ConnectivityManager::class.java)

    override fun current(): LanSnapshot? {
        val manager = connectivity ?: return null
        return lanNetworks(manager).firstNotNullOfOrNull { network -> snapshotOf(manager, network) }
    }

    // allNetworks is deprecated in API 31 in favour of callbacks, but it is the only synchronous
    // way to inspect non-default networks and remains functional.
    @Suppress("DEPRECATION")
    private fun lanNetworks(manager: ConnectivityManager): List<Network> =
        manager.allNetworks.filter { network ->
            val capabilities = manager.getNetworkCapabilities(network) ?: return@filter false
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        }

    private fun snapshotOf(manager: ConnectivityManager, network: Network): LanSnapshot? {
        val link = manager.getLinkProperties(network) ?: return null
        return LanSnapshotResolver.resolve(
            addresses = link.linkAddresses.map { InterfaceAddress(it.address, it.prefixLength) },
            defaultGateways = link.routes.filter { it.isDefaultRoute }.mapNotNull { it.gateway },
        )
    }
}
