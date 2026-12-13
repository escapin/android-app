package com.escapin.android.data.profil

/** Une image prête à partir vers `POST /media`. */
class ImageAEnvoyer(
    val octets: ByteArray,
    val typeMime: String,
    val nomFichier: String,
)

/**
 * Lit l'image choisie dans le sélecteur de photos (adresse `content://…`).
 * [LecteurImageAndroid] le fait sur le téléphone ; les tests en donnent une fausse.
 */
fun interface LecteurImage {
    /** `null` si l'image est illisible (fichier supprimé, format inconnu…). */
    suspend fun lire(adresse: String): ImageAEnvoyer?
}
