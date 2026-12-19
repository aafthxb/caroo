package com.caroo.vehiclestudio.data.updater

import com.caroo.vehiclestudio.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@Serializable
data class GitHubAsset(
    val name: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String,
    val size: Long = 0L,
    @SerialName("content_type") val contentType: String = ""
)

@Serializable
data class GitHubReleaseResponse(
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAsset> = emptyList()
)

data class ReleaseUpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val title: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val isSimulatedPreview: Boolean = false
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class UpdateRequired(val release: ReleaseUpdateInfo) : UpdateCheckResult
    data class CheckFailed(val reason: String) : UpdateCheckResult
}

object GitHubReleaseChecker {

    // Set to true to always lock the app on the mandatory Update Gate screen for UI testing:
    const val DEBUG_FORCE_UPDATE_GATE = false

    private val json = Json { ignoreUnknownKeys = true }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    fun mockPreviewRelease(): ReleaseUpdateInfo = ReleaseUpdateInfo(
        versionName = "0.2.0",
        versionCode = BuildConfig.VERSION_CODE + 1,
        title = "Dark Studio HUD v0.2.0",
        releaseNotes = buildString {
            appendLine("• Improved 360° scan alignment & lighting checks")
            appendLine("• Refined WebView safe-area insets & zero-flash skeleton")
            appendLine("• Updated GitHub APK in-app download engine")
            append("• General stability and performance fixes")
        },
        apkDownloadUrl = "mock://preview/caroo-studio-0.2.0.apk",
        apkFileName = "caroo-studio-0.2.0.apk",
        apkSizeBytes = 28L * 1024L * 1024L,
        isSimulatedPreview = true
    )

    suspend fun checkLatestRelease(
        currentVersionName: String = BuildConfig.VERSION_NAME,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        forceGate: Boolean = DEBUG_FORCE_UPDATE_GATE
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (forceGate) {
            return@withContext UpdateCheckResult.UpdateRequired(mockPreviewRelease())
        }

        val repoSlug = BuildConfig.GITHUB_RELEASE_REPO.trim().trim('/')
        if (repoSlug.isBlank() || repoSlug == "OWNER/REPO" || !repoSlug.contains('/')) {
            return@withContext UpdateCheckResult.CheckFailed(
                "GitHub repository not configured yet (BuildConfig.GITHUB_RELEASE_REPO)"
            )
        }

        val url = "https://api.github.com/repos/$repoSlug/releases/latest"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "CarooVehicleStudio/${currentVersionName}")
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.CheckFailed("GitHub API HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                val release = json.decodeFromString<GitHubReleaseResponse>(body)

                // Never force draft or prerelease builds
                if (release.draft || release.prerelease) {
                    return@withContext UpdateCheckResult.UpToDate
                }

                val apkAsset = release.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true)
                } ?: return@withContext UpdateCheckResult.CheckFailed(
                    "Latest stable release contains no .apk asset"
                )

                val remoteVersionName = normalizeVersion(release.tagName)
                val remoteVersionCode = parseVersionCode(remoteVersionName, currentVersionCode)

                if (isNewerVersion(remoteVersionName, currentVersionName) || remoteVersionCode > currentVersionCode) {
                    UpdateCheckResult.UpdateRequired(
                        ReleaseUpdateInfo(
                            versionName = remoteVersionName,
                            versionCode = remoteVersionCode,
                            title = release.name?.takeIf { it.isNotBlank() } ?: "Version $remoteVersionName",
                            releaseNotes = release.body?.takeIf { it.isNotBlank() }
                                ?: "Performance improvements and bug fixes.",
                            apkDownloadUrl = apkAsset.browserDownloadUrl,
                            apkFileName = apkAsset.name,
                            apkSizeBytes = apkAsset.size,
                            isSimulatedPreview = false
                        )
                    )
                } else {
                    UpdateCheckResult.UpToDate
                }
            }
        }.getOrElse { error ->
            UpdateCheckResult.CheckFailed(error.message ?: "Unable to reach GitHub Releases")
        }
    }

    internal fun normalizeVersion(tag: String): String {
        return tag.trim().removePrefix("v").removePrefix("V")
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = normalizeVersion(remote).split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = normalizeVersion(current).split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionCode(versionName: String, fallbackCurrent: Int): Int {
        val parts = normalizeVersion(versionName).split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val major = parts.getOrElse(0) { 0 }
        val minor = parts.getOrElse(1) { 0 }
        val patch = parts.getOrElse(2) { 0 }
        val derived = major * 10000 + minor * 100 + patch
        return if (derived > 0) derived else fallbackCurrent
    }
}
