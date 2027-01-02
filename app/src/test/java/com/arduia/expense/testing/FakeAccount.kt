package com.arduia.expense.testing

import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.AccountKept
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.Result
import com.arduia.expense.data.SignInQuestion
import com.arduia.expense.domain.Account
import com.arduia.expense.domain.PhotoVisibility
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** The account of this phone, in memory. */
class FakeAccounts(
    val account: MutableStateFlow<Account?> = MutableStateFlow(Account(id = "c7f42a9d3e810b56")),
) : AccountRepository {
    var isFailing = false

    override fun observe() = account

    override suspend fun ensure() = Result.Success(account.value ?: Account("c7f42a9d3e810b56"))

    override suspend fun startNew(
        keptFrom: String?,
        keptAmounts: String?,
    ): Result<Account> = ensure()

    override suspend fun setAccountName(name: String): Result<Unit> = change { it.copy(accountName = name.trim().ifEmpty { null }) }

    override suspend fun setVisible(
        photo: PhotoVisibility,
        isEmailVisible: Boolean,
    ): Result<Unit> = change { it.copy(photoVisibility = photo, isEmailVisible = isEmailVisible) }

    private fun change(edit: (Account) -> Account): Result<Unit> {
        if (isFailing) return Result.Error("disk full")
        account.update { it?.let(edit) }
        return Result.Success(Unit)
    }
}

/** What the cloud says about the account; the answers the user gave are written down. */
class FakeAccountCloud : AccountCloud {
    override val question = MutableStateFlow<SignInQuestion?>(null)
    override val kept = MutableStateFlow(AccountKept.OFF)
    val answers = mutableListOf<String>()

    override suspend fun add() {
        answers += "add"
    }

    override suspend fun goOnWithoutRecords() {
        answers += "without"
    }

    override suspend fun decline() {
        answers += "decline"
        question.value = null
    }

    override suspend fun hold() = Unit

    override suspend fun release() = Unit

    override suspend fun save() = CloudSave.Saved
}
