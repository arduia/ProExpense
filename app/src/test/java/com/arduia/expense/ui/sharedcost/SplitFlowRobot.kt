package com.arduia.expense.ui.sharedcost

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.PersonKey

/** A digit can also be on screen as the people count, so only the key is matched. */
internal fun ComposeTestRule.tapKey(key: String) = onNode(hasText(key) and hasClickAction()).performClick()

internal fun ComposeTestRule.typeTotal(digits: String) = digits.forEach { tapKey(it.toString()) }

internal fun ComposeTestRule.addPeople(times: Int) = repeat(times) { tapDescribed("Add person") }

internal fun ComposeTestRule.tapDescribed(description: String) {
    onNodeWithContentDescription(description).performClick()
}

internal fun ComposeTestRule.toDetails(
    total: String,
    people: Int,
) {
    typeTotal(total)
    addPeople(people - 2)
    onNodeWithText("Next").performClick()
}

/** Steps the frozen clock and runs [check] on every frame, so a state shown for one frame is caught. */
internal fun ComposeTestRule.onEveryFrame(
    frames: Int = 45,
    check: () -> Unit,
) {
    repeat(frames) {
        mainClock.advanceTimeByFrame()
        check()
    }
}

internal val splitFriends =
    listOf(
        Friend(id = "ben", name = "Ben", avatarIndex = 0),
        Friend(id = "carlos", name = "Carlos"),
        Friend(id = "dee", name = "Dee", avatarIndex = 5),
        Friend(id = "mia", name = "Mia", avatarIndex = 9),
        Friend(id = "nilar", name = "Nilar"),
        Friend(id = "koko", name = "Ko Ko"),
        Friend(id = "zed", name = "Zed"),
    )

internal val recentSplitKeys = listOf("ben", "carlos", "dee")

internal val splitKens =
    listOf(
        Friend(id = "k1", name = "Ken", avatarIndex = 3),
        Friend(id = "k2", name = "Ken", separateKey = PersonKey.ofAccount("Ken", "a1b2c3d4")),
    )

internal val splitKenCaptions = mapOf(splitKens[0].key to "Connected Jan 5", splitKens[1].key to "Connected Jan 9")
