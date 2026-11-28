package dev.thotaupiqueur.brewos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import dev.thotaupiqueur.brewos.profile.AvatarImageProcessor
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AvatarImageProcessorTest {
    private val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "avatar-test")

    @After
    fun deleteFile() {
        file.delete()
    }

    private fun write(bitmap: Bitmap, format: Bitmap.CompressFormat) {
        file.outputStream().use { check(bitmap.compress(format, 100, it)) }
    }

    private fun process(): Avatar? = AvatarImageProcessor.process { file.inputStream() }

    private fun Avatar.decode(): Bitmap {
        val bytes = toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    /** Left half red, right half blue. */
    private fun twoColors(width: Int, height: Int): Bitmap {
        val pixels = IntArray(width * height) { if (it % width < width / 2) Color.RED else Color.BLUE }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun assertColor(expected: Int, actual: Int) {
        // JPEG is lossy: compare the channels with a tolerance.
        listOf(Color::red, Color::green, Color::blue).forEach { channel ->
            assertTrue("$actual instead of $expected", kotlin.math.abs(channel(expected) - channel(actual)) < 40)
        }
    }

    @Test
    fun aLargeImageIsReducedToAJpegKeepingItsProportions() {
        write(twoColors(2400, 1200), Bitmap.CompressFormat.PNG)

        val avatar = checkNotNull(process())

        val bytes = avatar.toByteArray()
        assertEquals(0xFF.toByte(), bytes[0])
        assertEquals(0xD8.toByte(), bytes[1])
        val image = avatar.decode()
        assertEquals(512, image.width)
        assertEquals(256, image.height)
    }

    @Test
    fun aSmallImageIsNotEnlarged() {
        write(twoColors(100, 50), Bitmap.CompressFormat.PNG)

        val image = checkNotNull(process()).decode()

        assertEquals(100, image.width)
        assertEquals(50, image.height)
    }

    @Test
    fun theExifOrientationIsApplied() {
        write(twoColors(400, 200), Bitmap.CompressFormat.JPEG)
        ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        val image = checkNotNull(process()).decode()

        // Turned clockwise: the red left half is now at the top.
        assertEquals(200, image.width)
        assertEquals(400, image.height)
        assertColor(Color.RED, image.getPixel(100, 50))
        assertColor(Color.BLUE, image.getPixel(100, 350))
    }

    @Test
    fun aMirroredExifOrientationIsApplied() {
        write(twoColors(400, 200), Bitmap.CompressFormat.JPEG)
        ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_TRANSPOSE.toString())
            saveAttributes()
        }

        val image = checkNotNull(process()).decode()

        // Transposed: the left half goes to the top.
        assertEquals(200, image.width)
        assertColor(Color.RED, image.getPixel(100, 50))
        assertColor(Color.BLUE, image.getPixel(100, 350))
    }

    @Test
    fun transparencyBecomesWhite() {
        write(createBitmap(10, 10), Bitmap.CompressFormat.PNG)

        assertColor(Color.WHITE, checkNotNull(process()).decode().getPixel(5, 5))
    }

    @Test
    fun dataThatIsNotAnImageIsRefused() {
        file.writeBytes(byteArrayOf(0, 1, 2))

        assertNull(process())
    }

    @Test
    fun aMissingFileIsRefused() {
        assertNull(process())
    }
}
