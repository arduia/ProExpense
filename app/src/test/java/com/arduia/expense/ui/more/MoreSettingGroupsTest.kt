package com.arduia.expense.ui.more

import com.arduia.expense.ui.preview.CLOUD_SYNC_ROW_ID
import com.arduia.expense.ui.preview.MONTH_START_ROW_ID
import com.arduia.expense.ui.preview.MoreHubUiState
import com.arduia.expense.ui.preview.MoreSettingGroup
import com.arduia.expense.ui.preview.WEEK_START_ROW_ID
import com.arduia.expense.ui.preview.previewMoreHub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** US-MORE-1 Scenarios 3 and 4 (REQ-MORE-1 R15–R17; C13–C16). */
class MoreSettingGroupsTest {
    private fun MoreHubUiState.ids(group: MoreSettingGroup) = settingGroups().toMap()[group].orEmpty().map { it.id }

    @Test
    fun c13_sixGroupsInOrder_withTheirRows() {
        assertEquals(MoreSettingGroup.entries.toList(), previewMoreHub.settingGroups().map { it.first })
        assertEquals(listOf("currency", "budget", "category", "tax"), previewMoreHub.ids(MoreSettingGroup.Money))
        assertEquals(
            listOf("language", "theme", WEEK_START_ROW_ID, MONTH_START_ROW_ID),
            previewMoreHub.ids(MoreSettingGroup.General),
        )
        assertEquals(listOf("notifications", "reminders"), previewMoreHub.ids(MoreSettingGroup.Alerts))
        assertEquals(listOf("pin"), previewMoreHub.ids(MoreSettingGroup.Security))
        assertEquals(listOf(CLOUD_SYNC_ROW_ID, "backup", "clear"), previewMoreHub.ids(MoreSettingGroup.YourData))
        assertEquals(listOf("version"), previewMoreHub.ids(MoreSettingGroup.About))
    }

    @Test
    fun c16_everyRowIsShownOnce() {
        listOf(previewMoreHub, moreHubPinOn, moreHubRemindersBlocked).forEach { state ->
            val shown = state.settingGroups().flatMap { it.second }.map { it.id }
            assertEquals(state.settings.map { it.id }.sorted(), shown.sorted())
            assertEquals(shown.size, shown.toSet().size)
        }
    }

    @Test
    fun c14_withAPin_itsRowsFollowIt() {
        val security = moreHubPinOn.ids(MoreSettingGroup.Security)
        assertEquals(listOf("pin", "biometric", "stayUnlocked", "lockNow"), security)
    }

    @Test
    fun c15_blockedRow_isDirectlyUnderReminders() {
        val alerts = moreHubRemindersBlocked.ids(MoreSettingGroup.Alerts)
        assertEquals(listOf("notifications", "reminders", "remindersBlocked"), alerts)
    }

    @Test
    fun aGroupWithoutRows_hasNoHeading() {
        val state = previewMoreHub.copy(settings = previewMoreHub.settings.filter { it.id != "version" })
        assertTrue(state.settingGroups().none { it.first == MoreSettingGroup.About })
    }
}
