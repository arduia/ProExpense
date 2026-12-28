package com.arduia.expense.feature.sync.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arduia.expense.feature.sync.DrivePin
import com.arduia.expense.feature.sync.DrivePinEntryState
import com.arduia.expense.feature.sync.DrivePinSetupState
import com.arduia.expense.feature.sync.PinEntryPhase
import com.arduia.expense.feature.sync.PinSaving
import com.arduia.expense.feature.sync.PinSetupStep
import com.arduia.expense.feature.sync.R
import com.arduia.expense.ui.design.PinKeypadState
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonRing
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProCaptionedField
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProNoteBox
import com.arduia.expense.ui.design.ProPinEntry
import com.arduia.expense.ui.design.ProPinHelper
import com.arduia.expense.ui.design.ProPinScreen
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

class DrivePinSetupActions(
    val onDigit: (Int) -> Unit = {},
    val onDelete: () -> Unit = {},
    val onHint: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** Adding or changing the Drive PIN, one step at a time (REQ-SYNC-3 R23, R28). */
@Composable
fun DrivePinSetupScreen(
    state: DrivePinSetupState,
    actions: DrivePinSetupActions,
    modifier: Modifier = Modifier,
) {
    if (state.step == PinSetupStep.HINT) {
        HintScreen(state, actions, modifier)
        return
    }
    val isFirst = state.step == PinSetupStep.CHOOSE
    ProPinScreen(
        title = stringResource(R.string.drive_pin_title),
        entry =
            ProPinEntry(
                heading = stringResource(if (isFirst) R.string.drive_pin_choose else R.string.drive_pin_again),
                filled = state.digits.length,
                digits = state.digits,
                state = if (state.isDifferent) PinKeypadState.Error else PinKeypadState.Default,
            ),
        onDigit = actions.onDigit,
        onBackspace = actions.onDelete,
        onBack = actions.onBack,
        modifier = modifier,
        helper =
            when {
                state.isDifferent -> {
                    { ProPinHelper(stringResource(R.string.drive_pin_differs), ProExpenseTheme.colors.danger) }
                }
                isFirst -> {
                    { ProPinHelper(stringResource(R.string.drive_pin_choose_line)) }
                }
                else -> null
            },
    )
}

@Composable
private fun HintScreen(
    state: DrivePinSetupState,
    actions: DrivePinSetupActions,
    modifier: Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val focus = rememberAutoFocusRequester()
    val focusManager = LocalFocusManager.current
    val isSaving = state.saving == PinSaving.SAVING
    val save = {
        if (!state.isHintRefused) focusManager.clearFocus()
        actions.onSave()
    }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
    ) {
        ProFlatHeader(title = stringResource(R.string.drive_pin_title), onBack = actions.onBack)
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding, vertical = dimens.space24),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                val heading = if (state.isHintOnly) R.string.drive_pin_hint_change else R.string.drive_pin_hint_add
                Text(
                    text = stringResource(heading),
                    style = typography.heroGreeting,
                    color = colors.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.drive_pin_hint_line),
                    style = typography.body,
                    color = colors.onSurfaceMuted,
                )
            }
            ProCaptionedField(
                label = stringResource(R.string.drive_pin_hint),
                value = state.hint,
                onValueChange = actions.onHint,
                caption = stringResource(R.string.drive_pin_hint_caption, DrivePin.HINT_LENGTH),
                error = if (state.isHintRefused) stringResource(R.string.drive_pin_hint_refused) else null,
                enabled = !isSaving,
                focus = focus,
                onDone = save,
            )
            state.problemText?.let {
                ProNoteBox(text = stringResource(it), modifier = Modifier.testTag("drive-pin-problem"))
            }
            if (!state.isHintOnly) {
                Text(stringResource(R.string.drive_pin_note), style = typography.body, color = colors.onSurfaceMuted)
            }
            ProButton(
                text = stringResource(state.buttonText),
                onClick = { if (!isSaving) save() },
                size = ProButtonSize.Lg,
                enabled = !state.isHintRefused,
                leading = if (isSaving) ({ ProButtonRing() }) else null,
                maxLines = 2,
                fillMaxWidth = true,
                modifier = Modifier.testTag("drive-pin-save").semantics { if (isSaving) disabled() },
            )
        }
    }
}

private val DrivePinSetupState.problemText: Int?
    get() =
        when (saving) {
            PinSaving.NONE, PinSaving.SAVING -> null
            PinSaving.OFFLINE ->
                if (isHintOnly) R.string.drive_pin_offline_change else R.string.drive_pin_offline_save
            PinSaving.FAILED -> R.string.drive_pin_failed
        }

private val DrivePinSetupState.buttonText: Int
    get() =
        when (saving) {
            PinSaving.NONE -> if (isHintOnly) R.string.drive_pin_hint_save else R.string.drive_pin_turn_on
            PinSaving.SAVING -> if (isHintOnly) R.string.drive_pin_hint_saving else R.string.drive_pin_turning_on
            PinSaving.OFFLINE, PinSaving.FAILED -> R.string.drive_pin_try_again
        }

