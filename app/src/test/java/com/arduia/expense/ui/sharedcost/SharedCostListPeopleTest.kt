package com.arduia.expense.ui.sharedcost

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.SharedCostInput
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.feature.sharedcost.di.sharedCostModule
import com.arduia.expense.feature.sharedcost.entry.SharedCostFeatureUi
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeConnections
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-SHC-4 R1-R9 on the real repositories: what a row says and shows, and that nothing wrong shows before it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class SharedCostListPeopleTest : WholeAppTest() {
    private fun split(
        id: String,
        title: String,
        vararg others: String,
        friends: Set<String> = emptySet(),
    ) = SharedCostInput(
        title = title,
        total = Money(Amount(12_000), CurrencyCode("USD")),
        participants =
            (listOf("You") + others).mapIndexed { i, name ->
                Participant(ParticipantId("$id-$i"), name, isFriend = name in friends)
            },
        splitStrategy = SplitStrategy.EqualSplit,
        recordedAtEpochMillis = id.hashCode().toLong(),
    )

    private fun show(
        vararg splits: SharedCostInput,
        friendRepository: FriendRepository = storage.friendRepository,
    ) {
        runBlocking {
            listOf("Ben", "Dee").forEach { storage.friendRepository.ensure(it) }
            splits.forEach { storage.sharedCostRepository.create(it) }
        }
        rule.setContent {
            KoinApplication(application = {
                modules(
                    sharedCostModule,
                    module {
                        single { storage.sharedCostRepository }
                        single { friendRepository }
                        single<ConnectRepository> { FakeConnections() }
                    },
                )
            }) {
                ProExpenseTheme { SharedCostFeatureUi.SharedCostsOverlay(onDismiss = {}) }
            }
        }
    }

    private val faces get() = rule.onAllNodesWithTag("stack-face", useUnmergedTree = true)

    // C1-C5
    @Test
    fun aRowSaysWhoIsInTheSplit() {
        show(
            split("a", "Dinner at Nobu", "Ben", "Mira", "Person 4", friends = setOf("Ben")),
            split("b", "Shared split", "Ben", "Person 3", "Dee", friends = setOf("Ben", "Dee")),
            split("c", "Shared split", "Person 2", "Person 3"),
            split("d", "Shared split", "Person 2"),
        )
        waitFor("Dinner at Nobu")
        rule.onAllNodesWithText("Shared split").assertCountEquals(0)
        rule.onNodeWithText("You and 2 others").assertExists()
        rule.onNodeWithText("You and 1 other").assertExists()
        // Names are said once: beside a name of the split, and in the title otherwise.
        rule.onAllNodesWithContentDescription("Ben, Mira, Person 4").assertCountEquals(1)
        rule.onAllNodes(hasContentDescription("Ben, Person 3, Dee")).assertCountEquals(0)
        rule.onAllNodesWithText("Ben, Person 3, Dee").assertCountEquals(1)
    }

    // C8: 7 others are 5 faces and "+2"
    @Test
    fun noMoreThanFiveFacesAndTheCountOfTheRest() {
        show(split("a", "Team lunch", "Ben", "Dee", "Aye", "Lin", "Su", "Tom", "Uma"))
        waitFor("Team lunch")
        faces.assertCountEquals(5)
        rule.onNodeWithTag("stack-more", useUnmergedTree = true).assertExists()
    }

    // A tap on the row opens the split, the faces included.
    @Test
    fun theRowOpensTheSplit() {
        show(split("a", "Shared split", "Ben", friends = setOf("Ben")))
        waitFor("Ben")
        rule.onNodeWithText("Ben").performClick()
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithContentDescription("More").fetchSemanticsNodes().isNotEmpty() }
    }

    // C12: while the friends load there is neither a row without faces nor "No splits yet".
    @Test
    fun nothingShowsUntilTheFriendsAreKnown() {
        val late = MutableSharedFlow<List<Friend>>(replay = 1)
        val slow =
            object : FriendRepository by storage.friendRepository {
                override fun observeAll(): Flow<List<Friend>> = late
            }
        show(split("a", "Dinner at Nobu", "Ben", friends = setOf("Ben")), friendRepository = slow)
        repeat(20) {
            rule.mainClock.advanceTimeByFrame()
            Thread.sleep(5)
            rule.onAllNodesWithText("No splits yet").assertCountEquals(0)
            rule.onAllNodesWithText("Dinner at Nobu").assertCountEquals(0)
        }
        late.tryEmit(listOf(Friend("b", "Ben", avatarIndex = 2)))
        waitFor("Dinner at Nobu")
        faces.assertCountEquals(1)
    }
}
