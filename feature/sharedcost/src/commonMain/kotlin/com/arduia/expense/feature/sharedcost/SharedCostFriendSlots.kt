package com.arduia.expense.feature.sharedcost

import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.PersonKey

/** [cleared] holds the positions a friend left; whoever sits there now is someone else. */
data class FriendSlotResult(
    val names: List<String>,
    val cleared: Set<Int> = emptySet(),
)

/** Puts friends into the people of a split. Friends are linked by name, as everywhere else in the app. */
object SharedCostFriendSlots {
    /** A person nobody has named yet. The first person is always the splitter, so never a free place. */
    fun isUnnamed(
        name: String,
        index: Int,
        nameTemplate: String = SharedCostSplitLogic.DEFAULT_NAME_TEMPLATE,
    ): Boolean =
        index > 0 &&
            (name.isBlank() || name.trim() == SharedCostSplitLogic.defaultParticipantName(index + 1, nameTemplate))

    /** Somebody else in the split has the name already (REQ-SHC-3 R6). */
    fun isTaken(
        names: List<String>,
        index: Int,
        typed: String,
    ): Boolean {
        val key = PersonKey.of(typed)
        return key.isNotEmpty() && names.withIndex().any { (i, name) -> i != index && PersonKey.of(name) == key }
    }

    fun canAdd(
        names: List<String>,
        nameTemplate: String = SharedCostSplitLogic.DEFAULT_NAME_TEMPLATE,
    ): Boolean =
        names.size < SharedCostSplitLogic.MAX_PEOPLE ||
            names.withIndex().any { (index, name) -> isUnnamed(name, index, nameTemplate) }

    fun apply(
        names: List<String>,
        ticked: List<String> = emptyList(),
        unticked: Set<String> = emptySet(),
        nameTemplate: String = SharedCostSplitLogic.DEFAULT_NAME_TEMPLATE,
    ): FriendSlotResult {
        val cleared = names.indices.filter { it > 0 && PersonKey.of(names[it]) in unticked }.toSet()
        val result =
            names
                .mapIndexed { index, name ->
                    if (index in cleared) SharedCostSplitLogic.defaultParticipantName(index + 1, nameTemplate) else name
                }.toMutableList()
        ticked.map { it.trim() }.forEach { friend ->
            if (result.any { PersonKey.of(it) == PersonKey.of(friend) }) return@forEach
            val free = result.withIndex().firstOrNull { (index, name) -> isUnnamed(name, index, nameTemplate) }?.index
            when {
                free != null -> result[free] = friend
                result.size < SharedCostSplitLogic.MAX_PEOPLE -> result.add(friend)
            }
        }
        return FriendSlotResult(result, cleared)
    }

    /** Friends who are not among [names], most recently split with first, then by name. */
    fun offer(
        friends: List<Friend>,
        names: List<String>,
        recentKeys: List<String> = emptyList(),
        query: String = "",
    ): List<Friend> {
        val taken = names.map { PersonKey.of(it) }.toSet()
        return ordered(friends, recentKeys, query).filter { it.key !in taken }
    }

    fun ordered(
        friends: List<Friend>,
        recentKeys: List<String> = emptyList(),
        query: String = "",
    ): List<Friend> {
        val rank = recentKeys.withIndex().associate { (i, key) -> key to i }
        val text = PersonKey.of(query)
        return friends
            .filter { it.key.contains(text) }
            .sortedWith(compareBy({ rank[it.key] ?: Int.MAX_VALUE }, { it.key }))
    }
}
