package com.escapin.android.ui.screens.amis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.model.Ami
import com.escapin.android.data.model.AmisExemple
import com.escapin.android.data.model.DemandeAmi
import com.escapin.android.data.model.DemandesExemple
import com.escapin.android.data.model.UtilisateurTrouve
import com.escapin.android.ui.components.AppSearchBar
import com.escapin.android.ui.components.AppSegmentedControl
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Les deux onglets de la page Amis, dans l'ordre du sélecteur. */
enum class AmisOnglet { MesAmis, Demandes }

/**
 * Page Amis (maquette « Amis ») : titre, recherche par pseudo, sélecteur « Mes amis / Demandes »,
 * puis le contenu de l'onglet choisi.
 *
 * - **Mes amis** : la dernière demande reçue (Refuser / Accepter), puis les amis récemment actifs,
 *   chacun avec une poubelle pour le retirer (après confirmation).
 * - **Demandes** : toutes les demandes reçues, avec Supprimer / Ajouter (voir DemandesTab.kt).
 *
 * Dès qu'un pseudo est tapé, les résultats de la recherche ([etatRecherche]) remplacent les onglets.
 *
 * Comme les pages Souvenir, l'écran ne fait qu'afficher [amis] et [demandes] : ajouter, accepter,
 * refuser et supprimer sont remontés via les callbacks. Seuls l'onglet choisi, le texte de la
 * recherche et la fenêtre de confirmation vivent ici. Reliée au back via AmisRoute.
 *
 * La barre du bas n'est pas dedans : elle se place dans le `Scaffold` qui entoure l'écran.
 *
 * @param ongletInitial onglet ouvert à l'arrivée (ex. Demandes depuis une notification).
 * @param onAjouterAmi appelé avec le pseudo tapé, sans « @ » ni espaces (touche Envoyer ou « + »).
 * @param onRechercheChange appelé à chaque frappe : lance la recherche, dont le résultat revient
 *   par [etatRecherche].
 * @param demandesEnvoyees ids des personnes à qui j'ai déjà envoyé une demande (bouton « Envoyée »).
 * @param enCours ids pour lesquels une action est en cours (bouton en chargement).
 * @param onEnvoyerDemande « Ajouter » sur un résultat de recherche.
 * @param onUtilisateurClick clic sur un résultat de recherche ou une demande : ouvre son profil.
 * @param maintenant heure actuelle, pour « 2 h », « hier »… Paramètre pour pouvoir la figer.
 */
@Composable
fun AmisScreen(
    amis: List<Ami>,
    demandes: List<DemandeAmi>,
    onAjouterAmi: (pseudo: String) -> Unit,
    onAccepterDemande: (DemandeAmi) -> Unit,
    onRefuserDemande: (DemandeAmi) -> Unit,
    onSupprimerAmi: (Ami) -> Unit,
    modifier: Modifier = Modifier,
    ongletInitial: AmisOnglet = AmisOnglet.MesAmis,
    onAmiClick: (Ami) -> Unit = {},
    maintenant: Long = System.currentTimeMillis(),
    etatRecherche: EtatRecherche = EtatRecherche.Inactive,
    onRechercheChange: (String) -> Unit = {},
    demandesEnvoyees: Set<String> = emptySet(),
    enCours: Set<String> = emptySet(),
    onEnvoyerDemande: (UtilisateurTrouve) -> Unit = {},
    onUtilisateurClick: (pseudo: String) -> Unit = {},
) {
    // rememberSaveable : survit à la rotation de l'écran.
    var onglet by rememberSaveable { mutableStateOf(ongletInitial) }
    var recherche by rememberSaveable { mutableStateOf("") }
    // On garde l'id (un String se sauvegarde, un Ami non) de l'ami en attente de confirmation.
    var idASupprimer by rememberSaveable { mutableStateOf<String?>(null) }

    val envoyerDemande: () -> Unit = {
        val pseudo = normaliserPseudo(recherche)
        if (pseudo.isNotEmpty()) {
            onAjouterAmi(pseudo)
            recherche = ""
            onRechercheChange("")
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.backgroundWarm),
        contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.l),
    ) {
        item { AmisHeader() }
        item {
            Spacer(Modifier.height(Spacing.l))
            AppSearchBar(
                value = recherche,
                onValueChange = {
                    recherche = it
                    onRechercheChange(it)
                },
                placeholder = stringResource(R.string.amis_search_placeholder),
                onSubmit = envoyerDemande,
                imeAction = ImeAction.Send,
                trailing = {
                    if (normaliserPseudo(recherche).isNotEmpty()) EnvoyerDemandeButton(onClick = envoyerDemande)
                },
            )
        }
        // Un pseudo est tapé : ses résultats remplacent les onglets.
        if (etatRecherche != EtatRecherche.Inactive) {
            item { Spacer(Modifier.height(Spacing.m)) }
            rechercheItems(
                etat = etatRecherche,
                amis = amis,
                demandes = demandes,
                demandesEnvoyees = demandesEnvoyees,
                enCours = enCours,
                onAjouter = onEnvoyerDemande,
                onAccepter = onAccepterDemande,
                onClick = { onUtilisateurClick(it.pseudo) },
            )
            return@LazyColumn
        }

        item {
            Spacer(Modifier.height(Spacing.m))
            AppSegmentedControl(
                options = listOf(
                    stringResource(R.string.amis_tab_friends, amis.size),
                    stringResource(R.string.amis_tab_requests),
                ),
                selectedIndex = onglet.ordinal,
                onSelect = { onglet = AmisOnglet.entries[it] },
                badges = listOf(null, demandes.size),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.m))
        }

        when (onglet) {
            AmisOnglet.MesAmis -> mesAmisItems(
                amis = trierParActivite(amis),
                maintenant = maintenant,
                onAmiClick = onAmiClick,
                onSupprimerAmi = { idASupprimer = it.id },
            )
            AmisOnglet.Demandes -> demandesItems(
                demandes = demandes,
                onAjouter = onAccepterDemande,
                onSupprimer = onRefuserDemande,
                onClick = { onUtilisateurClick(it.pseudo) },
            )
        }
    }

    // Si l'ami a disparu entre-temps (liste rechargée), la fenêtre se ferme toute seule.
    amis.find { it.id == idASupprimer }?.let { ami ->
        ConfirmerSuppressionDialog(
            nom = ami.nom,
            onConfirmer = {
                onSupprimerAmi(ami)
                idASupprimer = null
            },
            onAnnuler = { idASupprimer = null },
        )
    }
}

