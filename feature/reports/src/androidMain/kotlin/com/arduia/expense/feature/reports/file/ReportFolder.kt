package com.arduia.expense.feature.reports.file

import android.content.Context
import com.arduia.expense.feature.reports.ReportFile
import java.io.File
import java.util.UUID

/** The private place of finished files. Each has a folder of its own, so its name is free and nothing is replaced. */
class ReportFolder(
    private val root: File,
) {
    private var isCleared = false

    fun new(name: String): File {
        val folder = File(root, UUID.randomUUID().toString())
        check(folder.mkdirs()) { "No room for a report" }
        return File(folder, name)
    }

    fun discard(file: ReportFile) = discard(File(file.path))

    fun discard(file: File) {
        val folder = file.parentFile ?: return
        if (folder.parentFile == root) folder.deleteRecursively()
    }

    /** Once per start of the app: another app may still be reading a file that was sent a moment ago. */
    @Synchronized
    fun clearOnce(keep: ReportFile?) {
        if (isCleared) return
        isCleared = true
        val kept = keep?.let { File(it.path).parentFile }
        root
            .listFiles()
            .orEmpty()
            .filter { it != kept }
            .forEach { it.deleteRecursively() }
    }

    /** Nothing is left, not even a report that waits for its place (REQ-MORE-5 R12). */
    @Synchronized
    fun clear() {
        root.deleteRecursively()
    }

    companion object {
        private const val NAME = "reports"
        private var shared: ReportFolder? = null

        /** One per process, because it knows whether old files were cleared since the app started. */
        @Synchronized
        fun of(context: Context): ReportFolder {
            val root = File(context.cacheDir, NAME)
            return shared?.takeIf { it.root == root } ?: ReportFolder(root).also { shared = it }
        }
    }
}
