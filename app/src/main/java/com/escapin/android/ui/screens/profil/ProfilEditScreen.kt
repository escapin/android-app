package com.escapin.android.ui.screens.profil

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.model.Profil
import com.escapin.android.data.model.ProfilExemple
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.screens.amis.normaliserPseudo
import com.escapin.android.ui.screens.souvenir.RoundIconButton
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Elevation
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/**
 * Page « Modifier le profil » : même haut de page que [ProfilScreen] (bannière, avatar), puis un
 * champ par information modifiable : pseudo, prénom, nom, email, ville. La bannière et la photo
 * se changent avec le sélecteur de photos d'Android.
 *
 * Comme pour le souvenir, les champs sont une copie de travail de [profil] : rien n'est gardé
 * tant qu'on n'appuie pas sur « Enregistrer », qui renvoie le profil modifié via [onSave].
 * « Annuler » et la flèche retour appellent [onCancel].
 *
 * @param enregistrement l'enregistrement est en cours : « Enregistrer » tourne et ne réagit plus.
 * @param erreur message à afficher au-dessus des boutons quand l'enregistrement a échoué.
 */
@Composable
fun ProfilEditScreen(
    profil: Profil,
    onSave: (Profil) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    enregistrement: Boolean = false,
    erreur: String? = null,
) {
    val colors = AppTheme.colors

    // Copie de travail : un état par champ. rememberSaveable garde la saisie si l'écran est
    // recréé (rotation, mode sombre…).
    var pseudo by rememberSaveable { mutableStateOf(profil.pseudo) }
    var prenom by rememberSaveable { mutableStateOf(profil.prenom) }
    var nom by rememberSaveable { mutableStateOf(profil.nom) }
    var email by rememberSaveable { mutableStateOf(profil.email) }
    var ville by rememberSaveable { mutableStateOf(profil.ville) }
    var avatar by rememberSaveable { mutableStateOf(profil.avatar) }
    var banniere by rememberSaveable { mutableStateOf(profil.banniere) }

    // Le « @ » tapé par habitude est retiré, comme dans la recherche de la page Amis.
    val pseudoNettoye = normaliserPseudo(pseudo)
    val pseudoInvalide = !pseudoValide(pseudoNettoye)
    val emailInvalide = !emailValide(email.trim())

    // Sélecteur de photos d'Android : renvoie l'adresse (content://…) de l'image choisie, que
    // Coil sait afficher. null si l'utilisateur ferme le sélecteur sans choisir.
    val choisirAvatar = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatar = uri.toString()
    }
    val choisirBanniere = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) banniere = uri.toString()
    }
    val imagesSeulement = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm)
            // Remonte le contenu au-dessus du clavier et des boutons système.
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        ProfilBanniere(url = banniere)

        // « Changer la bannière », en bas à droite de la bannière.
        AppButton(
            text = stringResource(R.string.profil_change_banner),
            onClick = { choisirBanniere.launch(imagesSeulement) },
            variant = AppButtonVariant.White,
            size = AppButtonSize.S,
            leadingIcon = painterResource(R.drawable.ic_image),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = Sizes.profilBanner - Spacing.s - Sizes.buttonS, end = Spacing.screen),
        )

        // Avatar cliquable, avec un petit appareil photo en bas à droite pour montrer qu'on peut
        // le changer. Les initiales suivent la saisie du prénom et du nom.
        Box(
            modifier = Modifier.padding(start = Spacing.screen, top = Sizes.profilBanner - Sizes.avatarXl / 2),
        ) {
            ProfilAvatar(
                nom = listOf(prenom, nom).filter { it.isNotBlank() }.joinToString(" "),
                seed = profil.id,
                url = avatar,
                modifier = Modifier
                    .clip(Shapes.circle)
                    .clickable(role = Role.Button, onClick = { choisirAvatar.launch(imagesSeulement) }),
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(Sizes.iconButton - Spacing.s),
                shape = Shapes.circle,
                color = colors.primary,
                shadowElevation = Elevation.card,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_camera),
                        contentDescription = null, // le bouton « Changer la photo » à côté suffit
                        modifier = Modifier.size(Sizes.iconS),
                        tint = colors.onPrimary,
                    )
                }
            }
        }

        // Même place que « Modifier le profil » sur la page Profil.
        AppButton(
            text = stringResource(R.string.profil_change_photo),
            onClick = { choisirAvatar.launch(imagesSeulement) },
            variant = AppButtonVariant.Secondary,
            size = AppButtonSize.S,
            leadingIcon = painterResource(R.drawable.ic_camera),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = Sizes.profilBanner + Spacing.s, end = Spacing.screen),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Sizes.profilBanner + Sizes.avatarXl / 2 + Spacing.m)
                .padding(horizontal = Spacing.screen, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                text = stringResource(R.string.profil_edit_title),
                style = AppTheme.typography.headlineSmall,
                color = colors.ink,
            )

            AppTextField(
                value = pseudo,
                onValueChange = { pseudo = it },
                label = stringResource(R.string.profil_field_pseudo),
                isError = pseudoInvalide,
                errorMessage = stringResource(R.string.profil_pseudo_invalid),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = prenom,
                onValueChange = { prenom = it },
                label = stringResource(R.string.profil_field_first_name),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = nom,
                onValueChange = { nom = it },
                label = stringResource(R.string.profil_field_last_name),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = email,
                onValueChange = { email = it },
                label = stringResource(R.string.profil_field_email),
                isError = emailInvalide,
                errorMessage = stringResource(R.string.profil_email_invalid),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = ville,
                onValueChange = { ville = it },
                label = stringResource(R.string.profil_field_city),
                placeholder = stringResource(R.string.profil_field_city_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
            )

            Spacer(Modifier.height(Spacing.s))

            if (erreur != null) {
                Text(
                    text = erreur,
                    style = AppTheme.typography.bodySmall,
                    color = colors.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                AppButton(
                    text = stringResource(R.string.profil_cancel),
                    onClick = onCancel,
                    variant = AppButtonVariant.Secondary,
                    modifier = Modifier.weight(1f),
                )
                AppButton(
                    text = stringResource(R.string.profil_save),
                    onClick = {
                        onSave(
                            profil.copy(
                                pseudo = pseudoNettoye,
                                prenom = prenom.trim(),
                                nom = nom.trim(),
                                email = email.trim(),
                                ville = ville.trim(),
                                avatar = avatar,
                                banniere = banniere,
                            ),
                        )
                    },
                    variant = AppButtonVariant.Primary,
                    enabled = !pseudoInvalide && !emailInvalide,
                    loading = enregistrement,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Flèche retour = Annuler.
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(Spacing.m),
        ) {
            RoundIconButton(
                icon = R.drawable.ic_chevron_left,
                contentDescription = stringResource(R.string.souvenir_back),
                onClick = onCancel,
                tint = colors.ink,
            )
        }
    }
}

// ─── Previews ───────────────────────────────────────────────

@Preview(showBackground = true, showSystemUi = true, name = "Modifier le profil")
@Composable
private fun ProfilEditScreenPreview() {
    AppTheme {
        ProfilEditScreen(profil = ProfilExemple, onSave = {}, onCancel = {})
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Enregistrement refusé par le back")
@Composable
private fun ProfilEditScreenEchecPreview() {
    AppTheme {
        ProfilEditScreen(
            profil = ProfilExemple,
            onSave = {},
            onCancel = {},
            erreur = "Ce pseudo est déjà pris.",
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Pseudo et email invalides")
@Composable
private fun ProfilEditScreenErreursPreview() {
    AppTheme {
        ProfilEditScreen(profil = ProfilExemple.copy(pseudo = "ta", email = "tamara@"), onSave = {}, onCancel = {})
    }
}
