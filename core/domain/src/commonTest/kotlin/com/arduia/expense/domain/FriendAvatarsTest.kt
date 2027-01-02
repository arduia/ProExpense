package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** REQ-PRD-3 R27, C37. */
class FriendAvatarsTest {
    private fun friends(avatars: Iterable<Int?>) = avatars.mapIndexed { i, avatar -> Friend("f$i", "F$i", avatarIndex = avatar) }

    @Test
    fun theOnlyFreeOneIsTaken() {
        val friends = friends((0 until FRIEND_AVATAR_COUNT).filter { it != 17 } + null)
        repeat(20) { assertEquals(17, FriendAvatars.pick(friends)) }
    }

    @Test
    fun whenAllAreInUse_anyOfThemComes() {
        val friends = friends(0 until FRIEND_AVATAR_COUNT)
        val picked = (1..2_000).map { FriendAvatars.pick(friends) }.toSet()
        assertEquals((0 until FRIEND_AVATAR_COUNT).toSet(), picked)
    }

    @Test
    fun everyoneAddedInARowLooksDifferent() {
        val friends = mutableListOf<Friend>()
        repeat(FRIEND_AVATAR_COUNT) { friends += Friend("f$it", "F$it", avatarIndex = FriendAvatars.pick(friends)) }
        assertEquals(FRIEND_AVATAR_COUNT, friends.map { it.avatarIndex }.toSet().size)
    }
}
