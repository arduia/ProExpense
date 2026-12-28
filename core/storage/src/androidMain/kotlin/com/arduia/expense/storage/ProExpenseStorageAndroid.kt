package com.arduia.expense.storage

import android.content.Context

/** Builds the driver, key manager and key-value store from [context]; nothing is opened before the opener starts. */
fun BackgroundStorage(
    context: Context,
    keyManager: DatabaseKeyManager = AndroidDatabaseKeyManager(context.applicationContext),
): BackgroundStorage {
    val appContext = context.applicationContext
    val onboardingPrefs = appContext.getSharedPreferences("onboarding_state", Context.MODE_PRIVATE)
    val driverFactory = DatabaseDriverFactory(appContext)
    return BackgroundStorage(
        keyValueStore = AndroidPlatformKeyValueStore(onboardingPrefs),
        deleteOldCopies = driverFactory::deleteOldCopies,
    ) { onUpdate -> driverFactory.createDriver(keyManager.getOrCreateDatabaseKey(), onUpdate) }
}
