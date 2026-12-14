package com.escapin.android.data.profile

/** Image read from the photo picker, ready for upload */

/** Image ready for POST /media */
class ImageToUpload(
    val bytes: ByteArray,
    val mimeType: String,
    val fileName: String,
)

/** Reads the image picked in the photo picker, faked in tests */
fun interface ImageFileReader {
    /** Null when the image cannot be read */
    suspend fun read(address: String): ImageToUpload?
}
