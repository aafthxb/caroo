package com.caroo.vehiclestudio

import com.caroo.vehiclestudio.data.updater.DownloadState
import com.caroo.vehiclestudio.data.updater.GitHubReleaseChecker
import com.caroo.vehiclestudio.ui.components.SingleFlightGuard
import com.caroo.vehiclestudio.ui.screens.updater.UpdateActionCoordinator
import com.caroo.vehiclestudio.ui.screens.updater.UpdateModalActionStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateModalStateMachineTest {

    @Test
    fun idleShowsOnlyDownloadButton() {
        val stage = UpdateModalActionStage.from(DownloadState.Idle)
        assertTrue(stage is UpdateModalActionStage.Idle)
        assertTrue(stage.showsDownloadButton)
        assertFalse(stage.showsProgressBar)
        assertFalse(stage.showsInstallButton)
    }

    @Test
    fun downloadingShowsOnlyProgressBarAndHidesButtons() {
        val stage = UpdateModalActionStage.from(
            DownloadState.Downloading(downloadedBytes = 11_776_000L, totalBytes = 18_400_000L, percent = 64)
        )
        assertTrue(stage is UpdateModalActionStage.Downloading)
        val dl = stage as UpdateModalActionStage.Downloading
        assertEquals(64, dl.percent)
        assertEquals(0.64f, dl.progress, 0.001f)
        assertFalse(stage.showsDownloadButton)
        assertTrue(stage.showsProgressBar)
        assertFalse(stage.showsInstallButton)
    }

    @Test
    fun downloadingClampsOutOfRangePercent() {
        val low = UpdateModalActionStage.from(DownloadState.Downloading(0L, 100L, -10)) as UpdateModalActionStage.Downloading
        val high = UpdateModalActionStage.from(DownloadState.Downloading(150L, 100L, 140)) as UpdateModalActionStage.Downloading
        assertEquals(0, low.percent)
        assertEquals(0f, low.progress, 0.001f)
        assertEquals(100, high.percent)
        assertEquals(1f, high.progress, 0.001f)
    }

    @Test
    fun readyToInstallShowsOnlyInstallButton() {
        val stage = UpdateModalActionStage.from(DownloadState.ReadyToInstall(apkFile = null, isSimulated = false))
        assertTrue(stage is UpdateModalActionStage.ReadyToInstall)
        assertFalse(stage.showsDownloadButton)
        assertFalse(stage.showsProgressBar)
        assertTrue(stage.showsInstallButton)

        val simulated = UpdateModalActionStage.from(DownloadState.ReadyToInstall(apkFile = null, isSimulated = true))
        assertTrue(simulated.showsInstallButton)
        assertFalse(simulated.showsDownloadButton)
        assertFalse(simulated.showsProgressBar)
    }

    @Test
    fun errorHidesProgressBarAndDownloadCta() {
        val stage = UpdateModalActionStage.from(DownloadState.Error("HTTP 503"))
        assertTrue(stage is UpdateModalActionStage.Error)
        assertEquals("HTTP 503", (stage as UpdateModalActionStage.Error).message)
        assertFalse(stage.showsDownloadButton)
        assertFalse(stage.showsProgressBar)
        assertFalse(stage.showsInstallButton)
    }

    @Test
    fun verifyingAndInstallingAreBusyAndHideActionButtons() {
        val verifying = UpdateModalActionStage.from(DownloadState.Verifying)
        assertTrue(verifying is UpdateModalActionStage.Verifying)
        assertTrue(verifying.isBusy)
        assertTrue(verifying.showsProgressBar)
        assertFalse(verifying.showsDownloadButton)
        assertFalse(verifying.showsInstallButton)

        val installing = UpdateModalActionStage.from(DownloadState.Installing)
        assertTrue(installing is UpdateModalActionStage.Installing)
        assertTrue(installing.isBusy)
        assertTrue(installing.showsProgressBar)
        assertFalse(installing.showsDownloadButton)
        assertFalse(installing.showsInstallButton)
    }

    @Test
    fun actionCoordinatorBlocksDuplicateDownloadClicksAcrossActiveStates() {
        val coordinator = UpdateActionCoordinator()

        // First tap while Idle succeeds and immediately holds the single flight
        assertTrue(coordinator.tryStartDownload(DownloadState.Idle))
        assertTrue(coordinator.isDownloadInFlight)

        // Rapid second tap before state transitions off Idle is rejected
        assertFalse(coordinator.tryStartDownload(DownloadState.Idle))

        // Duplicate clicks while Downloading, Verifying, Installing are rejected
        assertFalse(coordinator.tryStartDownload(DownloadState.Downloading(100L, 1000L, 10)))
        assertFalse(coordinator.tryStartDownload(DownloadState.Verifying))
        assertFalse(coordinator.tryStartDownload(DownloadState.Installing))

        // Even after job finishes, active states still block duplicate download starts
        coordinator.markDownloadFinished()
        assertFalse(coordinator.tryStartDownload(DownloadState.Downloading(500L, 1000L, 50)))
        assertFalse(coordinator.tryStartDownload(DownloadState.Verifying))
        assertFalse(coordinator.tryStartDownload(DownloadState.Installing))
        assertFalse(coordinator.tryStartDownload(DownloadState.ReadyToInstall(apkFile = null)))
        assertFalse(coordinator.tryStartDownload(DownloadState.SimulatedComplete))

        // Error state allows retry once prior download has finished
        assertTrue(coordinator.tryStartDownload(DownloadState.Error("HTTP 503")))
        assertFalse(coordinator.tryStartDownload(DownloadState.Error("HTTP 503")))
        coordinator.markDownloadFinished()
        assertTrue(coordinator.tryStartDownload(DownloadState.Idle))
    }

    @Test
    fun actionCoordinatorGuardsInstallAgainstDuplicateTaps() {
        val coordinator = UpdateActionCoordinator()
        val ready = DownloadState.ReadyToInstall(apkFile = null, isSimulated = false)

        // Cannot install while idle, downloading, verifying, or installing
        assertFalse(coordinator.tryStartInstall(DownloadState.Idle))
        assertFalse(coordinator.tryStartInstall(DownloadState.Downloading(10L, 100L, 10)))
        assertFalse(coordinator.tryStartInstall(DownloadState.Verifying))
        assertFalse(coordinator.tryStartInstall(DownloadState.Installing))

        // First install tap succeeds; second tap while in flight is rejected
        assertTrue(coordinator.tryStartInstall(ready))
        assertTrue(coordinator.isInstallInFlight)
        assertFalse(coordinator.tryStartInstall(ready))
        assertFalse(coordinator.tryStartDownload(DownloadState.Idle))

        // After finishing install attempt, retry is allowed
        coordinator.markInstallFinished()
        assertTrue(coordinator.tryStartInstall(ready))

        coordinator.reset()
        assertFalse(coordinator.isDownloadInFlight)
        assertFalse(coordinator.isInstallInFlight)
    }

    @Test
    fun singleFlightGuardDebouncesRapidDoubleTaps() {
        var clock = 1_000L
        val guard = SingleFlightGuard(cooldownMs = 500L, nowMs = { clock })
        var invocations = 0

        assertTrue(guard.run { invocations += 1 })
        assertEquals(1, invocations)

        // Rapid double-taps within cooldown window are no-ops
        clock = 1_120L
        assertFalse(guard.run { invocations += 1 })
        clock = 1_499L
        assertFalse(guard.run { invocations += 1 })
        assertEquals(1, invocations)

        // Once cooldown elapses, the next tap executes
        clock = 1_500L
        assertTrue(guard.run { invocations += 1 })
        assertEquals(2, invocations)

        // Explicit reset allows immediate invocation
        guard.reset()
        assertTrue(guard.run { invocations += 1 })
        assertEquals(3, invocations)
    }

    @Test
    fun cleanReleaseNotesRemovesBulletDots() {
        val cleaned = GitHubReleaseChecker.cleanReleaseNotes(
            """
            - **Material 3** Expressive dark theme
            * Smoother bottom-bar transitions
            + Cleaner Explore grid layout
            """.trimIndent()
        )
        assertFalse("Expected no bullet dot character in release notes", cleaned.contains('•'))
        assertTrue(cleaned.contains("Material 3 Expressive dark theme"))
        assertTrue(cleaned.contains("Smoother bottom-bar transitions"))
        assertTrue(cleaned.contains("Cleaner Explore grid layout"))
    }

    @Test
    fun versionComparisonHandlesSameNewerOlderAndPatchVariants() {
        // Same version with leading 'v' prefix must NOT trigger an update
        assertFalse(GitHubReleaseChecker.isNewerVersion(remote = "v0.15", installed = "0.15"))
        assertEquals(0, GitHubReleaseChecker.compareVersions(remote = "v0.15", installed = "0.15"))

        // Remote strictly newer -> update available
        assertTrue(GitHubReleaseChecker.isNewerVersion(remote = "v0.15", installed = "0.14"))
        assertTrue(GitHubReleaseChecker.compareVersions(remote = "v0.15", installed = "0.14") > 0)

        // Remote older than installed -> no update
        assertFalse(GitHubReleaseChecker.isNewerVersion(remote = "v0.14", installed = "0.15"))
        assertTrue(GitHubReleaseChecker.compareVersions(remote = "v0.14", installed = "0.15") < 0)

        // Implicit .0 patch equivalence -> no update
        assertFalse(GitHubReleaseChecker.isNewerVersion(remote = "v0.15", installed = "0.15.0"))
        assertEquals(0, GitHubReleaseChecker.compareVersions(remote = "v0.15", installed = "0.15.0"))
    }

    @Test
    fun versionComparisonNormalizesWhitespaceCaseAndNumericSegments() {
        assertFalse(GitHubReleaseChecker.isNewerVersion(remote = " V 0.15 ", installed = "v0.15"))
        assertTrue(GitHubReleaseChecker.isNewerVersion(remote = "v0.10", installed = "v0.9"))
        assertFalse(GitHubReleaseChecker.isNewerVersion(remote = "v0.9", installed = "v0.10"))

        assertEquals("v0.14", GitHubReleaseChecker.formatVersionTag("0.14"))
        assertEquals("v0.15", GitHubReleaseChecker.formatVersionTag("v0.15"))
        assertEquals("v0.15", GitHubReleaseChecker.formatVersionTag(" V 0.15 "))
    }
}
