package com.masroofy

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.google.firebase.auth.FirebaseAuth
import com.masroofy.data.sync.CloudSyncManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@HiltAndroidApp
class MasrofyApplication : Application() {

    @Inject lateinit var cloudSyncManager: CloudSyncManager

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private companion object {
        const val RECONNECT_DEBOUNCE_MS = 30_000L
        const val HOURLY_INTERVAL_MS = 60L * 60L * 1000L
    }

    override fun onCreate() {
        super.onCreate()
        startNetworkReconnectObserver()
        startHourlySyncLoop()
    }

    private fun startNetworkReconnectObserver() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val now = System.currentTimeMillis()
                if (now - lastReconnectSyncMs < RECONNECT_DEBOUNCE_MS) return
                lastReconnectSyncMs = now
                appScope.launch {
                    if (FirebaseAuth.getInstance().currentUser != null) {
                        cloudSyncManager.syncNow()
                    }
                }
            }
        }
        networkCallback = callback
        lastReconnectSyncMs = System.currentTimeMillis()
        runCatching {
            cm.registerNetworkCallback(
                NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    .build(),
                callback
            )
        }
    }

    private var lastReconnectSyncMs: Long = 0L

    private fun startHourlySyncLoop() {
        appScope.launch {
            while (true) {
                delay(HOURLY_INTERVAL_MS)
                val user = FirebaseAuth.getInstance().currentUser ?: continue
                val lastSync = cloudSyncManager.lastSyncTimestamp.value
                val elapsed = System.currentTimeMillis() - lastSync
                if (lastSync == 0L || elapsed >= HOURLY_INTERVAL_MS) {
                    cloudSyncManager.syncNow()
                }
            }
        }
    }

    override fun onTerminate() {
        (getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)
            ?.let { cm -> networkCallback?.let { runCatching { cm.unregisterNetworkCallback(it) } } }
        networkCallback = null
        appScope.cancel()
        super.onTerminate()
    }
}