class DrivePinEntryActions(
    val onDigit: (Int) -> Unit = {},
    val onDelete: () -> Unit = {},
    val onShowHint: () -> Unit = {},
    val onForgot: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** The one question on a new phone before the records come (REQ-SYNC-3 R25–R27). */
@Composable
fun DrivePinEntryScreen(
    state: DrivePinEntryState,
    actions: DrivePinEntryActions,
    modifier: Modifier = Modifier,
) {
    ProPinScreen(
        title = stringResource(R.string.drive_title),
        entry =
            ProPinEntry(
                heading = stringResource(R.string.drive_pin_enter),
                filled = state.digits,
                state =
                    when {
                        !state.isKeypadOn -> PinKeypadState.Locked
                        state.phase == PinEntryPhase.WRONG -> PinKeypadState.Error
                        else -> PinKeypadState.Default
                    },
            ),
        onDigit = actions.onDigit,
        onBackspace = actions.onDelete,
        onBack = actions.onBack,
        modifier = modifier,
        helper = { EntryHelper(state.phase) },
        belowDots = { BelowDots(state, actions.onShowHint) },
        footer = {
            ProTextAction(
                text = stringResource(R.string.drive_pin_forgot),
                onClick = actions.onForgot,
                style = ProExpenseTheme.typography.bodySemiBold,
                color = ProExpenseTheme.colors.primaryText,
            )
        },
    )
}

@Composable
private fun EntryHelper(phase: PinEntryPhase) {
    val colors = ProExpenseTheme.colors
    when (phase) {
        PinEntryPhase.TYPING -> ProPinHelper(stringResource(R.string.drive_pin_enter_line))
        PinEntryPhase.WRONG -> ProPinHelper(stringResource(R.string.drive_pin_wrong), colors.danger)
        PinEntryPhase.WAITING -> ProPinHelper(stringResource(R.string.drive_pin_wait), colors.warning)
        PinEntryPhase.OFFLINE -> ProPinHelper(stringResource(R.string.drive_pin_offline), colors.warning)
        PinEntryPhase.FAILED -> ProPinHelper(stringResource(R.string.drive_pin_failed), colors.warning)
        PinEntryPhase.CHECKING, PinEntryPhase.OPEN ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(ProExpenseTheme.dimensions.iconInline),
                    color = colors.primary,
                    strokeWidth = 2.dp,
                )
                ProPinHelper(stringResource(R.string.drive_pin_checking))
            }
    }
}

@Composable
private fun BelowDots(
    state: DrivePinEntryState,
    onShowHint: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    if (state.phase == PinEntryPhase.WAITING) {
        Text(
            text = "%d:%02d".format(state.waitSeconds / MINUTE, state.waitSeconds % MINUTE),
            style = typography.monoFigure.copy(fontSize = 30.sp),
            color = colors.warning,
            modifier = Modifier.padding(top = dimens.space16).testTag("drive-pin-wait"),
        )
        Text(
            text = stringResource(R.string.drive_pin_wait_line),
            style = typography.caption,
            color = colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = dimens.space6),
        )
    }
    val hint = state.hint?.takeIf { it.isNotEmpty() } ?: return
    if (state.isHintShown) {
        HintBox(hint)
    } else {
        ProTextAction(
            text = stringResource(R.string.drive_pin_hint_show),
            onClick = onShowHint,
            style = typography.bodySemiBold,
            color = colors.primaryText,
            modifier = Modifier.padding(top = dimens.space8),
        )
    }
}

@Composable
private fun HintBox(hint: String) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Box(Modifier.fillMaxWidth().padding(top = dimens.space16), contentAlignment = Alignment.Center) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = HINT_MAX_WIDTH)
                    .fillMaxWidth()
                    .background(colors.surface, shape)
                    .border(1.dp, colors.line, shape)
                    .padding(horizontal = dimens.space14, vertical = dimens.space12)
                    .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.drive_pin_hint_yours),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
            Text(hint, style = typography.body, color = colors.onSurface, textAlign = TextAlign.Center)
        }
    }
}

private const val MINUTE = 60
private val HINT_MAX_WIDTH = 340.dp

private class SetupPreviewStates : PreviewParameterProvider<DrivePinSetupState> {
    private val hint = DrivePinSetupState(PinSetupStep.HINT, hint = "Old school locker")

    override val values =
        sequenceOf(
            DrivePinSetupState(digits = "4829"),
            DrivePinSetupState(PinSetupStep.REPEAT),
            DrivePinSetupState(PinSetupStep.REPEAT, isDifferent = true),
            hint,
            hint.copy(hint = "My PIN is 482913", isHintRefused = true),
            hint.copy(saving = PinSaving.SAVING),
            hint.copy(saving = PinSaving.OFFLINE),
            hint.copy(saving = PinSaving.FAILED),
            hint.copy(isHintOnly = true),
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun DrivePinSetupPreview(
    @PreviewParameter(SetupPreviewStates::class) state: DrivePinSetupState,
) {
    ProExpenseTheme { DrivePinSetupScreen(state, DrivePinSetupActions()) }
}

private class EntryPreviewStates : PreviewParameterProvider<DrivePinEntryState> {
    override val values =
        PinEntryPhase.entries.asSequence().map {
            val isLate = it == PinEntryPhase.WRONG || it == PinEntryPhase.WAITING
            DrivePinEntryState(
                digits = if (it == PinEntryPhase.CHECKING) DrivePin.PIN_LENGTH else 0,
                phase = it,
                waitSeconds = 30,
                hint = "Old school locker",
                isHintShown = isLate,
            )
        }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun DrivePinEntryPreview(
    @PreviewParameter(EntryPreviewStates::class) state: DrivePinEntryState,
) {
    ProExpenseTheme(darkTheme = true) { DrivePinEntryScreen(state, DrivePinEntryActions()) }
}
