package com.arduia.expense.feature.sync.profile

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** REQ-ONB-2 R5 (name) and R21 (photo address). */
class GoogleProfileRulesTest {
    private fun name(
        given: String?,
        display: String?,
    ) = profileNameFrom(GoogleIdentity("a@example.com", "1", given, display))

    @Test
    fun firstName_thenFullName_thenNothing() {
        assertEquals("Maya", name(" Maya ", "Maya Chen"))
        assertEquals("Maya Chen", name(" ", "Maya Chen"))
        assertEquals("", name(null, null))
    }

    @Test
    fun nameAboveTheLimit_isLeftOut_notCut() {
        assertEquals("m".repeat(30), name("m".repeat(30), null))
        assertEquals("", name("m".repeat(31), null))
    }

    @Test
    fun photo_comesFromGooglesPictureHostOnly_inTheLargerSize() {
        assertEquals("https://lh3.googleusercontent.com/a/x=s512-c", googlePhotoAddress("https://lh3.googleusercontent.com/a/x=s96-c"))
        assertEquals("https://lh3.googleusercontent.com/a/x", googlePhotoAddress("https://lh3.googleusercontent.com/a/x"))
        assertNull(googlePhotoAddress("http://lh3.googleusercontent.com/a/x"))
        assertNull(googlePhotoAddress("https://googleusercontent.com.example.org/x"))
        assertNull(googlePhotoAddress("https://evilgoogleusercontent.com/x"))
        assertNull(googlePhotoAddress("https://user@lh3.googleusercontent.com/x"))
        assertNull(googlePhotoAddress("https://example.org#.googleusercontent.com/x"))
    }
}
