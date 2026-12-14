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

/** Friends page with search, a tabs switch, the friends list and the requests list */

enum class AmisOnglet { MesAmis, Demandes }


/** Friends page: pseudo search, "my friends" and "requests" tabs */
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
    var onglet by rememberSaveable { mutableStateOf(ongletInitial) }
    var recherche by rememberSaveable { mutableStateOf("") }
    // Keep only the id because a String is saveable but an Ami is not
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

    // If the friend vanished (list reloaded), the dialog closes by itself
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
            contentDescription = null,
            modifier = Modifier.size(Sizes.headerIcon),
            tint = AppTheme.colors.primary,
        )
    }
}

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
    // A stable key lets Compose know which row left when a friend is removed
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

// Thumbnails load from the internet, so previews show plain squares

@Preview(showBackground = true, showSystemUi = true, name = "Friends - My friends")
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

@Preview(showBackground = true, showSystemUi = true, name = "Friends - Requests")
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

@Preview(showBackground = true, name = "Friends - empty lists")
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
