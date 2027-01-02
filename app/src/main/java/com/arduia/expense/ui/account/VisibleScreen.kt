package com.arduia.expense.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.domain.AccountNameRules
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCaptionedField
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProQuestionSheet
import com.arduia.expense.ui.design.ProQuestionSheetHost
import com.arduia.expense.ui.design.ProRowSection
import com.arduia.expense.ui.design.ProScrollPage
import com.arduia.expense.ui.design.ProSheetButton
import com.arduia.expense.ui.design.ProSheetButtons
import com.arduia.expense.ui.design.ProStatusRow
import com.arduia.expense.ui.design.ProSwitchItem
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.more.ProfileAvatar
import com.arduia.expense.ui.preview.previewAccount
import com.arduia.expense.ui.preview.previewAccountSignedIn
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The sheet over What friends see. */
enum class VisibleSheet { NONE, DETAILS, ACCOUNT_NAME }

enum class VisibleProblem { EMOJI, NOT_SAVED }

data class VisibleUi(
    val sheet: VisibleSheet = VisibleSheet.NONE,
    /** What is typed as the account name. */
    val accountName: String = "",
    val problem: VisibleProblem? = null,
)

class VisibleActions(
    val onBack: () -> Unit = {},
    val onName: () -> Unit = {},
    val onEmail: (Boolean) -> Unit = {},
    val onSheet: (VisibleSheet) -> Unit = {},
    val onAccountName: (String) -> Unit = {},
    val onSaveAccountName: () -> Unit = {},
)

/** What a friend learns from the user's code, and the few things to decide about it (REQ-PRD-5 R17-R20). */
@Composable
fun VisibleScreen(
    state: AccountUi,
    page: VisibleUi,
    actions: VisibleActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        ProScrollPage(stringResource(R.string.account_visible), actions.onBack) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
            ) {
                ProfileAvatar(name = state.name, picture = state.picture)
                AccountTitle(state.name)
            }
            ProRowSection(stringResource(R.string.visible_section_always)) {
                ProStatusRow(
                    title = stringResource(R.string.visible_name),
                    line = state.name.ifEmpty { stringResource(R.string.account_no_name) },
                    modifier = Modifier.testTag("visible-name"),
                    onClick = actions.onName,
                )
            }
            state.email?.let { EmailSection(it, state.account?.isEmailVisible == true, actions.onEmail) }
            ProRowSection(stringResource(R.string.visible_section_more)) {
                ProStatusRow(
                    title = stringResource(R.string.visible_details),
                    line = stringResource(R.string.visible_details_line),
                    modifier = Modifier.testTag("visible-details"),
                    onClick = { actions.onSheet(VisibleSheet.DETAILS) },
                )
            }
        }
        ProQuestionSheetHost(
            visible = page.sheet == VisibleSheet.DETAILS,
            onClose = { actions.onSheet(VisibleSheet.NONE) },
        ) { DetailsSheet(state, actions) }
        ProQuestionSheetHost(
            visible = page.sheet == VisibleSheet.ACCOUNT_NAME,
            onClose = { actions.onSheet(VisibleSheet.DETAILS) },
        ) { AccountNameSheet(page, actions) }
    }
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
    actions: VisibleActions,
) {
    ProQuestionSheet(stringResource(R.string.visible_details), stringResource(R.string.visible_details_intro)) {
        ProRowSection(label = null) {
            ProStatusRow(
                title = stringResource(R.string.visible_account_name),
                line = state.account?.accountName ?: stringResource(R.string.visible_account_name_empty),
                modifier = Modifier.testTag("visible-account-name"),
                onClick = { actions.onSheet(VisibleSheet.ACCOUNT_NAME) },
            )
            ProItemDivider()
            ProStatusRow(stringResource(R.string.visible_check_code), state.account?.checkCode.orEmpty())
        }
        ProSheetButton(stringResource(R.string.visible_done), { actions.onSheet(VisibleSheet.NONE) })
    }
}

@Composable
private fun AccountNameSheet(
    page: VisibleUi,
    actions: VisibleActions,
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
                onClick = { actions.onSheet(VisibleSheet.DETAILS) },
                variant = ProButtonVariant.SecondaryAccent,
            )
        }
    }
}

@Composable
private fun AccountNameField(
    page: VisibleUi,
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
                VisibleProblem.EMOJI -> stringResource(R.string.visible_name_emoji)
                VisibleProblem.NOT_SAVED -> stringResource(R.string.visible_name_failed)
                null -> null
            },
        focus = rememberAutoFocusRequester(),
    )
}

@Composable
private fun VisiblePreview(
    state: AccountUi,
    page: VisibleUi = VisibleUi(),
) {
    ProExpenseTheme { VisibleScreen(state, page, VisibleActions()) }
}

@Preview(name = "What friends see — anonymous", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun VisibleAnonymousPreview() = VisiblePreview(previewAccount)

@Preview(name = "What friends see — email shown", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun VisibleEmailPreview() =
    VisiblePreview(
        previewAccountSignedIn.copy(account = previewAccountSignedIn.account?.copy(isEmailVisible = true)),
    )

@Preview(name = "What friends see — details", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun VisibleDetailsPreview() = VisiblePreview(previewAccountSignedIn, VisibleUi(VisibleSheet.DETAILS))

@Preview(name = "What friends see — account name", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun VisibleAccountNamePreview() = VisiblePreview(previewAccountSignedIn, VisibleUi(VisibleSheet.ACCOUNT_NAME, "Ken's wallet"))
