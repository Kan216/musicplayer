package com.example.data.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

enum class NetworkAccess { AVAILABLE, OFFLINE, /** Connected, but Android blocks this app (power or data saving). */ BLOCKED }

/** Tells whether this app can use the internet right now, and waits until it can. */
class NetworkGate(context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    private val access: Flow<NetworkAccess> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                // From Android 10 onBlockedStatusChanged always follows and has the real answer.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) trySend(NetworkAccess.AVAILABLE)
            }

            override fun onLost(network: Network) {
                trySend(NetworkAccess.OFFLINE)
            }

            override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
                trySend(if (blocked) NetworkAccess.BLOCKED else NetworkAccess.AVAILABLE)
            }
        }
        connectivity.registerDefaultNetworkCallback(callback)
        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }.conflate()

    /** Waits up to [timeoutMs] for usable internet and returns the last known state. */
    suspend fun await(timeoutMs: Long): NetworkAccess {
        var last = NetworkAccess.OFFLINE
        withTimeoutOrNull(timeoutMs) {
            access.first {
                last = it
                it == NetworkAccess.AVAILABLE
            }
        }
        return last
    }
}
