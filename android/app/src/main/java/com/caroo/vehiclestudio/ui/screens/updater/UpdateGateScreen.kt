package com.caroo.vehiclestudio.ui.screens.updater

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.caroo.vehiclestudio.BuildConfig
import com.caroo.vehiclestudio.data.updater.DownloadState
import com.caroo.vehiclestudio.data.updater.GitHubReleaseChecker
import com.caroo.vehiclestudio.data.updater.ReleaseUpdateInfo
import com.caroo.vehiclestudio.ui.components.rememberSingleFlightGuard
import com.caroo.vehiclestudio.ui.theme.CarooSpacing
import com.caroo.vehiclestudio.ui.theme.CarooTheme
import com.caroo.vehiclestudio.ui.theme.ErrorColor
import com.caroo.vehiclestudio.ui.theme.OnPrimary
import com.caroo.vehiclestudio.ui.theme.OnSecondaryContainer
import com.caroo.vehiclestudio.ui.theme.OnSurface
import com.caroo.vehiclestudio.ui.theme.OnSurfaceVariant
import com.caroo.vehiclestudio.ui.theme.Primary
import com.caroo.vehiclestudio.ui.theme.SecondaryContainer
import com.caroo.vehiclestudio.ui.theme.Surface as ObsidianSurface
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerHigh
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerLow
import com.caroo.vehiclestudio.ui.theme.tabularNums
import java.util.Locale

/**
 * Single-flight coordinator for updater download and install actions.
 * Rejects duplicate triggers while a download, verification, or install is active.
 */
class UpdateActionCoordinator {
    var isDownloadInFlight: Boolean = false
        private set
    var isInstallInFlight: Boolean = false
        private set

    fun isBusy(state: DownloadState): Boolean =
        state is DownloadState.Downloading ||
            state is DownloadState.Verifying ||
            state is DownloadState.Installing

    fun tryStartDownload(currentState: DownloadState): Boolean {
        if (isDownloadInFlight || isInstallInFlight || isBusy(currentState)) return false
        if (currentState is DownloadState.ReadyToInstall || currentState is DownloadState.SimulatedComplete) {
            return false
        }
        isDownloadInFlight = true
        return true
    }

    fun markDownloadFinished() {
        isDownloadInFlight = false
    }

    fun tryStartInstall(currentState: DownloadState): Boolean {
        if (isDownloadInFlight || isInstallInFlight || isBusy(currentState)) return false
        val ready = currentState is DownloadState.ReadyToInstall ||
            currentState is DownloadState.SimulatedComplete
        if (!ready) return false
        isInstallInFlight = true
        return true
    }

    fun markInstallFinished() {
        isInstallInFlight = false
    }

    fun reset() {
        isDownloadInFlight = false
        isInstallInFlight = false
    }
}

/**
 * Pure, mutually exclusive action stage for the Update Available modal.
 * Guarantees that `Download & Install` and the `Downloading` progress bar never render together.
 */
sealed interface UpdateModalActionStage {
    data object Idle : UpdateModalActionStage
    data class Downloading(val percent: Int, val progress: Float) : UpdateModalActionStage
    data object Verifying : UpdateModalActionStage
    data object Installing : UpdateModalActionStage
    data class ReadyToInstall(val isSimulated: Boolean) : UpdateModalActionStage
    data class Error(val message: String) : UpdateModalActionStage

    val showsDownloadButton: Boolean get() = this is Idle
    val showsProgressBar: Boolean
        get() = this is Downloading || this is Verifying || this is Installing
    val showsInstallButton: Boolean get() = this is ReadyToInstall
    val isBusy: Boolean
        get() = this is Downloading || this is Verifying || this is Installing

    companion object {
        fun from(state: DownloadState): UpdateModalActionStage = when (state) {
            is DownloadState.Idle -> Idle
            is DownloadState.Downloading -> {
                val clampedPct = state.percent.coerceIn(0, 100)
                Downloading(
                    percent = clampedPct,
                    progress = (clampedPct / 100f).coerceIn(0f, 1f)
                )
            }
            is DownloadState.Verifying -> Verifying
            is DownloadState.Installing -> Installing
            is DownloadState.ReadyToInstall -> ReadyToInstall(isSimulated = state.isSimulated)
            is DownloadState.SimulatedComplete -> ReadyToInstall(isSimulated = true)
            is DownloadState.Error -> Error(state.message)
        }
    }
}

