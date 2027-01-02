package com.arduia.expense.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.AccountKept
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.domain.Account
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.ui.more.ProfilePictureUi
import org.koin.compose.koinInject

/** How well the account is kept, as Your account says it (REQ-PRD-5 R2, R32). */
enum class AccountStatus {
    ONLY_HERE,
    LOOKING,
    KEPT,

    /** Signed in, but by choice nothing is kept in Drive. */
    NOT_KEPT,
    NO_ACCESS,
    PIN_NEEDED,
    OFFLINE,
    FAILED,
}

/** Everything Your account draws, for the user and as friends see it. */
@Immutable
data class AccountUi(
    val name: String = "",
    val picture: ProfilePictureUi = ProfilePictureUi(),
    val account: Account? = null,
    /** Null while it is not known who is signed in; then neither "Anonymous" nor "Signed in" is shown. */
    val isSignedIn: Boolean? = null,
    val email: String? = null,
    val isGoogleOffered: Boolean = false,
    val status: AccountStatus? = null,
)

internal fun accountUi(
    name: String,
    picture: ProfilePictureUi,
    account: Account?,
    kept: AccountKept?,
    drive: GoogleDriveUiState,
): AccountUi {
    val signedIn = drive as? GoogleDriveUiState.SignedIn
    val isKnown = drive != GoogleDriveUiState.Loading
    return AccountUi(
        name = name.trim(),
        picture = picture,
        account = account,
        isSignedIn = if (isKnown) signedIn != null else null,
        email = signedIn?.email,
        isGoogleOffered = drive != GoogleDriveUiState.Unavailable && isKnown,
        status =
            when {
                signedIn != null -> statusOf(kept, signedIn)
                isKnown -> AccountStatus.ONLY_HERE
                else -> null
            },
    )
}

private fun statusOf(
    kept: AccountKept?,
    drive: GoogleDriveUiState.SignedIn,
): AccountStatus =
    when (kept) {
        AccountKept.SAVED -> AccountStatus.KEPT
        // Right after the sign-in the two are not yet about the same moment.
        AccountKept.OFF -> if (drive.isOn) AccountStatus.LOOKING else AccountStatus.NOT_KEPT
        AccountKept.NO_ACCESS -> AccountStatus.NO_ACCESS
        AccountKept.PIN_NEEDED -> AccountStatus.PIN_NEEDED
        AccountKept.WAITING -> AccountStatus.OFFLINE
        AccountKept.FAILED -> AccountStatus.FAILED
        AccountKept.LOOKING, null -> AccountStatus.LOOKING
    }

@Composable
internal fun rememberAccountUi(
    name: String,
    picture: ProfilePictureUi,
    drive: GoogleDriveUiState,
): AccountUi {
    val accounts: AccountRepository = koinInject()
    val cloud: AccountCloud = koinInject()
    val account by remember(accounts) { accounts.observe() }.collectAsState(null)
    val kept by cloud.kept.collectAsState(null)
    return accountUi(name, picture, account, kept, drive)
}
