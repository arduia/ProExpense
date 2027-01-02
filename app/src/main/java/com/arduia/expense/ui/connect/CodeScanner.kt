package com.arduia.expense.ui.connect

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface ScanResult {
    data class Scanned(
        val text: String,
    ) : ScanResult

    /** Closed without a code. */
    data object Closed : ScanResult

    data object Failed : ScanResult
}

/** Reads a QR code with the camera. */
interface CodeScanner {
    fun isAvailable(): Boolean

    suspend fun scan(): ScanResult
}

/** Google's own screen, so the app itself needs no camera permission. The picture never reaches the app. */
class GoogleCodeScanner(
    private val context: Context,
) : CodeScanner {
    override fun isAvailable(): Boolean =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    override suspend fun scan(): ScanResult {
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        return suspendCancellableCoroutine { answer ->
            GmsBarcodeScanning
                .getClient(context, options)
                .startScan()
                .addOnSuccessListener { answer.resume(ScanResult.Scanned(it.rawValue.orEmpty())) }
                .addOnCanceledListener { answer.resume(ScanResult.Closed) }
                .addOnFailureListener { answer.resume(ScanResult.Failed) }
        }
    }
}
