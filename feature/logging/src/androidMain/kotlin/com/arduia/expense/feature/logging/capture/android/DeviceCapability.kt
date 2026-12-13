package com.arduia.expense.feature.logging.capture.android

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.util.Locale

/** Whether this phone can run the model offline in the app's language (R9, TD D17, D20). */
object DeviceCapability {
    private val abis = setOf("arm64-v8a", "armeabi-v7a", "x86_64")
    private const val MIN_RAM_BYTES = 2L * 1024 * 1024 * 1024 - 256L * 1024 * 1024
    const val MODEL_LANGUAGE: String = "en"

    fun isSupported(
        context: Context,
        appLocale: Locale = context.resources.configuration.locales[0],
    ): Boolean {
        val memory = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.getMemoryInfo(memory)
        return isSupported(Build.SUPPORTED_ABIS.toList(), memory.totalMem, appLocale.language)
    }

    fun isSupported(
        supportedAbis: List<String>,
        totalRamBytes: Long,
        language: String,
    ): Boolean = supportedAbis.any { it in abis } && totalRamBytes >= MIN_RAM_BYTES && language == MODEL_LANGUAGE
}
