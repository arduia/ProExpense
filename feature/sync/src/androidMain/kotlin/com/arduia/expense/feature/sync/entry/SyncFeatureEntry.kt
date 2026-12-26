package com.arduia.expense.feature.sync.entry

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arduia.expense.feature.sync.ui.GoogleDriveFlow

interface SyncFeatureEntry {
    @Composable
    fun GoogleDrive(
        onBack: () -> Unit,
        modifier: Modifier = Modifier,
    )
}

internal class SyncFeatureEntryImpl : SyncFeatureEntry {
    @Composable
    override fun GoogleDrive(
        onBack: () -> Unit,
        modifier: Modifier,
    ) {
        GoogleDriveFlow(onBack = onBack, modifier = modifier)
    }
}

object SyncFeatureUi : SyncFeatureEntry by SyncFeatureEntryImpl()
