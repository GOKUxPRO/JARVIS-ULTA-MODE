package com.jarvispro.stark.core.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Describes the transport of the default network link.
 * This reports link type only, not whether internet access has been validated.
 */
enum class ConnectionType {
    NONE,
    WIFI,
    CELLULAR,
    ETHERNET,
    OTHER,
}

class ConnectivityRepository(context: Context) {

    private val connectivityManager: ConnectivityManager =
        context.applicationContext.getSystemService(ConnectivityManager::class.java)

    fun observe(): Flow<ConnectionType> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                trySend(networkCapabilities.toConnectionType())
            }

            override fun onLost(network: Network) {
                trySend(ConnectionType.NONE)
            }
        }
        trySend(currentConnectionType())
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()

    private fun currentConnectionType(): ConnectionType {
        val network = connectivityManager.activeNetwork ?: return ConnectionType.NONE
        val capabilities = connectivityManager.getNetworkCapabilities(network)
            ?: return ConnectionType.NONE
        return capabilities.toConnectionType()
    }
}

private fun NetworkCapabilities.toConnectionType(): ConnectionType = when {
    hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionType.WIFI
    hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionType.CELLULAR
    hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionType.ETHERNET
    hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> ConnectionType.OTHER
    else -> ConnectionType.NONE
}
