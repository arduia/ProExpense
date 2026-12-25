package com.arduia.expense.ui.more

import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.ProfilePicture
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Keeps what is saved; [gate] holds a save open and [failure] refuses it, so the in-between states exist. */
internal class FakeProfileRepository(
    var name: String = "Maya",
    picture: ProfilePicture = ProfilePicture.None,
) : ProfileRepository {
    val picture = MutableStateFlow(picture)
    var failure = false
    var gate: CompletableDeferred<Unit>? = null
    var saves = 0

    override suspend fun setDisplayName(name: String): Result<Unit> {
        this.name = name
        return Result.Success(Unit)
    }

    override suspend fun getDisplayName(): Result<String> = Result.Success(name)

    override fun observePicture(): Flow<ProfilePicture> = picture

    override suspend fun saveProfile(
        name: String,
        picture: ProfilePicture?,
    ): Result<Unit> {
        saves++
        gate?.await()
        if (failure) return Result.Error("disk full")
        this.name = name
        if (picture != null) this.picture.value = picture
        return Result.Success(Unit)
    }

    override suspend fun fillEmpty(
        name: String,
        picture: ProfilePicture,
    ): Result<Boolean> {
        val fillsName = this.name.isBlank() && name.isNotBlank()
        val fillsPicture = this.picture.value == ProfilePicture.None && picture != ProfilePicture.None
        if (fillsName) this.name = name
        if (fillsPicture) this.picture.value = picture
        return Result.Success(fillsName || fillsPicture)
    }

    override suspend fun isOnboardingComplete(): Result<Boolean> = Result.Success(true)

    override suspend fun setOnboardingComplete(): Result<Unit> = Result.Success(Unit)
}
