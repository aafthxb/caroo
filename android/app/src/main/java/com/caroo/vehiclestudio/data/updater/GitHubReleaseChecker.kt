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
        versionName = "0.16",
        versionCode = BuildConfig.VERSION_CODE + 1,
        title = "Material 3 Expressive v0.16",
        releaseNotes = cleanReleaseNotes(
            buildString {
                appendLine("- Material 3 Expressive dark theme")
                appendLine("- Smoother bottom-bar transitions")
                append("- Cleaner Explore grid layout")
            }
        ),
        apkDownloadUrl = "mock://preview/Caroo-v0.16.apk",
        apkFileName = "Caroo-v0.16.apk",
        apkSizeBytes = 18_400_000L,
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

                val installedVersionName = normalizeVersion(currentVersionName)
                val remoteVersionName = normalizeVersion(release.tagName)
                val remoteVersionCode = parseVersionCode(remoteVersionName, currentVersionCode)

                if (isNewerVersion(remoteVersionName, installedVersionName)) {
                    val cleanedTitle = release.name
                        ?.takeIf { it.isNotBlank() }
                        ?.let(::cleanReleaseNotes)
                        ?: "Version $remoteVersionName"
                    UpdateCheckResult.UpdateRequired(
                        ReleaseUpdateInfo(
                            versionName = remoteVersionName,
                            versionCode = remoteVersionCode,
                            title = cleanedTitle,
                            releaseNotes = cleanReleaseNotes(release.body),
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
        return tag.trim().trimStart { it == 'v' || it == 'V' }.trim()
    }

    internal fun formatVersionTag(version: String): String {
        val normalized = normalizeVersion(version)
        return if (normalized.isEmpty()) "v0" else "v$normalized"
    }

    internal fun parseSemanticVersion(version: String): List<Int> {
        val core = normalizeVersion(version)
            .substringBefore('-')
            .substringBefore('+')
        val parts = core.split(".")
            .map { segment -> segment.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        return List(maxOf(3, parts.size)) { index -> parts.getOrElse(index) { 0 } }
    }

    internal fun compareVersions(remote: String, installed: String): Int {
        val rParts = parseSemanticVersion(remote)
        val iParts = parseSemanticVersion(installed)
        val maxLen = maxOf(rParts.size, iParts.size)
        for (i in 0 until maxLen) {
            val cmp = rParts.getOrElse(i) { 0 }.compareTo(iParts.getOrElse(i) { 0 })
            if (cmp != 0) return cmp
        }
        return 0
    }

    internal fun isNewerVersion(remote: String, installed: String): Boolean {
        return compareVersions(remote, installed) > 0
    }

    internal fun cleanReleaseNotes(raw: String?): String {
        if (raw.isNullOrBlank()) return "Performance improvements and bug fixes."
        val linkRegex = Regex("""\[([^\]\n]+)\]\([^)\n]+\)""")
        val headingRegex = Regex("""^#{1,6}\s+""")
        val blockquoteRegex = Regex("""^>\s?""")
        val bulletRegex = Regex("""^[-*+]\s+""")
        val italicRegex = Regex("""\*([^*\n]+)\*""")
        val multiBlankRegex = Regex("""\n{3,}""")

        val cleaned = raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lineSequence()
            .map { line ->
                line.trimStart()
                    .replace(linkRegex, "$1")
                    .replace(headingRegex, "")
                    .replace(blockquoteRegex, "")
                    .replace(bulletRegex, "")
                    .replace("**", "")
                    .replace("__", "")
                    .replace("~~", "")
                    .replace("`", "")
                    .replace(italicRegex, "$1")
                    .replace("*", "")
                    .trimEnd()
            }
            .joinToString("\n")
            .replace(multiBlankRegex, "\n\n")
            .trim()

        return cleaned.ifBlank { "Performance improvements and bug fixes." }
    }

    private fun parseVersionCode(versionName: String, fallbackCurrent: Int): Int {
        val parts = parseSemanticVersion(versionName)
        val major = parts.getOrElse(0) { 0 }
        val minor = parts.getOrElse(1) { 0 }
        val patch = parts.getOrElse(2) { 0 }
        val derived = major * 10000 + minor * 100 + patch
        return if (derived > 0) derived else fallbackCurrent
    }
}
