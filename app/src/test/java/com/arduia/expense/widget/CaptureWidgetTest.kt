package com.arduia.expense.widget

import com.arduia.expense.feature.logging.capture.AiModelStatus
import com.arduia.expense.feature.logging.capture.InstalledModel
import com.arduia.expense.ui.shell.ShellRoute
import org.junit.Assert.assertEquals
import org.junit.Test

/** US-HOME-9 Scenario 4 (REQ-PRD-1 R10, R24, C19): where a widget tap lands once unlocked. */
class CaptureWidgetTest {
    private val installed = InstalledModel("1.0", 48L * 1024 * 1024)

    @Test
    fun readyModel_startsTheCapture() {
        assertEquals(WidgetLaunchTarget.Capture, widgetLaunchTarget(AiModelStatus.Ready(installed)))
        assertEquals(WidgetLaunchTarget.Capture, widgetLaunchTarget(AiModelStatus.Downloading(1, 2, installed)))
    }

    @Test
    fun removedOrMissingModel_opensOnDeviceAi() {
        assertEquals(WidgetLaunchTarget.OnDeviceAi, widgetLaunchTarget(AiModelStatus.NotDownloaded(10)))
        assertEquals(WidgetLaunchTarget.OnDeviceAi, widgetLaunchTarget(AiModelStatus.Unsupported))
        assertEquals(WidgetLaunchTarget.OnDeviceAi, widgetLaunchTarget(AiModelStatus.Stopped(1, 2, null)))
    }

    @Test
    fun onDeviceAiRoute_survivesTheBackStackRestore() {
        assertEquals(ShellRoute.OnDeviceAi, ShellRoute.fromId(ShellRoute.OnDeviceAi.id))
    }
}
