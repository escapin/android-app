package com.escapin.android.ui.screens.amis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.escapin.android.R
import com.escapin.android.data.amis.AmisErreur
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/**
 * Profil d'un ami relié au back (`GET /users/{pseudo}`), affiché avec [AmiProfilScreen].
 *
 * Pendant le chargement, la page montre déjà ce que la liste d'amis connaît (prénom, avatar).
 * Quand la navigation existera, c'est ce composable qu'il faudra mettre sur la route
 * « amis/{pseudo} ».
 *
 * @param onSessionExpiree la session n'est plus valide : il faut revenir à l'écran de connexion.
 */
@Composable
fun AmiProfilRoute(
    pseudo: String,
    onBack: () -> Unit,
    onSessionExpiree: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AmiProfilViewModel = viewModel(key = "ami-profil-$pseudo", factory = AmiProfilViewModel.factory(pseudo)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.charger() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                AmiProfilEvent.SessionExpiree -> onSessionExpiree()
            }
        }
    }

    val profil = state.profil
    val erreur = state.erreur

    when {
        profil == null && erreur != null -> Column(
            modifier = modifier
                .fillMaxSize()
                .background(AppTheme.colors.backgroundWarm)
                .statusBarsPadding()
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(messageProfil(erreur)),
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            // Un profil introuvable ne reviendra pas en réessayant : seulement « Retour ».
            if (erreur != AmisErreur.Introuvable) {
                AppButton(text = stringResource(R.string.profil_load_error_retry), onClick = viewModel::charger)
            }
            AppButton(
                text = stringResource(R.string.souvenir_back),
                onClick = onBack,
                variant = AppButtonVariant.Secondary,
            )
        }

        profil == null -> Box(
            modifier = modifier
                .fillMaxSize()
                .background(AppTheme.colors.backgroundWarm),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = AppTheme.colors.primary)
        }

        else -> AmiProfilScreen(
            profil = profil,
            onBack = onBack,
            avertissement = erreur?.takeIf { !state.complet }?.let { stringResource(messageProfil(it)) },
            onReessayer = viewModel::charger,
            modifier = modifier,
        )
    }
}

/** Comme [messageErreur], avec des textes propres au profil (introuvable, trop de profils ouverts). */
private fun messageProfil(erreur: AmisErreur): Int = when (erreur) {
    AmisErreur.Introuvable -> R.string.amis_profile_not_found
    AmisErreur.TropDeRequetes -> R.string.amis_profile_rate_limited
    else -> messageErreur(erreur)
}
