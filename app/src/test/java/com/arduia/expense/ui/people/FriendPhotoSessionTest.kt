package com.arduia.expense.ui.people

import androidx.compose.ui.graphics.ImageBitmap
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.domain.FRIEND_AVATAR_COUNT
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.feature.loan.FriendFormSnapshot
import com.arduia.expense.feature.loan.entry.FriendFormSession
import com.arduia.expense.feature.loan.photo.PickedPhoto
import com.arduia.expense.shared.CropSquare
import com.arduia.expense.ui.design.PictureCropUi
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** REQ-PRD-3 R23, R25: the photo of a friend form, with every state between a choice and its result. */
@OptIn(ExperimentalCoroutinesApi::class)
class FriendPhotoSessionTest {
    private val image =
        mockk<ImageBitmap> {
            every { width } returns 300
            every { height } returns 400
        }
    private val jpeg = byteArrayOf(1, 2, 3)
    private val aiko = Friend("f2", "Aiko", hasPhoto = true)

    private data class Seen(
        val form: FriendFormSnapshot,
        val pictureOpen: Boolean,
        val crop: PictureCropUi?,
    )

    private fun photo(cut: suspend (CropSquare) -> PhotoResult = { PhotoResult.Ready(jpeg) }) = PickedPhoto(image, cut)

    private val FriendFormSession.form get() = controller!!.state.value

    private fun check(block: suspend TestScope.(FriendFormSession, List<Seen>) -> Unit) =
        runTest(UnconfinedTestDispatcher()) {
            val session = FriendFormSession(mockk<FriendRepository>(), this)
            val form = session.edit("edit:aiko", aiko, 0, true)
            session.openPicture()
            val seen = mutableListOf<Seen>()
            val recording = launch { combine(form.state, session.pictureOpen, session.crop, ::Seen).toList(seen) }
            block(session, seen)
            recording.cancel()
        }

    // C26, C27: the photo opens the crop page; it is the picture only after Use.
    @Test
    fun aPickedPhoto_opensTheCropPage_andIsNotThePictureYet() =
        check { session, seen ->
            val read = CompletableDeferred<PickedPhoto?>()
            session.photoPicked { read.await() }
            assertTrue(session.form.processing)
            assertNull(session.crop.value)

            read.complete(photo())

            assertFalse(session.form.processing)
            assertEquals(
                CropSquare(0f, 1f / 6, 1f).side,
                session.crop.value!!
                    .square.side,
            )
            assertTrue(seen.all { it.form.newPhoto == null && !it.form.photoRemoved })
        }

    // Never the old picture or the sheet after Use: the part is in the form before the page closes.
    @Test
    fun use_putsThePartIntoTheForm_beforeTheCropPageCloses() =
        check { session, seen ->
            val cutting = CompletableDeferred<PhotoResult>()
            var asked: CropSquare? = null
            session.photoPicked {
                photo {
                    asked = it
                    cutting.await()
                }
            }
            val part = CropSquare(0.1f, 0.2f, 0.5f)
            session.cropChanged(part)
            session.useCrop()
            assertTrue(session.crop.value!!.busy)
            session.useCrop()
            session.closeCrop()
            session.cropChanged(CropSquare(0f, 0f, 1f))
            assertEquals(part, session.crop.value!!.square)

            cutting.complete(PhotoResult.Ready(jpeg))

            assertEquals(part, asked)
            assertArrayEquals(jpeg, session.form.newPhoto)
            assertFalse(session.pictureOpen.value)
            val afterCrop = seen.dropWhile { it.crop == null }.dropWhile { it.crop != null }
            assertTrue(afterCrop.isNotEmpty())
            assertTrue(afterCrop.all { it.form.newPhoto != null && !it.pictureOpen })
        }

    // C27
    @Test
    fun backFromTheCropPage_isTheSheet_withThePictureUnchanged() =
        check { session, _ ->
            session.photoPicked { photo() }
            session.closePicture()
            session.closeCrop()
            assertNull(session.crop.value)
            assertTrue(session.pictureOpen.value)
            assertNull(session.form.newPhoto)
            session.useCrop()
            assertNull(session.form.newPhoto)
        }

