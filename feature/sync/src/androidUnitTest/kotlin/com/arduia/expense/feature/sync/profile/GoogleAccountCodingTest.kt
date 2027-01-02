package com.arduia.expense.feature.sync.profile

import com.arduia.expense.data.ProfileChoices
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** REQ-ONB-2 R14: the account is still known after a restart. */
class GoogleAccountCodingTest {
    @Test
    fun account_roundTrips() {
        val account =
            StoredGoogleAccount(
                email = "maya@example.com",
                id = "1001",
                copyOn = true,
                checked = false,
                pending = true,
                choices = ProfileChoices(name = false, picture = true),
            )
        assertEquals(account, KeystoreGoogleAccountStore.decode(KeystoreGoogleAccountStore.encode(account)))
    }

    // REQ-SYNC-2 R14: five flags are an account from before records had one of their own.
    @Test
    fun accountOfAnEarlierVersion_isReadAsNotConverted_andStaysSoUntilDecided() {
        val old = KeystoreGoogleAccountStore.decode("1001\n11001\nmaya@example.com")
        val expected =
            StoredGoogleAccount(
                email = "maya@example.com",
                id = "1001",
                copyOn = true,
                checked = true,
                choices = ProfileChoices(picture = true),
                converted = false,
            )
        assertEquals(expected, old)
        assertEquals(old, KeystoreGoogleAccountStore.decode(KeystoreGoogleAccountStore.encode(expected)))
    }

    @Test
    fun recordsOn_isStored() {
        val account = StoredGoogleAccount("maya@example.com", "1001", copyOn = false, recordsOn = true)
        assertEquals(account, KeystoreGoogleAccountStore.decode(KeystoreGoogleAccountStore.encode(account)))
    }

    // US-ACC-2: a question that was open when the app was closed is still known.
    @Test
    fun everyStepOfTheSignIn_isStored() =
        SignInStep.entries.forEach { step ->
            val account = StoredGoogleAccount("maya@example.com", "1001", copyOn = true, recordsOn = true, step = step)
            assertEquals(account, KeystoreGoogleAccountStore.decode(KeystoreGoogleAccountStore.encode(account)))
        }

    @Test
    fun anythingElse_isNoAccount() {
        assertNull(KeystoreGoogleAccountStore.decode(""))
        assertNull(KeystoreGoogleAccountStore.decode("1001\n10\nmaya@example.com"))
    }
}
