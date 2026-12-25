package com.arduia.expense.data

import com.arduia.expense.domain.ProfilePicture
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    suspend fun setDisplayName(name: String): Result<Unit>

    suspend fun getDisplayName(): Result<String>

    /** Never in an export or in record sync (REQ-MORE-3 R9); only in the opt-in encrypted profile copy (REQ-ONB-2). */
    fun observePicture(): Flow<ProfilePicture>

    /** Saves both or neither; a null [picture] keeps the stored one (REQ-MORE-3 R4, R5). */
    suspend fun saveProfile(
        name: String,
        picture: ProfilePicture? = null,
    ): Result<Unit>

    /** Writes only what is still empty; true when something was written (REQ-ONB-2 R6). */
    suspend fun fillEmpty(
        name: String,
        picture: ProfilePicture,
    ): Result<Boolean>

    suspend fun isOnboardingComplete(): Result<Boolean>

    suspend fun setOnboardingComplete(): Result<Unit>
}