    // C29: unreadable, and a part that cannot be cut.
    @Test
    fun aPhotoThatCannotBeUsed_bringsTheSheetBackWithTheReason() =
        check { session, seen ->
            session.closePicture()
            session.photoPicked { null }
            assertTrue(session.form.photoRefused && session.pictureOpen.value)
            assertTrue(seen.all { it.crop == null })

            session.photoPicked { photo { PhotoResult.Refused } }
            assertFalse(session.form.photoRefused)
            session.useCrop()
            assertTrue(session.form.photoRefused && session.pictureOpen.value)
            assertNull(session.crop.value)
            assertNull(session.form.newPhoto)

            session.closePicture()
            session.openPicture()
            assertFalse(session.form.photoRefused)
        }

    // State matrix "opening | avatar chosen": the late photo never replaces the newer choice.
    @Test
    fun aLatePhoto_neverReplacesANewerChoice() {
        listOf<FriendFormSession.() -> Unit>({ pickAvatar(4) }, { removePicture() }).forEach { choose ->
            check { session, seen ->
                val read = CompletableDeferred<PickedPhoto?>()
                session.photoPicked { read.await() }
                session.choose()
                read.complete(photo())
                assertFalse(session.form.processing)
                assertTrue(seen.all { it.crop == null })
                assertTrue(session.form.photoRemoved && session.form.canSave)
            }
        }
    }

    // A newer photo replaces one still opening.
    @Test
    fun theLastPhotoPickedWins() =
        check { session, seen ->
            val first = CompletableDeferred<PickedPhoto?>()
            session.photoPicked { first.await() }
            session.photoPicked { photo() }
            first.complete(null)
            assertTrue(session.crop.value != null && !session.form.photoRefused)
            assertTrue(seen.none { it.form.photoRefused })
        }

    // Closing the form while a photo opens: nothing opens over the page under it.
    @Test
    fun leavingTheForm_dropsAPhotoOnItsWay() =
        check { session, _ ->
            val read = CompletableDeferred<PickedPhoto?>()
            session.photoPicked { read.await() }
            session.leave()
            read.complete(null)
            assertFalse(session.pictureOpen.value)
            assertNull(session.crop.value)
        }

    // R25: the same form for the same opening; a new opening starts afresh.
    @Test
    fun theFormIsKeptForItsOpening_andAnotherStartsAfresh() =
        check { session, _ ->
            val form = session.controller!!
            form.setNote("Likes tea")
            session.photoPicked { photo() }
            assertSame(form, session.edit("edit:aiko", aiko, 0, true))
            assertSame(form, session.held("edit:aiko"))
            assertNull(session.held("new:1"))

            val new = session.newFriend("new:1", "Mir")
            assertNotSame(form, new)
            assertEquals("Mir", new.state.value.name)
            assertNull(session.friend)
            assertNull(session.crop.value)
            session.clear()
            assertNull(session.controller)
            session.photoPicked { error("no form to put it in") }
        }

    // REQ-PRD-3 R27, C33: one avatar for the whole time the form is open, also when friends arrive later.
    @Test
    fun aNewFriendKeepsTheAvatarTheFormOpenedWith() =
        runTest(UnconfinedTestDispatcher()) {
            val all = (0 until FRIEND_AVATAR_COUNT).map { Friend("f$it", "F$it", avatarIndex = it) }
            val session = FriendFormSession(mockk<FriendRepository>(), this)
            session.friendsChanged(all - all[9])
            session.newFriend("new:1")
            assertEquals(9, session.form.avatarIndex)
            session.friendsChanged(all - all[4])
            session.newFriend("new:1")
            assertEquals(9, session.form.avatarIndex)
            session.newFriend("new:2")
            assertEquals(4, session.form.avatarIndex)
        }
}
