package com.escapin.android.ui.screens.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Shared pieces of the auth screen: header, divider and social buttons */

// Toggle and main button width in the mockups (about 60% of the screen).
internal const val NarrowWidthFraction = 0.6f

@Composable
internal fun AuthHeader(modifier: Modifier = Modifier) {
    val background = AppTheme.colors.backgroundWarm

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(Sizes.authHeader),
    ) {
        Image(
            painter = painterResource(R.drawable.bg_auth_map),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.7f),
            contentScale = ContentScale.Crop,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to background)),
        )

        Image(
            painter = painterResource(R.drawable.logo_escapin),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = Spacing.m)
                .height(Sizes.logo),
        )
    }
}

@Composable
internal fun OrDivider(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(Modifier.weight(1f), thickness = BorderWidth.focus, color = colors.border)
        Text(
            text = stringResource(R.string.auth_or),
            modifier = Modifier.padding(horizontal = Spacing.s),
            style = AppTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
        HorizontalDivider(Modifier.weight(1f), thickness = BorderWidth.focus, color = colors.border)
    }
}

@Composable
internal fun SocialSignInButtons(
    onGoogleClick: () -> Unit,
    onGitHubClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        SocialButton(
            onClick = onGoogleClick,
            container = colors.surface,
            border = BorderStroke(BorderWidth.focus, Brush.sweepGradient(colors.google)),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_google),
                contentDescription = stringResource(R.string.auth_google),
                modifier = Modifier.size(Sizes.iconL),
            )
        }

        SocialButton(
            onClick = onGitHubClick,
            container = colors.github,
            border = null,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_github),
                contentDescription = stringResource(R.string.auth_github),
                modifier = Modifier.size(Sizes.iconL),
                tint = colors.onPrimary,
            )
        }
    }
}

@Composable
private fun RowScope.SocialButton(
    onClick: () -> Unit,
    container: Color,
    border: BorderStroke?,
    icon: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .height(Sizes.buttonM),
        shape = Shapes.pill,
        color = container,
        border = border,
    ) {
        Box(contentAlignment = Alignment.Center) { icon() }
    }
}


@Preview(showBackground = true, name = "Auth Header")
@Composable
private fun AuthHeaderPreview() {
    AppTheme {
        AuthHeader(
            modifier = Modifier.background(AppTheme.colors.backgroundWarm)
        )
    }
}

@Preview(showBackground = true, name = "Auth Block Combined")
@Composable
private fun AuthDividerAndSocialPreview() {
    AppTheme {
        Column (
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.backgroundWarm)
                .padding(horizontal = Spacing.l, vertical = Spacing.m)
        ) {
            OrDivider()
            SocialSignInButtons(
                onGoogleClick = {},
                onGitHubClick = {},
                modifier = Modifier.padding(top = Spacing.m)
            )
        }
    }
}
