package com.techcity.isp.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val tagName: String,
    val versionCode: Int,
    val versionName: String,
    val apkDownloadUrl: String?,
    val releaseNotes: String,
    val isUpdateAvailable: Boolean
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateUiState
    data class Downloading(val progress: Int, val release: AppReleaseInfo) : UpdateUiState
    data class ReadyToInstall(val release: AppReleaseInfo) : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

suspend fun fetchLatestGitHubRelease(
    currentVersionCode: Int,
    owner: String = "taukir161044-cmyk",
    repo: String = "techcity-customer-app"
): Result<AppReleaseInfo> = withContext(Dispatchers.IO) {
    runCatching {
        val endpoint = "https://api.github.com/repos/$owner/$repo/releases/latest"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "TechCityISP-Android-App")
        }

        try {
            if (connection.responseCode !in 200..299) {
                error("GitHub API returned HTTP ${connection.responseCode}")
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)

            val tagName = json.optString("tag_name", "")
            val releaseNotes = json.optString("body", "")
            val parsedName = tagName.removePrefix("v").substringBefore("+")
            val parsedCode = tagName.substringAfter("+", missingDelimiterValue = "").toIntOrNull()
                ?: Regex("""\+(\d+)""").find(tagName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: 0

            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", null)
                        break
                    }
                }
            }

            AppReleaseInfo(
                tagName = tagName,
                versionCode = parsedCode,
                versionName = parsedName.ifBlank { tagName },
                apkDownloadUrl = apkUrl,
                releaseNotes = releaseNotes,
                isUpdateAvailable = parsedCode > currentVersionCode && !apkUrl.isNullOrBlank()
            )
        } finally {
            connection.disconnect()
        }
    }
}
