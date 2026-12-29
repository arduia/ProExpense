package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.storage.PlatformKeyValueStore
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProfilePictureQueries
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AppMetaProfileRepository(
    private val store: AppMetaLocalStore,
    private val keyValueStore: PlatformKeyValueStore,
    private val pictures: ProfilePictureQueries,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ProfileRepository {
    override suspend fun setDisplayName(name: String): Result<Unit> =
        catchingResult {
            // Write to the key-value store synchronously first — survives SQLCipher key-management
            // failures, same as setOnboardingComplete() below.
            keyValueStore.putString(KEY_DISPLAY_NAME, name)
            store.update { it.copy(displayName = name) }
            Unit
        }

    override suspend fun getDisplayName(): Result<String> {
        keyValueStore.getString(KEY_DISPLAY_NAME)?.let { return Result.Success(it) }
        // Fallback: check the encrypted DB (handles existing installs that wrote the name there).
        return catchingResult {
            val name = store.read().displayName
            if (name.isNotBlank()) {
                keyValueStore.putString(KEY_DISPLAY_NAME, name)
            }
            name
        }
    }

    override fun observePicture(): Flow<ProfilePicture> =
        pictures
            .selectPicture()
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { row ->
                val jpeg = row?.jpeg
                val avatar = row?.avatar_index
                when {
                    jpeg != null -> ProfilePicture.Photo(jpeg)
                    avatar != null -> ProfilePicture.Avatar(avatar.toInt())
                    else -> ProfilePicture.None
                }
            }

    override suspend fun saveProfile(
        name: String,
        picture: ProfilePicture?,
    ): Result<Unit> =
        catchingResult {
            store.updateWith(alongside = { picture?.let(::storePicture) }) { it.copy(displayName = name) }
            nameCommitted(name)
        }

    /** Only after the commit: a failed save must leave the name everywhere as it was (REQ-MORE-3 R5). */
    internal fun nameCommitted(name: String) = keyValueStore.putString(KEY_DISPLAY_NAME, name)

    override suspend fun fillEmpty(
        name: String,
        picture: ProfilePicture,
    ): Result<Boolean> =
        catchingResult {
            var nameWritten = false
            var pictureWritten = false
            val nameKept = !keyValueStore.getString(KEY_DISPLAY_NAME).isNullOrBlank()
            store.updateWith(
                alongside = {
                    val pictureKept = pictures.selectPicture().executeAsOneOrNull() != null
                    pictureWritten = picture != ProfilePicture.None && !pictureKept
                    if (pictureWritten) storePicture(picture)
                },
            ) {
                nameWritten = name.isNotBlank() && !nameKept && it.displayName.isBlank()
                if (nameWritten) it.copy(displayName = name) else it
            }
            if (nameWritten) keyValueStore.putString(KEY_DISPLAY_NAME, name)
            nameWritten || pictureWritten
        }

    internal fun storePicture(picture: ProfilePicture) {
        when (picture) {
            ProfilePicture.None -> pictures.deletePicture()
            is ProfilePicture.Avatar -> pictures.upsertPicture(avatar_index = picture.index.toLong(), jpeg = null)
            is ProfilePicture.Photo -> pictures.upsertPicture(avatar_index = null, jpeg = picture.jpeg)
        }
    }

    override suspend fun isOnboardingComplete(): Result<Boolean> {
        // The key-value store is the fast, reliable path — immune to SQLCipher key failures.
        if (keyValueStore.getBoolean(KEY_ONBOARDING_COMPLETE, false)) return Result.Success(true)
        // Fallback: check the encrypted DB (handles existing installs that wrote the flag there).
        return catchingResult {
            val completed = store.read().onboardingCompleted
            if (completed) {
                // Migrate to the key-value store so future reads don't depend on the DB.
                keyValueStore.putBoolean(KEY_ONBOARDING_COMPLETE, true)
            }
            completed
        }
    }

    override suspend fun setOnboardingComplete(): Result<Unit> =
        catchingResult {
            // Write to the key-value store synchronously first — survives SQLCipher key-management failures.
            keyValueStore.putBoolean(KEY_ONBOARDING_COMPLETE, true)
            store.update { it.copy(onboardingCompleted = true) }
            Unit
        }

    companion object {
        const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
        const val KEY_DISPLAY_NAME = "display_name"
    }
}
