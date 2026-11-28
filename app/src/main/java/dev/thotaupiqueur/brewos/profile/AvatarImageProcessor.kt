package dev.thotaupiqueur.brewos.profile

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.exifinterface.media.ExifInterface
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Turns a chosen picture into a stored avatar: upright, at most [MAX_DIMENSION] pixels on its longest
 * side, JPEG. Re-encoding drops the metadata of the original file, location included.
 */
object AvatarImageProcessor {
    const val MAX_DIMENSION = 512
    private const val JPEG_QUALITY = 80

    suspend fun fromUri(resolver: ContentResolver, uri: Uri): Avatar? = withContext(Dispatchers.IO) {
        process { resolver.openInputStream(uri) }
    }

    /** [open] is called several times and must return a new stream each time. `null` if unreadable. */
    fun process(open: () -> InputStream?): Avatar? = try {
        decodeSampled(open)?.let { source -> encode(source, readOrientation(open)) }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

    private fun decodeSampled(open: () -> InputStream?): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Reading the bounds always returns no bitmap: only a missing stream ends the processing here.
        (open() ?: return null).use { BitmapFactory.decodeStream(it, null, bounds) }
        val longest = max(bounds.outWidth, bounds.outHeight)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        // Subsample while decoding, so that a large photo is never fully loaded in memory.
        var sampleSize = 1
        while (longest / (sampleSize * 2) >= MAX_DIMENSION) sampleSize *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return open()?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private fun readOrientation(open: () -> InputStream?): Matrix {
        val matrix = Matrix()
        open()?.use { stream ->
            val exif = ExifInterface(stream)
            // The mirroring applies before the rotation.
            if (exif.isFlipped) matrix.postScale(-1f, 1f)
            matrix.postRotate(exif.rotationDegrees.toFloat())
        }
        return matrix
    }

    private fun encode(source: Bitmap, orientation: Matrix): Avatar {
        val scale = min(1f, MAX_DIMENSION.toFloat() / max(source.width, source.height))
        val transform = Matrix().apply {
            setScale(scale, scale)
            postConcat(orientation)
        }
        val area = RectF(0f, 0f, source.width.toFloat(), source.height.toFloat())
        transform.mapRect(area)
        transform.postTranslate(-area.left, -area.top)
        val target = createBitmap(
            area.width().roundToInt().coerceAtLeast(1),
            area.height().roundToInt().coerceAtLeast(1),
        )
        Canvas(target).apply {
            drawColor(Color.WHITE) // JPEG has no transparency.
            drawBitmap(source, transform, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val output = ByteArrayOutputStream()
        check(target.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) { "JPEG encoding failed." }
        return Avatar(output.toByteArray())
    }
}
