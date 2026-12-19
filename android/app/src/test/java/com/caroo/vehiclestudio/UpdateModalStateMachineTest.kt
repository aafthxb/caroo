package com.caroo.vehiclestudio

import com.caroo.vehiclestudio.data.updater.DownloadState
import com.caroo.vehiclestudio.data.updater.GitHubReleaseChecker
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
}
