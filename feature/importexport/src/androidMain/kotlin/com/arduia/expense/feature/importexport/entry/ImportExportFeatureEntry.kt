package com.arduia.expense.feature.importexport.entry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import com.arduia.expense.feature.importexport.ClearDataSession
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.DriveCopySession
import com.arduia.expense.feature.importexport.DriveCopyState
import com.arduia.expense.feature.importexport.ui.BackupWindows
import com.arduia.expense.feature.importexport.ui.ClearDataFlow
import com.arduia.expense.feature.importexport.ui.DataFlowHost
import com.arduia.expense.feature.importexport.ui.DriveCopyFlow
import com.arduia.expense.feature.importexport.ui.ExportSettingsFlow
import com.arduia.expense.feature.importexport.ui.ImportDataFlow
import org.koin.compose.koinInject

interface ImportExportFeatureEntry {
    @Composable
    fun ExportFlow(
        onBack: () -> Unit,
        onExport: () -> Unit = {},
        modifier: Modifier = Modifier,
    )

    @Composable
    fun ImportFlow(
        onBack: () -> Unit,
        onOpenSync: () -> Unit = {},
        modifier: Modifier = Modifier,
    )

    /** Whether Clear data is open, and above everything else, is known to its session and not to a screen. */
    @Composable
    fun clearData(): Pair<ClearDataSession, State<ClearDataState>>

    @Composable
    fun ClearDataFlow(
        host: DataFlowHost,
        modifier: Modifier = Modifier,
    )

    @Composable
    fun driveCopy(): Pair<DriveCopySession, State<DriveCopyState>>

    @Composable
    fun DriveCopyFlow(
        host: DataFlowHost,
        modifier: Modifier = Modifier,
    )

    /** To be composed above the PIN lock. */
    @Composable
    fun BackupWindows()
}

internal class ImportExportFeatureEntryImpl : ImportExportFeatureEntry {
    @Composable
    override fun ExportFlow(
        onBack: () -> Unit,
        onExport: () -> Unit,
        modifier: Modifier,
    ) {
        ExportSettingsFlow(onBack = onBack, onExport = onExport, modifier = modifier)
    }

    @Composable
    override fun ImportFlow(
        onBack: () -> Unit,
        onOpenSync: () -> Unit,
        modifier: Modifier,
    ) {
        ImportDataFlow(onBack = onBack, onOpenSync = onOpenSync, modifier = modifier)
    }

    @Composable
    override fun clearData(): Pair<ClearDataSession, State<ClearDataState>> {
        val session = koinInject<ClearDataSession>()
        return session to session.state.collectAsState()
    }

    @Composable
    override fun ClearDataFlow(
        host: DataFlowHost,
        modifier: Modifier,
    ) {
        ClearDataFlow(session = koinInject(), host = host, modifier = modifier)
    }

    @Composable
    override fun driveCopy(): Pair<DriveCopySession, State<DriveCopyState>> {
        val session = koinInject<DriveCopySession>()
        return session to session.state.collectAsState()
    }

    @Composable
    override fun DriveCopyFlow(
        host: DataFlowHost,
        modifier: Modifier,
    ) {
        DriveCopyFlow(session = koinInject(), host = host, modifier = modifier)
    }

    @Composable
    override fun BackupWindows() {
        BackupWindows(clearData = koinInject(), driveCopy = koinInject())
    }
}

object ImportExportFeatureUi : ImportExportFeatureEntry by ImportExportFeatureEntryImpl()
