package com.techcity.isp.update

import android.Manifest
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

object UpdateNotificationHelper {
    const val CHANNEL_ID = "techcity_mandatory_update_channel"
    const val NOTIFICATION_ID = 9001

    const val ACTION_START_AUTO_UPDATE = "com.techcity.isp.update.ACTION_START_AUTO_UPDATE"
    const val EXTRA_APK_URL = "extra_apk_url"
    const val EXTRA_VERSION_NAME = "extra_version_name"
    const val EXTRA_VERSION_CODE = "extra_version_code"
    const val EXTRA_TAG_NAME = "extra_tag_name"
    const val EXTRA_RELEASE_NOTES = "extra_release_notes"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Mandatory App Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Mandatory notifications when a new TechCity ISP app version is available"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showMandatoryUpdateNotification(
        context: Context,
        release: AppReleaseInfo
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val actionIntent = Intent(context, UpdateActionReceiver::class.java).apply {
            action = ACTION_START_AUTO_UPDATE
            putExtra(EXTRA_APK_URL, release.apkDownloadUrl)
            putExtra(EXTRA_VERSION_NAME, release.versionName)
            putExtra(EXTRA_VERSION_CODE, release.versionCode)
            putExtra(EXTRA_TAG_NAME, release.tagName)
            putExtra(EXTRA_RELEASE_NOTES, release.releaseNotes)
        }

        val updatePendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID + 1,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Mandatory Update Available: v${release.versionName}")
            .setContentText("Tap 'App Update' to auto-download and install the latest version.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    if (release.releaseNotes.isNotBlank()) {
                        "Mandatory update v${release.versionName} is required.\n${release.releaseNotes}"
                    } else {
                        "Mandatory update v${release.versionName} is available. Tap 'App Update' to start auto update."
                    }
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .addAction(
                android.R.drawable.stat_sys_download,
                "App Update",
                updatePendingIntent
            )
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun showDownloadProgressNotification(
        context: Context,
        versionName: String,
        progress: Int
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Updating App to v$versionName")
            .setContentText("Downloading update... $progress%")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress.coerceIn(0, 100), false)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun showReadyToInstallNotification(
        context: Context,
        release: AppReleaseInfo
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val actionIntent = Intent(context, UpdateActionReceiver::class.java).apply {
            action = ACTION_START_AUTO_UPDATE
            putExtra(EXTRA_APK_URL, release.apkDownloadUrl)
            putExtra(EXTRA_VERSION_NAME, release.versionName)
            putExtra(EXTRA_VERSION_CODE, release.versionCode)
            putExtra(EXTRA_TAG_NAME, release.tagName)
            putExtra(EXTRA_RELEASE_NOTES, release.releaseNotes)
        }

        val installPendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID + 2,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Update Ready: v${release.versionName}")
            .setContentText("Download complete. Tap 'App Update' to install.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(installPendingIntent)
            .addAction(
                android.R.drawable.stat_sys_download_done,
                "App Update",
                installPendingIntent
            )
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancelNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
