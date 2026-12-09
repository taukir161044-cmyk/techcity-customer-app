package bd.net.techcity.customer.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class ReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256Hex: String?,
    val notes: String? = null,
    val forceUpdate: Boolean = false,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class Available(val info: ReleaseInfo) : UpdateState
    data class Downloading(val progressPct: Int) : UpdateState
    data class ReadyToInstall(val apkFile: File) : UpdateState
    data class Error(val message: String) : UpdateState
}

suspend fun fetchLatestGitHubRelease(
    client: OkHttpClient = OkHttpClient(),
    ownerRepo: String = "taukir161044-cmyk/techcity-customer-app",
): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
    try {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$ownerRepo/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException("GitHub API error: HTTP ${response.code}")
                )
            }
            val bodyStr = response.body?.string().orEmpty()
            val json = JSONObject(bodyStr)
            val tagName = json.optString("tag_name").removePrefix("v")
            val notes = json.optString("body").takeIf { it.isNotBlank() }
            val assets = json.optJSONArray("assets")

            var apkUrl: String? = null
            var sha256Url: String? = null

            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name")
                    val dlUrl = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = dlUrl
                    } else if (name.endsWith(".sha256", ignoreCase = true)) {
                        sha256Url = dlUrl
                    }
                }
            }

            if (apkUrl.isNullOrBlank()) {
                return@withContext Result.failure(IllegalStateException("No APK asset found in release"))
            }

            val expectedSha256 = sha256Url?.let { hashUrl ->
                val hashReq = Request.Builder().url(hashUrl).build()
                client.newCall(hashReq).execute().use { hRes ->
                    if (hRes.isSuccessful) {
                        hRes.body?.string()?.trim()?.split(Regex("\\s+"))?.firstOrNull()
                    } else {
                        null
                    }
                }
            }

            val plusCode = tagName.substringAfter("+", "").toIntOrNull()
    val parsedVersionCode = plusCode ?: tagName.substringBefore("+")
        .split(".")
        .mapNotNull { it.toIntOrNull() }
        .fold(0) { acc, part -> acc * 100 + part }
        .takeIf { it > 0 } ?: 1

            Result.success(
                ReleaseInfo(
                    versionCode = parsedVersionCode,
                    versionName = tagName.ifBlank { "latest" },
                    apkUrl = apkUrl,
                    sha256Hex = expectedSha256,
                    notes = notes,
                )
            )
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}

class InAppUpdateManager(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build(),
) {
    private val updatesDir: File
        get() = File(context.cacheDir, "updates").apply { mkdirs() }

    suspend fun downloadAndVerify(info: ReleaseInfo, onProgress: (Int) -> Unit): Result<File> =
        withContext(Dispatchers.IO) {
            if (!info.apkUrl.startsWith("https://", ignoreCase = true)) {
                return@withContext Result.failure(IllegalArgumentException("Insecure download URL blocked"))
            }

            val targetFile = File(updatesDir, "TechCityISP-${info.versionCode}.apk")
            if (targetFile.exists()) targetFile.delete()

            try {
                val request = Request.Builder().url(info.apkUrl).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("Download failed: HTTP ${response.code}"))
                    }
                    val body = response.body ?: return@withContext Result.failure(IllegalStateException("Empty response body"))
                    val totalBytes = body.contentLength()
                    var downloaded = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(8192)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (totalBytes > 0) {
                                    onProgress(((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100))
                                }
                            }
                            output.flush()
                        }
                    }
                }

                val expectedHash = info.sha256Hex?.trim()?.lowercase()
                if (!expectedHash.isNullOrBlank()) {
                    val actualHash = sha256(targetFile).lowercase()
                    if (actualHash != expectedHash) {
                        targetFile.delete()
                        return@withContext Result.failure(SecurityException("SHA-256 verification failed"))
                    }
                }

                Result.success(targetFile)
            } catch (e: Exception) {
                if (targetFile.exists()) targetFile.delete()
                Result.failure(e)
            }
        }

    fun canInstallApks(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun openUnknownSourcesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun launchInstaller(apkFile: File): Result<Unit> {
        if (!apkFile.exists()) {
            return Result.failure(IllegalStateException("APK file not found"))
        }
        if (!canInstallApks()) {
            openUnknownSourcesSettings()
            return Result.failure(IllegalStateException("Enable 'Install unknown apps' permission first"))
        }
        return try {
            val authority = "${context.packageName}.fileprovider"
            val uri: Uri = FileProvider.getUriForFile(context, authority, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
