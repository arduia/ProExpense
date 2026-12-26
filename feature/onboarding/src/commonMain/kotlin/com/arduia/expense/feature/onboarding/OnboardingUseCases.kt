package com.arduia.expense.feature.onboarding

import com.arduia.expense.data.CurrencySettingsRepository
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.ProfilePicture

data class OnboardingStatus(
    val isComplete: Boolean,
    val displayName: String,
)

class GetOnboardingStatusUseCase(
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(): OnboardingStatus {
        val isComplete = (profileRepository.isOnboardingComplete() as? Result.Success)?.data ?: false
        val displayName = (profileRepository.getDisplayName() as? Result.Success)?.data.orEmpty()
        return OnboardingStatus(isComplete, displayName)
    }
}

class CompleteOnboardingUseCase(
    private val profileRepository: ProfileRepository,
    private val currencySettingsRepository: CurrencySettingsRepository,
) {
    suspend operator fun invoke(
        displayName: String,
        picture: ProfilePicture?,
        currencyCode: String,
    ): Result<Unit> {
        // Mark onboarding complete first — this is the critical flag. Name, picture and currency are
        // best-effort: a failure there must NOT leave onboarding_completed = 0 in the DB.
        val completeResult = profileRepository.setOnboardingComplete()
        if (completeResult is Result.Error) return completeResult
        if (displayName.isNotBlank() || picture != null) {
            profileRepository.saveProfile(displayName, picture)
        }
        if (currencyCode.isNotBlank()) {
            currencySettingsRepository.setHomeCurrency(CurrencyCode(currencyCode))
        }
        return Result.Success(Unit)
    }
}
