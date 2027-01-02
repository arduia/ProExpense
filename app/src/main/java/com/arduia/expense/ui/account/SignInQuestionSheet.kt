package com.arduia.expense.ui.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.SignInQuestion
import com.arduia.expense.feature.importexport.ui.amountLines
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProLoadingBar
import com.arduia.expense.ui.design.ProQuestionSheet
import com.arduia.expense.ui.design.ProQuestionSheetHost
import com.arduia.expense.ui.design.ProRowSection
import com.arduia.expense.ui.design.ProSheetButton
import com.arduia.expense.ui.design.ProSheetButtons
import com.arduia.expense.ui.design.ProStatusRow
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.preview.previewQuestion
import com.arduia.expense.ui.preview.previewRecorded
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

class SignInQuestionActions(
    val onAdd: () -> Unit = {},
    val onNotMe: () -> Unit = {},
    val onInBackground: () -> Unit = {},
    val onBackup: () -> Unit = {},
    /** Stays without the profile, as before the sign-in. */
    val onDecline: () -> Unit = {},
)

/** What to do with the records of this phone when a saved profile was found (REQ-PRD-5 R7-R10). */
@Composable
fun SignInQuestionSheet(
    question: SignInQuestion?,
    actions: SignInQuestionActions,
    /** "This wasn't me" was chosen. */
    isApart: Boolean = false,
    friendNames: List<String> = emptyList(),
    email: String? = null,
) {
    val shown = rememberLast(question)
    ProQuestionSheetHost(
        visible = question != null,
        onClose = if (question == SignInQuestion.Adding) actions.onInBackground else actions.onDecline,
    ) {
        when (shown) {
            is SignInQuestion.Add ->
                if (isApart) Apart(actions) else Summary(shown.name, shown.amounts, friendNames, actions)
            is SignInQuestion.OtherProfile -> OtherProfile(email, actions)
            is SignInQuestion.NotAdded -> NotAdded(shown.need, actions)
            SignInQuestion.Adding, null -> Adding(actions)
        }
    }
}

@Composable
private fun Summary(
    name: String?,
    amounts: DataAmounts,
    friendNames: List<String>,
    actions: SignInQuestionActions,
) {
    val title = name?.let { stringResource(R.string.merge_title, it) } ?: stringResource(R.string.merge_title_no_name)
    ProQuestionSheet(title, stringResource(R.string.merge_line)) {
        ProRowSection(label = null) {
            amounts.amountLines(friendNames).forEachIndexed { index, line ->
                if (index > 0) ProItemDivider()
                ProStatusRow(line.amount, line.detail)
            }
        }
        ProSheetButtons {
            ProSheetButton(stringResource(R.string.merge_add), actions.onAdd, Modifier.testTag("merge-add"))
            ProSheetButton(
                text = stringResource(R.string.merge_not_me),
                onClick = actions.onNotMe,
                modifier = Modifier.testTag("merge-not-me"),
                variant = ProButtonVariant.SecondaryAccent,
            )
        }
    }
}

@Composable
private fun Adding(actions: SignInQuestionActions) {
    ProQuestionSheet(stringResource(R.string.merge_adding), stringResource(R.string.merge_adding_line)) {
        ProLoadingBar()
        ProSheetButton(
            text = stringResource(R.string.merge_background),
            onClick = actions.onInBackground,
            variant = ProButtonVariant.SecondaryAccent,
        )
    }
}

@Composable
private fun NotAdded(
    need: CloudNeed?,
    actions: SignInQuestionActions,
) {
    val line = stringResource(R.string.merge_failed_line, needText(need))
    ProQuestionSheet(stringResource(R.string.merge_failed), line) {
        ProSheetButtons {
            ProSheetButton(stringResource(R.string.signout_try_again), actions.onAdd, Modifier.testTag("merge-add"))
            ProSheetButton(
                text = stringResource(R.string.merge_later),
                onClick = actions.onDecline,
                variant = ProButtonVariant.SecondaryAccent,
            )
        }
    }
}

@Composable
private fun Apart(actions: SignInQuestionActions) {
    ProQuestionSheet(stringResource(R.string.merge_apart), stringResource(R.string.merge_apart_line)) {
        ApartButtons(actions)
    }
}

@Composable
private fun OtherProfile(
    email: String?,
    actions: SignInQuestionActions,
) {
    val line =
        email?.let { stringResource(R.string.merge_other_line, it) } ?: stringResource(R.string.merge_other_line_no_email)
    ProQuestionSheet(stringResource(R.string.merge_other), line) { ApartButtons(actions) }
}

@Composable
private fun ApartButtons(actions: SignInQuestionActions) {
    ProSheetButtons {
        ProSheetButton(stringResource(R.string.merge_backup), actions.onBackup, Modifier.testTag("merge-backup"))
        ProSheetButton(
            text = stringResource(R.string.merge_decline),
            onClick = actions.onDecline,
            modifier = Modifier.testTag("merge-decline"),
            variant = ProButtonVariant.SecondaryAccent,
        )
    }
}

@Composable
private fun QuestionPreview(
    question: SignInQuestion,
    isApart: Boolean = false,
) {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize()) {
            SignInQuestionSheet(question, SignInQuestionActions(), isApart, listOf("Min"), "maya@example.com")
        }
    }
}

@Preview(name = "Sign-in — what was done here", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun QuestionSummaryPreview() = QuestionPreview(previewQuestion)

@Preview(name = "Sign-in — adding", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun QuestionAddingPreview() = QuestionPreview(SignInQuestion.Adding)

@Preview(name = "Sign-in — not added yet", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun QuestionNotAddedPreview() = QuestionPreview(SignInQuestion.NotAdded(CloudNeed.CONNECTION))

@Preview(name = "Sign-in — keep them apart", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun QuestionApartPreview() = QuestionPreview(previewQuestion, isApart = true)

@Preview(name = "Sign-in — another profile's records", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun QuestionOtherPreview() = QuestionPreview(SignInQuestion.OtherProfile("Maya", previewRecorded))
