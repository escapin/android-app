package com.escapin.android.ui.screens.profil

import com.escapin.android.data.model.Profil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfilTest {

    // ─── chipsPays : 4 chips puis « +5 » ───

    @Test
    fun chipsPays_moreThanFour_showsRest() {
        val chips = chipsPays(listOf("Grèce", "Portugal", "Espagne", "Italie", "Croatie", "Maroc"))
        assertEquals(listOf("Grèce", "Portugal", "Espagne", "Italie"), chips.visibles)
        assertEquals(2, chips.reste)
    }

    @Test
    fun chipsPays_exactlyFour_noRest() = assertEquals(0, chipsPays(listOf("A", "B", "C", "D")).reste)

    @Test
    fun chipsPays_empty() = assertEquals(ChipsPays(emptyList(), 0), chipsPays(emptyList()))

    // ─── formatMoisAnnee : « Août 2026 » ───

    @Test
    fun formatMoisAnnee_month() = assertEquals("Août 2026", formatMoisAnnee("2026-08"))

    @Test
    fun formatMoisAnnee_fullDate() = assertEquals("Décembre 2025", formatMoisAnnee("2025-12-24"))

    @Test
    fun formatMoisAnnee_invalid_returnedAsIs() = assertEquals("bientôt", formatMoisAnnee("bientôt"))

    // ─── ligneIdentite : « @Tamara.Andorine, Bruxelles » ───

    @Test
    fun ligneIdentite_withCity() = assertEquals("@Tamara.Andorine, Bruxelles", ligneIdentite("Tamara.Andorine", "Bruxelles"))

    @Test
    fun ligneIdentite_withoutCity() = assertEquals("@Tamara.Andorine", ligneIdentite("Tamara.Andorine", "  "))

    // ─── pseudoValide ───

    @Test
    fun pseudo_valid() {
        assertTrue(pseudoValide("tamara.andorine"))
        assertTrue(pseudoValide("jules_surf34"))
        assertTrue(pseudoValide("abc"))
        assertTrue(pseudoValide("a".repeat(30)))
    }

    @Test
    fun pseudo_invalid() {
        assertFalse(pseudoValide("ta"))              // trop court
        assertFalse(pseudoValide("Tamara Andorine")) // espace
        assertFalse(pseudoValide("tamara@"))         // caractère interdit
        assertFalse(pseudoValide("a".repeat(31)))    // trop long
        // Règles du back : ni majuscule, ni accent, ni tiret.
        assertFalse(pseudoValide("Tamara.Andorine"))
        assertFalse(pseudoValide("inès"))
        assertFalse(pseudoValide("jules-surf"))
    }

    // ─── emailValide ───

    @Test
    fun email_valid() = assertTrue(emailValide("tamara.andorine@escapin.be"))

    @Test
    fun email_invalid() {
        assertFalse(emailValide("tamara@"))
        assertFalse(emailValide("tamara.escapin.be"))
        assertFalse(emailValide("tamara @escapin.be"))
        assertFalse(emailValide("tamara@escapin"))
    }

    // ─── nomComplet ───

    @Test
    fun nomComplet_skipsBlankParts() {
        val profil = Profil(id = "1", pseudo = "t", prenom = "Tamara", nom = "", email = "", ville = "")
        assertEquals("Tamara", profil.nomComplet)
    }
}
