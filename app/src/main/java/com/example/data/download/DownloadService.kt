package com.example.data.download

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.SonoraApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Keeps the app in the foreground while downloads run. Without it Android may cut the app's
 * internet or kill it when the user switches apps, especially in power saving mode.
 * The downloads themselves run in [YtDlpDownloadManager].
 */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val manager by lazy { (application as SonoraApplication).container.downloadManager }
    private var lastStartId = 0
    private var watcher: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        showForeground(activeCount())
        if (activeCount() == 0) {
            stopSelf(startId)
        } else if (watcher == null) {
            watcher = scope.launch {
                manager.downloads.map { list -> list.count { it.status.isActive } }.distinctUntilChanged().collect { active ->
                    // stopSelf(id) does nothing if a newer download has asked for the service since.
                    if (active == 0) stopSelf(lastStartId) else showForeground(active)
                }
            }
        }
        return START_NOT_STICKY
    }

    /** Android 15+ limits data-sync services to 6 hours a day and requires stopping promptly. */
    override fun onTimeout(startId: Int, fgsType: Int) = stopSelf()

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun activeCount(): Int = manager.downloads.value.count { it.status.isActive }

    private fun showForeground(active: Int) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, manager.serviceNotification(active), type)
        } catch (e: IllegalStateException) {
            // Not allowed from the background; the download carries on without the protection.
            Log.w(TAG, "Could not enter the foreground", e)
            stopSelf()
        }
    }

    companion object {
        private const val TAG = "DownloadService"
        private const val NOTIFICATION_ID = 4201

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java))
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Could not start the download service", e)
            }
        }
    }
}
