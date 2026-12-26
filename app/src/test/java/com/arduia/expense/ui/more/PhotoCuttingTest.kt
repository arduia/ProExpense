package com.arduia.expense.ui.more

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.feature.loan.photo.AndroidPhotoProcessor
import com.arduia.expense.shared.CropSquare
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** REQ-MORE-3 C15 (R7): what is inside the square on the screen is what is kept, whichever way the phone was held. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
class PhotoCuttingTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val processor = AndroidPhotoProcessor()

    /** Four coloured quarters as stored: red, green over blue, yellow. */
    private fun photo(
        width: Int,
        height: Int,
        orientation: Int = ExifInterface.ORIENTATION_NORMAL,
    ): ByteArray {
        val pixels =
            IntArray(width * height) {
                val isRight = it % width >= width / 2
                val isBottom = it / width >= height / 2
                when {
                    isBottom -> if (isRight) Color.YELLOW else Color.BLUE
                    else -> if (isRight) Color.GREEN else Color.RED
                }
            }
        val file = folder.newFile()
        val bitmap = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        ExifInterface(file).run {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            saveAttributes()
        }
        return file.readBytes()
    }

    private fun cut(
        bytes: ByteArray,
        square: CropSquare?,
    ): Bitmap {
        val result = runBlocking { processor.squareJpeg(bytes, square) } as PhotoResult.Ready
        return BitmapFactory.decodeByteArray(result.jpeg, 0, result.jpeg.size)
    }

    private fun assertColor(
        expected: Int,
        bitmap: Bitmap,
        x: Float = 0.5f,
        y: Float = 0.5f,
    ) {
        val actual = bitmap.getPixel((bitmap.width * x).toInt(), (bitmap.height * y).toInt())
        val distance =
            abs(Color.red(expected) - Color.red(actual)) +
                abs(Color.green(expected) - Color.green(actual)) +
                abs(Color.blue(expected) - Color.blue(actual))
        assertTrue("expected ${Integer.toHexString(expected)}, was ${Integer.toHexString(actual)}", distance < 40)
    }

    @Test
    fun thePartInTheSquare_isKept() {
        val bytes = photo(1600, 1200)
        assertColor(Color.RED, cut(bytes, CropSquare(0.05f, 0.05f, 0.3f)))
        assertColor(Color.YELLOW, cut(bytes, CropSquare(0.6f, 0.45f, 0.3f)))
        val middle = cut(bytes, CropSquare(0.25f, 0.125f, 0.5f))
        assertColor(Color.RED, middle, 0.2f, 0.2f)
        assertColor(Color.YELLOW, middle, 0.8f, 0.8f)
    }

    @Test
    fun aSidewaysPhoto_isCutTheWayItIsShown() {
        val turned = photo(1600, 1200, ExifInterface.ORIENTATION_ROTATE_90)
        val shown = runBlocking { processor.preview(turned) }!!
        assertTrue(shown.height > shown.width)
        assertColor(Color.BLUE, shown, 0.1f, 0.1f)
        assertColor(Color.BLUE, cut(turned, CropSquare(0.05f, 0.05f, 0.3f)))
        assertColor(Color.GREEN, cut(turned, CropSquare(0.6f, 0.9f, 0.3f)))
        val upsideDown = photo(1600, 1200, ExifInterface.ORIENTATION_ROTATE_180)
        assertColor(Color.YELLOW, cut(upsideDown, CropSquare(0.05f, 0.05f, 0.3f)))
        val mirrored = photo(1600, 1200, ExifInterface.ORIENTATION_TRANSPOSE)
        assertColor(Color.BLUE, cut(mirrored, CropSquare(0.6f, 0.05f, 0.3f)))
    }

    @Test
    fun aSmallPart_keepsTheOriginalQuality_andNothingIsEnlarged() {
        assertEquals(512, cut(photo(4000, 3000), CropSquare(0f, 0f, 0.25f)).width)
        assertEquals(400, cut(photo(1600, 1200), CropSquare(0f, 0f, 0.25f)).width)
        assertEquals(512, cut(photo(1600, 1200), null).width)
    }

    @Test
    fun withoutASquare_theMiddleIsTaken() {
        val middle = cut(photo(1600, 1200), null)
        assertColor(Color.RED, middle, 0.1f, 0.1f)
        assertColor(Color.GREEN, middle, 0.9f, 0.1f)
        assertColor(Color.YELLOW, middle, 0.9f, 0.9f)
    }

    @Test
    fun somethingThatIsNotAPhoto_isRefused() {
        val bytes = byteArrayOf(1, 2, 3)
        assertEquals(PhotoResult.Refused, runBlocking { processor.squareJpeg(bytes) })
        assertNull(runBlocking { processor.preview(bytes) })
    }
}
