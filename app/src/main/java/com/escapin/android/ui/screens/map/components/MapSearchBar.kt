package com.escapin.android.ui.screens.map.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.R
import com.escapin.android.data.map.FakePins
import com.escapin.android.data.map.MapPin
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Elevation
import com.escapin.android.ui.theme.Radius
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Map search bar and the list of matching pins. */

private val ClearButtonSize = 40.dp
private val ResultDotSize = 10.dp
private const val MaxResults = 5

@Composable
fun MapSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val focusRequester = remember { FocusRequester() }
    val hasText = query.isNotEmpty()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(Sizes.searchBar),
        shape = Shapes.pill,
        color = colors.surface,
        contentColor = colors.ink,
        shadowElevation = Elevation.floating,
    ) {
        Row(
            modifier = Modifier
                .clickable(
                    interactionSource = remember {
                        MutableInteractionSource()
                    },
                    indication = null,
                ) {
                    focusRequester.requestFocus()
                }
                .padding(start = Spacing.m, end = if (hasText) Spacing.xs else Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                modifier = Modifier.size(Sizes.iconL),
                tint = colors.textSecondary,
            )

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                singleLine = true,
                textStyle = AppTheme.typography.bodyLarge.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (!hasText) {
                            Text(
                                text = stringResource(R.string.map_search_placeholder),
                                style = AppTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    }
                },
            )

            if (hasText) {
                Box(
                    modifier = Modifier
                        .size(ClearButtonSize)
                        .clickable(role = Role.Button) { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.map_search_clear),
                        modifier = Modifier.size(Sizes.iconM),
                        tint = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
fun MapSearchResults(
    results: List<MapPin>,
    onPinClick: (MapPin) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.m),
        color = colors.surface,
        contentColor = colors.ink,
        shadowElevation = Elevation.floating,
    ) {
        if (results.isEmpty()) {
            Text(
                text = stringResource(R.string.map_search_empty),
                style = AppTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(Spacing.m),
            )

        } else {
            Column {
                results.take(MaxResults).forEachIndexed { index, pin ->
                    if (index > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.divider),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onPinClick(pin) }
                            .padding(horizontal = Spacing.m, vertical = Spacing.s + Spacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s + Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(ResultDotSize)
                                .background(pin.type.pinColor(), Shapes.circle),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = pin.title,
                                style = AppTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = pin.place,
                                style = AppTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Search")
@Composable
private fun MapSearchBarPreview() {
    AppTheme {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            MapSearchBar(query = "", onQueryChange = {}, onSearch = {})
            MapSearchBar(query = "Cal", onQueryChange = {}, onSearch = {})
            MapSearchResults(results = FakePins.all.take(3), onPinClick = {})
        }
    }
}