// ─── Sections de la page ────────────────────────────────────

/** « Amis » + grande icône rose à droite. */
@Composable
private fun AmisHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.amis_title),
            style = AppTheme.typography.headlineSmall,
            color = AppTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        Icon(
            painter = painterResource(R.drawable.ic_nav_friends),
            contentDescription = null, // décorative : le titre dit déjà où on est
            modifier = Modifier.size(Sizes.headerIcon),
            tint = AppTheme.colors.primary,
        )
    }
}

/** Petit « + » rose dans la barre de recherche, visible dès qu'un pseudo est tapé. */
@Composable
private fun EnvoyerDemandeButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_plus),
            contentDescription = stringResource(R.string.amis_search_send),
            modifier = Modifier.size(Sizes.iconM),
            tint = AppTheme.colors.primary,
        )
    }
}

/** Onglet « Mes amis » : dernière demande reçue, puis la liste des amis. */
private fun LazyListScope.mesAmisItems(
    amis: List<Ami>,
    maintenant: Long,
    onAmiClick: (Ami) -> Unit,
    onSupprimerAmi: (Ami) -> Unit,
) {


    if (amis.isEmpty()) {
        item { EmptyText(stringResource(R.string.amis_empty_friends)) }
        return
    }

    item { SectionLabel(stringResource(R.string.amis_recently_active)) }
    // key = id : Compose sait quelle ligne disparaît quand on supprime un ami.
    itemsIndexed(amis, key = { _, ami -> ami.id }) { index, ami ->
        if (index > 0) HorizontalDivider(thickness = BorderWidth.thin, color = AppTheme.colors.divider)
        AmiRow(
            ami = ami,
            maintenant = maintenant,
            onClick = { onAmiClick(ami) },
            onSupprimer = { onSupprimerAmi(ami) },
        )
    }
}

/** « Retirer Lina ? » avec Annuler / Retirer, avant de supprimer pour de bon. */
@Composable
private fun ConfirmerSuppressionDialog(nom: String, onConfirmer: () -> Unit, onAnnuler: () -> Unit) {
    val colors = AppTheme.colors
    AlertDialog(
        onDismissRequest = onAnnuler,
        title = { Text(stringResource(R.string.amis_remove_title, nom), style = AppTheme.typography.titleLarge) },
        text = { Text(stringResource(R.string.amis_remove_text, nom), style = AppTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirmer) {
                Text(stringResource(R.string.amis_remove_confirm), color = colors.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onAnnuler) {
                Text(stringResource(R.string.amis_cancel), color = colors.textSecondary)
            }
        },
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.textSecondary,
    )
}

// ─── Previews ───────────────────────────────────────────────
// Les vignettes viennent d'Internet : la Preview affiche des carrés crème à leur place.

@Preview(showBackground = true, showSystemUi = true, name = "Amis — Mes amis")
@Composable
private fun AmisScreenPreview() {
    AppTheme {
        AmisScreen(
            amis = AmisExemple,
            demandes = DemandesExemple,
            onAjouterAmi = {},
            onAccepterDemande = {},
            onRefuserDemande = {},
            onSupprimerAmi = {},
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Amis — Demandes")
@Composable
private fun AmisScreenDemandesPreview() {
    AppTheme {
        AmisScreen(
            amis = AmisExemple,
            demandes = DemandesExemple,
            onAjouterAmi = {},
            onAccepterDemande = {},
            onRefuserDemande = {},
            onSupprimerAmi = {},
            ongletInitial = AmisOnglet.Demandes,
        )
    }
}

@Preview(showBackground = true, name = "Amis — listes vides")
@Composable
private fun AmisScreenVidePreview() {
    AppTheme {
        AmisScreen(
            amis = emptyList(),
            demandes = emptyList(),
            onAjouterAmi = {},
            onAccepterDemande = {},
            onRefuserDemande = {},
            onSupprimerAmi = {},
        )
    }
}
