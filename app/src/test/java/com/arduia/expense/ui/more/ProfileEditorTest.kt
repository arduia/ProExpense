package com.arduia.expense.ui.more

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.ImageBitmap
import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.feature.loan.photo.PickedPhoto
import com.arduia.expense.shared.CropFrame
import com.arduia.expense.shared.CropSquare
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** REQ-MORE-3 R3–R7: the rules of the profile draft, and every state between an action and its result. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileEditorTest {
    private val image =
        mockk<ImageBitmap> {
            every { width } returns 300
            every { height } returns 400
        }
    private val jpeg = byteArrayOf(1, 2, 3)
    private val repo = FakeProfileRepository()

    private fun photo(cut: suspend (CropSquare) -> PhotoResult = { PhotoResult.Ready(jpeg) }) = PickedPhoto(image, cut)

    private val ProfileEditor.now get() = state.value

    private fun check(block: suspend TestScope.(ProfileEditor, List<ProfileEditorState>) -> Unit) =
        runTest(UnconfinedTestDispatcher()) {
            val editor = ProfileEditor(this, repo, { if (it.isEmpty()) null else image })
            val seen = mutableListOf<ProfileEditorState>()
            val observing = launch { editor.observePicture() }
            editor.open("Maya")
            val recording = launch { editor.state.toList(seen) }
            block(editor, seen)
            recording.cancel()
            observing.cancel()
        }

    // C3 (R4): nothing to save until something differs; spaces at the ends do not count.
    @Test
    fun c3_saveIsOff_untilSomethingChanges() =
        check { editor, _ ->
            assertFalse(editor.now.canSave)
            editor.setName(" Maya ")
            assertFalse(editor.now.canSave)
            editor.setName("Lin")
            assertTrue(editor.now.canSave)
            editor.setName("Maya")
            assertFalse(editor.now.canSave)
        }

    // C2 (R4, R5): saved trimmed; the page closes only then, and nothing in between shows the old profile.
    @Test
    fun c2_saveTrims_closesOnlyOnSuccess_andNeverShowsTheOldProfileAgain() =
        check { editor, seen ->
            var shown = "Maya"
            repo.gate = CompletableDeferred()
            editor.setName("  Lin ")
            editor.pickAvatar(4)
            editor.save { shown = it }

            assertTrue(editor.now.isOpen && editor.now.saving)
            assertEquals("Maya", shown)

            repo.gate?.complete(Unit)

            assertEquals("Lin", shown)
            assertEquals("Lin", repo.name)
            assertEquals(ProfilePicture.Avatar(4), repo.picture.value)
            assertTrue(editor.now.justSaved)
            val closed = seen.dropWhile { it.isOpen }
            assertTrue(closed.isNotEmpty())
            assertTrue(closed.all { it.savedPicture.avatarIndex == 4 && it.savedName == "Lin" })
        }

    // R5: a second tap while saving does nothing, and the draft cannot move under the save.
    @Test
    fun whileSaving_nothingElseIsAccepted() =
        check { editor, _ ->
            repo.gate = CompletableDeferred()
            editor.setName("Lin")
            editor.save {}
            editor.save {}
            editor.setName("Other")
            editor.pickAvatar(2)
            editor.close()

            assertEquals(1, repo.saves)
            assertEquals("Lin", editor.now.name)
            assertNull(editor.now.draftPicture)
            assertTrue(editor.now.isOpen)
            repo.gate?.complete(Unit)
        }

    // C6 (R5): a failed save keeps the page and the draft, and says so until the next edit.
    @Test
    fun c6_failedSave_keepsTheDraft_andAnEditClearsTheError() =
        check { editor, _ ->
            repo.failure = true
            editor.setName("Lin")
            editor.pickAvatar(4)
            editor.save { error("must not report a name that was not saved") }

            assertTrue(editor.now.isOpen && editor.now.saveFailed && editor.now.canSave)
            assertEquals("Lin", editor.now.name)
            assertEquals(4, editor.now.picture.avatarIndex)
            assertEquals("Maya", repo.name)

            editor.setName("Lina")
            assertFalse(editor.now.saveFailed)
        }

    // C4 (R3): an empty name is allowed.
    @Test
    fun c4_anEmptyNameCanBeSaved() =
        check { editor, _ ->
            editor.setName("   ")
            assertTrue(editor.now.canSave)
            editor.save {}
            assertEquals("", repo.name)
        }

    // C5 (R3): the 31st character is refused, not cut from somewhere else.
    @Test
    fun c5_charactersPastTheLimitAreRefused() =
        check { editor, _ ->
            val full = "a".repeat(PROFILE_NAME_MAX)
            editor.setName(full)
            editor.setName("b$full")
            assertEquals(full, editor.now.name)
        }

    // R3: a longer name saved before the limit existed does not trap the user.
    @Test
    fun aLongerSavedName_canBeShortened_andKeptWithANewPicture() =
        check { editor, _ ->
            val old = "a".repeat(PROFILE_NAME_MAX + 5)
            editor.open(old)
            editor.pickAvatar(1)
            assertTrue(editor.now.canSave)
            editor.setName(old.dropLast(1))
            assertFalse(editor.now.canSave)
            editor.setName(old.dropLast(5))
            assertTrue(editor.now.canSave)
        }

    // C7 (R6): leaving drops the edits.
    @Test
    fun c7_backDropsTheEdits() =
        check { editor, _ ->
            editor.setName("Lin")
            editor.pickAvatar(4)
            editor.close()
            editor.open("Maya")
            assertEquals("Maya", editor.now.name)
            assertTrue(editor.now.picture.isEmpty)
            assertEquals(0, repo.saves)
        }

    // R7: the old picture stays until the new one is ready; Save waits for it.
    @Test
    fun theOldPictureStays_whileAPhotoIsPrepared() =
        check { editor, seen ->
            editor.pickAvatar(4)
            val read = CompletableDeferred<PickedPhoto?>()
            editor.photoPicked { read.await() }
            assertTrue(editor.now.processing)
            assertFalse(editor.now.canSave)
            read.complete(photo())
            assertEquals(4, editor.now.picture.avatarIndex)
            editor.useCrop()

            assertSame(image, editor.now.picture.photo)
            assertTrue(seen.filter { it.processing || it.crop != null }.all { it.picture.avatarIndex == 4 })
            editor.save {}
            assertArrayEquals(jpeg, (repo.picture.value as ProfilePicture.Photo).jpeg)
        }

    // C15 (R7): the square starts as large as it can, and exactly the chosen part is cut.
    @Test
    fun c15_theChosenPart_becomesThePicture_onlyWhenItIsUsed() =
        check { editor, seen ->
            var cut: CropSquare? = null
            val gate = CompletableDeferred<PhotoResult>()
            editor.openPicker()
            editor.photoPicked {
                photo {
                    cut = it
                    gate.await()
                }
            }
            val whole = CropFrame(image.height / image.width.toFloat()).largest()
            assertEquals(whole, editor.now.crop?.square)
            val part = CropSquare(0.1f, 0.2f, 0.5f)
            editor.cropChanged(part)
            editor.useCrop()
            editor.useCrop()
            editor.cropChanged(whole)
            editor.closeCrop()
            assertEquals(part, editor.now.crop?.square)
            assertTrue(editor.now.crop!!.busy)

            gate.complete(PhotoResult.Ready(jpeg))
            assertEquals(part, cut)
            assertNull(editor.now.crop)
            assertFalse(editor.now.pickerOpen)
            assertTrue(editor.now.chosen.picture)
            assertTrue(seen.none { it.photoRefused })
        }

    // C16 (R7): back from the crop is back to the sheet, with nothing changed.
    @Test
    fun c16_leavingTheCrop_changesNothing() =
        check { editor, _ ->
            editor.pickAvatar(4)
            editor.openPicker()
            editor.photoPicked { photo() }
            editor.closeCrop()
            assertNull(editor.now.crop)
            assertTrue(editor.now.pickerOpen)
            assertEquals(4, editor.now.picture.avatarIndex)
            editor.useCrop()
            assertEquals(4, editor.now.picture.avatarIndex)
        }

    // C17 (R2): with Google the name is locked until the pencil; leaving locks it again.
    @Test
    fun c17_theName_opensOnPurpose_andIsLockedAgainNextTime() =
        check { editor, _ ->
            assertFalse(editor.now.isNameLocked(signedIn = false))
            assertTrue(editor.now.isNameLocked(signedIn = true))
            editor.unlockName()
            assertFalse(editor.now.isNameLocked(signedIn = true))
            editor.setName("")
            assertFalse(editor.now.isNameLocked(signedIn = true))
            editor.close()
            editor.open("Maya")
            assertEquals("Maya", editor.now.name)
            assertTrue(editor.now.isNameLocked(signedIn = true))
        }

    // REQ-ONB-2 R6a: during setup only a name that came from Google is locked; typing is never interrupted.
    @Test
    fun duringSetup_onlyANameFromGoogle_isLocked() =
        check { editor, seen ->
            editor.open("")
            assertFalse(editor.now.isNameLocked(signedIn = true))
            editor.suggest(FoundProfile(name = "Maya"))
            assertTrue(editor.now.isNameLocked(signedIn = true))
            editor.unlockName()
            editor.suggest(FoundProfile(name = "Maya T"))
            assertEquals("Maya", editor.now.name)

            editor.open("")
            val typedFrom = seen.size
            editor.setName("A")
            editor.suggest(FoundProfile(name = "Maya"))
            editor.setName("An")
            assertTrue(seen.drop(typedFrom).none { it.isNameLocked(signedIn = true) })
        }

    // C9 (R7): an unreadable photo changes nothing and says why in the open sheet.
    @Test
    fun c9_aRefusedPhoto_keepsThePicture() =
        check { editor, _ ->
            editor.pickAvatar(4)
            editor.openPicker()
            editor.photoPicked { null }
            assertEquals(4, editor.now.picture.avatarIndex)
            assertTrue(editor.now.pickerOpen && editor.now.photoRefused)

            listOf(PhotoResult.Refused, PhotoResult.Ready(byteArrayOf())).forEach { result ->
                editor.openPicker()
                editor.photoPicked { photo { result } }
                assertFalse(editor.now.photoRefused)
                editor.useCrop()
                assertNull(editor.now.crop)
                assertTrue(editor.now.pickerOpen && editor.now.photoRefused)
                assertEquals(4, editor.now.picture.avatarIndex)
            }
        }

    @Test
    fun aLatePhoto_doesNotReplaceANewerChoice() =
        check { editor, _ ->
            val read = CompletableDeferred<PickedPhoto?>()
            editor.photoPicked { read.await() }
            editor.pickAvatar(7)
            read.complete(photo())
            assertEquals(7, editor.now.picture.avatarIndex)
            assertFalse(editor.now.processing)
        }

    // C11 (R7)
    @Test
    fun c11_removingThePicture_isSaved() =
        check { editor, _ ->
            repo.picture.value = ProfilePicture.Avatar(4)
            assertEquals(4, editor.now.picture.avatarIndex)
            editor.removePicture()
            assertTrue(editor.now.picture.isEmpty && editor.now.canSave)
            editor.save {}
            assertEquals(ProfilePicture.None, repo.picture.value)
        }

    @Test
    fun pickingTheSavedAvatarAgain_isNotAChange() =
        check { editor, _ ->
            repo.picture.value = ProfilePicture.Avatar(4)
            editor.pickAvatar(5)
            editor.pickAvatar(4)
            assertFalse(editor.now.canSave)
        }

    // R8: a picture this version cannot draw reads as none.
    @Test
    fun anUnknownAvatar_readsAsNoPicture() =
        check { editor, _ ->
            repo.picture.value = ProfilePicture.Avatar(99)
            assertTrue(editor.now.picture.isEmpty)
        }

    // R6: rotation or process death keeps the draft; a chosen photo is not kept.
    @Test
    fun theDraftIsRestored() =
        check { editor, _ ->
            editor.setName("Lin")
            editor.pickAvatar(4)
            val saver = ProfileEditor.saver { ProfileEditor(this, repo, { image }, it) }
            val scope = SaverScope { true }
            val restored = saver.restore(with(saver) { scope.save(editor) }!!)!!
            assertTrue(restored.now.isOpen && restored.now.canSave)
            assertEquals("Lin", restored.now.name)
            assertEquals(4, restored.now.picture.avatarIndex)

            editor.photoPicked { photo() }
            editor.useCrop()
            val afterPhoto = saver.restore(with(saver) { scope.save(editor) }!!)!!
            assertNull(afterPhoto.now.draftPicture)
            assertEquals("Lin", afterPhoto.now.name)
        }

    // REQ-ONB-2 R5: during setup Google fills the empty draft, and Drive's own copy may follow.
    @Test
    fun aSuggestion_fillsWhatIsNotChosen_andABetterOneReplacesIt() =
        check { editor, _ ->
            editor.open("")
            editor.suggest(FoundProfile(name = "Maya"))
            editor.suggest(FoundProfile(name = "Maya", picture = ProfilePicture.Photo(jpeg)))
            assertEquals("Maya", editor.now.name)
            assertTrue(editor.draftPicture() is ProfilePicture.Photo)
            assertEquals(ProfileChoices(), editor.now.chosen)

            editor.suggest(FoundProfile(name = "Lin", picture = ProfilePicture.Avatar(7)))
            assertEquals("Lin", editor.now.name)
            assertEquals(ProfilePicture.Avatar(7), editor.draftPicture())
        }

    // REQ-ONB-2 R6: a typed or cleared name and a chosen or removed picture are never replaced.
    @Test
    fun aSuggestion_neverReplacesAChoice() =
        check { editor, seen ->
            editor.open("")
            editor.setName("Ana")
            editor.pickAvatar(4)
            editor.suggest(FoundProfile(name = "Maya", picture = ProfilePicture.Photo(jpeg)))
            assertEquals("Ana", editor.now.name)
            assertEquals(4, editor.now.picture.avatarIndex)

            editor.setName("")
            editor.removePicture()
            editor.suggest(FoundProfile(name = "Maya", picture = ProfilePicture.Photo(jpeg)))
            assertEquals("", editor.now.name)
            assertNull(editor.draftPicture())
            assertTrue(seen.none { it.name == "Maya" && it.chosen.name })
            assertEquals(ProfileChoices(name = true, picture = true), editor.now.chosen)
        }

    // REQ-ONB-2 R6: a photo picked a moment ago counts as chosen while it is still being prepared.
    @Test
    fun aSuggestion_duringPhotoPreparation_doesNotFlashIn() =
        check { editor, seen ->
            editor.open("")
            val read = CompletableDeferred<PickedPhoto?>()
            editor.photoPicked { read.await() }
            editor.suggest(FoundProfile(picture = ProfilePicture.Avatar(7)))
            read.complete(photo())
            editor.suggest(FoundProfile(picture = ProfilePicture.Avatar(7)))
            editor.useCrop()
            assertTrue(seen.none { it.picture.avatarIndex == 7 })
            assertTrue((editor.draftPicture() as ProfilePicture.Photo).jpeg.contentEquals(jpeg))
        }

    @Test
    fun choices_areRestored_butALostPhotoMayBeSuggestedAgain() =
        check { editor, _ ->
            editor.open("")
            editor.setName("Ana")
            editor.photoPicked { photo() }
            editor.useCrop()
            val saver = ProfileEditor.saver { ProfileEditor(this, repo, { image }, it) }
            val scope = SaverScope { true }
            val restored = saver.restore(with(saver) { scope.save(editor) }!!)!!
            assertEquals(ProfileChoices(name = true, picture = false), restored.now.chosen)
        }

    // REQ-ONB-2 R5: signing in from Your profile fills an empty name, never a typed one.
    @Test
    fun aNameArrivingLate_showsOnTheOpenPage_onlyWhenItIsEmpty() =
        check { editor, _ ->
            editor.open("")
            editor.nameFilled("Maya")
            assertEquals("Maya", editor.now.name)
            assertFalse(editor.now.canSave)

            editor.open("")
            editor.setName("Ana")
            editor.nameFilled("Maya")
            assertEquals("Ana", editor.now.name)
        }

    @Test
    fun theInitial_isAWholeCharacter() {
        assertEquals("M", profileInitial(" maya"))
        assertEquals("😀", profileInitial("😀 Maya"))
        assertEquals("", profileInitial("  "))
    }
}
