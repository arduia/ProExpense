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

    @Test
    fun anythingElse_isNoAccount() {
        assertNull(KeystoreGoogleAccountStore.decode(""))
        assertNull(KeystoreGoogleAccountStore.decode("1001\n10\nmaya@example.com"))
    }
}
