package com.escapin.android.ui.screens.friends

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
import com.escapin.android.data.model.PublicProfile
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.components.RoundIconButton
import com.escapin.android.ui.screens.profile.components.ProfileAvatar
import com.escapin.android.ui.screens.profile.components.ProfileBanner
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Friend profile: same layout as the profile page without edit and settings, with a back button */

@Composable
fun FriendProfileScreen(
    profile: PublicProfile,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    warning: String? = null,
    onRetry: () -> Unit = {},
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
                ProfileBanner(url = profile.banner)

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(Spacing.m),
                ) {
                    RoundIconButton(
                        icon = R.drawable.ic_chevron_left,
                        contentDescription = stringResource(R.string.memory_back),
                        onClick = onBack,
                        tint = colors.ink,
                    )
                }

                // Avatar center sits exactly on the bottom edge of the banner
                ProfileAvatar(
                    name = profile.fullName,
                    seed = profile.username,
                    url = profile.avatar,
                    modifier = Modifier.padding(start = Spacing.screen, top = Sizes.profileBanner - Sizes.avatarXl / 2),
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
                        text = profile.fullName,
                        style = typography.headlineSmall,
                        color = colors.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "@${profile.username}",
                        style = typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (warning != null) {
                    Text(text = warning, style = typography.bodyMedium, color = colors.textSecondary)
                    AppButton(
                        text = stringResource(R.string.profile_load_error_retry),
                        onClick = onRetry,
                        variant = AppButtonVariant.Secondary,
                        size = AppButtonSize.S,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Profil d'un ami")
@Composable
private fun FriendProfileScreenPreview() {
    AppTheme {
        FriendProfileScreen(
            profile = PublicProfile(
                username = "lina.b",
                firstName = "Lina",
                lastName = "Bernard",
                banner = "https://picsum.photos/seed/escapin-lina/1200/600",
            ),
            onBack = {},
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Profil d'un ami — aperçu seul")
@Composable
private fun FriendProfileScreenCachedPreview() {
    AppTheme {
        FriendProfileScreen(
            profile = PublicProfile(username = "tom.rando"),
            onBack = {},
            warning = "Trop de profils ouverts d’affilée. Réessaie dans quelques minutes.",
        )
    }
}
