package com.caroo.vehiclestudio.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val percent: Int
    ) : DownloadState
    data object Verifying : DownloadState
    data object Installing : DownloadState
    data class ReadyToInstall(
        val apkFile: File?,
        val isSimulated: Boolean = false
    ) : DownloadState
    data object SimulatedComplete : DownloadState
    data class Error(val message: String) : DownloadState
}

object ApkDownloader {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun downloadApk(context: Context, release: ReleaseUpdateInfo): Flow<DownloadState> = flow {
        if (release.isSimulatedPreview) {
            val total = if (release.apkSizeBytes > 0L) release.apkSizeBytes else 18_400_000L
            val steps = 20
            for (i in 1..steps) {
                delay(110L)
                val downloaded = (total * i) / steps
                emit(
                    DownloadState.Downloading(
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        percent = (i * 100) / steps
                    )
                )
            }
            emit(DownloadState.Verifying)
            delay(180L)
            emit(DownloadState.ReadyToInstall(apkFile = null, isSimulated = true))
            return@flow
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outputFile = File(updatesDir, release.apkFileName.ifBlank { "update-${release.versionName}.apk" })
        if (outputFile.exists()) outputFile.delete()

        val request = Request.Builder()
            .url(release.apkDownloadUrl)
            .header("Accept", "application/octet-stream")
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    emit(DownloadState.Error("Download failed (HTTP ${response.code})"))
                    return@flow
                }

                val body = response.body ?: run {
                    emit(DownloadState.Error("Empty APK download response"))
                    return@flow
                }

                val totalBytes = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes
                var downloadedBytes = 0L

                body.byteStream().use { input ->
                    FileOutputStream(outputFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read: Int
                        var lastEmitTime = 0L

                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= 80L || (totalBytes > 0L && downloadedBytes == totalBytes)) {
                                lastEmitTime = now
                                val percent = if (totalBytes > 0L) {
                                    ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    0
                                }
                                emit(
                                    DownloadState.Downloading(
                                        downloadedBytes = downloadedBytes,
                                        totalBytes = totalBytes,
                                        percent = percent
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }

                emit(DownloadState.Verifying)
                emit(DownloadState.ReadyToInstall(outputFile))
            }
        }.onFailure { err ->
            emit(DownloadState.Error(err.message ?: "APK download interrupted"))
        }
    }.flowOn(Dispatchers.IO)
}

object ApkInstaller {

    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            return false
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }
}
