package com.arduia.expense.feature.importexport.entry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import com.arduia.expense.feature.importexport.BackupPageState
import com.arduia.expense.feature.importexport.BackupSession
import com.arduia.expense.feature.importexport.ClearDataSession
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.DriveCopySession
import com.arduia.expense.feature.importexport.DriveCopyState
import com.arduia.expense.feature.importexport.ui.BackupFlow
import com.arduia.expense.feature.importexport.ui.BackupWindows
import com.arduia.expense.feature.importexport.ui.ClearDataFlow
import com.arduia.expense.feature.importexport.ui.DataFlowHost
import com.arduia.expense.feature.importexport.ui.DriveCopyFlow
import org.koin.compose.koinInject

interface ImportExportFeatureEntry {
    /** Whether Backup is open is known to its session, which outlives the PIN lock, and not to a screen. */
    @Composable
    fun backup(): Pair<BackupSession, State<BackupPageState>>

    @Composable
    fun BackupFlow(
        onOpenSync: () -> Unit,
        modifier: Modifier = Modifier,
    )

    /** The same for Clear data, which also lies above everything else. */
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
    override fun backup(): Pair<BackupSession, State<BackupPageState>> {
        val session = koinInject<BackupSession>()
        return session to session.state.collectAsState()
    }

    @Composable
    override fun BackupFlow(
        onOpenSync: () -> Unit,
        modifier: Modifier,
    ) {
        BackupFlow(session = koinInject(), onOpenSync = onOpenSync, modifier = modifier)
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
        BackupWindows(clearData = koinInject(), driveCopy = koinInject(), own = koinInject())
    }
}

object ImportExportFeatureUi : ImportExportFeatureEntry by ImportExportFeatureEntryImpl()
