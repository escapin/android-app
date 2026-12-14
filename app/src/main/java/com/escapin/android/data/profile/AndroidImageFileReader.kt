package com.escapin.android.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads a picked image, sends small JPEG or PNG as is and reencodes the rest to JPEG */

class AndroidImageFileReader(context: Context) : ImageFileReader {
    private val resolver = context.applicationContext.contentResolver

    override suspend fun read(address: String): ImageToUpload? = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(address)
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
            val type = resolver.getType(uri)

            // Size only, without loading the whole image in memory
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val alreadyFine = bytes.size <= MAX_SIZE &&
                maxOf(bounds.outWidth, bounds.outHeight) in 1..MAX_SIDE_AS_IS

            when {
                alreadyFine && type == "image/jpeg" -> ImageToUpload(bytes, type, "photo.jpg")
                alreadyFine && type == "image/png" -> ImageToUpload(bytes, type, "photo.png")
                else -> reencode(bytes, bounds)?.let { ImageToUpload(it, "image/jpeg", "photo.jpg") }
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null // Access to the photo was removed in the meantime
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun reencode(bytes: ByteArray, bounds: BitmapFactory.Options): ByteArray? {
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var downscale = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (downscale * 2) >= MAX_SIDE) downscale *= 2

        val options = BitmapFactory.Options().apply { inSampleSize = downscale }
        val image = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        val upright = uprightBitmap(image, bytes)

        return ByteArrayOutputStream().use { out ->
            upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        }
    }

    private fun uprightBitmap(image: Bitmap, bytes: ByteArray): Bitmap {
        val orientation = try {
            ExifInterface(bytes.inputStream())
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (_: IOException) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return image
        }
        val rotation = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(image, 0, 0, image.width, image.height, rotation, true)
    }

    private companion object {
        /** A bit under the 10 MB limit of the backend */
        const val MAX_SIZE = 9 * 1024 * 1024
        const val MAX_SIDE = 2048
        /** Above this the image is reduced, the backend refuses more than 30 megapixels */
        const val MAX_SIDE_AS_IS = 4096
        const val JPEG_QUALITY = 90
    }
}
