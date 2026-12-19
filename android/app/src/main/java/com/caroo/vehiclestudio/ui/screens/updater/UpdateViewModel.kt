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
    val isChecking: Boolean = false,
    val pendingUpdate: ReleaseUpdateInfo? = null,
    val isUpdateModalVisible: Boolean = false,
    val isManualPreview: Boolean = false,
    val downloadState: DownloadState = DownloadState.Idle,
    val statusNote: String? = null
)

class UpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(UpdaterUiState())
    val uiState: StateFlow<UpdaterUiState> = _uiState.asStateFlow()

    private var hasCheckedOnLaunch = false

    /** Deferred past the first frame by CarooApp so startup stays jank-free. */
    fun checkForUpdatesOnLaunchIfNeeded() {
        if (hasCheckedOnLaunch) return
        hasCheckedOnLaunch = true
        checkForUpdatesOnLaunch()
    }

    fun checkForUpdatesOnLaunch() {
        viewModelScope.launch {
            _uiState.update { it.copy(isChecking = true, statusNote = null) }
            when (val result = GitHubReleaseChecker.checkLatestRelease()) {
                is UpdateCheckResult.UpdateRequired -> {
                    _uiState.update { current ->
                        current.copy(
                            isChecking = false,
                            pendingUpdate = result.release,
                            isUpdateModalVisible = current.isUpdateModalVisible,
                            isManualPreview = false,
                            downloadState = DownloadState.Idle
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            pendingUpdate = null,
                            isUpdateModalVisible = false
                        )
                    }
                }
                is UpdateCheckResult.CheckFailed -> {
                    // Fail open silently on background launch checks
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            statusNote = result.reason
                        )
                    }
                }
            }
        }
    }

    fun triggerPendingUpdateModal() {
        val current = _uiState.value
        if (current.pendingUpdate != null && !current.isUpdateModalVisible) {
            _uiState.update { it.copy(isUpdateModalVisible = true) }
        }
    }

    fun checkForUpdatesManual(onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            when (val result = GitHubReleaseChecker.checkLatestRelease()) {
                is UpdateCheckResult.UpdateRequired -> {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            pendingUpdate = result.release,
                            isUpdateModalVisible = true,
                            isManualPreview = false,
                            downloadState = DownloadState.Idle,
                            statusNote = null
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _uiState.update { it.copy(statusNote = null) }
                    val installed = GitHubReleaseChecker.normalizeVersion(BuildConfig.VERSION_NAME)
                    onFeedback("CAROO v$installed is up to date")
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
                pendingUpdate = GitHubReleaseChecker.mockPreviewRelease(),
                isUpdateModalVisible = true,
                isManualPreview = true,
                downloadState = DownloadState.Idle,
                statusNote = null
            )
        }
    }

    fun dismissManualPreview() {
        if (_uiState.value.isManualPreview && !GitHubReleaseChecker.DEBUG_FORCE_UPDATE_GATE) {
            _uiState.update {
                it.copy(
                    isUpdateModalVisible = false,
                    isManualPreview = false,
                    pendingUpdate = null,
                    downloadState = DownloadState.Idle
                )
            }
        }
    }

    fun startDownload() {
        val current = _uiState.value
        if (current.downloadState is DownloadState.Downloading) return
        val release = current.pendingUpdate ?: return
        viewModelScope.launch {
            ApkDownloader.downloadApk(getApplication(), release).collect { state ->
                _uiState.update { it.copy(downloadState = state) }
                if (state is DownloadState.ReadyToInstall && !state.isSimulated && state.apkFile != null) {
                    ApkInstaller.installApk(getApplication(), state.apkFile)
                }
            }
        }
    }

    fun retryInstall() {
        val state = _uiState.value.downloadState
        if (state is DownloadState.ReadyToInstall) {
            if (state.isSimulated) {
                dismissManualPreview()
            } else if (state.apkFile != null) {
                ApkInstaller.installApk(getApplication(), state.apkFile)
            }
        } else {
            startDownload()
        }
    }
}
