package com.escapin.android.ui.screens.profile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import coil3.compose.rememberAsyncImagePainter
import com.escapin.android.R
import com.escapin.android.data.model.SampleProfile
import com.escapin.android.data.model.Trip
import com.escapin.android.ui.components.AppAvatar
import com.escapin.android.ui.components.AppAvatarSize
import com.escapin.android.ui.components.AppChip
import com.escapin.android.ui.components.AppChipVariant
import com.escapin.android.ui.screens.profile.countryChips
import com.escapin.android.ui.screens.profile.formatMonthYear
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing
import com.escapin.android.ui.theme.StatNumber

/** Building blocks of the profile screens: banner, avatar, stats, country chips and trip row */

@Composable
internal fun ProfileBanner(url: String?, modifier: Modifier = Modifier) {
    // Map illustration when there is no banner or it cannot load
    val defaultBanner = painterResource(R.drawable.bg_auth_map)
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        error = defaultBanner,
        fallback = defaultBanner,
        modifier = modifier
            .fillMaxWidth()
            .height(Sizes.profileBanner)
            .background(AppTheme.colors.containerWarm),
    )
}

@Composable
internal fun ProfileAvatar(name: String, seed: String, url: String?, modifier: Modifier = Modifier) {
    // Plain if, so the painter is null when there is no photo
    val photo = if (url != null) rememberAsyncImagePainter(url) else null
    AppAvatar(
        name = name,
        size = AppAvatarSize.Xl,
        image = photo,
        seed = seed,
        bordered = true,
        modifier = modifier,
    )
}

@Composable
internal fun StatsCard(pinCount: Int, countryCount: Int, friendCount: Int, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            // Min height keeps the vertical dividers as tall as the content
            .height(IntrinsicSize.Min)
            .clip(Shapes.medium)
            .background(colors.surface)
            .border(BorderWidth.thin, colors.borderWarm, Shapes.medium)
            .padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Stat(value = pinCount, label = pluralStringResource(R.plurals.profile_stat_pins, pinCount), modifier = Modifier.weight(1f))
        StatDivider()
        Stat(value = countryCount, label = stringResource(R.string.profile_stat_countries), modifier = Modifier.weight(1f))
        StatDivider()
        Stat(value = friendCount, label = pluralStringResource(R.plurals.profile_stat_friends, friendCount), modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Stat(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(
        // Screen reader reads the number and label as one phrase
        modifier = modifier.clearAndSetSemantics { contentDescription = "$value $label" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value.toString(), style = StatNumber, color = AppTheme.colors.primary)
        Text(text = label, style = AppTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
    }
}

@Composable
private fun StatDivider() {
    VerticalDivider(
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = Spacing.xs),
        thickness = BorderWidth.thin,
        color = AppTheme.colors.borderWarm,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CountryChipsRow(countries: List<String>, modifier: Modifier = Modifier) {
    val chips = countryChips(countries)

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        chips.visible.forEach { name -> AppChip(text = name, variant = AppChipVariant.Info) }
        if (chips.remaining > 0) {
            AppChip(text = stringResource(R.string.profile_more_countries, chips.remaining), variant = AppChipVariant.Info)
        }
    }
}

@Composable
internal fun TripRow(trip: Trip, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            // Screen reader reads the whole row as one block
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = trip.photo,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(Sizes.tripThumbnail)
                .clip(Shapes.small)
                .background(colors.containerWarm),
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(
                text = trip.title,
                style = AppTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = pluralStringResource(
                    R.plurals.profile_trip_meta,
                    trip.pinCount,
                    formatMonthYear(trip.month),
                    trip.pinCount,
                ),
                style = AppTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(Sizes.iconL),
            tint = colors.ink,
        )
    }
}

@Preview(showBackground = true, name = "Facts + Countries")
@Composable
private fun StatsAndCountriesPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .background(AppTheme.colors.backgroundWarm)
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            StatsCard(pinCount = 39, countryCount = 9, friendCount = 24)
            CountryChipsRow(countries = SampleProfile.countries)
            CountryChipsRow(countries = listOf("Grèce", "Portugal"))
        }
    }
}

@Preview(showBackground = true, name = "Travel range")
@Composable
private fun TripRowPreview() {
    AppTheme {
        Column(modifier = Modifier.padding(horizontal = Spacing.screen)) {
            TripRow(trip = SampleProfile.trips.first(), onClick = {})
            TripRow(trip = SampleProfile.trips.first().copy(pinCount = 1), onClick = {})
        }
    }
}
