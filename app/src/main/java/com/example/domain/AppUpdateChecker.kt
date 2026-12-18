package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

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
    private const val GITHUB_APK_CONTENTS_API =
        "https://api.github.com/repos/divendplay123-ui/Hsk/contents/apk"
    private const val GITHUB_APK_COMMITS_API =
        "https://api.github.com/repos/divendplay123-ui/Hsk/commits?path=apk/Hanzi-HSK.apk&per_page=1"
    private const val GITHUB_LATEST_RELEASE_API =
        "https://api.github.com/repos/divendplay123-ui/Hsk/releases/latest"
    const val DEFAULT_DOWNLOAD_URL =
        "https://github.com/divendplay123-ui/Hsk/releases/latest/download/Hanzi-HSK.apk"

    // Generous timeouts so slow mobile networks / VPNs reliably reach GitHub in background
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val TOTAL_CHECK_TIMEOUT_MS = 22_000L
    // Grace window so committing an APK minutes after compiling it never triggers a false update
    private const val COMMIT_TIME_GRACE_MS = 15 * 60_000L

    private val ALLOWED_GITHUB_HOSTS = setOf(
        "github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    internal data class RemoteApkBlob(
        val sha: String,
        val sizeBytes: Long,
        val downloadUrl: String
    )

    internal data class RemoteCommitInfo(
        val shortSha: String,
        val commitTimeMs: Long,
        val message: String
    )

    suspend fun checkForUpdate(
        currentVersionCode: Int,
        currentVersionName: String,
        installedApkPath: String? = null,
        buildTimestampMs: Long = 0L
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        withTimeoutOrNull(TOTAL_CHECK_TIMEOUT_MS) {
            val cacheBust = System.currentTimeMillis()
            var anySuccess = false

            // 1. Primary authoritative check: version.json (no GitHub API rate limit, cache-busted).
            //    When version.json is reachable and valid, trust its version comparison directly so
            //    already-updated installs never get stuck in a false-positive update loop due to
            //    APK re-signing or build-vs-commit timestamp differences.
            val manifestResponse = fetchUrlText("$VERSION_MANIFEST_URL?t=$cacheBust")
            val manifestInfo = manifestResponse.body?.let { parseVersionJson(it) }
            if (manifestInfo != null) {
                return@withTimeoutOrNull if (isNewerVersion(
                        remoteVersionCode = manifestInfo.versionCode,
                        remoteVersionName = manifestInfo.versionName,
                        currentVersionCode = currentVersionCode,
                        currentVersionName = currentVersionName
                    )
                ) {
                    UpdateCheckResult.UpdateAvailable(manifestInfo)
                } else {
                    UpdateCheckResult.UpToDate
                }
            }

            // 2. Fallback when version.json is unreachable: GitHub Releases API
            val releaseResponse = fetchUrlText(GITHUB_LATEST_RELEASE_API)
            val releaseInfo = releaseResponse.body?.let { parseGithubReleaseJson(it) }
            if (releaseInfo != null) {
                anySuccess = true
                if (isNewerVersion(
                        remoteVersionCode = releaseInfo.versionCode,
                        remoteVersionName = releaseInfo.versionName,
                        currentVersionCode = currentVersionCode,
                        currentVersionName = currentVersionName
                    )
                ) {
                    return@withTimeoutOrNull UpdateCheckResult.UpdateAvailable(releaseInfo)
                }
            }

            // 3. Fallback when version.json is unreachable: APK blob SHA + commit timestamp
            val localApkSha = installedApkPath
                ?.takeIf { it.isNotBlank() }
                ?.let { computeGitBlobSha1(File(it)) }

            val contentsResponse = fetchUrlText(GITHUB_APK_CONTENTS_API)
            val remoteBlob = contentsResponse.body?.let { parseApkContentsJson(it) }
            if (remoteBlob != null) {
                anySuccess = true
                if (localApkSha != null && remoteBlob.sha.equals(localApkSha, ignoreCase = true)) {
                    return@withTimeoutOrNull UpdateCheckResult.UpToDate
                }
                if (localApkSha != null && !remoteBlob.sha.equals(localApkSha, ignoreCase = true)) {
                    val commitResp = fetchUrlText(GITHUB_APK_COMMITS_API)
                    val latestCommit = commitResp.body?.let { parseLatestCommitJson(it) }
                    val isNewerByCommitTime = latestCommit != null &&
                        buildTimestampMs > 0L &&
                        latestCommit.commitTimeMs > buildTimestampMs + COMMIT_TIME_GRACE_MS
                    if (isNewerByCommitTime && latestCommit != null) {
                        return@withTimeoutOrNull UpdateCheckResult.UpdateAvailable(
                            AppUpdateInfo(
                                versionCode = currentVersionCode + 1,
                                versionName = "$currentVersionName (${latestCommit.shortSha})",
                                downloadUrl = remoteBlob.downloadUrl,
                                changelog = latestCommit.message
                            )
                        )
                    }
                }
            }

            if (anySuccess) UpdateCheckResult.UpToDate else UpdateCheckResult.Failed
        } ?: UpdateCheckResult.Failed
    }

    internal fun computeGitBlobSha1(file: File): String? = runCatching {
        if (!file.exists() || !file.isFile || !file.canRead()) return null
        val size = file.length()
        if (size <= 0L) return null
        val digest = MessageDigest.getInstance("SHA-1")
        digest.update("blob $size\u0000".toByteArray(Charsets.UTF_8))
        val buffer = ByteArray(16 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    internal fun computeGitBlobSha1(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-1")
        digest.update("blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8))
        digest.update(bytes)
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    internal fun parseApkContentsJson(jsonText: String): RemoteApkBlob? = runCatching {
        val array = JSONArray(jsonText)
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val name = item.optString("name", "")
            if (name.endsWith(".apk", ignoreCase = true)) {
                val sha = item.optString("sha", "").trim()
                val size = item.optLong("size", 0L)
                val rawUrl = item.optString("download_url", "").trim()
                val safeUrl = if (isTrustedGitHubUrl(rawUrl)) rawUrl else DEFAULT_DOWNLOAD_URL
                if (sha.isNotEmpty()) {
                    return@runCatching RemoteApkBlob(
                        sha = sha,
                        sizeBytes = size,
                        downloadUrl = safeUrl
                    )
                }
            }
        }
        null
    }.getOrNull()

    internal fun parseLatestCommitJson(jsonText: String): RemoteCommitInfo? = runCatching {
        val array = JSONArray(jsonText)
        if (array.length() == 0) return null
        val first = array.optJSONObject(0) ?: return null
        val sha = first.optString("sha", "").trim()
        val commitObj = first.optJSONObject("commit") ?: return null
        val committer = commitObj.optJSONObject("committer") ?: commitObj.optJSONObject("author")
        val dateStr = committer?.optString("date", "")?.trim().orEmpty()
        val timeMs = parseIsoUtcMillis(dateStr) ?: return null
        val messageLine = commitObj.optString("message", "")
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
            .take(100)
        RemoteCommitInfo(
            shortSha = sha.take(7).ifEmpty { "new" },
            commitTimeMs = timeMs,
            message = messageLine
        )
    }.getOrNull()

    internal fun parseIsoUtcMillis(iso: String): Long? {
        val trimmed = iso.trim()
        if (trimmed.isEmpty()) return null
        val normalized = trimmed
            .replace(Regex("\\.(\\d+)")) { match ->
                val frac = match.groupValues[1].padEnd(3, '0').take(3)
                ".$frac"
            }
            .replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                val pos = java.text.ParsePosition(0)
                val date = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(normalized, pos)
                if (date != null && pos.index == normalized.length) date.time else null
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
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
                setRequestProperty("Accept", "application/vnd.github+json, application/json")
                setRequestProperty("Cache-Control", "no-cache")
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
