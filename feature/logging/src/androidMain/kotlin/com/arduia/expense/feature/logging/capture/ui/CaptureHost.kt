package com.arduia.expense.feature.logging.capture.ui

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.arduia.expense.feature.logging.LoggedExpenseHandoff
import com.arduia.expense.feature.logging.R
import com.arduia.expense.feature.logging.SaveExpenseInput
import com.arduia.expense.feature.logging.SaveExpenseOutcome
import com.arduia.expense.feature.logging.capture.CaptureSession
import com.arduia.expense.feature.logging.capture.CaptureStep
import com.arduia.expense.feature.logging.capture.SplitPrefill
import com.arduia.expense.feature.logging.capture.android.AiModelManager
import com.arduia.expense.feature.logging.capture.android.TesseractReceiptReader
import com.arduia.expense.feature.logging.capture.android.VoskSpeechCapture
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Which capture Home started (R6, R8). */
enum class CaptureMode { Voice, Scan }

/** Where a capture leaves the user. */
class CaptureCallbacks(
    val onClose: () -> Unit = {},
    val onSaved: (LoggedExpenseHandoff) -> Unit = {},
    val onEdit: (ExpenseEntryState) -> Unit = {},
    val onSplit: (SplitPrefill) -> Unit = {},
    val onModelMissing: () -> Unit = {},
)

/** Everything the capture needs from the app shell. */
class CaptureDeps(
    val manager: AiModelManager,
    val homeCurrencyCode: String,
    val defaultCategoryId: String,
    val categoryLabel: (String) -> String,
    val save: suspend (SaveExpenseInput) -> SaveExpenseOutcome,
)

/**
 * Runs a Voice or Scan receipt capture as a bottom sheet over Home (US-LOG-9, US-LOG-10). [mode] null
 * hides it. Heard text and the photo stay in memory / the app cache and are dropped when the sheet closes.
 */
@Composable
fun CaptureHost(
    mode: CaptureMode?,
    deps: CaptureDeps,
    callbacks: CaptureCallbacks,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember(mode) { mutableStateOf<CaptureStep?>(null) }
    var attempt by remember(mode) { mutableIntStateOf(0) }
    // Survives process death while the camera app is open, so the restored host takes the pending photo.
    var cameraOpen by rememberSaveable(mode) { mutableStateOf(false) }
    val photo = remember { File(File(context.cacheDir, "capture"), "receipt.jpg") }
    val today = {
        Clock.System
            .now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
    }

    fun close() {
        photo.delete()
        step = null
        callbacks.onClose()
    }

    val micPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            step = if (granted) CaptureStep.Listening else CaptureStep.MicOff
        }
    val camera =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
            cameraOpen = false
            if (!taken) {
                close()
            } else {
                step = CaptureStep.Reading
                scope.launch { step = readReceipt(deps, photo, today()) }
            }
        }

    fun startScan() {
        photo.parentFile?.mkdirs()
        photo.delete()
        cameraOpen = true
        camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photo))
    }

    LaunchedEffect(mode, attempt) {
        when (mode) {
            null -> Unit
            CaptureMode.Voice ->
                when {
                    deps.manager.speechModelDir() == null -> callbacks.onModelMissing()
                    hasMic(context) -> step = CaptureStep.Listening
                    else -> micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }
            CaptureMode.Scan ->
                when {
                    cameraOpen -> Unit
                    deps.manager.textDataDir() == null -> callbacks.onModelMissing()
                    else -> startScan()
                }
        }
    }

    if (step == CaptureStep.Listening) {
        Listen(deps.manager, onHeard = { heard -> step = CaptureSession.onHeard(heard, today()) })
    }

    val current = step
    val sheetState = current?.let { sheetStateOf(it, deps, today()) }
    ProBottomSheetHost(
        visible = mode != null && sheetState != null,
        title = sheetState?.let { captureSheetTitle(it) },
        onClose = ::close,
    ) {
        if (sheetState != null) {
            CaptureSheetContent(
                state = sheetState,
                actions =
                    CaptureSheetActions(
                        onClose = ::close,
                        onStop = { step = CaptureStep.NotCaught },
                        onSave = {
                            val draft = current as? CaptureStep.Draft ?: return@CaptureSheetActions
                            step = draft.copy(saving = true, failed = false)
                            scope.launch {
                                val input = saveInput(draft, deps)
                                val outcome = deps.save(input)
                                if (outcome is SaveExpenseOutcome.Saved) {
                                    if (draft.keepPhoto == true) keepPhoto(context, photo)
                                    photo.delete()
                                    step = null
                                    callbacks.onSaved(input.toHandoff())
                                } else {
                                    step = draft.copy(saving = false, failed = true)
                                }
                            }
                        },
                        onEdit = {
                            val draft = current as? CaptureStep.Draft ?: return@CaptureSheetActions
                            val input = saveInput(draft, deps)
                            photo.delete()
                            step = null
                            callbacks.onEdit(entryOf(input))
                        },
                        onSplit = {
                            val prefill = (current as? CaptureStep.Draft)?.let(CaptureSession::splitPrefill)
                            if (prefill != null) {
                                step = null
                                callbacks.onSplit(prefill)
                            }
                        },
                        onTryAgain = {
                            step = null
                            attempt++
                        },
                        onTypeIt = {
                            val date = (current as? CaptureStep.Unreadable)?.date ?: today()
                            photo.delete()
                            step = null
                            callbacks.onEdit(
                                ExpenseEntryState(
                                    currencyCode = deps.homeCurrencyCode,
                                    homeCurrencyCode = deps.homeCurrencyCode,
                                    selectedCategoryId = deps.defaultCategoryId,
                                    recordedAtEpochMillis = recordedAt(date),
                                ),
                            )
                        },
                        onOpenSettings = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null),
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                            close()
                        },
                        onKeepPhotoChange = { on ->
                            (current as? CaptureStep.Draft)?.let { step = it.copy(keepPhoto = on) }
                        },
                        onScanAgain = {
                            step = null
                            startScan()
                        },
                    ),
            )
        }
    }
}

