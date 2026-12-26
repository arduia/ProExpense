package com.arduia.expense.storage.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.Result
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.storage.PlatformKeyValueStore
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** REQ-MORE-3 R4, R5, R8, R9: how the name and picture are kept. */
class ProfilePictureStorageTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val database by lazy {
        ProExpenseDatabase.Schema.create(driver).value
        ProExpenseDatabase(driver)
    }
    private val prefs = mutableMapOf<String, String>()

    private fun repo(db: ProExpenseDatabase = database) =
        AppMetaProfileRepository(
            store = AppMetaLocalStore(db.appMetaQueries, Dispatchers.Unconfined),
            keyValueStore =
                object : PlatformKeyValueStore {
                    override fun getString(key: String) = prefs[key]

                    override fun putString(
                        key: String,
                        value: String,
                    ) {
                        prefs[key] = value
                    }

                    override fun getBoolean(
                        key: String,
                        default: Boolean,
                    ) = default

                    override fun putBoolean(
                        key: String,
                        value: Boolean,
                    ) = Unit
                },
            pictures = db.profilePictureQueries,
            dispatcher = Dispatchers.Unconfined,
        )

    @Test
    fun noPicture_untilOneIsSaved() =
        runTest {
            assertEquals(ProfilePicture.None, repo().observePicture().first())
        }

    // C8: still there when the app starts again.
    @Test
    fun c8_savedNameAndPhoto_areReadByANewRepository() =
        runTest {
            repo().saveProfile("Maya", ProfilePicture.Photo(byteArrayOf(1, 2, 3)))

            assertEquals(Result.Success("Maya"), repo().getDisplayName())
            assertContentEquals(byteArrayOf(1, 2, 3), assertIs<ProfilePicture.Photo>(repo().observePicture().first()).jpeg)
        }

    // C11, R9: the old photo is not kept beside the new choice.
    @Test
    fun c11_replacingOrRemovingAPhoto_deletesIt() =
        runTest {
            repo().saveProfile("Maya", ProfilePicture.Photo(byteArrayOf(1)))
            repo().saveProfile("Maya", ProfilePicture.Avatar(5))

            val row = database.profilePictureQueries.selectPicture().executeAsOne()
            assertEquals(null, row.jpeg)
            assertEquals(ProfilePicture.Avatar(5), repo().observePicture().first())

            repo().saveProfile("Maya", ProfilePicture.None)
            assertEquals(null, database.profilePictureQueries.selectPicture().executeAsOneOrNull())
        }

    @Test
    fun savingOnlyTheName_keepsThePicture() =
        runTest {
            repo().saveProfile("Maya", ProfilePicture.Avatar(5))
            repo().saveProfile("Lin")

            assertEquals(ProfilePicture.Avatar(5), repo().observePicture().first())
            assertEquals(Result.Success("Lin"), repo().getDisplayName())
        }

    // R5: a failure at the second write leaves both the name and the picture as they were.
    @Test
    fun failedSave_changesNeitherNameNorPicture() =
        runTest {
            repo().saveProfile("Maya", ProfilePicture.Avatar(5))
            driver.execute(
                null,
                "CREATE TRIGGER refuse BEFORE INSERT ON profile_picture BEGIN SELECT RAISE(ABORT, 'disk full'); END",
                0,
            )

            assertTrue(repo().saveProfile("Lin", ProfilePicture.Avatar(6)) is Result.Error)

            assertEquals(Result.Success("Maya"), repo().getDisplayName())
            assertEquals(
                "Maya",
                database.appMetaQueries
                    .selectMeta()
                    .executeAsOne()
                    .display_name,
            )
            assertEquals(ProfilePicture.Avatar(5), repo().observePicture().first())
        }

    @Test
    fun savingTheProfile_keepsTheOtherSettingsInTheRow() =
        runTest {
            val store = AppMetaLocalStore(database.appMetaQueries, Dispatchers.Unconfined)
            store.update { it.copy(pinHash = "hash", monthlyBudgetCents = 500) }

            repo().saveProfile("Maya", ProfilePicture.Avatar(1))

            assertEquals("hash", store.read().pinHash)
            assertEquals(500, store.read().monthlyBudgetCents)
        }

    // TD-MORE-3 migration: an install at version 2 keeps its data and gains the picture.
    @Test
    fun upgradingFromVersion2_keepsTheName_andAddsThePicture() =
        runTest {
            repo().saveProfile("Maya")
            driver.execute(null, "DROP TABLE profile_picture", 0)

            ProExpenseDatabase.Schema.migrate(driver, 2, 3).value

            assertEquals("Maya", AppMetaLocalStore(database.appMetaQueries, Dispatchers.Unconfined).read().displayName)
            repo().saveProfile("Maya", ProfilePicture.Avatar(2))
            assertEquals(ProfilePicture.Avatar(2), repo().observePicture().first())
        }

    // REQ-ONB-2 R6: what Google or Drive offers only fills what is empty.
    @Test
    fun fillEmpty_writesNameAndPicture_whenBothAreEmpty() =
        runTest {
            val repo = repo()
            assertEquals(Result.Success(true), repo.fillEmpty("Maya", ProfilePicture.Avatar(3)))
            assertEquals(Result.Success("Maya"), repo.getDisplayName())
            assertEquals(ProfilePicture.Avatar(3), repo.observePicture().first())
        }

    @Test
    fun fillEmpty_neverReplacesWhatIsThere() =
        runTest {
            val repo = repo()
            repo.saveProfile("Sam", ProfilePicture.Avatar(1))
            assertEquals(Result.Success(false), repo.fillEmpty("Maya", ProfilePicture.Avatar(3)))
            assertEquals(Result.Success("Sam"), repo.getDisplayName())
            assertEquals(ProfilePicture.Avatar(1), repo.observePicture().first())
        }

    @Test
    fun fillEmpty_fillsOnlyTheMissingHalf() =
        runTest {
            val repo = repo()
            repo.saveProfile("Sam", null)
            assertEquals(Result.Success(true), repo.fillEmpty("Maya", ProfilePicture.Avatar(3)))
            assertEquals(Result.Success("Sam"), repo.getDisplayName())
            assertEquals(ProfilePicture.Avatar(3), repo.observePicture().first())
        }
}
