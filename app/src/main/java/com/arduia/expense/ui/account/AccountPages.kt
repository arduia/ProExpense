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

/** Which pages of the account are open. It lives above the PIN lock, so the same page is there after unlocking. */
@Stable
class AccountPages(
    isOpen: Boolean = false,
    isVisibleOpen: Boolean = false,
    visible: VisibleUi = VisibleUi(),
) {
    var isOpen by mutableStateOf(isOpen)
        private set
    var isVisibleOpen by mutableStateOf(isVisibleOpen)
        private set
    var visible by mutableStateOf(visible)
        private set

    fun open() {
        isOpen = true
    }

    fun openVisible() {
        visible = VisibleUi()
        isVisibleOpen = true
    }

    fun closeVisible() {
        isVisibleOpen = false
    }

    fun close() {
        isOpen = false
        isVisibleOpen = false
    }

    fun show(
        sheet: VisibleSheet,
        account: Account?,
    ) {
        visible = VisibleUi(sheet, account?.accountName.orEmpty())
    }

    /** What does not belong in a name is refused as it is typed, with the reason. */
    fun typeAccountName(text: String) {
        visible =
            when (AccountNameRules.check(text)) {
                AccountNameError.EMOJI -> visible.copy(problem = VisibleProblem.EMOJI)
                AccountNameError.TOO_LONG -> visible
                null -> visible.copy(accountName = text, problem = null)
            }
    }

    fun nameNotSaved() {
        visible = visible.copy(problem = VisibleProblem.NOT_SAVED)
    }

    companion object {
        val Saver =
            listSaver<AccountPages, Any>(
                save = { listOf(it.isOpen, it.isVisibleOpen, it.visible.sheet.name, it.visible.accountName) },
                restore = { (isOpen, isVisibleOpen, sheet, name) ->
                    val shown = VisibleUi(VisibleSheet.valueOf(sheet as String), name as String)
                    AccountPages(isOpen as Boolean, isVisibleOpen as Boolean, shown)
                },
            )
    }
}

@Composable
fun rememberAccountPages(): AccountPages = rememberSaveable(saver = AccountPages.Saver) { AccountPages() }

/** What friends see, with what it changes kept right away. */
@Composable
internal fun VisiblePage(
    state: AccountUi,
    pages: AccountPages,
    onEditProfile: () -> Unit,
) {
    val accounts: AccountRepository = koinInject()
    val scope = rememberCoroutineScope()
    VisibleScreen(
        state = state,
        page = pages.visible,
        actions =
            VisibleActions(
                onBack = pages::closeVisible,
                onName = onEditProfile,
                onEmail = { isShown ->
                    state.account?.let { scope.launch { accounts.setVisible(it.photoVisibility, isShown) } }
                },
                onSheet = { pages.show(it, state.account) },
                onAccountName = pages::typeAccountName,
                onSaveAccountName = {
                    scope.launch {
                        when (accounts.setAccountName(pages.visible.accountName)) {
                            is Result.Success -> pages.show(VisibleSheet.DETAILS, state.account)
                            is Result.Error -> pages.nameNotSaved()
                        }
                    }
                },
            ),
    )
}
