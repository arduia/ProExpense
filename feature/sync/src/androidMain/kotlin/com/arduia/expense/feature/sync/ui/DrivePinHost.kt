package com.arduia.expense.feature.sync.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.sync.DrivePinController
import com.arduia.expense.feature.sync.DrivePinDone
import com.arduia.expense.feature.sync.DrivePinOpener
import com.arduia.expense.feature.sync.DrivePinPage
import com.arduia.expense.feature.sync.PinSaving
import com.arduia.expense.feature.sync.R
import com.arduia.expense.ui.design.ProActionItem
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition

/** Lays the open Drive PIN page over [content], which stays as it was, and says how it ended. */
@Composable
fun DrivePinHost(
    controller: DrivePinController,
    modifier: Modifier = Modifier,
    opener: DrivePinOpener = DrivePinOpener.CLOUD_SYNC,
    content: @Composable () -> Unit,
) {
    // Read before the opener is compared: the opener is no state, so only the page brings this back here.
    val openPage = controller.page.collectAsState().value
    val page = if (controller.opener == opener) openPage else null
    val context = LocalContext.current
    var toast by remember { mutableStateOf<ProToastData?>(null) }
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    LaunchedEffect(controller) {
        controller.done.collect {
            if (controller.opener == opener) toast = ProToastData(ProToastKind.Done, context.getString(it.message))
        }
    }
    Box(modifier.fillMaxSize()) {
        // Covered, so a screen reader must not walk into it.
        Box(if (page == null) Modifier else Modifier.clearAndSetSemantics { }) { content() }
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                motion.stepTransition(
                    fromIndex = if (initialState == null) 0 else 1,
                    toIndex = if (targetState == null) 0 else 1,
                    reduceMotion = reduceMotion,
                    rtl = rtl,
                )
            },
            label = "drivePinPage",
        ) {
            when (it) {
                null -> Unit
                DrivePinPage.SETUP -> SetupPage(controller)
                DrivePinPage.ENTRY -> EntryPage(controller)
            }
        }
        ProToastHost(toast = toast, onDismiss = { toast = null })
    }
}

private val DrivePinDone.message: Int
    get() =
        when (this) {
            DrivePinDone.ON -> R.string.drive_pin_is_on
            DrivePinDone.CHANGED -> R.string.drive_pin_is_changed
            DrivePinDone.HINT_CHANGED -> R.string.drive_pin_hint_saved
            DrivePinDone.OFF -> R.string.drive_pin_is_off
            DrivePinDone.NEW_COPY -> R.string.drive_pin_new_copy
        }

@Composable
private fun SetupPage(controller: DrivePinController) {
    val state by controller.setup.collectAsState()
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val actions =
        remember(controller) {
            DrivePinSetupActions(
                onDigit = controller::chooseDigit,
                onDelete = controller::deleteSetupDigit,
                onHint = controller::setHint,
                onSave = controller::save,
                onBack = { controller.setupBack() },
            )
        }
    AnimatedContent(
        targetState = state,
        contentKey = { it.step },
        transitionSpec = {
            motion.stepTransition(initialState.step.ordinal, targetState.step.ordinal, reduceMotion, rtl)
        },
        label = "drivePinStep",
    ) { DrivePinSetupScreen(it, actions) }
}

@Composable
private fun EntryPage(controller: DrivePinController) {
    val state by controller.entry.collectAsState()
    val answer by controller.answer.collectAsState()
    var isForgotten by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        DrivePinEntryScreen(
            state = state,
            actions =
                DrivePinEntryActions(
                    onDigit = controller::enterDigit,
                    onDelete = controller::deleteEntryDigit,
                    onShowHint = controller::showHint,
                    onForgot = { isForgotten = true },
                    onBack = controller::leaveEntry,
                ),
        )
        ForgotDrivePinDialog(
            visible = isForgotten,
            answer = answer,
            onConfirm = controller::startNewCopy,
            onDismiss = {
                isForgotten = false
                controller.leaveQuestion()
            },
        )
    }
}

@Composable
fun ForgotDrivePinDialog(
    visible: Boolean,
    answer: PinSaving,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) = DrivePinQuestion(
    visible = visible,
    answer = answer,
    title = R.string.drive_pin_forgot_title,
    body = R.string.drive_pin_forgot_body,
    confirm = R.string.drive_pin_start_new,
    onConfirm = onConfirm,
    onDismiss = onDismiss,
)

@Composable
fun DrivePinOffDialog(
    visible: Boolean,
    answer: PinSaving,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) = DrivePinQuestion(
    visible = visible,
    answer = answer,
    title = R.string.drive_pin_off_title,
    body = R.string.drive_pin_off_body,
    confirm = R.string.drive_pin_turn_off,
    onConfirm = onConfirm,
    onDismiss = onDismiss,
)

@Composable
private fun DrivePinQuestion(
    visible: Boolean,
    answer: PinSaving,
    title: Int,
    body: Int,
    confirm: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ProAlertDialog(
        visible = visible,
        icon = ProIconGlyph.Lock,
        iconTint = ProExpenseTheme.colors.danger,
        iconBackground = ProExpenseTheme.colors.dangerTint,
        title = stringResource(title),
        body = AnnotatedString(stringResource(body)),
        confirmLabel = stringResource(confirm),
        onConfirm = onConfirm,
        dismissLabel = stringResource(R.string.drive_remove_cancel),
        onDismiss = { if (answer != PinSaving.SAVING) onDismiss() },
        confirmVariant = ProButtonVariant.Danger,
        busy = answer == PinSaving.SAVING,
        errorMessage =
            when (answer) {
                PinSaving.OFFLINE -> stringResource(R.string.drive_pin_offline_change)
                PinSaving.FAILED -> stringResource(R.string.drive_pin_failed)
                PinSaving.NONE, PinSaving.SAVING -> null
            },
        dismissOnBack = true,
    )
}

/** What can be done with a PIN that is on. */
@Composable
fun DrivePinSheetContent(
    hint: String?,
    onChangePin: () -> Unit,
    onChangeHint: () -> Unit,
    onTurnOff: () -> Unit,
) {
    ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        Column {
            ProActionItem(
                title = stringResource(R.string.drive_pin_change),
                subtitle = stringResource(R.string.drive_pin_change_line),
                glyph = ProIconGlyph.Lock,
                onClick = onChangePin,
                modifier = Modifier.testTag("drive-pin-change"),
            )
            ProItemDivider()
            ProActionItem(
                title = stringResource(R.string.drive_pin_hint_edit),
                subtitle = hint ?: stringResource(R.string.drive_pin_hint_none),
                glyph = ProIconGlyph.Edit,
                onClick = onChangeHint,
                modifier = Modifier.testTag("drive-pin-hint"),
            )
            ProItemDivider()
            ProActionItem(
                title = stringResource(R.string.drive_pin_turn_off),
                subtitle = stringResource(R.string.drive_pin_turn_off_line),
                glyph = ProIconGlyph.Close,
                onClick = onTurnOff,
                modifier = Modifier.testTag("drive-pin-off"),
            )
        }
    }
}

@Preview(name = "Drive PIN — sheet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun DrivePinSheetPreview() {
    ProExpenseTheme { DrivePinSheetContent("Old school locker", {}, {}, {}) }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ForgotDrivePinPreview() {
    ProExpenseTheme { Box(Modifier.fillMaxSize()) { ForgotDrivePinDialog(true, PinSaving.NONE, {}, {}) } }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun DrivePinOffPreview() {
    ProExpenseTheme { Box(Modifier.fillMaxSize()) { DrivePinOffDialog(true, PinSaving.OFFLINE, {}, {}) } }
}