@Composable
fun ForcedUpdateModal(
    uiState: UpdaterUiState,
    onStartDownload: () -> Unit,
    onRetryInstall: () -> Unit,
    onExitPreview: () -> Unit,
    currentVersionName: String = BuildConfig.VERSION_NAME
) {
    val release = uiState.pendingUpdate ?: return

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(enabled = true) {
            if (uiState.isManualPreview) {
                onExitPreview()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianSurface.copy(alpha = 0.72f))
                .padding(horizontal = CarooSpacing.xl),
            contentAlignment = Alignment.Center
        ) {
            UpdateModalCard(
                release = release,
                currentVersionName = currentVersionName,
                downloadState = uiState.downloadState,
                isManualPreview = uiState.isManualPreview,
                onStartDownload = onStartDownload,
                onRetryInstall = onRetryInstall,
                onExitPreview = onExitPreview
            )
        }
    }
}

@Composable
internal fun UpdateModalCard(
    release: ReleaseUpdateInfo,
    downloadState: DownloadState,
    isManualPreview: Boolean,
    onStartDownload: () -> Unit,
    onRetryInstall: () -> Unit,
    onExitPreview: () -> Unit,
    currentVersionName: String = BuildConfig.VERSION_NAME
) {
    val actionStage = remember(downloadState) { UpdateModalActionStage.from(downloadState) }
    val actionClickGuard = rememberSingleFlightGuard()
    val noteLines = remember(release.releaseNotes) {
        release.releaseNotes
            .lineSequence()
            .map { it.trim().trimStart('•', '-', '*').trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }
    val currentVersionTag = remember(currentVersionName) {
        GitHubReleaseChecker.formatVersionTag(currentVersionName)
    }
    val remoteVersionTag = remember(release.versionName) {
        GitHubReleaseChecker.formatVersionTag(release.versionName)
    }
    val sizeText = if (release.apkSizeBytes > 0L) "${formatMb(release.apkSizeBytes)} MB" else null

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = SurfaceContainerHigh,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CarooSpacing.lg)
        ) {
            // Header Row: Rounded-square tonal icon box + title/subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SecondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = OnSecondaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Update Available",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = OnSurface
                    )
                    Text(
                        text = "A new version is ready",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }

            // Centered Version Transition Row: Current -> New
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CarooSpacing.md),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                    ) {
                        Text(
                            text = "Current",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = SurfaceContainerLow,
                            tonalElevation = 0.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .padding(horizontal = CarooSpacing.lg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currentVersionTag,
                                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                                    color = OnSurfaceVariant
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.height(34.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "to",
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                    ) {
                        Text(
                            text = "New",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = SecondaryContainer,
                            tonalElevation = 0.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .padding(horizontal = CarooSpacing.lg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = remoteVersionTag,
                                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                                    color = OnSecondaryContainer
                                )
                            }
                        }
                    }
                }
                if (sizeText != null) {
                    Text(
                        text = sizeText,
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = OnSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // What's New Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
            ) {
                Text(
                    text = "What's New",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = OnSurface
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceContainerLow,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(CarooSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
                    ) {
                        noteLines.forEach { line ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "—",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurfaceVariant
                                )
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurface
                                )
                            }
                        }
                    }
                }
            }

            // Strictly Mutually Exclusive Action Slot
            AnimatedContent(
                targetState = actionStage,
                contentKey = { it::class },
                transitionSpec = {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                },
                label = "update_modal_stage",
                modifier = Modifier.fillMaxWidth()
            ) { stage ->
                when (stage) {
                    is UpdateModalActionStage.Idle -> {
                        Button(
                            onClick = { actionClickGuard.run(onStartDownload) },
                            shape = RoundedCornerShape(percent = 50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Primary,
                                contentColor = OnPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = CarooSpacing.xl),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(CarooSpacing.sm))
                            Text(
                                text = "Download & Install",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    is UpdateModalActionStage.Downloading -> {
                        val animatedProgress by animateFloatAsState(
                            targetValue = stage.progress,
                            animationSpec = tween(durationMillis = 120),
                            label = "update_download_progress"
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = CarooSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Downloading",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurface
                                )
                                Text(
                                    text = "${stage.percent}%",
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = Primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                color = Primary,
                                trackColor = SecondaryContainer,
                                gapSize = 0.dp,
                                drawStopIndicator = {},
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }

                    is UpdateModalActionStage.Verifying,
                    is UpdateModalActionStage.Installing -> {
                        val statusLabel = if (stage is UpdateModalActionStage.Verifying) {
                            "Verifying package..."
                        } else {
                            "Starting installer..."
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = CarooSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurface
                                )
                            }
                            LinearProgressIndicator(
                                color = Primary,
                                trackColor = SecondaryContainer,
                                gapSize = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }

                    is UpdateModalActionStage.ReadyToInstall -> {
                        Button(
                            onClick = { actionClickGuard.run(onRetryInstall) },
                            shape = RoundedCornerShape(percent = 50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Primary,
                                contentColor = OnPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = CarooSpacing.xl),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text(
                                text = if (stage.isSimulated) "Done Previewing" else "Install Update",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    is UpdateModalActionStage.Error -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)
                        ) {
                            Surface(
                                color = SurfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stage.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorColor,
                                    modifier = Modifier.padding(CarooSpacing.md)
                                )
                            }
                            Button(
                                onClick = { actionClickGuard.run(onStartDownload) },
                                shape = RoundedCornerShape(percent = 50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Primary,
                                    contentColor = OnPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = CarooSpacing.xl),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Text(
                                    text = "Retry Download",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            if (isManualPreview) {
                TextButton(
                    onClick = { actionClickGuard.run(onExitPreview) },
                    shape = CircleShape,
                    colors = ButtonDefaults.textButtonColors(contentColor = OnSurfaceVariant)
                ) {
                    Text(
                        text = "Close Preview",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

private fun formatMb(bytes: Long): String {
    val mb = bytes.toDouble() / 1_000_000.0
    return String.format(Locale.US, "%.1f", mb)
}

private val PreviewRelease = ReleaseUpdateInfo(
    versionName = "0.16",
    versionCode = 6,
    title = "Release v0.16",
    releaseNotes = "Material 3 Expressive dark theme\nSmoother bottom-bar transitions\nCleaner Explore grid layout",
    apkDownloadUrl = "",
    apkFileName = "Caroo-v0.16.apk",
    apkSizeBytes = 18_400_000L,
    isSimulatedPreview = true
)

@Preview(name = "Update Available — Idle", widthDp = 390, heightDp = 560)
@Composable
fun UpdateAvailableIdlePreview() {
    CarooTheme {
        Box(modifier = Modifier.padding(20.dp)) {
            UpdateModalCard(
                release = PreviewRelease,
                currentVersionName = "0.15",
                downloadState = DownloadState.Idle,
                isManualPreview = true,
                onStartDownload = {},
                onRetryInstall = {},
                onExitPreview = {}
            )
        }
    }
}

@Preview(name = "Update Available — Downloading", widthDp = 390, heightDp = 560)
@Composable
fun UpdateAvailableDownloadingPreview() {
    CarooTheme {
        Box(modifier = Modifier.padding(20.dp)) {
            UpdateModalCard(
                release = PreviewRelease,
                currentVersionName = "0.15",
                downloadState = DownloadState.Downloading(11_776_000L, 18_400_000L, 64),
                isManualPreview = true,
                onStartDownload = {},
                onRetryInstall = {},
                onExitPreview = {}
            )
        }
    }
}

@Preview(name = "Update Available — Ready", widthDp = 390, heightDp = 560)
@Composable
fun UpdateAvailableReadyPreview() {
    CarooTheme {
        Box(modifier = Modifier.padding(20.dp)) {
            UpdateModalCard(
                release = PreviewRelease,
                currentVersionName = "0.15",
                downloadState = DownloadState.ReadyToInstall(apkFile = null, isSimulated = false),
                isManualPreview = false,
                onStartDownload = {},
                onRetryInstall = {},
                onExitPreview = {}
            )
        }
    }
}
