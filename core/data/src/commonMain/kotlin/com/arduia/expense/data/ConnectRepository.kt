package com.arduia.expense.data

import com.arduia.expense.domain.FriendLink
import kotlinx.coroutines.flow.Flow

/** A card whose seal and time were right; only the repository makes one. */
class CheckedCard(
    val bytes: ByteArray,
    val profile: CardProfile,
    val accountId: String,
    /** Read from the friend's own screen; a file could have come from anybody. */
    val isScanned: Boolean,
    /** The friend's phone already has the user's profile. */
    val knowsUser: Boolean,
)

sealed interface ReadCard {
    class Friend(
        val card: CheckedCard,
        /** A saved friend of this name without an account; a friend with another account is never suggested. */
        val suggestedFriendId: String? = null,
        /** The user is connected with somebody else of this name. */
        val isAnotherOfThisName: Boolean = false,
        /** The connection was ended earlier, so it can only be this friend. */
        val endedFriendId: String? = null,
    ) : ReadCard

    data class AlreadyConnected(
        val friendId: String,
        val personKey: String,
        val name: String,
    ) : ReadCard

    data class TooOld(
        val name: String,
        val kind: CardKind,
    ) : ReadCard

    data object NotTrusted : ReadCard

    data object Own : ReadCard

    data object NewerVersion : ReadCard
}

/** Connecting with friends through a code or a contact file; it needs no network. */
interface ConnectRepository {
    /** Every connection, also those that were ended. */
    fun observe(): Flow<List<FriendLink>>

    /** The sealed profile of the user as of now. [forFriendId] also tells that friend that the user has theirs. */
    suspend fun ownCard(
        profile: CardProfile,
        kind: CardKind,
        forFriendId: String? = null,
    ): Result<ByteArray>

    /** Checks a code or file. Saves nothing, except that a connected friend may become more certain. */
    suspend fun read(
        bytes: ByteArray,
        isScanned: Boolean,
    ): Result<ReadCard>

    /** Links the account to [friendId], or to a new friend. Repeating it changes nothing. */
    suspend fun connect(
        card: CheckedCard,
        friendId: String?,
        isUserSignedIn: Boolean,
    ): Result<FriendLink>

    /** The user says that the friend has scanned them. */
    suspend fun markScanned(
        friendId: String,
        isUserSignedIn: Boolean,
    ): Result<Unit>

    /** The user's profile was given to the friend again. */
    suspend fun markSent(friendId: String): Result<Unit>

    /** The friend and everything shared stay. */
    suspend fun end(friendId: String): Result<Unit>

    suspend fun connectAgain(friendId: String): Result<Unit>
}
