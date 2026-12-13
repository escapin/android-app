package com.escapin.android.ui.screens.amis

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.escapin.android.R
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/**
 * Page Amis reliée au back : charge les amis et les demandes, cherche un pseudo, envoie, accepte
 * et refuse les demandes, retire un ami. Les messages (« Demande envoyée à @lina.b »…) s'affichent
 * en Toast.
 *
 * [AmisScreen] reste un simple écran sans état ; c'est ici qu'il est branché au [AmisViewModel].
 * Quand la navigation de l'app existera, c'est ce composable qu'il faudra mettre sur la route
 * « amis », et [onOuvrirProfil] ouvrira la route « amis/{pseudo} » ([AmiProfilRoute]).
 *
 * @param onOuvrirProfil clic sur un ami, une demande ou un résultat de recherche (son pseudo).
 * @param onSessionExpiree la session n'est plus valide : il faut revenir à l'écran de connexion.
 */
@Composable
fun AmisRoute(
    onOuvrirProfil: (pseudo: String) -> Unit,
    onSessionExpiree: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AmisViewModel = viewModel(factory = AmisViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // À chaque ouverture de la page, sauf si la liste a moins d'une minute (retour depuis un profil).
    LaunchedEffect(viewModel) { viewModel.charger(force = false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AmisEvent.Message -> {
                    val texte = event.pseudo?.let { context.getString(event.texte, it) } ?: context.getString(event.texte)
                    Toast.makeText(context, texte, Toast.LENGTH_SHORT).show()
                }
                AmisEvent.SessionExpiree -> onSessionExpiree()
            }
        }
    }

    // Fond sous la barre d'état, puis le contenu décalé en dessous (l'app est en edge-to-edge).
    val pageModifier = modifier
        .background(AppTheme.colors.backgroundWarm)
        .systemBarsPadding()
    val erreur = state.erreurChargement

    when {
        !state.charge && erreur != null -> Column(
            modifier = pageModifier
                .fillMaxSize()
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(messageErreur(erreur)),
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            AppButton(text = stringResource(R.string.profil_load_error_retry), onClick = { viewModel.charger() })
        }

        !state.charge -> Box(modifier = pageModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppTheme.colors.primary)
        }

        else -> AmisScreen(
            amis = state.amis,
            demandes = state.demandes,
            onAjouterAmi = viewModel::ajouterParPseudo,
            onAccepterDemande = viewModel::accepter,
            onRefuserDemande = viewModel::refuser,
            onSupprimerAmi = viewModel::retirer,
            onAmiClick = { onOuvrirProfil(it.pseudo) },
            etatRecherche = state.recherche,
            onRechercheChange = viewModel::onRechercheChange,
            demandesEnvoyees = state.demandesEnvoyees,
            enCours = state.enCours,
            onEnvoyerDemande = viewModel::envoyerDemande,
            onUtilisateurClick = onOuvrirProfil,
            modifier = pageModifier,
        )
    }
}
