package com.caroo.vehiclestudio.ui.screens.updater

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.caroo.vehiclestudio.BuildConfig
import com.caroo.vehiclestudio.data.updater.ApkDownloader
import com.caroo.vehiclestudio.data.updater.ApkInstaller
import com.caroo.vehiclestudio.data.updater.DownloadState
import com.caroo.vehiclestudio.data.updater.GitHubReleaseChecker
import com.caroo.vehiclestudio.data.updater.ReleaseUpdateInfo
import com.caroo.vehiclestudio.data.updater.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UpdaterUiState(
    val isChecking: Boolean = true,
    val isBlocked: Boolean = false,
    val isManualPreview: Boolean = false,
    val releaseInfo: ReleaseUpdateInfo? = null,
    val downloadState: DownloadState = DownloadState.Idle,
    val statusNote: String? = null
)

class UpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(UpdaterUiState())
    val uiState: StateFlow<UpdaterUiState> = _uiState.asStateFlow()

    init {
        checkForUpdatesOnLaunch()
    }

    fun checkForUpdatesOnLaunch() {
        viewModelScope.launch {
            _uiState.update { it.copy(isChecking = true, statusNote = null) }
            when (val result = GitHubReleaseChecker.checkLatestRelease()) {
                is UpdateCheckResult.UpdateRequired -> {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            isBlocked = true,
                            isManualPreview = false,
                            releaseInfo = result.release,
                            downloadState = DownloadState.Idle
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _uiState.update { it.copy(isChecking = false, isBlocked = false) }
                }
                is UpdateCheckResult.CheckFailed -> {
                    // Fail open during Phase 1 offline dev unless DEBUG_FORCE_UPDATE_GATE is true
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            isBlocked = false,
                            statusNote = result.reason
                        )
                    }
                }
            }
        }
    }

    fun checkForUpdatesManual(onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            when (val result = GitHubReleaseChecker.checkLatestRelease()) {
                is UpdateCheckResult.UpdateRequired -> {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            isBlocked = true,
                            isManualPreview = false,
                            releaseInfo = result.release,
                            downloadState = DownloadState.Idle,
                            statusNote = null
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _uiState.update { it.copy(statusNote = null) }
                    onFeedback("Caroo Studio v${BuildConfig.VERSION_NAME} is up to date")
                }
                is UpdateCheckResult.CheckFailed -> {
                    _uiState.update { it.copy(statusNote = result.reason) }
                    onFeedback(result.reason)
                }
            }
        }
    }

    fun openUpdateGatePreview() {
        _uiState.update {
            it.copy(
                isChecking = false,
                isBlocked = true,
                isManualPreview = true,
                releaseInfo = GitHubReleaseChecker.mockPreviewRelease(),
                downloadState = DownloadState.Idle,
                statusNote = null
            )
        }
    }

    fun dismissManualPreview() {
        if (_uiState.value.isManualPreview && !GitHubReleaseChecker.DEBUG_FORCE_UPDATE_GATE) {
            _uiState.update {
                it.copy(
                    isBlocked = false,
                    isManualPreview = false,
                    downloadState = DownloadState.Idle
                )
            }
        }
    }

    fun startDownload() {
        val release = _uiState.value.releaseInfo ?: return
        viewModelScope.launch {
            ApkDownloader.downloadApk(getApplication(), release).collect { state ->
                _uiState.update { it.copy(downloadState = state) }
                if (state is DownloadState.ReadyToInstall) {
                    ApkInstaller.installApk(getApplication(), state.apkFile)
                }
            }
        }
    }

    fun retryInstall() {
        val state = _uiState.value.downloadState
        if (state is DownloadState.ReadyToInstall) {
            ApkInstaller.installApk(getApplication(), state.apkFile)
        } else {
            startDownload()
        }
    }
}
