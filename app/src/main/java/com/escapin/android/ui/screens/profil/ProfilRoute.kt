package com.escapin.android.ui.screens.profil

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.escapin.android.R
import com.escapin.android.data.profil.ProfilErreur
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/**
 * Page Profil reliée au back : charge le profil, ouvre « Modifier le profil » et enregistre.
 *
 * [ProfilScreen] et [ProfilEditScreen] restent de simples écrans sans état ; c'est ici qu'ils
 * sont branchés au [ProfilViewModel]. Quand la navigation de l'app existera, c'est ce composable
 * qu'il faudra mettre sur la route « profil ».
 *
 * @param onSessionExpiree la session n'est plus valide : il faut revenir à l'écran de connexion.
 */
@Composable
fun ProfilRoute(
    onSessionExpiree: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfilViewModel = viewModel(factory = ProfilViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var edition by rememberSaveable { mutableStateOf(false) }

    // Profil rechargé à chaque ouverture de la page : il peut avoir changé, et les URL d'images
    // du back ne sont valables qu'une heure.
    // Pas pendant la modification (rotation de l'écran) : la saisie en cours reste intacte.
    LaunchedEffect(viewModel) { if (!edition) viewModel.charger() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ProfilEvent.Enregistre -> edition = false
                ProfilEvent.SessionExpiree -> onSessionExpiree()
            }
        }
    }

    val profil = state.profil
    val erreurChargement = state.erreurChargement
    val fermerEdition = {
        viewModel.effacerErreurEnregistrement()
        edition = false
    }

    when {
        profil == null && erreurChargement != null -> ProfilChargementEchoue(
            message = messageErreur(erreurChargement),
            onReessayer = viewModel::charger,
            modifier = modifier,
        )

        profil == null -> Box(
            modifier = modifier
                .fillMaxSize()
                .background(AppTheme.colors.backgroundWarm),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = AppTheme.colors.primary)
        }

        edition -> {
            BackHandler(onBack = fermerEdition)
            ProfilEditScreen(
                profil = profil,
                onSave = viewModel::enregistrer,
                onCancel = fermerEdition,
                enregistrement = state.enregistrement,
                erreur = state.erreurEnregistrement?.let { messageErreur(it) },
                modifier = modifier,
            )
        }

        else -> ProfilScreen(
            profil = profil,
            onEdit = { edition = true },
            modifier = modifier,
        )
    }
}

/** Le premier chargement a échoué : le message et un bouton « Réessayer ». */
@Composable
private fun ProfilChargementEchoue(message: String, onReessayer: () -> Unit, modifier: Modifier = Modifier) {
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
        AppButton(text = stringResource(R.string.profil_load_error_retry), onClick = onReessayer)
    }
}

@Composable
private fun messageErreur(erreur: ProfilErreur): String = stringResource(
    when (erreur) {
        ProfilErreur.Reseau -> R.string.profil_error_network
        ProfilErreur.Serveur -> R.string.profil_error_server
        ProfilErreur.TropDeRequetes -> R.string.profil_error_rate_limited
        ProfilErreur.SessionExpiree -> R.string.profil_error_session_expired
        ProfilErreur.PseudoInvalide -> R.string.profil_pseudo_invalid
        ProfilErreur.PseudoPris -> R.string.profil_error_pseudo_taken
        ProfilErreur.EmailInvalide -> R.string.profil_email_invalid
        ProfilErreur.EmailPeutEtrePris -> R.string.profil_error_email_maybe_taken
        ProfilErreur.ImageIllisible -> R.string.profil_error_image_unreadable
        ProfilErreur.ImageTropGrande -> R.string.profil_error_image_too_large
        ProfilErreur.Inconnue -> R.string.profil_error_unknown
    },
)
