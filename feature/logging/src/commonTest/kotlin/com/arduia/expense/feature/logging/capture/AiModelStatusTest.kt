package com.arduia.expense.feature.logging.capture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** US-LOG-11, US-HOME-9 (REQ-PRD-1 R9, R25–R28; C4, C28–C32, C34). */
class AiModelStatusTest {
    private val sha = "a".repeat(64)
    private val v12 =
        AiModelRelease("1.2", listOf(AiModelFile("speech.zip", "https://x/s", 40, sha), AiModelFile("eng", "https://x/e", 8, sha)))
    private val v13 = AiModelRelease("1.3", v12.files, "Better at reading receipts")
    private val installed = InstalledModel("1.2", 48)

    @Test
    fun freshInstall_isNotDownloadedWithTheSize_andHomeOffersTurnOn() {
        val status = aiModelStatus(true, v12, null, ModelJob.None)
        assertEquals(AiModelStatus.NotDownloaded(48), status)
        assertEquals(CaptureAvailability.TurnOn, captureAvailability(status))
    }

    @Test
    fun unsupportedPhoneOrUnfilledCatalog_hidesCapture() {
        assertEquals(AiModelStatus.Unsupported, aiModelStatus(false, v12, installed, ModelJob.None))
        val unfilled = v12.copy(files = listOf(AiModelFile("speech.zip", "", 0, "")))
        assertEquals(AiModelStatus.Unsupported, aiModelStatus(true, unfilled, null, ModelJob.None))
        assertEquals(AiModelStatus.Unsupported, aiModelStatus(true, null, null, ModelJob.None))
        assertEquals(CaptureAvailability.Hidden, captureAvailability(AiModelStatus.Unsupported))
    }

    @Test
    fun captureTurnsOnOnlyOnceAVerifiedModelIsInstalled() {
        val downloading = aiModelStatus(true, v12, null, ModelJob.Running(22, 48))
        assertEquals(AiModelStatus.Downloading(22, 48, null), downloading)
        assertEquals(CaptureAvailability.TurnOn, captureAvailability(downloading))
        assertEquals(CaptureAvailability.Ready, captureAvailability(aiModelStatus(true, v12, installed, ModelJob.None)))
    }

    @Test
    fun wifiOnlyOnMobileData_waitsAndTurnsNothingOn() {
        val status = aiModelStatus(true, v12, null, ModelJob.Waiting(48))
        assertEquals(AiModelStatus.Waiting(48, null), status)
        assertFalse(status.canCapture)
    }

    @Test
    fun lostConnection_isStopped_andLeavesCaptureAsItWas() {
        val fresh = aiModelStatus(true, v12, null, ModelJob.Stopped(22, 48))
        assertEquals(AiModelStatus.Stopped(22, 48, null), fresh)
        assertFalse(fresh.canCapture)
        assertTrue(aiModelStatus(true, v13, installed, ModelJob.Stopped(5, 12)).canCapture)
    }

    @Test
    fun update_isShownOnlyWhenNewer_andTheInstalledVersionKeepsWorking() {
        val ready = aiModelStatus(true, v12, installed, ModelJob.None, update = v13) as AiModelStatus.Ready
        assertEquals("1.3", ready.update?.version)
        assertNull((aiModelStatus(true, v12, installed, ModelJob.None, update = v12) as AiModelStatus.Ready).update)
        assertTrue(aiModelStatus(true, v13, installed, ModelJob.Running(3, 12)).canCapture)
    }

    @Test
    fun removedModel_returnsHomeToTurnOn() {
        assertEquals(CaptureAvailability.TurnOn, captureAvailability(aiModelStatus(true, v12, null, ModelJob.None)))
    }

    @Test
    fun unknownStatus_drawsNoRow() {
        assertEquals(CaptureAvailability.Unknown, captureAvailability(null))
    }

    @Test
    fun versionsCompareNumerically() {
        assertTrue(compareVersions("1.10", "1.9") > 0)
        assertEquals(0, compareVersions("1.2", "1.2.0"))
    }
}
