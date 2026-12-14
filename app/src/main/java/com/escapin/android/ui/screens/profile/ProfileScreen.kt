package com.escapin.android.ui.screens.profile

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
import com.escapin.android.data.model.Profile
import com.escapin.android.data.model.SampleProfile
import com.escapin.android.data.model.Trip
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.components.RoundIconButton
import com.escapin.android.ui.screens.friends.components.EmptyText
import com.escapin.android.ui.screens.profile.components.CountryChipsRow
import com.escapin.android.ui.screens.profile.components.ProfileAvatar
import com.escapin.android.ui.screens.profile.components.ProfileBanner
import com.escapin.android.ui.screens.profile.components.StatsCard
import com.escapin.android.ui.screens.profile.components.TripRow
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Profile screen: banner, avatar, stats, visited countries and trips list */

@Composable
fun ProfileScreen(
    profile: Profile,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    onTripClick: (Trip) -> Unit = {},
    onSettings: () -> Unit = {},
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography

    // The whole page scrolls together, header included, because the trips list can be long
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm),
    ) {
        item(key = "entete") {
            ProfileHeader(profile = profile, onEdit = onEdit, onSettings = onSettings)
        }

        item(key = "infos") {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Text(
                        text = profile.fullName,
                        style = typography.headlineSmall,
                        color = colors.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = identityLine(profile.username, profile.city),
                        style = typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                StatsCard(pinCount = profile.pinCount, countryCount = profile.countries.size, friendCount = profile.friendCount)
                if (profile.countries.isNotEmpty()) {
                    CountryChipsRow(countries = profile.countries)
                } else {
                    EmptyText(text = stringResource(R.string.profile_countries_empty))
                }

                Text(
                    text = stringResource(R.string.profile_trips),
                    style = typography.labelLarge,
                    color = colors.ink,
                )
            }
        }

        if (profile.trips.isEmpty()) {
            item(key = "vide") {
                EmptyText(
                    text = stringResource(R.string.profile_trips_empty),
                    modifier = Modifier.padding(horizontal = Spacing.screen),
                )
            }
        }

        itemsIndexed(profile.trips, key = { _, trip -> trip.id }) { index, trip ->
            Column(modifier = Modifier.padding(horizontal = Spacing.screen)) {
                if (index > 0) HorizontalDivider(thickness = BorderWidth.thin, color = colors.divider)
                TripRow(trip = trip, onClick = { onTripClick(trip) })
            }
        }

        item(key = "bas") { Spacer(Modifier.height(Spacing.m)) }
    }
}

@Composable
private fun ProfileHeader(profile: Profile, onEdit: () -> Unit, onSettings: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        ProfileBanner(url = profile.banner)

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(Spacing.m),
        ) {
            RoundIconButton(
                icon = R.drawable.ic_settings,
                contentDescription = stringResource(R.string.profile_settings),
                onClick = onSettings,
                tint = AppTheme.colors.ink,
            )
        }

        // Avatar center sits exactly on the bottom edge of the banner
        ProfileAvatar(
            name = profile.fullName,
            seed = profile.id,
            url = profile.avatar,
            modifier = Modifier.padding(start = Spacing.screen, top = Sizes.profileBanner - Sizes.avatarXl / 2),
        )

        AppButton(
            text = stringResource(R.string.profile_edit),
            onClick = onEdit,
            variant = AppButtonVariant.Secondary,
            size = AppButtonSize.S,
            leadingIcon = painterResource(R.drawable.ic_pencil),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = Sizes.profileBanner + Spacing.s, end = Spacing.screen),
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Profile")
@Composable
private fun ProfileScreenPreview() {
    AppTheme {
        ProfileScreen(profile = SampleProfile, onEdit = {})
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Empty profile")
@Composable
private fun ProfileScreenEmptyPreview() {
    AppTheme {
        ProfileScreen(
            profile = SampleProfile.copy(banner = null, city = "", pinCount = 0, friendCount = 0, countries = emptyList(), trips = emptyList()),
            onEdit = {},
        )
    }
}
