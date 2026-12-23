package com.arduia.expense.data

import com.arduia.expense.domain.ProfilePicture
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    suspend fun setDisplayName(name: String): Result<Unit>

    suspend fun getDisplayName(): Result<String>

    /** Stays on the device: never exported or synced (REQ-MORE-3 R9). */
    fun observePicture(): Flow<ProfilePicture>

    /** Saves both or neither; a null [picture] keeps the stored one (REQ-MORE-3 R4, R5). */
    suspend fun saveProfile(
        name: String,
        picture: ProfilePicture? = null,
    ): Result<Unit>

    suspend fun isOnboardingComplete(): Result<Boolean>

    suspend fun setOnboardingComplete(): Result<Unit>
}
