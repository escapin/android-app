package com.escapin.android.data.pin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Turns phone photos into JPEG files the backend accepts */

private const val MAX_SIDE = 2048 // Same size as the backend keeps
private const val JPEG_QUALITY = 85

/** Converts a phone photo into an upright, reduced JPEG that the backend accepts */
class PhotoPreparer(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    suspend fun toJpeg(photoUri: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val uri = photoUri.toUri()

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }

            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2

            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return@runCatching null

            // Re-encoding drops the EXIF data: the orientation must be applied to the pixels
            val exif = resolver.openInputStream(uri)?.use { ExifInterface(it) }
            val scale = min(1f, MAX_SIDE.toFloat() / max(bitmap.width, bitmap.height))
            val matrix = Matrix().apply {
                postScale(scale, scale)
                if (exif?.isFlipped == true) postScale(-1f, 1f)
                postRotate(exif?.rotationDegrees?.toFloat() ?: 0f)
            }
            val upright = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)

            ByteArrayOutputStream().use { out ->
                upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                out.toByteArray()
            }
        }.getOrNull()
    }
}
