package com.escapin.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/**
 * Sélecteur à onglets en forme de pilule : l'option choisie est une pilule `primary`, les autres
 * restent en texte secondaire sur fond crème.
 *
 * Maquettes : toggle « Connexion / Inscription » des écrans d'auth, « Mes amis / Demandes » de la
 * page Amis. Les options se partagent la largeur à parts égales : la contraindre via `modifier`
 * (ex. `Modifier.fillMaxWidth(0.6f)`).
 *
 * @param badges nombre affiché dans une pastille jaune à droite de chaque option (même ordre que
 *   [options]). `null` ou `0` = pas de pastille. Vide par défaut : aucune pastille.
 */
@Composable
fun AppSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    badges: List<Int?> = emptyList(),
) {
    val colors = AppTheme.colors

    Row(
        modifier = modifier
            .height(Sizes.segmentedControl)
            .background(colors.containerWarm, Shapes.pill)
            .border(BorderWidth.thin, colors.borderWarm, Shapes.pill)
            .padding(Spacing.xs)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            val container by animateColorAsState(
                targetValue = if (selected) colors.primary else Color.Transparent,
                label = "segmentContainer",
            )
            val content by animateColorAsState(
                targetValue = if (selected) colors.onPrimary else colors.textSecondary,
                label = "segmentContent",
            )

            Surface(
                selected = selected,
                onClick = { onSelect(index) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { role = Role.Tab },
                shape = Shapes.pill,
                color = container,
                contentColor = content,
            ) {
                // Surface impose sa taille min à son contenu : la Box sert à centrer le texte.
                Box(contentAlignment = Alignment.Center) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.s),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = option,
                            style = AppTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            // Le texte rétrécit (avec « … ») plutôt que de pousser la pastille dehors.
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        val count = badges.getOrNull(index)
                        if (count != null && count > 0) CountBadge(count)
                    }
                }
            }
        }
    }
}

/** Pastille jaune avec un nombre (« 2 » demandes). Au-delà de 99 : « 99+ ». */
@Composable
private fun CountBadge(count: Int) {
    val colors = AppTheme.colors
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = Sizes.badge, minHeight = Sizes.badge)
            .background(colors.accent, Shapes.pill)
            .padding(horizontal = Spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            style = AppTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onAccent,
            maxLines = 1,
        )
    }
}

// ─── Previews ───────────────────────────────────────────────

@Preview(showBackground = true, name = "Connexion / Inscription")
@Composable
private fun AppSegmentedControlPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .background(AppTheme.colors.backgroundWarm)
                .padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            listOf(0, 1).forEach { selected ->
                AppSegmentedControl(
                    options = listOf("Connexion", "Inscription"),
                    selectedIndex = selected,
                    onSelect = {},
                    modifier = Modifier.width(260.dp),
                )
            }
            AppSegmentedControl(
                options = listOf("Mes amis · 24", "Demandes"),
                selectedIndex = 0,
                onSelect = {},
                badges = listOf(null, 2),
                modifier = Modifier.width(320.dp),
            )
        }
    }
}
