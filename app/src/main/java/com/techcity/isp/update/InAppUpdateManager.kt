package com.techcity.isp.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class InAppUpdateManager(
    private val context: Context
) {
    private val updateDir: File
        get() = File(context.cacheDir, "updates").apply { mkdirs() }

    private var latestDownloadedApk: File? = null

    suspend fun downloadAndInstallApk(
        apkUrl: String,
        versionName: String,
        onProgress: (Int) -> Unit,
        onDownloaded: () -> Unit,
        onError: (String) -> Unit
    ) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val safeVersion = versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val targetFile = File(updateDir, "TechCityISP-$safeVersion.apk")

                val connection = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("User-Agent", "TechCityISP-Android-App")
                }

                try {
                    if (connection.responseCode !in 200..299) {
                        error("Failed to download APK (HTTP ${connection.responseCode})")
                    }

                    val totalBytes = connection.contentLengthLong
                    var downloadedBytes = 0L
                    var lastReportedProgress = -1

                    connection.inputStream.use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(8 * 1024)
                            while (true) {
                                val bytesRead = input.read(buffer)
                                if (bytesRead == -1) break
                                output.write(buffer, 0, bytesRead)
                                downloadedBytes += bytesRead

                                if (totalBytes > 0L) {
                                    val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                    if (pct != lastReportedProgress) {
                                        lastReportedProgress = pct
                                        withContext(Dispatchers.Main) {
                                            onProgress(pct)
                                        }
                                    }
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!targetFile.exists() || targetFile.length() <= 0L) {
                        error("Downloaded APK file is empty")
                    }

                    latestDownloadedApk = targetFile
                } finally {
                    connection.disconnect()
                }
            }
        }

        result.onSuccess {
            onDownloaded()
        }.onFailure { throwable ->
            onError(throwable.message ?: "APK download failed")
        }
    }

    fun launchPackageInstaller() {
        val apkFile = latestDownloadedApk ?: updateDir
            .listFiles()
            ?.filter { it.isFile && it.extension.equals("apk", ignoreCase = true) }
            ?.maxByOrNull { it.lastModified() }

        if (apkFile == null || !apkFile.exists()) {
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return
        }

        val authority = "${context.packageName}.fileprovider"
        val apkUri: Uri = FileProvider.getUriForFile(context, authority, apkFile)

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(installIntent)
    }
}