@Composable
private fun Listen(
    manager: AiModelManager,
    onHeard: (String) -> Unit,
) {
    var speech by remember { mutableStateOf<VoskSpeechCapture?>(null) }
    LaunchedEffect(Unit) {
        val dir = manager.speechModelDir()
        speech =
            if (dir == null) {
                null
            } else {
                runCatching { withContext(Dispatchers.IO) { VoskSpeechCapture(dir) } }.getOrNull()
            }
        val engine = speech
        if (engine == null) onHeard("") else engine.start(onPartial = {}, onHeard = onHeard, onError = { onHeard("") })
    }
    DisposableEffect(Unit) { onDispose { speech?.release() } }
}

private suspend fun readReceipt(
    deps: CaptureDeps,
    photo: File,
    today: LocalDate,
): CaptureStep {
    val dataDir = deps.manager.textDataDir()
    val text =
        if (dataDir == null) {
            ""
        } else {
            withContext(Dispatchers.Default) {
                runCatching { TesseractReceiptReader(dataDir).read(photo) }.getOrDefault("")
            }
        }
    val step =
        CaptureSession.onReceiptText(
            text,
            today,
            keepPhotoSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
        )
    if (step !is CaptureStep.Draft) photo.delete()
    return step
}

private fun hasMic(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

@Composable
private fun sheetStateOf(
    step: CaptureStep,
    deps: CaptureDeps,
    today: LocalDate,
): CaptureSheetState =
    when (step) {
        CaptureStep.Listening -> CaptureSheetState.Listening
        CaptureStep.Reading -> CaptureSheetState.Reading
        CaptureStep.NotCaught -> CaptureSheetState.NotCaught
        CaptureStep.MicOff -> CaptureSheetState.MicOff
        is CaptureStep.Unreadable -> CaptureSheetState.Unreadable(dateLabel(step.date, today))
        is CaptureStep.Draft ->
            CaptureSheetState.Draft(
                draft = step.draft,
                categoryLabel = deps.categoryLabel(step.draft.categoryId ?: deps.defaultCategoryId),
                dateLabel = dateLabel(step.date, today),
                currencyCode = deps.homeCurrencyCode,
                fromReceipt = step.fromReceipt,
                merchant = step.merchant,
                keepPhoto = step.keepPhoto,
                saving = step.saving,
                failed = step.failed,
            )
    }

@Composable
private fun dateLabel(
    date: LocalDate,
    today: LocalDate,
): String =
    when (today.toEpochDays() - date.toEpochDays()) {
        0 -> stringResource(R.string.capture_today)
        1 -> stringResource(R.string.capture_yesterday)
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(recordedAt(date))
    }

private fun saveInput(
    draft: CaptureStep.Draft,
    deps: CaptureDeps,
): SaveExpenseInput =
    SaveExpenseInput(
        rawAmount = CaptureSession.rawAmount(draft.draft.amountCents),
        currencyCode = deps.homeCurrencyCode,
        categoryId = draft.draft.categoryId ?: deps.defaultCategoryId,
        note = draft.draft.note,
        recordedAtEpochMillis = recordedAt(draft.date),
    )

private fun SaveExpenseInput.toHandoff(): LoggedExpenseHandoff =
    LoggedExpenseHandoff(
        categoryId = categoryId,
        note = note,
        rawAmount = rawAmount,
        timeLabel = "",
        currencyCode = currencyCode,
        type = type,
    )

private fun entryOf(input: SaveExpenseInput): ExpenseEntryState =
    ExpenseEntryState(
        rawAmount = input.rawAmount,
        selectedCategoryId = input.categoryId,
        note = input.note,
        recordedAtEpochMillis = input.recordedAtEpochMillis,
        currencyCode = input.currencyCode,
        homeCurrencyCode = input.currencyCode,
    )

/** [date] at the current time of day, so a capture sorts like a normal log. */
private fun recordedAt(date: LocalDate): Long {
    val zone = TimeZone.currentSystemDefault()
    val now =
        Clock.System
            .now()
            .toLocalDateTime(zone)
            .time
    return date.atTime(now).toInstant(zone).toEpochMilliseconds()
}

/** Keep photo on Save (Android 10+): copies the receipt to Pictures/Pro Expense (R8, D21). */
private fun keepPhoto(
    context: Context,
    photo: File,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !photo.exists()) return
    val name = "receipt-${Calendar.getInstance().timeInMillis}.jpg"
    val values =
        ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Pro Expense")
        }
    runCatching {
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
        resolver.openOutputStream(uri)?.use { out -> photo.inputStream().use { it.copyTo(out) } }
    }
}

/** Static host: [CaptureHost] needs the model and the camera, so the preview shows the sheet it opens. */
@Preview(
    name = "Capture host — voice draft sheet",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CaptureHostPreview() {
    ProExpenseTheme {
        ProBottomSheetHost(visible = true, title = stringResource(R.string.capture_check_title), onClose = {}) {
            CaptureSheetContent(
                state =
                    CaptureSheetState.Draft(
                        previewVoiceDraft,
                        "Food",
                        stringResource(R.string.capture_today),
                        "USD",
                    ),
                actions = CaptureSheetActions(),
            )
        }
    }
}
