package com.arduia.expense.ui.people

import com.arduia.expense.feature.loan.ui.people.ConnectionActions
import com.arduia.expense.feature.loan.ui.people.ConnectionDetailsSheet
import com.arduia.expense.feature.loan.ui.people.ConnectionScreen
import com.arduia.expense.feature.loan.ui.people.ConnectionState
import com.arduia.expense.feature.loan.ui.people.FriendConnectionUi
import com.arduia.expense.feature.loan.ui.people.FriendEditScreen
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.FriendFormUi
import com.arduia.expense.feature.loan.ui.people.PersonDetailScreen
import com.arduia.expense.feature.loan.ui.people.PersonDetailUi
import com.arduia.expense.feature.loan.ui.people.PersonItemUi
import com.arduia.expense.feature.loan.ui.people.previewConnection
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.cleardata.StateScreenshots
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 R26-R29, R36, R37: how a connection shows with a friend, and the way to its end. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ScreenshotTests::class)
class FriendConnectionScreenshotTest : StateScreenshots() {
    private val dinner = PersonItemUi("Dinner", "Split · Jan 4", "+$15.00", true, false)

    private fun friend(
        name: String,
        avatarIndex: Int?,
    ) = PersonDetailUi(
        name = name,
        netLabel = "$15.00",
        netCaption = "$name owes you",
        owedToYou = true,
        isEven = false,
        openItems = listOf(dinner),
        settledItems = emptyList(),
        friendId = "ken",
        initial = "K",
        avatarIndex = avatarIndex,
    )

    private fun page(
        state: ConnectionState,
        dark: Boolean = false,
        fontScale: Float = 1f,
        name: String = "Ken",
        hasDetails: Boolean = false,
    ) = capture(dark, fontScale) {
        val isKnown = state == ConnectionState.CONNECTED || state == ConnectionState.FROM_FILE
        PersonDetailScreen(
            detail = friend(name, 3.takeIf { isKnown }),
            onSettleUp = {},
            onBack = {},
            onEdit = {},
            onInfo = {},
            connection = previewConnection.copy(state = state, name = name),
        )
        ConnectionDetailsSheet(hasDetails, previewConnection.copy(name = name), {})
    }

    private fun edit(
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(dark, fontScale) {
        val form =
            FriendFormUi(
                name = "Ken",
                phone = "+1 555 010 0199",
                email = "ken@example.com",
                note = "From the climbing club",
                expanded = true,
                canSave = true,
                friendId = "ken",
                avatarIndex = 3,
                canDelete = true,
                savedName = "Ken",
                connection = previewConnection,
            )
        FriendEditScreen(form, FriendFormActions.None, onBack = {})
    }

    private fun connection(
        dark: Boolean = false,
        fontScale: Float = 1f,
        ui: FriendConnectionUi = previewConnection,
        isAsking: Boolean = false,
    ) = capture(dark, fontScale) { ConnectionScreen(ui, ConnectionActions(), isAskingToEnd = isAsking) }

    @Test
    fun not_linked() = page(ConnectionState.NONE)

    @Test
    fun not_linked_dark() = page(ConnectionState.NONE, dark = true)

    @Test
    fun waiting() = page(ConnectionState.WAITING)

    @Test
    fun waiting_dark() = page(ConnectionState.WAITING, dark = true)

    @Test
    fun connected() = page(ConnectionState.CONNECTED)

    @Test
    fun connected_dark() = page(ConnectionState.CONNECTED, dark = true)

    @Test
    fun by_file() = page(ConnectionState.FROM_FILE)

    @Test
    fun by_file_dark() = page(ConnectionState.FROM_FILE, dark = true)

    @Test
    fun needs_send() = page(ConnectionState.NEEDS_PROFILE)

    @Test
    fun needs_send_dark() = page(ConnectionState.NEEDS_PROFILE, dark = true)

    @Test
    fun ended() = page(ConnectionState.ENDED)

    @Test
    fun ended_dark() = page(ConnectionState.ENDED, dark = true)

    @Test
    fun details() = page(ConnectionState.CONNECTED, hasDetails = true)

    @Test
    fun details_dark() = page(ConnectionState.CONNECTED, dark = true, hasDetails = true)

    @Test
    fun edit_info() = edit()

    @Test
    fun edit_info_dark() = edit(dark = true)

    @Test
    fun edit_info_font200() = edit(fontScale = 2f)

    @Test
    fun connection_page() = connection()

    @Test
    fun connection_page_dark() = connection(dark = true)

    @Test
    fun end() = connection(isAsking = true)

    @Test
    fun end_dark() = connection(dark = true, isAsking = true)

    @Test
    fun nothing_together() = connection(ui = previewConnection.copy(splits = 0, lastSplit = null, loans = 0, openLoans = 0))

    @Test
    fun stress_font200() = page(ConnectionState.NEEDS_PROFILE, fontScale = 2f)

    @Test
    fun stress_font130() = page(ConnectionState.NEEDS_PROFILE, fontScale = 1.3f)

    @Test
    fun stress_long_name() = page(ConnectionState.NEEDS_PROFILE, name = LONG)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_compact() = page(ConnectionState.NEEDS_PROFILE)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_landscape() = page(ConnectionState.NEEDS_PROFILE)

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_burmese() = page(ConnectionState.NEEDS_PROFILE, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_thai() = page(ConnectionState.NEEDS_PROFILE, fontScale = 1.3f)

    @Test
    fun stress_details_font200() = page(ConnectionState.CONNECTED, fontScale = 2f, hasDetails = true)

    @Test
    fun stress_connection_font200() = connection(fontScale = 2f)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_connection_landscape() = connection()

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_connection_burmese() = connection(fontScale = 1.3f)

    @Test
    fun stress_end_font200() = connection(fontScale = 2f, ui = previewConnection.copy(name = LONG), isAsking = true)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_end_compact() = connection(isAsking = true)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_end_landscape() = connection(isAsking = true)

    private companion object {
        const val LONG = "Alexandria Montgomery-Whitfiel"
    }
}
