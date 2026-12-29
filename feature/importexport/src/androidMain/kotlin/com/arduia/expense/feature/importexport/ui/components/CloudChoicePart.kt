package com.arduia.expense.feature.importexport.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.CloudCheck
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.feature.importexport.CloudChoice
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.CloudChoiceActions
import com.arduia.expense.feature.importexport.ui.phonesText
import com.arduia.expense.feature.importexport.ui.preview.previewCloudChoice
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkTile
import com.arduia.expense.ui.design.ProNoteBox
import com.arduia.expense.ui.design.ProSwitchItem
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The switch, what stands in its way, and what it means for the user's other phones (REQ-MORE-5 R22 to R24). */
@Composable
internal fun CloudChoicePart(
    choice: CloudChoice,
    isStartOver: Boolean,
    actions: CloudChoiceActions,
) {
    val below: (@Composable () -> Unit)? =
        when {
            choice.isChecking -> {
                { WorkLine(stringResource(R.string.clear_cloud_checking)) }
            }
            choice.problem == null || choice.hasNothingThere -> null
            else -> {
                { ChoiceProblem(choice.problem, actions) }
            }
        }
    PageLabel(stringResource(R.string.clear_drive))
    ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        Column {
            ProSwitchItem(
                title = stringResource(R.string.clear_cloud),
                subtitle = stringResource(choice.line(isStartOver)),
                checked = choice.isOn,
                onChange = actions.onChange,
                isAvailable = choice.problem == null || choice.problem == CloudCheck.Damaged,
                leading = { ProMarkTile(ProMark.GoogleDrive) },
                modifier = Modifier.testTag("clear-cloud"),
            )
            below?.let { ShownPart(choice, it) }
            if (isStartOver && choice.otherPhones.isNotEmpty()) {
                ProItemDivider()
                InfoRow(
                    title = phoneTitle(choice.otherPhones),
                    line = phonesText(R.plurals.clear_cloud_phone_keeps, choice.otherPhones),
                )
            }
        }
    }
    if (!isStartOver && choice.otherPhones.isNotEmpty()) {
        ProNoteBox(
            title = phoneTitle(choice.otherPhones),
            text = phonesText(R.plurals.clear_cloud_phone_loses, choice.otherPhones),
        )
    }
}

private val CloudChoice.hasNothingThere: Boolean get() = problem == CloudCheck.NotPossible(CloudNeed.RECORDS)

@StringRes
private fun CloudChoice.line(isStartOver: Boolean): Int =
    when {
        isChecking -> R.string.clear_cloud_checking_line
        hasNothingThere -> R.string.clear_cloud_no_records
        isOn -> if (isStartOver) R.string.clear_cloud_on_all else R.string.clear_cloud_on
        else -> if (isStartOver) R.string.clear_cloud_off_all else R.string.clear_cloud_off
    }

@Composable
internal fun phoneTitle(phones: List<String>): String = pluralStringResource(R.plurals.clear_cloud_phone, phones.size)

/** On a small screen the switch is at the lower edge, and what it led to would be below it. */
@Composable
private fun ShownPart(
    choice: CloudChoice,
    content: @Composable () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val intoView = remember { BringIntoViewRequester() }
    var wasAsked by remember { mutableStateOf(false) }
    LaunchedEffect(choice) {
        if (choice.isChecking) wasAsked = true
        if (wasAsked) intoView.bringIntoView()
    }
    Column(Modifier.bringIntoViewRequester(intoView)) {
        ProItemDivider()
        Column(
            modifier = Modifier.fillMaxWidth().padding(dimens.space14),
            verticalArrangement = Arrangement.spacedBy(dimens.space10),
        ) { content() }
    }
}

@Composable
private fun ChoiceProblem(
    problem: CloudCheck,
    actions: CloudChoiceActions,
) {
    val tryAgain = { actions.onChange(true) }
    val (reason, button) =
        when (problem) {
            is CloudCheck.NotPossible ->
                when (problem.need) {
                    CloudNeed.ONLINE_MODE ->
                        R.string.save_drive_paused to (R.string.save_drive_open_sync to actions.onOpenSync)
                    CloudNeed.CONNECTION -> R.string.save_drive_offline to null
                    CloudNeed.ACCESS -> R.string.save_drive_access to (R.string.save_drive_allow to tryAgain)
                    CloudNeed.COPY_PIN ->
                        R.string.save_drive_pin to (R.string.save_drive_enter_pin to actions.onEnterCopyPin)
                    CloudNeed.APP_UPDATE ->
                        R.string.clear_cloud_update to (R.string.save_drive_update_app to actions.onUpdateApp)
                    CloudNeed.RECORDS -> R.string.clear_cloud_no_records to null
                }
            CloudCheck.Damaged -> R.string.clear_cloud_damaged to (R.string.save_try_again to tryAgain)
            else -> R.string.clear_cloud_refused to (R.string.save_try_again to tryAgain)
        }
    Reason(stringResource(reason))
    button?.let { (text, onClick) ->
        PlaceButton(stringResource(text), onClick, isMain = false, enabled = true)
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun CloudChoicePartPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CloudChoicePart(CloudChoice(), isStartOver = true, CloudChoiceActions())
            CloudChoicePart(previewCloudChoice, isStartOver = false, CloudChoiceActions())
            CloudChoicePart(CloudChoice(problem = CloudCheck.Failed), isStartOver = true, CloudChoiceActions())
        }
    }
}
