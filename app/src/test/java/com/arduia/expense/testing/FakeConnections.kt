package com.arduia.expense.testing

import com.arduia.expense.data.CardKind
import com.arduia.expense.data.CardProfile
import com.arduia.expense.data.CheckedCard
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.ReadCard
import com.arduia.expense.data.Result
import com.arduia.expense.domain.FriendLink
import com.arduia.expense.domain.FriendLinkState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Connections in memory. [answer] is what a code or file turns out to be; [gate] holds the answer back. */
internal class FakeConnections(
    links: List<FriendLink> = emptyList(),
) : ConnectRepository {
    val links = MutableStateFlow(links)
    var answer: Result<ReadCard> = Result.Success(ReadCard.NotTrusted)
    var gate: CompletableDeferred<Unit>? = null
    var ownCardAnswer: Result<ByteArray> = Result.Success(byteArrayOf(1, 2, 3))
    val sharedProfiles = mutableListOf<CardProfile>()
    val connectedWith = mutableListOf<String?>()
    var isFailing = false

    override fun observe() = links

    override suspend fun ownCard(
        profile: CardProfile,
        kind: CardKind,
        forFriendId: String?,
    ): Result<ByteArray> {
        sharedProfiles += profile
        return ownCardAnswer
    }

    override suspend fun read(
        bytes: ByteArray,
        isScanned: Boolean,
    ): Result<ReadCard> {
        gate?.await()
        return answer
    }

    override suspend fun connect(
        card: CheckedCard,
        friendId: String?,
        isUserSignedIn: Boolean,
    ): Result<FriendLink> {
        if (isFailing) return Result.Error("no space")
        connectedWith += friendId
        val link = fakeLink(friendId ?: "new", state = FriendLinkState.WAITING, key = card.profile.name.lowercase())
        links.update { all -> all.filter { it.friendId != link.friendId } + link }
        return Result.Success(link)
    }

    override suspend fun markScanned(
        friendId: String,
        isUserSignedIn: Boolean,
    ) = change(friendId) { it.copy(state = FriendLinkState.CONNECTED) }

    override suspend fun markSent(friendId: String) = change(friendId) { it.copy(knowsProfile = true) }

    override suspend fun end(friendId: String) = change(friendId) { it.copy(state = FriendLinkState.ENDED) }

    override suspend fun connectAgain(friendId: String) = change(friendId) { it.copy(state = FriendLinkState.CONNECTED) }

    private fun change(
        friendId: String,
        with: (FriendLink) -> FriendLink,
    ): Result<Unit> {
        if (isFailing) return Result.Error("no space")
        links.update { all -> all.map { if (it.friendId == friendId) with(it) else it } }
        return Result.Success(Unit)
    }
}

internal fun fakeLink(
    friendId: String,
    state: FriendLinkState = FriendLinkState.CONNECTED,
    key: String = friendId,
    connectedAt: Long = 0L,
    isByCode: Boolean = true,
    knowsProfile: Boolean = true,
) = FriendLink(
    friendId = friendId,
    personKey = key,
    accountId = "ABCD2345EFGH6789",
    state = state,
    isConfirmed = isByCode,
    knowsProfile = knowsProfile,
    connectedAtEpochMillis = connectedAt,
    isByCode = isByCode,
    isSignedIn = false,
)
