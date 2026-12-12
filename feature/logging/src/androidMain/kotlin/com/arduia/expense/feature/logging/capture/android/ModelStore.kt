package com.arduia.expense.feature.logging.capture.android

import android.content.Context
import com.arduia.expense.feature.logging.capture.InstalledModel
import java.io.File

/** Installed model files (excluded from backup) and their version (TD D22). */
class ModelStore(
    context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val rootDir: File = File(context.noBackupFilesDir, "ai-model")

    fun installed(): InstalledModel? {
        val version = prefs.getString(KEY_VERSION, null) ?: return null
        return InstalledModel(version, prefs.getLong(KEY_SIZE, 0)).takeIf { dirOf(version).isDirectory }
    }

    fun dirOf(version: String): File = File(rootDir, version)

    /** Records [version] as installed and deletes every other version folder (R27: the old one goes last). */
    fun markInstalled(
        version: String,
        sizeBytes: Long,
    ) {
        prefs
            .edit()
            .putString(KEY_VERSION, version)
            .putLong(KEY_SIZE, sizeBytes)
            .apply()
        rootDir.listFiles()?.filter { it.name != version }?.forEach { it.deleteRecursively() }
    }

    fun remove() {
        prefs
            .edit()
            .remove(KEY_VERSION)
            .remove(KEY_SIZE)
            .apply()
        rootDir.deleteRecursively()
    }

    var wifiOnly: Boolean
        get() = prefs.getBoolean(KEY_WIFI_ONLY, true)
        set(value) = prefs.edit().putBoolean(KEY_WIFI_ONLY, value).apply()

    private companion object {
        const val PREFS = "ai_model"
        const val KEY_VERSION = "installed_version"
        const val KEY_SIZE = "installed_size"
        const val KEY_WIFI_ONLY = "wifi_only"
    }
}
