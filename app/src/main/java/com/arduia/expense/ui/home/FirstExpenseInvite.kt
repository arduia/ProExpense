package com.arduia.expense.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.arduia.expense.R
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.LogCategoryBadge
import com.arduia.expense.ui.design.ProInviteDialog
import com.arduia.expense.ui.shell.ShellGate
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.delay

/** The invitation to a first expense, once after a setup on this phone (REQ-HOME-6). Nothing is stored. */
@Stable
class FirstExpenseInvite(
    isArmed: Boolean = false,
) {
    var isArmed by mutableStateOf(isArmed)
        private set

    /** The profile is set up. Who signed in to Google has a notebook coming, so is not asked (R2). */
    fun onSetUp(google: GoogleProfileState) {
        isArmed = google !is GoogleProfileState.SignedIn
    }

    fun end() {
        isArmed = false
    }

    /** Entries, or a form opened on their own, leave nothing to invite to. [isNotebookEmpty]: null until read. */
    fun onChange(
        isNotebookEmpty: Boolean?,
        isWriting: Boolean,
    ) {
        if (isNotebookEmpty == false || isWriting) end()
    }

    companion object {
        val Saver = Saver<FirstExpenseInvite, Boolean>(save = { it.isArmed }, restore = { FirstExpenseInvite(it) })
    }
}

@Composable
fun rememberFirstExpenseInvite(): FirstExpenseInvite {
    val saver = FirstExpenseInvite.Saver
    return rememberSaveable(saver = saver) { FirstExpenseInvite() }
}

/** What is on screen, as far as the invitation cares. */
data class InvitePlace(
    val gate: ShellGate,
    val tab: HomeNavTab,
    val isTabOnTop: Boolean,
    /** Home shows its first day, so everything it needs has been read. */
    val isFirstDay: Boolean,
    val isOtherDialogOpen: Boolean,
)

/** Only over Home on its first day, never over the lock, another screen or another dialog (R1, R9). */
fun FirstExpenseInvite.isShown(place: InvitePlace): Boolean =
    isArmed &&
        place.isFirstDay &&
        place.gate == ShellGate.Shell &&
        place.tab == HomeNavTab.Home &&
        place.isTabOnTop &&
        !place.isOtherDialogOpen

private const val QUIET_MILLIS = 3_000L
private const val ON_ITS_WAY_MILLIS = 500L

/**
 * Comes up once Home has been left alone for a moment, so it never interrupts who is looking around (R11).
 * A touch, another screen or another window starts the wait again.
 */
@Composable
fun FirstExpenseDialog(
    isShown: Boolean,
    touches: TouchWatch,
    onTry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isInFront = LocalWindowInfo.current.isWindowFocused
    // Saved, so that a rotation keeps the popup instead of bringing it up again.
    var isDue by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isShown, isInFront) {
        if (!isShown) {
            isDue = false
        } else if (!isDue && isInFront) {
            touches.awaitQuiet(QUIET_MILLIS)
            isDue = true
        }
    }
    // A tap already on its way when the popup came up was meant for Home.
    var endsBeside by remember { mutableStateOf(false) }
    LaunchedEffect(isDue) {
        if (isDue) delay(ON_ITS_WAY_MILLIS)
        endsBeside = isDue
    }
    ProInviteDialog(
        visible = isShown && isDue,
        title = stringResource(R.string.first_expense_title),
        body = stringResource(R.string.first_expense_body),
        action = stringResource(R.string.first_expense_action),
        onAction = onTry,
        onDismiss = onDismiss,
        dismissOnTapBeside = endsBeside,
    ) {
        FirstExpensePicture()
    }
}

private val FrontBadge = 70.dp
private val SideBadge = 50.dp
private val Overlap = 5.dp

/** What a first expense often is; Food stands in front. */
@Composable
private fun FirstExpensePicture() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(-Overlap * 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PictureBadge("transport", SideBadge)
        PictureBadge("food", FrontBadge, Modifier.zIndex(1f))
        PictureBadge("shopping", SideBadge)
    }
}

@Composable
private fun PictureBadge(
    categoryId: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val edge = ProExpenseTheme.dimensions.space3
    LogCategoryBadge(
        categoryId = categoryId,
        size = size,
        iconShare = PICTURE_ICON_SHARE,
        // Solid behind the tint, which is see-through in dark, so the circles behind do not shine through.
        modifier = modifier.background(ProExpenseTheme.colors.surface, CircleShape).padding(edge),
    )
}

private const val PICTURE_ICON_SHARE = 0.45f

@Preview(
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun FirstExpenseDialogPreview() {
    ProExpenseTheme {
        ProInviteDialog(
            visible = true,
            title = stringResource(R.string.first_expense_title),
            body = stringResource(R.string.first_expense_body),
            action = stringResource(R.string.first_expense_action),
            onAction = {},
            onDismiss = {},
        ) {
            FirstExpensePicture()
        }
    }
}
