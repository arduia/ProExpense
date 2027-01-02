package com.arduia.expense.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Account
import com.arduia.expense.domain.AccountNameError
import com.arduia.expense.domain.AccountNameRules
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** Your account: whether it is open, and what it shows. It lives above the PIN lock, so it is there after unlocking. */
@Stable
class AccountPages(
    isOpen: Boolean = false,
    page: AccountPageUi = AccountPageUi(),
) {
    var isOpen by mutableStateOf(isOpen)
        private set
    var page by mutableStateOf(page)
        private set

    fun open() {
        page = AccountPageUi()
        isOpen = true
    }

    fun close() {
        isOpen = false
    }

    fun showFriendsView(isOn: Boolean) {
        page = page.copy(isFriendsView = isOn)
    }

    fun show(
        sheet: AccountSheet,
        account: Account?,
    ) {
        page = page.copy(sheet = sheet, accountName = account?.accountName.orEmpty(), problem = null)
    }

    /** What does not belong in a name is refused as it is typed, with the reason. */
    fun typeAccountName(text: String) {
        page =
            when (AccountNameRules.check(text)) {
                AccountNameError.EMOJI -> page.copy(problem = AccountNameProblem.EMOJI)
                AccountNameError.TOO_LONG -> page
                null -> page.copy(accountName = text, problem = null)
            }
    }

    fun nameNotSaved() {
        page = page.copy(problem = AccountNameProblem.NOT_SAVED)
    }

    companion object {
        private const val SAVED_NAME = 3

        val Saver =
            listSaver<AccountPages, Any>(
                save = { listOf(it.isOpen, it.page.isFriendsView, it.page.sheet.name, it.page.accountName) },
                restore = { saved ->
                    val page =
                        AccountPageUi(
                            isFriendsView = saved[1] as Boolean,
                            sheet = AccountSheet.valueOf(saved[2] as String),
                            accountName = saved[SAVED_NAME] as String,
                        )
                    AccountPages(saved[0] as Boolean, page)
                },
            )
    }
}

@Composable
fun rememberAccountPages(): AccountPages = rememberSaveable(saver = AccountPages.Saver) { AccountPages() }

/** What friends see and the account name are kept right away. */
@Composable
internal fun rememberAccountPageActions(
    account: Account?,
    pages: AccountPages,
): AccountPageActions {
    val accounts: AccountRepository = koinInject()
    val scope = rememberCoroutineScope()
    return AccountPageActions(
        onFriendsView = pages::showFriendsView,
        onEmail = { isShown ->
            account?.let { scope.launch { accounts.setVisible(it.photoVisibility, isShown) } }
        },
        onSheet = { pages.show(it, account) },
        onAccountName = pages::typeAccountName,
        onSaveAccountName = {
            scope.launch {
                when (accounts.setAccountName(pages.page.accountName)) {
                    is Result.Success -> pages.show(AccountSheet.DETAILS, account)
                    is Result.Error -> pages.nameNotSaved()
                }
            }
        },
    )
}
