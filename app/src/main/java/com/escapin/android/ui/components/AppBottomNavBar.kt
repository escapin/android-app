package com.escapin.android.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Les quatre onglets de la barre du bas, dans l'ordre d'affichage. */
enum class AppTab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Carte(R.string.nav_map, R.drawable.ic_nav_map),
    Souvenirs(R.string.nav_souvenirs, R.drawable.ic_nav_souvenirs),
    Amis(R.string.nav_friends, R.drawable.ic_nav_friends),
    Profil(R.string.nav_profile, R.drawable.ic_nav_profile),
}

/**
 * Barre de navigation du bas (Carte / Souvenirs / Amis / Profil), partagée par les écrans
 * principaux.
 *
 * Ne sait pas quel écran est affiché : l'appelant le lui dit avec [selected] et réagit aux clics
 * avec [onSelect]. À placer dans le `bottomBar` d'un `Scaffold`.
 */
@Composable
fun AppBottomNavBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AppTheme.colors.navBar,
    ) {
        Row(
            modifier = Modifier
                // Garde la barre au-dessus des boutons système d'Android (edge-to-edge).
                .navigationBarsPadding()
                .height(Sizes.navBar)
                // Annonce à TalkBack « onglet 2 sur 4 ».
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { tab ->
                NavItem(tab = tab, selected = tab == selected, onClick = { onSelect(tab) })
            }
        }
    }
}

@Composable
private fun RowScope.NavItem(tab: AppTab, selected: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterVertically),
    ) {
        // Pastille rose derrière l'icône de l'onglet actif.
        Box(
            modifier = Modifier
                .clip(Shapes.pill)
                .background(if (selected) colors.primary else Color.Transparent)
                .padding(horizontal = Spacing.m, vertical = Spacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(tab.icon),
                contentDescription = null, // le libellé en dessous suffit
                modifier = Modifier.size(Sizes.iconM),
                tint = if (selected) colors.onPrimary else colors.textSecondary,
            )
        }
        Text(
            text = stringResource(tab.label),
            style = AppTheme.typography.labelSmall,
            color = if (selected) colors.ink else colors.textSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else null,
            maxLines = 1,
        )
    }
}

// ─── Previews ───────────────────────────────────────────────

@Preview(showBackground = true, name = "Onglet Souvenirs actif")
@Composable
private fun AppBottomNavBarPreview() {
    AppTheme {
        AppBottomNavBar(selected = AppTab.Souvenirs, onSelect = {})
    }
}
