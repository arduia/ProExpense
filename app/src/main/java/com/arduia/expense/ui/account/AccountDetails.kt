package com.arduia.expense.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.domain.AccountNameRules
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCaptionedField
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProQuestionSheet
import com.arduia.expense.ui.design.ProQuestionSheetHost
import com.arduia.expense.ui.design.ProRowSection
import com.arduia.expense.ui.design.ProSheetButton
import com.arduia.expense.ui.design.ProSheetButtons
import com.arduia.expense.ui.design.ProStatusRow
import com.arduia.expense.ui.design.ProSwitchItem
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.preview.previewAccountSignedIn
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The sheet over Your account. */
enum class AccountSheet { NONE, DETAILS, ACCOUNT_NAME }

enum class AccountNameProblem { EMOJI, NOT_SAVED }

data class AccountPageUi(
    /** The same page as friends see it. */
    val isFriendsView: Boolean = false,
    val sheet: AccountSheet = AccountSheet.NONE,
    /** What is typed as the account name. */
    val accountName: String = "",
    val problem: AccountNameProblem? = null,
)

class AccountPageActions(
    val onFriendsView: (Boolean) -> Unit = {},
    val onEmail: (Boolean) -> Unit = {},
    val onSheet: (AccountSheet) -> Unit = {},
    val onAccountName: (String) -> Unit = {},
    val onSaveAccountName: () -> Unit = {},
)

/** Under picture and name: what else a friend learns from the user's code, and what to decide (REQ-PRD-5 R17, R20). */
@Composable
internal fun FriendsView(
    state: AccountUi,
    onEmail: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space20)) {
        val note = stringResource(R.string.visible_intro)
        Text(
            text =
                if (state.picture.photo == null) note else "$note ${stringResource(R.string.visible_no_photo)}",
            style = ProExpenseTheme.typography.caption,
            color = ProExpenseTheme.colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("friends-view"),
        )
        state.email?.let { EmailSection(it, state.account?.isEmailVisible == true, onEmail) }
    }
}

@Composable
internal fun DetailsSection(onClick: () -> Unit) {
    ProRowSection(stringResource(R.string.visible_section_more)) {
        ProStatusRow(
            title = stringResource(R.string.visible_details),
            line = stringResource(R.string.visible_details_line),
            modifier = Modifier.testTag("visible-details"),
            onClick = onClick,
        )
    }
}

@Composable
internal fun AccountDetailsSheets(
    state: AccountUi,
    page: AccountPageUi,
    actions: AccountPageActions,
) {
    ProQuestionSheetHost(
        visible = page.sheet == AccountSheet.DETAILS,
        onClose = { actions.onSheet(AccountSheet.NONE) },
    ) { DetailsSheet(state, actions) }
    ProQuestionSheetHost(
        visible = page.sheet == AccountSheet.ACCOUNT_NAME,
        onClose = { actions.onSheet(AccountSheet.DETAILS) },
    ) { AccountNameSheet(page, actions) }
}

@Composable
private fun EmailSection(
    email: String,
    isVisible: Boolean,
    onChange: (Boolean) -> Unit,
) {
    ProRowSection(stringResource(R.string.visible_section_email)) {
        ProSwitchItem(
            title = stringResource(R.string.visible_email),
            subtitle = if (isVisible) email else stringResource(R.string.visible_email_hidden),
            checked = isVisible,
            onChange = onChange,
            modifier = Modifier.testTag("visible-email"),
        )
    }
}

@Composable
private fun DetailsSheet(
    state: AccountUi,
    actions: AccountPageActions,
) {
    ProQuestionSheet(stringResource(R.string.visible_details), stringResource(R.string.visible_details_intro)) {
        ProRowSection(label = null) {
            ProStatusRow(
                title = stringResource(R.string.visible_account_name),
                line = state.account?.accountName ?: stringResource(R.string.visible_account_name_empty),
                modifier = Modifier.testTag("visible-account-name"),
                onClick = { actions.onSheet(AccountSheet.ACCOUNT_NAME) },
            )
            ProItemDivider()
            ProStatusRow(stringResource(R.string.visible_check_code), state.account?.checkCode.orEmpty())
        }
        ProSheetButton(stringResource(R.string.visible_done), { actions.onSheet(AccountSheet.NONE) })
    }
}

@Composable
private fun AccountNameSheet(
    page: AccountPageUi,
    actions: AccountPageActions,
) {
    ProQuestionSheet(stringResource(R.string.visible_account_name), stringResource(R.string.visible_name_intro)) {
        AccountNameField(page, actions.onAccountName)
        ProSheetButtons {
            ProSheetButton(
                text = stringResource(R.string.visible_save),
                onClick = actions.onSaveAccountName,
                modifier = Modifier.testTag("account-name-save"),
            )
            ProSheetButton(
                text = stringResource(R.string.signout_cancel),
                onClick = { actions.onSheet(AccountSheet.DETAILS) },
                variant = ProButtonVariant.SecondaryAccent,
            )
        }
    }
}

@Composable
private fun AccountNameField(
    page: AccountPageUi,
    onChange: (String) -> Unit,
) {
    val count = stringResource(R.string.visible_name_count, page.accountName.length, AccountNameRules.MAX)
    ProCaptionedField(
        label = null,
        value = page.accountName,
        onValueChange = onChange,
        caption = count,
        modifier = Modifier.testTag("account-name"),
        placeholder = stringResource(R.string.visible_name_hint),
        description = stringResource(R.string.visible_account_name),
        isCaptionAtEnd = true,
        error =
            when (page.problem) {
                AccountNameProblem.EMOJI -> stringResource(R.string.visible_name_emoji)
                AccountNameProblem.NOT_SAVED -> stringResource(R.string.visible_name_failed)
                null -> null
            },
        focus = rememberAutoFocusRequester(),
    )
}

@Preview(name = "Friends' view — email hidden", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun FriendsViewPreview() {
    ProExpenseTheme { FriendsView(previewAccountSignedIn, {}) }
}

@Composable
private fun SheetPreview(page: AccountPageUi) {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize()) { AccountDetailsSheets(previewAccountSignedIn, page, AccountPageActions()) }
    }
}

@Preview(name = "Account details", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun AccountDetailsPreview() = SheetPreview(AccountPageUi(sheet = AccountSheet.DETAILS))

@Preview(name = "Account name", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun AccountNamePreview() {
    SheetPreview(AccountPageUi(sheet = AccountSheet.ACCOUNT_NAME, accountName = "Wallet"))
}
