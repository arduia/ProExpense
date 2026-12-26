package com.arduia.expense.feature.sync.profile

import com.arduia.expense.data.FoundProfile
import com.arduia.expense.domain.ProfilePicture
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** REQ-ONB-2 R7, R11: what the profile copy holds. */
class ProfileFileTest {
    @Test
    fun nameAvatarAndCurrency_roundTrip() {
        val profile = FoundProfile("မေယာ 🙂", ProfilePicture.Avatar(7), "THB")
        assertEquals(profile, ProfileFile.decode(ProfileFile.encode(profile)))
    }

    @Test
    fun photo_roundTrips() {
        val jpeg = ByteArray(70_000) { it.toByte() }
        val back = ProfileFile.decode(ProfileFile.encode(FoundProfile(picture = ProfilePicture.Photo(jpeg))))
        assertContentEquals(jpeg, assertIs<ProfilePicture.Photo>(back?.picture).jpeg)
    }

    @Test
    fun emptyProfile_isEmpty() = assertEquals(FoundProfile(), ProfileFile.decode(ProfileFile.encode(FoundProfile())))

    @Test
    fun unknownField_isSkipped() {
        val later = byteArrayOf(99, 0, 0, 0, 2, 1, 2) + ProfileFile.encode(FoundProfile("Maya"))
        assertEquals("Maya", ProfileFile.decode(later)?.name)
    }

    @Test
    fun cutOffBytes_areNotAProfile() {
        val whole = ProfileFile.encode(FoundProfile("Maya"))
        assertNull(ProfileFile.decode(whole.copyOf(whole.size - 1)))
        assertNull(ProfileFile.decode(byteArrayOf(1, 0)))
        assertNull(ProfileFile.decode(byteArrayOf(1, 127, -1, -1, -1, 0)))
    }
}
