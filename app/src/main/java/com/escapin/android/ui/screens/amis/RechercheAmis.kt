package com.escapin.android.ui.screens.amis

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.amis.AmisErreur
import com.escapin.android.data.model.Ami
import com.escapin.android.data.model.AmisExemple
import com.escapin.android.data.model.DemandeAmi
import com.escapin.android.data.model.DemandesExemple
import com.escapin.android.data.model.UtilisateurTrouve
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Ce que la recherche de pseudo affiche sous la barre. */
sealed interface EtatRecherche {
    /** Rien de tapé : la page montre les onglets Mes amis / Demandes. */
    data object Inactive : EtatRecherche

    data object TropCourte : EtatRecherche
    data object Invalide : EtatRecherche
    data class Chargement(val requete: String) : EtatRecherche
    data class Resultats(val requete: String, val utilisateurs: List<UtilisateurTrouve>) : EtatRecherche
    data class Erreur(val requete: String, val erreur: AmisErreur) : EtatRecherche
}

/** Lien entre moi et un utilisateur trouvé : décide du bouton affiché sur sa ligne. */
enum class StatutUtilisateur { Aucun, DemandeEnvoyee, DemandeRecue, Ami }

/**
 * Résultats de la recherche, à la place des onglets tant qu'un pseudo est tapé. Chaque ligne
 * ouvre le profil de la personne ; le bouton à droite dépend de [statutUtilisateur].
 */
internal fun LazyListScope.rechercheItems(
    etat: EtatRecherche,
    amis: List<Ami>,
    demandes: List<DemandeAmi>,
    demandesEnvoyees: Set<String>,
    enCours: Set<String>,
    onAjouter: (UtilisateurTrouve) -> Unit,
    onAccepter: (DemandeAmi) -> Unit,
    onClick: (UtilisateurTrouve) -> Unit,
) {
    when (etat) {
        EtatRecherche.Inactive -> Unit
        EtatRecherche.TropCourte -> item { EmptyText(stringResource(R.string.amis_search_too_short)) }
        EtatRecherche.Invalide -> item { EmptyText(stringResource(R.string.amis_search_invalid)) }
        is EtatRecherche.Erreur -> item { EmptyText(stringResource(messageErreur(etat.erreur))) }
        is EtatRecherche.Chargement -> item {
            Box(Modifier.fillMaxWidth().padding(vertical = Spacing.l), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppTheme.colors.primary, modifier = Modifier.size(Sizes.iconL))
            }
        }
        is EtatRecherche.Resultats -> {
            if (etat.utilisateurs.isEmpty()) {
                item { EmptyText(stringResource(R.string.amis_search_empty, etat.requete)) }
                return
            }
            item { SectionLabel(stringResource(R.string.amis_search_results)) }
            itemsIndexed(etat.utilisateurs, key = { _, u -> "recherche-${u.id}" }) { index, utilisateur ->
                if (index > 0) HorizontalDivider(thickness = BorderWidth.thin, color = AppTheme.colors.divider)
                val demande = demandes.firstOrNull { it.id == utilisateur.id }
                UtilisateurRow(
                    utilisateur = utilisateur,
                    statut = statutUtilisateur(utilisateur, amis, demandes, demandesEnvoyees),
                    enCours = utilisateur.id in enCours,
                    onAjouter = { onAjouter(utilisateur) },
                    onAccepter = { demande?.let(onAccepter) },
                    onClick = { onClick(utilisateur) },
                )
            }
        }
    }
}

/** Ligne d'un résultat : avatar, nom, @pseudo et le bouton qui correspond au [statut]. */
@Composable
private fun UtilisateurRow(
    utilisateur: UtilisateurTrouve,
    statut: StatutUtilisateur,
    enCours: Boolean,
    onAjouter: () -> Unit,
    onAccepter: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.s + Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarAmi(nom = utilisateur.nom, seed = utilisateur.id, url = utilisateur.avatar)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = utilisateur.nom,
                style = AppTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "@${utilisateur.pseudo}",
                style = AppTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when (statut) {
            StatutUtilisateur.Aucun -> AppButton(
                text = stringResource(R.string.amis_request_add),
                onClick = onAjouter,
                size = AppButtonSize.S,
                loading = enCours,
            )
            StatutUtilisateur.DemandeEnvoyee -> AppButton(
                text = stringResource(R.string.amis_search_sent),
                onClick = {},
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.S,
                enabled = false,
            )
            StatutUtilisateur.DemandeRecue -> AppButton(
                text = stringResource(R.string.amis_accept),
                onClick = onAccepter,
                size = AppButtonSize.S,
                loading = enCours,
            )
            StatutUtilisateur.Ami -> Text(
                text = stringResource(R.string.amis_search_friend),
                style = AppTheme.typography.labelLarge,
                color = colors.textSecondary,
            )
        }
    }
}

// ─── Logique pure (testée dans AmisTest) ────────────────────

internal fun statutUtilisateur(
    utilisateur: UtilisateurTrouve,
    amis: List<Ami>,
    demandes: List<DemandeAmi>,
    demandesEnvoyees: Set<String>,
): StatutUtilisateur = when {
    amis.any { it.id == utilisateur.id } -> StatutUtilisateur.Ami
    demandes.any { it.id == utilisateur.id } -> StatutUtilisateur.DemandeRecue
    utilisateur.id in demandesEnvoyees -> StatutUtilisateur.DemandeEnvoyee
    else -> StatutUtilisateur.Aucun
}

// ─── Preview ────────────────────────────────────────────────

@Preview(showBackground = true, name = "Amis — recherche")
@Composable
private fun RecherchePreview() {
    val trouves = listOf(
        UtilisateurTrouve(id = "lina", nom = "Lina", pseudo = "lina.b"),
        UtilisateurTrouve(id = "jules", nom = "Jules Martin", pseudo = "jules.surf"),
        UtilisateurTrouve(id = "lise", nom = "Lise", pseudo = "lise.v"),
        UtilisateurTrouve(id = "liam", nom = "liam.r", pseudo = "liam.r"),
    )
    AppTheme {
        AmisScreen(
            amis = AmisExemple,
            demandes = DemandesExemple,
            onAjouterAmi = {},
            onAccepterDemande = {},
            onRefuserDemande = {},
            onSupprimerAmi = {},
            etatRecherche = EtatRecherche.Resultats("li", trouves),
            demandesEnvoyees = setOf("lise"),
        )
    }
}
