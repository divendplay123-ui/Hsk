package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val changelog: String = ""
)

sealed class UpdateCheckResult {
    data object UpToDate : UpdateCheckResult()
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult()
    data object Failed : UpdateCheckResult()
}

data class AppUpdateUiState(
    val currentVersionName: String,
    val isChecking: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val isBannerDismissed: Boolean = false,
    val statusMessage: String? = null
) {
    val showBanner: Boolean
        get() = availableUpdate != null && !isBannerDismissed
}

object AppUpdateChecker {

    private const val VERSION_MANIFEST_URL =
        "https://raw.githubusercontent.com/divendplay123-ui/Hsk/main/version.json"
    private const val GITHUB_LATEST_RELEASE_API =
        "https://api.github.com/repos/divendplay123-ui/Hsk/releases/latest"
    const val DEFAULT_DOWNLOAD_URL =
        "https://raw.githubusercontent.com/divendplay123-ui/Hsk/main/apk/Hanzi-HSK.apk"

    private const val CONNECT_TIMEOUT_MS = 3_000
    private const val READ_TIMEOUT_MS = 3_500
    private const val TOTAL_CHECK_TIMEOUT_MS = 4_500L

    private val ALLOWED_GITHUB_HOSTS = setOf(
        "github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com"
    )

    suspend fun checkForUpdate(
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        withTimeoutOrNull(TOTAL_CHECK_TIMEOUT_MS) {
            val manifestResponse = fetchUrlText(VERSION_MANIFEST_URL)
            val remoteInfo = when {
                manifestResponse.body != null -> parseVersionJson(manifestResponse.body)
                manifestResponse.httpCode == HttpURLConnection.HTTP_NOT_FOUND -> {
                    val releaseResponse = fetchUrlText(GITHUB_LATEST_RELEASE_API)
                    releaseResponse.body?.let { parseGithubReleaseJson(it) }
                }
                else -> null
            } ?: return@withTimeoutOrNull UpdateCheckResult.Failed

            if (isNewerVersion(
                    remoteVersionCode = remoteInfo.versionCode,
                    remoteVersionName = remoteInfo.versionName,
                    currentVersionCode = currentVersionCode,
                    currentVersionName = currentVersionName
                )
            ) {
                UpdateCheckResult.UpdateAvailable(remoteInfo)
            } else {
                UpdateCheckResult.UpToDate
            }
        } ?: UpdateCheckResult.Failed
    }

    internal fun parseVersionJson(jsonText: String): AppUpdateInfo? = runCatching {
        val obj = JSONObject(jsonText)
        val versionCode = obj.optInt("versionCode", 0)
        val versionName = obj.optString("versionName", "").trim()
        if (versionCode <= 0 && versionName.isEmpty()) return null
        val rawUrl = obj.optString("downloadUrl", "").trim()
        val safeUrl = if (isTrustedGitHubUrl(rawUrl)) rawUrl else DEFAULT_DOWNLOAD_URL
        val changelog = obj.optString("changelog", "").trim()
        AppUpdateInfo(
            versionCode = versionCode,
            versionName = versionName.ifEmpty { versionCode.toString() },
            downloadUrl = safeUrl,
            changelog = changelog
        )
    }.getOrNull()

    internal fun parseGithubReleaseJson(jsonText: String): AppUpdateInfo? = runCatching {
        val obj = JSONObject(jsonText)
        val tagName = obj.optString("tag_name", "").trim()
        val cleanVersion = tagName.removePrefix("v").removePrefix("V").trim()
        if (cleanVersion.isEmpty()) return null

        var apkUrl: String? = null
        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val url = asset.optString("browser_download_url", "").trim()
                if (name.endsWith(".apk", ignoreCase = true) && isTrustedGitHubUrl(url)) {
                    apkUrl = url
                    break
                }
            }
        }
        val htmlUrl = obj.optString("html_url", "").trim()
        val safeUrl = when {
            apkUrl != null -> apkUrl
            isTrustedGitHubUrl(htmlUrl) -> htmlUrl
            else -> DEFAULT_DOWNLOAD_URL
        }
        val bodyLine = obj.optString("body", "")
            .lineSequence()
            .map { it.trim().trimStart('#', '-', '*', ' ') }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
            .take(120)

        AppUpdateInfo(
            versionCode = 0,
            versionName = cleanVersion,
            downloadUrl = safeUrl,
            changelog = bodyLine
        )
    }.getOrNull()

    internal fun isNewerVersion(
        remoteVersionCode: Int,
        remoteVersionName: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): Boolean {
        if (remoteVersionCode > 0 && currentVersionCode > 0 && remoteVersionCode != currentVersionCode) {
            return remoteVersionCode > currentVersionCode
        }
        return compareSemVer(remoteVersionName, currentVersionName) > 0
    }

    internal fun compareSemVer(a: String, b: String): Int {
        val partsA = parseVersionParts(a)
        val partsB = parseVersionParts(b)
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        return cleaned.split('.', '-', '_')
            .mapNotNull { token -> token.takeWhile { it.isDigit() }.toIntOrNull() }
    }

    internal fun isTrustedGitHubUrl(rawUrl: String): Boolean {
        if (rawUrl.isBlank()) return false
        return runCatching {
            val uri = URI(rawUrl)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()
            scheme == "https" && host in ALLOWED_GITHUB_HOSTS
        }.getOrDefault(false)
    }

    private data class FetchResult(val httpCode: Int, val body: String?)

    private fun fetchUrlText(urlString: String): FetchResult {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "HanziHSK-Android")
            }
            val code = connection.responseCode
            if (code in 200..299) {
                val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                FetchResult(code, text)
            } else {
                FetchResult(code, null)
            }
        } catch (_: Exception) {
            FetchResult(-1, null)
        } finally {
            connection?.disconnect()
        }
    }
}
