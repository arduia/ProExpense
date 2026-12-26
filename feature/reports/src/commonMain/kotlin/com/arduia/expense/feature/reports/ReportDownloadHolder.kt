package com.arduia.expense.feature.reports

import com.arduia.expense.data.Result
import com.arduia.expense.date.CalendarStart
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The shortest password a file may have (R17). */
const val MIN_FILE_PASSWORD = 4

/** What the user has set in the builder; [name] and [password] last only as long as the sheet is open (R22). */
data class DownloadForm(
    val period: ReportPeriod,
    val options: ReportOptions = ReportOptions(),
    /** Null follows the dates and the file's language. */
    val name: String? = null,
    val password: String? = null,
)

enum class DownloadTarget { Save, Send }

data class DownloadUiState(
    val form: DownloadForm,
    /** The last settled content; it stays until the one for changed dates is complete. */
    val content: DownloadContent,
    val dates: ReportDates,
    /** A file is being made for this. */
    val making: DownloadTarget? = null,
    /** The file for this could not be made; it can be tried again. */
    val failed: DownloadTarget? = null,
    /** Ready to be saved or sent; the page hands it over and calls [ReportDownloadHolder.taken]. */
    val made: MadeReport? = null,
) {
    val parts: Set<ReportFilePart> get() = content.parts(form.options)

    /** Save and Send wait for at least one part (C21). */
    val canMake: Boolean get() = parts.isNotEmpty()
}

/** The builder sheet (REQ-REP-2 R15–R22): null while it is closed, shown once its first content is known. */
class ReportDownloadHolder(
    private val scope: CoroutineScope,
    private val inputs: Flow<ReportInputs>,
    private val choices: ReportChoicesStore,
    private val calendarStart: () -> CalendarStart,
    private val maker: ReportMaker,
    private val worker: CoroutineDispatcher = Dispatchers.Default,
) {
    private val form = MutableStateFlow<DownloadForm?>(null)
    private val _state = MutableStateFlow<DownloadUiState?>(null)
    val state: StateFlow<DownloadUiState?> = _state.asStateFlow()

    private var job: Job? = null
    private var making: Job? = null

    fun open(period: ReportPeriod) {
        if (form.value != null) return
        form.value = DownloadForm(period, choices.download)
        job =
            scope.launch {
                val asked = form.filterNotNull().map { it.period to it.options.content() }.distinctUntilChanged()
                combine(inputs, asked, ::Pair).collectLatest { (from, wanted) ->
                    val (dates, options) = wanted
                    val content = withContext(worker) { from.downloadContent(dates, options) }
                    val offered = withContext(worker) { from.dates(calendarStart()) }
                    val now = form.value ?: return@collectLatest
                    _state.update { shown ->
                        shown?.copy(form = now, content = content, dates = offered) ?: DownloadUiState(now, content, offered)
                    }
                }
            }
    }

    /** Also when the app locks: the choices are already kept, the password goes (R22). */
    fun close() {
        job?.cancel()
        job = null
        stopMaking()
        _state.value?.made?.let { maker.discard(it.file) }
        form.value = null
        _state.value = null
    }

    fun change(options: ReportOptions) {
        choices.download = options
        edit { it.copy(options = options) }
    }

    fun show(period: ReportPeriod) = edit { it.copy(period = period) }

    /** An empty name goes back to the suggested one. */
    fun name(name: String?) = edit { it.copy(name = name?.let(ReportFileName::clean)?.ifEmpty { null }) }

    fun password(password: String?) = edit { it.copy(password = password?.ifEmpty { null }) }

    /** Back to the first setup and the dates of the page. */
    fun applyDefaults(period: ReportPeriod) {
        choices.download = ReportOptions()
        edit { DownloadForm(period) }
    }

    /**
     * [language] is the app's, for a file without one of its own.
     * Entries are read again, never a half-settled page.
     */
    fun make(
        target: DownloadTarget,
        language: String,
    ) {
        val asked = form.value ?: return
        val shown = _state.value?.takeIf { it.canMake && it.making == null && it.made == null } ?: return
        val options = asked.options.copy(language = asked.options.language ?: language)
        _state.value = shown.copy(making = target, failed = null)
        making =
            scope.launch {
                val made = maker.make(inputs.first(), asked.copy(options = options))
                _state.update { state ->
                    when (made) {
                        is Result.Success -> state?.copy(making = null, made = MadeReport(made.data, target))
                        is Result.Error -> state?.copy(making = null, failed = target)
                    }
                }
            }
    }

    /** Back to the builder with every choice kept (C32). */
    fun stopMaking() {
        making?.cancel()
        making = null
        _state.update { it?.copy(making = null) }
    }

    fun taken() = _state.update { it?.copy(made = null) }

    fun failureSeen() = _state.update { it?.copy(failed = null) }

    private fun edit(change: (DownloadForm) -> DownloadForm) {
        val next = form.value?.let(change) ?: return
        form.value = next
        _state.update { it?.copy(form = next, failed = null) }
    }

    /** Only these choices change what there is to choose from; the others need no new count. */
    private fun ReportOptions.content(): ReportOptions {
        val first = ReportOptions()
        return first.copy(withoutCurrencies = withoutCurrencies, totalsInHome = totalsInHome)
    }
}
