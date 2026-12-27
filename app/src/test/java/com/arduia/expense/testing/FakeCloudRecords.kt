package com.arduia.expense.testing

import com.arduia.expense.data.CloudRecords

class FakeCloudRecords(
    var on: Boolean = false,
    var signedIn: Boolean = on,
) : CloudRecords {
    override suspend fun isOn() = on

    override suspend fun hasAccount() = signedIn

    override suspend fun turnOff() {
        on = false
    }

    override suspend fun removeAccount() {
        on = false
        signedIn = false
    }
}
