package com.arduia.expense.feature.sync.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.sync.DuplicateAnswered
import com.arduia.expense.feature.sync.DuplicateController
import com.arduia.expense.feature.sync.DuplicateUiState
import com.arduia.expense.feature.sync.R
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition

/** Lays "Same expense?" over the Google Drive screen, which stays as it was. */
@Composable
internal fun DuplicateHost(
    isOpen: Boolean,
    controller: DuplicateController,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    Box(modifier.fillMaxSize()) {
        // Covered, so a screen reader must not walk into it.
        Box(if (isOpen) Modifier.clearAndSetSemantics { } else Modifier) { content() }
        AnimatedContent(
            targetState = isOpen,
            transitionSpec = {
                motion.stepTransition(if (initialState) 1 else 0, if (targetState) 1 else 0, reduceMotion, rtl)
            },
            label = "sameExpensePage",
        ) { if (it) DuplicatePage(controller, onClose) }
    }
}

@Composable
private fun DuplicatePage(
    controller: DuplicateController,
    onClose: () -> Unit,
) {
    val state by remember(controller) { controller.state }.collectAsState(DuplicateUiState.Loading)
    val context = LocalContext.current
    var toast by remember { mutableStateOf<ProToastData?>(null) }
    LaunchedEffect(controller) {
        controller.answered.collect { answered ->
            toast =
                when (answered) {
                    DuplicateAnswered.Failed ->
                        ProToastData(ProToastKind.Problem, context.getString(R.string.same_failed))
                    is DuplicateAnswered.Removed ->
                        ProToastData(
                            kind = ProToastKind.Removed,
                            text = context.getString(R.string.same_removed),
                            action =
                                ProToastAction(context.getString(R.string.same_undo)) {
                                    toast = null
                                    controller.undo(answered.removed)
                                },
                        )
                }
        }
    }
    BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize()) {
        DuplicateScreen(state, DuplicateActions(onClose, controller::keepBoth, controller::keepOne))
        ProToastHost(toast = toast, onDismiss = { toast = null })
    }
}

@Preview(
    name = "Same expense? — after Keep one",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun DuplicateRemovedPreview() {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize()) {
            DuplicateScreen(DuplicateUiState.Nothing, DuplicateActions())
            ProToastHost(
                toast =
                    remember {
                        ProToastData(ProToastKind.Removed, "Later entry removed", action = ProToastAction("Undo") {})
                    },
                onDismiss = {},
            )
        }
    }
}
