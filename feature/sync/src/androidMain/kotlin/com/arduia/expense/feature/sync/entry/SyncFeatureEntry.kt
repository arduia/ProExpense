package com.arduia.expense.feature.sync.entry

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arduia.expense.feature.sync.DrivePinController
import com.arduia.expense.feature.sync.DrivePinOpener
import com.arduia.expense.feature.sync.ui.DrivePinHost
import com.arduia.expense.feature.sync.ui.GoogleDriveFlow
import org.koin.compose.koinInject

interface SyncFeatureEntry {
    @Composable
    fun GoogleDrive(
        onBack: () -> Unit,
        modifier: Modifier = Modifier,
        confirm: (then: () -> Unit) -> Unit = { it() },
        /** Its page belongs to the backup: a file is saved first. */
        onDeleteCopy: (isUnfinished: Boolean) -> Unit = {},
    )

    /** Lets the Drive PIN page open over a screen outside Cloud sync: the first launch, Home and More. */
    @Composable
    fun WithDrivePin(content: @Composable (enterPin: () -> Unit) -> Unit)
}

internal class SyncFeatureEntryImpl : SyncFeatureEntry {
    @Composable
    override fun GoogleDrive(
        onBack: () -> Unit,
        modifier: Modifier,
        confirm: (then: () -> Unit) -> Unit,
        onDeleteCopy: (isUnfinished: Boolean) -> Unit,
    ) {
        GoogleDriveFlow(onBack = onBack, modifier = modifier, confirm = confirm, onDeleteCopy = onDeleteCopy)
    }

    @Composable
    override fun WithDrivePin(content: @Composable (enterPin: () -> Unit) -> Unit) {
        val pin = koinInject<DrivePinController>()
        DrivePinHost(pin, opener = DrivePinOpener.APP) { content { pin.startEntry(DrivePinOpener.APP) } }
    }
}

object SyncFeatureUi : SyncFeatureEntry by SyncFeatureEntryImpl()
