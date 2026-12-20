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
import kotlinx.coroutines.Job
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
    private val actionCoordinator = UpdateActionCoordinator()
    private var activeDownloadJob: Job? = null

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
                        if (activeDownloadJob?.isActive == true ||
                            actionCoordinator.isBusy(current.downloadState)
                        ) {
                            current.copy(isChecking = false)
                        } else {
                            current.copy(
                                isChecking = false,
                                pendingUpdate = result.release,
                                isUpdateModalVisible = current.isUpdateModalVisible,
                                isManualPreview = false,
                                downloadState = DownloadState.Idle
                            )
                        }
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
        if (activeDownloadJob?.isActive == true) return
        actionCoordinator.reset()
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
            activeDownloadJob?.cancel()
            activeDownloadJob = null
            actionCoordinator.reset()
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
        val release = current.pendingUpdate ?: return
        if (activeDownloadJob?.isActive == true) return
        if (!actionCoordinator.tryStartDownload(current.downloadState)) return

        // Transition synchronously so rapid double-taps cannot launch duplicate HTTP/APK jobs.
        _uiState.update {
            it.copy(
                downloadState = DownloadState.Downloading(
                    downloadedBytes = 0L,
                    totalBytes = release.apkSizeBytes,
                    percent = 0
                )
            )
        }

        activeDownloadJob = viewModelScope.launch {
            try {
                ApkDownloader.downloadApk(getApplication(), release).collect { state ->
                    _uiState.update { it.copy(downloadState = state) }
                    if (state is DownloadState.ReadyToInstall && !state.isSimulated && state.apkFile != null) {
                        actionCoordinator.markDownloadFinished()
                        triggerInstall(state)
                    }
                }
            } finally {
                actionCoordinator.markDownloadFinished()
                activeDownloadJob = null
            }
        }
    }

    fun retryInstall() {
        val state = _uiState.value.downloadState
        if (state is DownloadState.ReadyToInstall) {
            if (state.isSimulated) {
                dismissManualPreview()
            } else if (state.apkFile != null) {
                triggerInstall(state)
            }
        } else {
            startDownload()
        }
    }

    private fun triggerInstall(readyState: DownloadState.ReadyToInstall) {
        val apkFile = readyState.apkFile ?: return
        if (!actionCoordinator.tryStartInstall(readyState)) return
        _uiState.update { it.copy(downloadState = DownloadState.Installing) }
        try {
            ApkInstaller.installApk(getApplication(), apkFile)
        } finally {
            actionCoordinator.markInstallFinished()
            _uiState.update { it.copy(downloadState = readyState) }
        }
    }
}
