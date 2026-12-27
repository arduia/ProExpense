package com.arduia.expense.feature.sync.entry

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arduia.expense.feature.sync.DrivePinController
import com.arduia.expense.feature.sync.ui.DrivePinHost
import com.arduia.expense.feature.sync.ui.GoogleDriveFlow
import org.koin.compose.koinInject

interface SyncFeatureEntry {
    @Composable
    fun GoogleDrive(
        onBack: () -> Unit,
        modifier: Modifier = Modifier,
        confirm: (then: () -> Unit) -> Unit = { it() },
    )

    /** Lets the Drive PIN page open over a screen outside Google Drive, such as the first launch. */
    @Composable
    fun WithDrivePin(content: @Composable (enterPin: () -> Unit) -> Unit)
}

internal class SyncFeatureEntryImpl : SyncFeatureEntry {
    @Composable
    override fun GoogleDrive(
        onBack: () -> Unit,
        modifier: Modifier,
        confirm: (then: () -> Unit) -> Unit,
    ) {
        GoogleDriveFlow(onBack = onBack, modifier = modifier, confirm = confirm)
    }

    @Composable
    override fun WithDrivePin(content: @Composable (enterPin: () -> Unit) -> Unit) {
        val pin = koinInject<DrivePinController>()
        DrivePinHost(pin) { content(pin::startEntry) }
    }
}

object SyncFeatureUi : SyncFeatureEntry by SyncFeatureEntryImpl()
