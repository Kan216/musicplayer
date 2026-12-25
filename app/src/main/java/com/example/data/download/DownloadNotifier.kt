package com.example.data.download

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/** Progress / result notifications for yt-dlp downloads. Silently no-ops without permission. */
class DownloadNotifier(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_downloads),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notification_channel_downloads_desc)
                setShowBadge(false)
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    /** Shown by [DownloadService] while anything is downloading. */
    fun service(active: Int): Notification =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(context.resources.getQuantityString(R.plurals.downloading_tracks, active, active))
            .setContentIntent(openDownloads())
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    fun showProgress(task: YtDlpDownload) {
        val indeterminate = task.progress < 0f || task.status != DownloadStatus.DOWNLOADING
        val text = if (task.waitingForNetwork) "Waiting for internet…" else when (task.status) {
            DownloadStatus.QUEUED -> "Waiting…"
            DownloadStatus.FETCHING_INFO -> "Reading video info…"
            DownloadStatus.SAVING -> "Saving to library…"
            else -> "${(task.progress * 100).toInt().coerceIn(0, 100)}%" +
                (if (task.etaSeconds > 0) " · ${task.etaSeconds}s left" else "")
        }
        notify(
            task.id,
            base(task)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setProgress(100, (task.progress * 100).toInt().coerceIn(0, 100), indeterminate)
                .build(),
        )
    }

    fun showCompleted(task: YtDlpDownload) {
        notify(
            task.id,
            base(task)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentText("Saved to Downloads · ready offline")
                .setAutoCancel(true)
                .build(),
        )
    }

    fun showFailed(task: YtDlpDownload) {
        notify(
            task.id,
            base(task)
                .setSmallIcon(android.R.drawable.stat_notify_error)
                .setContentText(task.error ?: "Download failed")
                .setStyle(NotificationCompat.BigTextStyle().bigText(task.error ?: "Download failed"))
                .setAutoCancel(true)
                .build(),
        )
    }

    fun cancel(id: String) {
        manager.cancel(TAG, id.hashCode())
    }

    private fun openDownloads(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_DOWNLOADS
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun base(task: YtDlpDownload): NotificationCompat.Builder =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(task.title)
            .setSubText(task.artist)
            .setContentIntent(openDownloads())
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)

    @SuppressLint("MissingPermission") // checked just below
    private fun notify(id: String, notification: Notification) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!allowed) return
        try {
            manager.notify(TAG, id.hashCode(), notification)
        } catch (_: SecurityException) {
        }
    }

    companion object {
        const val CHANNEL_ID = "sonora_downloads_channel"
        private const val TAG = "ytdlp"
    }
}
