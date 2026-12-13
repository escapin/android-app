package com.escapin.android.ui.screens.souvenir

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import com.escapin.android.data.souvenir.SouvenirErreur
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/**
 * Page Souvenir reliée au back : charge le souvenir et l'affiche avec [SouvenirDetailScreen].
 *
 * En lecture seule pour l'instant : le back n'a pas encore de route pour modifier un pin, donc
 * « Modifier » et le cœur favori sont masqués. Quand la route existera, il suffira de passer
 * `onEdit` / `onToggleFavori` à [SouvenirDetailScreen] (SouvenirEditScreen est prêt).
 *
 * Quand la navigation de l'app existera, c'est ce composable qu'il faudra mettre sur la route
 * « souvenir/{id} ».
 *
 * @param souvenirId id du pin à afficher ; `null` = le plus récent (pour tester sans liste).
 * @param onSessionExpiree la session n'est plus valide : il faut revenir à l'écran de connexion.
 */
@Composable
fun SouvenirRoute(
    souvenirId: String?,
    onBack: () -> Unit,
    onSessionExpiree: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SouvenirViewModel = viewModel(factory = SouvenirViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Rechargé à chaque ouverture : les URL des photos ne sont valables qu'une heure.
    LaunchedEffect(viewModel, souvenirId) { viewModel.charger(souvenirId) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SouvenirEvent.SessionExpiree -> onSessionExpiree()
            }
        }
    }

    val souvenir = state.souvenir
    val erreur = state.erreurChargement

    when {
        souvenir == null && erreur != null -> SouvenirMessage(
            message = messageErreur(erreur),
            bouton = stringResource(R.string.souvenir_load_error_retry),
            onBouton = { viewModel.charger(souvenirId) },
            modifier = modifier,
        )

        souvenir == null && state.aucunSouvenir -> SouvenirMessage(
            message = stringResource(R.string.souvenir_empty),
            modifier = modifier,
        )

        souvenir == null -> Box(
            modifier = modifier
                .fillMaxSize()
                .background(AppTheme.colors.backgroundWarm),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = AppTheme.colors.primary)
        }

        else -> SouvenirDetailScreen(
            souvenir = souvenir,
            onBack = onBack,
            onToggleFavori = null, // pas encore de route back
            onEdit = null, // pas encore de route back
            onShare = { partagerSouvenir(context, souvenir) },
            modifier = modifier,
        )
    }
}

/** Page vide avec un message (erreur ou aucun souvenir) et, au besoin, un bouton. */
@Composable
private fun SouvenirMessage(
    message: String,
    modifier: Modifier = Modifier,
    bouton: String? = null,
    onBouton: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.backgroundWarm)
            .padding(Spacing.screen),
        verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (bouton != null) AppButton(text = bouton, onClick = onBouton)
    }
}

@Composable
private fun messageErreur(erreur: SouvenirErreur): String = stringResource(
    when (erreur) {
        SouvenirErreur.Reseau -> R.string.profil_error_network
        SouvenirErreur.Serveur -> R.string.profil_error_server
        SouvenirErreur.TropDeRequetes -> R.string.profil_error_rate_limited
        SouvenirErreur.SessionExpiree -> R.string.profil_error_session_expired
        SouvenirErreur.Introuvable -> R.string.souvenir_error_not_found
        SouvenirErreur.Inconnue -> R.string.profil_error_unknown
    },
)
