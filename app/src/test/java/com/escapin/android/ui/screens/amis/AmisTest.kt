package com.escapin.android.ui.screens.amis

import com.escapin.android.data.model.ActiviteAmi
import com.escapin.android.data.model.Ami
import com.escapin.android.data.model.DemandeAmi
import com.escapin.android.data.model.UtilisateurTrouve
import com.escapin.android.ui.screens.amis.Anciennete.Unite
import org.junit.Assert.assertEquals
import org.junit.Test

class AmisTest {

    private val maintenant = 1_800_000_000_000L
    private val minute = 60_000L
    private val heure = 60 * minute
    private val jour = 24 * heure

    // ─── anciennete : « 2 h », « hier », « 3 j » ───

    @Test
    fun lessThanAMinute_isNow() = assertEquals(Anciennete(Unite.Maintenant), anciennete(maintenant - 30_000, maintenant))

    @Test
    fun futureDate_isNow() = assertEquals(Anciennete(Unite.Maintenant), anciennete(maintenant + heure, maintenant))

    @Test
    fun minutes() = assertEquals(Anciennete(Unite.Minutes, 45), anciennete(maintenant - 45 * minute, maintenant))

    @Test
    fun hours_areRoundedDown() =
        assertEquals(Anciennete(Unite.Heures, 2), anciennete(maintenant - 2 * heure - 59 * minute, maintenant))

    @Test
    fun between24And48Hours_isYesterday() =
        assertEquals(Anciennete(Unite.Hier), anciennete(maintenant - 30 * heure, maintenant))

    @Test
    fun days() = assertEquals(Anciennete(Unite.Jours, 3), anciennete(maintenant - 3 * jour, maintenant))

    @Test
    fun weeks() = assertEquals(Anciennete(Unite.Semaines, 2), anciennete(maintenant - 15 * jour, maintenant))

    // ─── trierParActivite ───

    @Test
    fun friends_areSortedByMostRecentActivity_andInactiveLast() {
        val sansActivite = Ami(id = "a", nom = "A", pseudo = "a")
        val ancien = Ami(id = "b", nom = "B", pseudo = "b", activite = ActiviteAmi("x", quand = maintenant - jour))
        val recent = Ami(id = "c", nom = "C", pseudo = "c", activite = ActiviteAmi("x", quand = maintenant - heure))
        assertEquals(listOf(recent, ancien, sansActivite), trierParActivite(listOf(sansActivite, ancien, recent)))
    }

    // ─── normaliserPseudo ───

    @Test
    fun pseudo_losesAtSignAndSpaces() = assertEquals("jules.surf", normaliserPseudo("  @jules.surf "))

    @Test
    fun pseudo_keepsItsCase() = assertEquals("Jules.Surf", normaliserPseudo("Jules.Surf"))

    @Test
    fun blankPseudo_isEmpty() = assertEquals("", normaliserPseudo("  @ "))

    // ─── statutUtilisateur : bouton d'un résultat de recherche ───

    @Test
    fun searchResult_status() {
        val amis = listOf(Ami(id = "1", nom = "Lina", pseudo = "lina.b"))
        val demandes = listOf(DemandeAmi(id = "3", nom = "Jules", pseudo = "jules.surf"))
        fun statut(id: String) = statutUtilisateur(UtilisateurTrouve(id, "x", "x"), amis, demandes, setOf("5"))

        assertEquals(StatutUtilisateur.Ami, statut("1"))
        assertEquals(StatutUtilisateur.DemandeRecue, statut("3"))
        assertEquals(StatutUtilisateur.DemandeEnvoyee, statut("5"))
        assertEquals(StatutUtilisateur.Aucun, statut("7"))
    }
}
