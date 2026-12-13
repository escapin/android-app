package com.escapin.android.ui.screens.profil

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.model.Profil
import com.escapin.android.data.model.ProfilExemple
import com.escapin.android.data.model.Voyage
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.screens.amis.EmptyText
import com.escapin.android.ui.screens.souvenir.RoundIconButton
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/**
 * Page Profil : bannière, avatar, nom, chiffres (pins / pays / amis), pays visités et la liste
 * « Mes voyages ».
 *
 * N'a pas d'état : elle affiche [profil] et signale les clics. Celui qui l'appelle ouvre la
 * modification ([onEdit]) et ouvre un voyage ([onVoyageClick]).
 *
 * @param onSettings bouton engrenage. Visuel seulement pour l'instant : par défaut il ne fait
 *   rien. Il suffira de passer une action ici quand la page Paramètres existera.
 */
@Composable
fun ProfilScreen(
    profil: Profil,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    onVoyageClick: (Voyage) -> Unit = {},
    onSettings: () -> Unit = {},
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography

    // Toute la page défile d'un bloc (en-tête compris) : la liste des voyages peut être longue.
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm),
    ) {
        item(key = "entete") {
            ProfilEntete(profil = profil, onEdit = onEdit, onSettings = onSettings)
        }

        item(key = "infos") {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Text(
                        text = profil.nomComplet,
                        style = typography.headlineSmall,
                        color = colors.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = ligneIdentite(profil.pseudo, profil.ville),
                        style = typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                // Toujours affichée, même à 0 : l'utilisateur voit où ses chiffres apparaîtront.
                StatsCard(nbPins = profil.nbPins, nbPays = profil.pays.size, nbAmis = profil.nbAmis)
                if (profil.pays.isNotEmpty()) {
                    PaysChips(pays = profil.pays)
                } else {
                    // Pas encore de pays : un message à la place des chips.
                    EmptyText(text = stringResource(R.string.profil_countries_empty))
                }
                Text(
                    text = stringResource(R.string.profil_trips),
                    style = typography.labelLarge,
                    color = colors.ink,
                )
            }
        }

        if (profil.voyages.isEmpty()) {
            item(key = "vide") {
                EmptyText(
                    text = stringResource(R.string.profil_trips_empty),
                    modifier = Modifier.padding(horizontal = Spacing.screen),
                )
            }
        }
        itemsIndexed(profil.voyages, key = { _, voyage -> voyage.id }) { index, voyage ->
            Column(modifier = Modifier.padding(horizontal = Spacing.screen)) {
                // Trait entre deux voyages, pas au-dessus du premier.
                if (index > 0) HorizontalDivider(thickness = BorderWidth.thin, color = colors.divider)
                VoyageRow(voyage = voyage, onClick = { onVoyageClick(voyage) })
            }
        }

        item(key = "bas") { Spacer(Modifier.height(Spacing.m)) }
    }
}

/**
 * Bannière + engrenage + avatar à cheval sur le bas de la bannière + « Modifier le profil ».
 * Même principe que la page Souvenir : tout est posé dans une Box, décalé depuis le haut.
 */
@Composable
private fun ProfilEntete(profil: Profil, onEdit: () -> Unit, onSettings: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        ProfilBanniere(url = profil.banniere)

        // Engrenage en haut à droite, sous la barre d'état.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(Spacing.m),
        ) {
            RoundIconButton(
                icon = R.drawable.ic_settings,
                contentDescription = stringResource(R.string.profil_settings),
                onClick = onSettings,
                tint = AppTheme.colors.ink,
            )
        }

        // Le centre de l'avatar tombe pile sur le bas de la bannière.
        ProfilAvatar(
            nom = profil.nomComplet,
            seed = profil.id,
            url = profil.avatar,
            modifier = Modifier.padding(start = Spacing.screen, top = Sizes.profilBanner - Sizes.avatarXl / 2),
        )

        AppButton(
            text = stringResource(R.string.profil_edit),
            onClick = onEdit,
            variant = AppButtonVariant.Secondary,
            size = AppButtonSize.S,
            leadingIcon = painterResource(R.drawable.ic_pencil),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = Sizes.profilBanner + Spacing.s, end = Spacing.screen),
        )
    }
}

// ─── Previews ───────────────────────────────────────────────

@Preview(showBackground = true, showSystemUi = true, name = "Profil")
@Composable
private fun ProfilScreenPreview() {
    AppTheme {
        ProfilScreen(profil = ProfilExemple, onEdit = {})
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Profil tout neuf (rien de rempli)")
@Composable
private fun ProfilScreenVidePreview() {
    AppTheme {
        ProfilScreen(
            profil = ProfilExemple.copy(banniere = null, ville = "", nbPins = 0, nbAmis = 0, pays = emptyList(), voyages = emptyList()),
            onEdit = {},
        )
    }
}
