package com.arduia.expense.feature.sync.di

import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.feature.sync.AutoSyncControl
import com.arduia.expense.feature.sync.DriveAuthManager
import com.arduia.expense.feature.sync.DriveAuthManagerImpl
import com.arduia.expense.feature.sync.DriveRemoteDataSource
import com.arduia.expense.feature.sync.EncryptedSyncTokenStore
import com.arduia.expense.feature.sync.KtorDriveRemoteDataSource
import com.arduia.expense.feature.sync.R
import com.arduia.expense.feature.sync.WorkManagerAutoSync
import com.arduia.expense.feature.sync.profile.AesProfileCipher
import com.arduia.expense.feature.sync.profile.DriveFolder
import com.arduia.expense.feature.sync.profile.ForegroundActivity
import com.arduia.expense.feature.sync.profile.GoogleAccess
import com.arduia.expense.feature.sync.profile.GoogleProfileController
import com.arduia.expense.feature.sync.profile.GoogleServices
import com.arduia.expense.feature.sync.profile.KeystoreGoogleAccountStore
import com.arduia.expense.feature.sync.profile.KtorGooglePhotoSource
import com.arduia.expense.feature.sync.profile.LocalProfile
import com.arduia.expense.feature.sync.profile.PlayGoogleAccess
import com.arduia.expense.feature.sync.profile.onlineState
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Android-only bindings (Credential Manager, Ktor/OkHttp) for [syncModule]'s use cases and the Google profile. */
val syncPlatformModule =
    module {
        // At start, so it already knows the activity that is on screen when Google is first asked.
        single(createdAtStart = true) { ForegroundActivity(androidApplication()) }
        single<GoogleAccess> {
            PlayGoogleAccess(androidContext(), get(), androidContext().getString(R.string.sync_google_oauth_client_id))
        }
        single { EncryptedSyncTokenStore(androidContext()) }
        single<DriveAuthManager> { DriveAuthManagerImpl(access = get(), tokenStore = get()) }
        single<AutoSyncControl> { WorkManagerAutoSync(androidContext()) }
        single { HttpClient(OkHttp) }
        single<DriveRemoteDataSource> {
            val tokenStore: EncryptedSyncTokenStore = get()
            KtorDriveRemoteDataSource(token = tokenStore::readAccessToken, client = get())
        }
        single<GoogleProfile> {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val client: HttpClient = get()
            GoogleProfileController(
                scope = scope,
                google =
                    GoogleServices(
                        access = get(),
                        drive = DriveFolder { token -> KtorDriveRemoteDataSource(token = { token }, client = client) },
                        photos = KtorGooglePhotoSource(processor = get()),
                        cipher = AesProfileCipher(),
                        accounts = KeystoreGoogleAccountStore(androidContext()),
                    ),
                local = LocalProfile(get(), get()),
                online = onlineState(androidContext(), get(), scope),
            )
        }
    }
