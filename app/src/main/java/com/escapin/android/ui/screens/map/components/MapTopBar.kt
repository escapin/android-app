package com.escapin.android.ui.screens.map.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.escapin.android.R
import com.escapin.android.data.map.MapPin
import com.escapin.android.data.map.PinType
import com.escapin.android.ui.components.AppChip
import com.escapin.android.ui.components.AppChipVariant
import com.escapin.android.ui.theme.Spacing

/** Search bar of the map with its results, or the pin type filters when not searching */

@Composable
internal fun MapTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    searchResults: List<MapPin>,
    onResultClick: (MapPin) -> Unit,
    activeFilters: Set<PinType>,
    onToggleFilter: (PinType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        MapSearchBar(query = query, onQueryChange = onQueryChange, onSearch = onSearch)

        if (query.isNotBlank()) {
            MapSearchResults(results = searchResults, onPinClick = onResultClick)

        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                PinType.entries.forEach { type ->
                    AppChip(
                        text = stringResource(type.filterLabelRes()),
                        variant = AppChipVariant.Filter,
                        selected = type in activeFilters,
                        onClick = { onToggleFilter(type) },
                        dotColor = type.pinColor(),
                    )
                }
            }
        }
    }
}

private fun PinType.filterLabelRes(): Int = when (this) {
    PinType.Mine -> R.string.map_filter_mine
    PinType.Friends -> R.string.map_filter_friends
    PinType.Custom -> R.string.map_filter_custom
}
