package com.escapin.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/**
 * Barre de recherche en forme de pilule, avec une loupe à gauche.
 *
 * Maquettes : « Ajouter un ami par pseudo » (page Amis). Pensée pour resservir sur la carte
 * (recherche d'un lieu). Plus compacte qu'[AppTextField] : pas de label flottant ni d'erreur.
 *
 * @param onSubmit appelé quand on valide avec la touche du clavier ([imeAction]).
 * @param trailing contenu optionnel à droite (ex. bouton « envoyer » quand le champ n'est pas vide).
 */
@Composable
fun AppSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: () -> Unit = {},
    imeAction: ImeAction = ImeAction.Search,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .height(Sizes.searchBar),
        textStyle = AppTheme.typography.bodyMedium.copy(color = colors.ink),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        // Search, Send, Done, Go : la même action, quel que soit le bouton affiché par le clavier.
        keyboardActions = KeyboardActions(onAny = { onSubmit() }),
        interactionSource = interactionSource,
        cursorBrush = SolidColor(colors.primary),
    ) { innerTextField ->
        Row(
            modifier = Modifier
                .background(colors.surface, Shapes.pill)
                .border(
                    width = if (focused) BorderWidth.focus else BorderWidth.thin,
                    color = if (focused) colors.primary else colors.borderWarm,
                    shape = Shapes.pill,
                )
                .padding(start = Spacing.m, end = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null, // le placeholder dit déjà à quoi sert le champ
                modifier = Modifier.size(Sizes.iconM),
                tint = colors.textSecondary,
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = AppTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                innerTextField()
            }
            trailing?.invoke()
        }
    }
}

// ─── Previews ───────────────────────────────────────────────

@Preview(showBackground = true, name = "Vide / rempli")
@Composable
private fun AppSearchBarPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .background(AppTheme.colors.backgroundWarm)
                .padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            AppSearchBar(value = "", onValueChange = {}, placeholder = "Ajouter un ami par pseudo")
            AppSearchBar(value = "jules.surf", onValueChange = {}, placeholder = "Ajouter un ami par pseudo")
        }
    }
}
