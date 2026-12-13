package com.escapin.android.ui.screens.amis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.model.ProfilPublic
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.screens.profil.ProfilAvatar
import com.escapin.android.ui.screens.profil.ProfilBanniere
import com.escapin.android.ui.screens.souvenir.RoundIconButton
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/**
 * Profil d'un ami (ou de quelqu'un trouvé par la recherche) : même structure que la page Profil
 * (bannière, avatar à cheval, nom, @pseudo), mais sans « Modifier le profil » ni engrenage, et
 * avec un bouton retour.
 *
 * La route publique du back (`GET /users/{pseudo}`) ne donne que le prénom, le nom, le pseudo,
 * l'avatar et la bannière : la page n'affiche que ça (pas de chiffres, de pays ni de voyages).
 *
 * @param avertissement message affiché sous le pseudo quand le profil complet n'a pas pu être
 *   chargé (on montre alors l'aperçu tiré de la liste d'amis), avec « Réessayer ».
 */
@Composable
fun AmiProfilScreen(
    profil: ProfilPublic,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    avertissement: String? = null,
    onReessayer: () -> Unit = {},
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm),
    ) {
        item(key = "entete") {
            Box(modifier = Modifier.fillMaxWidth()) {
                ProfilBanniere(url = profil.banniere)

                // Retour en haut à gauche, sous la barre d'état (comme la page Souvenir).
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(Spacing.m),
                ) {
                    RoundIconButton(
                        icon = R.drawable.ic_chevron_left,
                        contentDescription = stringResource(R.string.souvenir_back),
                        onClick = onBack,
                        tint = colors.ink,
                    )
                }

                // Le centre de l'avatar tombe pile sur le bas de la bannière.
                ProfilAvatar(
                    nom = profil.nomComplet,
                    seed = profil.pseudo,
                    url = profil.avatar,
                    modifier = Modifier.padding(start = Spacing.screen, top = Sizes.profilBanner - Sizes.avatarXl / 2),
                )
            }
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
                        text = "@${profil.pseudo}",
                        style = typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (avertissement != null) {
                    Text(text = avertissement, style = typography.bodyMedium, color = colors.textSecondary)
                    AppButton(
                        text = stringResource(R.string.profil_load_error_retry),
                        onClick = onReessayer,
                        variant = AppButtonVariant.Secondary,
                        size = AppButtonSize.S,
                    )
                }
            }
        }
    }
}

// ─── Previews ───────────────────────────────────────────────

@Preview(showBackground = true, showSystemUi = true, name = "Profil d'un ami")
@Composable
private fun AmiProfilScreenPreview() {
    AppTheme {
        AmiProfilScreen(
            profil = ProfilPublic(
                pseudo = "lina.b",
                prenom = "Lina",
                nom = "Bernard",
                banniere = "https://picsum.photos/seed/escapin-lina/1200/600",
            ),
            onBack = {},
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Profil d'un ami — aperçu seul")
@Composable
private fun AmiProfilScreenApercuPreview() {
    AppTheme {
        AmiProfilScreen(
            profil = ProfilPublic(pseudo = "tom.rando"),
            onBack = {},
            avertissement = "Trop de profils ouverts d’affilée. Réessaie dans quelques minutes.",
        )
    }
}
