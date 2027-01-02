package com.arduia.expense.ui.cleardata

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Preferences files that Start over empties. */
internal val PERSONAL_PLACES =
    listOf(
        "quick_access_prefs",
        "expense_draft",
        "friends_prefs",
        "reports",
        "notification_prefs",
        "reminder_prefs",
        "proexpense_google_profile",
        "proexpense_drive_key",
        "proexpense_sync_secure_store",
        "proexpense_account_key",
    )

/**
 * REQ-MORE-5 R12: Start over leaves nothing personal. A new place that keeps something fails here until it is cleared in
 * `PersonalDataModule`, or is explained below. What is cleared is proven in [ClearDataInTheWholeAppTest].
 */
class PersonalDataTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private val sources: Map<String, String> =
        listOf("app/src/main", "shared/src", "core", "feature")
            .flatMap { File(root, it).walkTopDown().filter { file -> file.isOwnSource() }.toList() }
            .associate { it.name to it.readText() }

    private fun File.isOwnSource() = extension == "kt" && "Test/" !in path && "/build/" !in path

    private val otherPlaces =
        mapOf(
            // Emptied key by key by KeyValuePersonalData, because the mark of Start over itself is there too.
            "onboarding_state" to setOf("ProExpenseStorageAndroid.kt"),
            "AppMetaLocaleRepository.PREFS_NAME" to
                setOf("AppMetaLocalePeek.android.kt", "LaunchThemeStore.android.kt"),
            // Only the key of the empty database; without it the app could not open it again.
            "proexpense_secure_store" to setOf("AndroidDatabaseKeyManager.kt"),
            // The names given to PreferencesData, which is what empties them.
            "name" to setOf("PreferencesData.kt"),
        )

    @Test
    fun everyPreferencesFile_isEmptied() {
        val call = Regex("""getSharedPreferences\(\s*([^,]+?)\s*,""")
        val found =
            sources.flatMap { (file, text) ->
                call.findAll(text).map { match ->
                    val name = match.groupValues[1]
                    val constant = Regex("""const val ${Regex.escape(name)} = "([^"]+)"""").find(text)
                    (constant?.groupValues?.get(1) ?: name.trim('"')) to file
                }
            }
        val unknown = found.filter { (name, file) -> name !in PERSONAL_PLACES && file !in otherPlaces[name].orEmpty() }
        assertEquals("Clear it in PersonalDataModule", emptyList<Pair<String, String>>(), unknown)
        assertTrue(found.size > PERSONAL_PLACES.size)
        val cleared = sources.getValue("PersonalDataModule.kt")
        assertEquals(emptyList<String>(), PERSONAL_PLACES.filter { "\"$it\"" !in cleared })
    }

    @Test
    fun everyFolderWithFiles_isEmptied() {
        val call = Regex("""\b(cacheDir|filesDir|getDatabasePath|externalCacheDir|getExternalFilesDir|openFileOutput)\b""")
        val found = sources.filterValues(call::containsMatchIn).keys
        // The first three are emptied as "files"; the database is emptied by the storage, with its older copies.
        assertEquals(setOf("ExportFileWriter.kt", "ReportFolder.kt", "ContactFiles.kt", "DatabaseDriverFactory.android.kt"), found)
    }

    // The storage's own keys: one that is added and not listed would survive.
    @Test
    fun everyKeyOfTheStoragesOwnStore_isRemoved() {
        val listed =
            sources.getValue("KeyValuePersonalData.kt") + sources.getValue("KeyValueSyncStatusRepository.kt").substringAfter("val KEYS")
        val written = Regex("""(?:putString|putBoolean)\(\s*([A-Z_]+)\s*,""")
        // The choices for reports are in a preferences file of their own.
        val users = sources.filterValues { "PlatformKeyValueStore" in it } - "PrefsReportChoicesStore.kt"
        val unknown =
            users.flatMap { (file, text) ->
                written
                    .findAll(text)
                    .map { it.groupValues[1] }
                    .filter { it !in listed }
                    .map { "$file $it" }
            }
        assertEquals(emptyList<String>(), unknown.distinct())
    }
}
