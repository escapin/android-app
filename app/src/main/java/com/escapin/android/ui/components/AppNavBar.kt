package com.escapin.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

data class AppNavItem(
    val label: String,
    @DrawableRes val icon: Int,
)

private val IndicatorWidth = 56.dp
private val IndicatorHeight = 28.dp

/**
 * Bottom navigation bar
 */
@Composable
fun AppNavBar(
    items: List<AppNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.navBar,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BorderWidth.thin)
                    .background(colors.borderWarm),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Sizes.navBar),
            ) {
                items.forEachIndexed { index, item ->
                    NavBarItem(
                        item = item,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavBarItem(
    item: AppNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .width(IndicatorWidth)
                .height(IndicatorHeight)
                .background(if (selected) colors.primary else Color.Transparent, Shapes.pill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = null,
                modifier = Modifier.size(Sizes.iconL),
                tint = if (selected) colors.onPrimary else colors.textSecondary,
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = item.label,
            style = AppTheme.typography.labelSmall,
            color = if (selected) colors.ink else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true, name = "NavBar")
@Composable
private fun AppNavBarPreview() {
    AppTheme {
        AppNavBar(
            items = listOf(
                AppNavItem("Carte", R.drawable.ic_nav_map),
                AppNavItem("Souvenirs", R.drawable.ic_nav_souvenirs),
                AppNavItem("Amis", R.drawable.ic_nav_friends),
                AppNavItem("Profil", R.drawable.ic_nav_profile),
            ),
            selectedIndex = 0,
            onSelect = {},
        )
    }
}
