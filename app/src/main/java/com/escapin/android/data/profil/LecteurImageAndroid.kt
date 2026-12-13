package com.escapin.android.data.profil

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Lit une image `content://…` du sélecteur de photos.
 *
 * Le back n'accepte que le JPEG et le PNG, jusqu'à 10 Mo et 30 mégapixels, et réduit lui-même
 * l'image à 2048 px. Un JPEG ou PNG raisonnable part donc tel quel (le back corrige le sens de la
 * photo). Les autres (HEIC, WebP, photo très lourde ou très grande) sont réduits à environ
 * [COTE_MAX] pixels et réencodés en JPEG ici, en gardant le bon sens de la photo (EXIF).
 */
class LecteurImageAndroid(context: Context) : LecteurImage {
    private val resolver = context.applicationContext.contentResolver

    override suspend fun lire(adresse: String): ImageAEnvoyer? = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(adresse)
            val octets = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
            val type = resolver.getType(uri)

            // Dimensions seules, sans charger toute l'image en mémoire.
            val bornes = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(octets, 0, octets.size, bornes)
            val dejaBonne = octets.size <= TAILLE_MAX &&
                maxOf(bornes.outWidth, bornes.outHeight) in 1..COTE_MAX_TEL_QUEL

            when {
                dejaBonne && type == "image/jpeg" -> ImageAEnvoyer(octets, type, "photo.jpg")
                dejaBonne && type == "image/png" -> ImageAEnvoyer(octets, type, "photo.png")
                else -> reencoder(octets, bornes)?.let { ImageAEnvoyer(it, "image/jpeg", "photo.jpg") }
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null // l'accès à la photo a été retiré entre-temps
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun reencoder(octets: ByteArray, bornes: BitmapFactory.Options): ByteArray? {
        // 1. Réduction choisie d'après les dimensions.
        if (bornes.outWidth <= 0 || bornes.outHeight <= 0) return null

        var reduction = 1
        while (maxOf(bornes.outWidth, bornes.outHeight) / (reduction * 2) >= COTE_MAX) reduction *= 2

        // 2. Image réduite, remise dans le bon sens.
        val options = BitmapFactory.Options().apply { inSampleSize = reduction }
        val image = BitmapFactory.decodeByteArray(octets, 0, octets.size, options) ?: return null
        val droite = redresser(image, octets)

        // 3. JPEG.
        return ByteArrayOutputStream().use { sortie ->
            droite.compress(Bitmap.CompressFormat.JPEG, QUALITE_JPEG, sortie)
            sortie.toByteArray()
        }
    }

    private fun redresser(image: Bitmap, octets: ByteArray): Bitmap {
        val orientation = try {
            ExifInterface(octets.inputStream())
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (_: IOException) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val degres = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return image
        }
        val rotation = Matrix().apply { postRotate(degres) }
        return Bitmap.createBitmap(image, 0, 0, image.width, image.height, rotation, true)
    }

    private companion object {
        /** Un peu sous les 10 Mo du back, pour garder de la marge. */
        const val TAILLE_MAX = 9 * 1024 * 1024
        const val COTE_MAX = 2048
        /** Au-delà, on réduit avant d'envoyer (le back refuse au-delà de 30 mégapixels). */
        const val COTE_MAX_TEL_QUEL = 4096
        const val QUALITE_JPEG = 90
    }
}
