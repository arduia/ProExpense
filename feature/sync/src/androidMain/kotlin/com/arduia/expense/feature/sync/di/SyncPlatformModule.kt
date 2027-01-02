package com.arduia.expense.feature.sync.di

import android.os.Build
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.SyncStatusRepository
import com.arduia.expense.feature.sync.AccountConversion
import com.arduia.expense.feature.sync.AppMetaLegacyConnection
import com.arduia.expense.feature.sync.AutoSyncControl
import com.arduia.expense.feature.sync.DriveConnection
import com.arduia.expense.feature.sync.GoogleSetup
import com.arduia.expense.feature.sync.JvmSegmentCipher
import com.arduia.expense.feature.sync.KeystoreLocalKeyStore
import com.arduia.expense.feature.sync.KtorDriveRemoteDataSource
import com.arduia.expense.feature.sync.LocalKeyStore
import com.arduia.expense.feature.sync.PhoneName
import com.arduia.expense.feature.sync.PinTryStore
import com.arduia.expense.feature.sync.R
import com.arduia.expense.feature.sync.RecordSettings
import com.arduia.expense.feature.sync.SegmentCipher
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
import com.arduia.expense.feature.sync.profile.ProfileCipher
import com.arduia.expense.feature.sync.profile.ProfileCopy
import com.arduia.expense.feature.sync.profile.onlineState
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.binds
import org.koin.dsl.module

/** Android-only bindings (Credential Manager, Ktor/OkHttp) for [syncModule] and the Google profile. */
val syncPlatformModule =
    module {
        // At start, so it already knows the activity that is on screen when Google is first asked.
        single(createdAtStart = true) { ForegroundActivity(androidApplication()) }
        single<GoogleAccess> {
            PlayGoogleAccess(androidContext(), get(), androidContext().getString(R.string.sync_google_oauth_client_id))
        }
        single<AutoSyncControl> { WorkManagerAutoSync(androidContext()) }
        single { HttpClient(OkHttp) }
        single<SegmentCipher> { JvmSegmentCipher() }
        single<ProfileCipher> { AesProfileCipher() }
        single { PhoneName { Build.MODEL.orEmpty() } }
        single { KeystoreLocalKeyStore(androidContext()) } binds arrayOf(LocalKeyStore::class, PinTryStore::class)
        single<DriveFolder> {
            val client: HttpClient = get()
            DriveFolder { token -> KtorDriveRemoteDataSource(token = { token }, client = client) }
        }
        single {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val accounts = KeystoreGoogleAccountStore(androidContext())
            val status: SyncStatusRepository = get()
            val auto: AutoSyncControl = get()
            DriveConnection(
                scope = scope,
                access = get(),
                accounts = accounts,
                online = onlineState(androidContext(), get(), scope),
                conversion =
                    AccountConversion(
                        accounts,
                        AppMetaLegacyConnection(androidContext(), get()),
                        RecordSettings(
                            onKept = status::keepEarlierDefaults,
                            onDropped = {
                                status.reset()
                                auto.apply(autoEnabled = false, wifiOnly = false)
                            },
                        ),
                    ),
                isSetUp = LocalProfile(get(), get())::isSetUp,
            )
        }
        single {
            GoogleProfileController(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                connection = get(),
                google =
                    GoogleServices(
                        drive = get(),
                        photos = KtorGooglePhotoSource(processor = get()),
                        cipher = get(),
                    ),
                local = LocalProfile(get(), get()),
                accountGate = get(),
            )
        } bind ProfileCopy::class
        single<GoogleProfile> {
            GoogleSetup(CoroutineScope(SupervisorJob() + Dispatchers.Default), profile = get(), drive = get())
        }
    }
