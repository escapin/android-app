package com.escapin.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Pill shaped button with variants, sizes and a loading state */

enum class AppButtonVariant { Primary, Secondary, White }

enum class AppButtonSize { S, M, L }

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: AppButtonVariant = AppButtonVariant.Primary,
    size: AppButtonSize = AppButtonSize.M,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: Painter? = null,
) {
    val colors = variant.colors(enabled)

    Surface(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Button },
        enabled = enabled && !loading,
        shape = Shapes.pill,
        color = colors.container,
        contentColor = colors.content,
        border = colors.border?.let { BorderStroke(BorderWidth.thin, it) },
    ) {
        Box(
            modifier = Modifier
                .height(size.height())
                .padding(horizontal = size.horizontalPadding()),
            contentAlignment = Alignment.Center,
        ) {
            // Content stays measured but hidden while loading, so the width does not change.
            Row(
                modifier = Modifier.alpha(if (loading) 0f else 1f),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        painter = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(size.iconSize()),
                    )
                }

                Text(
                    text = text,
                    style = size.textStyle(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(size.iconSize()),
                    color = colors.content,
                    strokeWidth = BorderWidth.spinner,
                )
            }
        }
    }
}

private data class AppButtonColors(
    val container: Color,
    val content: Color,
    val border: Color?,
)

@Composable
private fun AppButtonVariant.colors(enabled: Boolean): AppButtonColors {
    val c = AppTheme.colors
    return when (this) {
        AppButtonVariant.Primary ->
            if (enabled) AppButtonColors(c.primary, c.onPrimary, border = null)
            else AppButtonColors(c.disabled, c.onDisabled, border = null)

        AppButtonVariant.Secondary ->
            if (enabled) AppButtonColors(c.secondaryContainer, c.onSecondaryContainer, border = null)
            else AppButtonColors(c.disabled, c.onDisabled, border = null)

        AppButtonVariant.White ->
            if (enabled) AppButtonColors(c.background, c.ink, border = c.border)
            else AppButtonColors(c.background, c.onDisabled, border = c.disabled)
    }
}

private fun AppButtonSize.height(): Dp = when (this) {
    AppButtonSize.S -> Sizes.buttonS
    AppButtonSize.M -> Sizes.buttonM
    AppButtonSize.L -> Sizes.buttonL
}

private fun AppButtonSize.horizontalPadding(): Dp = when (this) {
    AppButtonSize.S, AppButtonSize.M -> Spacing.m
    AppButtonSize.L -> Spacing.l
}

private fun AppButtonSize.iconSize(): Dp = when (this) {
    AppButtonSize.S -> Sizes.iconS
    AppButtonSize.M, AppButtonSize.L -> Sizes.iconM
}

@Composable
private fun AppButtonSize.textStyle(): TextStyle = when (this) {
    AppButtonSize.S, AppButtonSize.M -> AppTheme.typography.labelLarge
    AppButtonSize.L -> AppTheme.typography.titleMedium
}

@Composable
private fun ButtonStatesRow(variant: AppButtonVariant, size: AppButtonSize) {
    val icon = if (size == AppButtonSize.S) painterResource(R.drawable.ic_pencil) else null
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        AppButton(text = "Modifier", onClick = {}, variant = variant, size = size, leadingIcon = icon)
        AppButton(text = "Modifier", onClick = {}, variant = variant, size = size, leadingIcon = icon, enabled = false)
        AppButton(text = "Modifier", onClick = {}, variant = variant, size = size, leadingIcon = icon, loading = true)
    }
}

@Composable
private fun ButtonVariantPreview(variant: AppButtonVariant) {
    AppTheme {
        Column(
            modifier = Modifier
                .background(if (variant == AppButtonVariant.White) AppTheme.colors.surface else AppTheme.colors.background)
                .padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            AppButtonSize.entries.forEach { size -> ButtonStatesRow(variant, size) }
        }
    }
}

@Preview(showBackground = true, name = "Primary - S/M/L - enabled/disabled/loading")
@Composable
private fun AppButtonPrimaryPreview() = ButtonVariantPreview(AppButtonVariant.Primary)

@Preview(showBackground = true, name = "Secondary - S/M/L - enabled/disabled/loading")
@Composable
private fun AppButtonSecondaryPreview() = ButtonVariantPreview(AppButtonVariant.Secondary)

@Preview(showBackground = true, name = "White - S/M/L - enabled/disabled/loading")
@Composable
private fun AppButtonWhitePreview() = ButtonVariantPreview(AppButtonVariant.White)

@Preview(showBackground = true, name = "Examples of mock-ups")
@Composable
private fun AppButtonUsagesPreview() {
    AppTheme {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            AppButton(text = "Se connecter", onClick = {}, size = AppButtonSize.L, modifier = Modifier.fillMaxWidth())
            AppButton(text = "Se connecter", onClick = {}, size = AppButtonSize.L, modifier = Modifier.fillMaxWidth(), loading = true)

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                AppButton(text = "Refuser", onClick = {}, variant = AppButtonVariant.Secondary)
                AppButton(text = "Accepter", onClick = {})
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                AppButton(
                    text = "Partager",
                    onClick = {},
                    variant = AppButtonVariant.Secondary,
                    size = AppButtonSize.S,
                    leadingIcon = painterResource(R.drawable.ic_share),
                )

                AppButton(
                    text = "Modifier le profil",
                    onClick = {},
                    variant = AppButtonVariant.Secondary,
                    size = AppButtonSize.S,
                    leadingIcon = painterResource(R.drawable.ic_pencil),
                )
            }

            AppButton(text = "Déplacer", onClick = {}, variant = AppButtonVariant.White, size = AppButtonSize.S)
        }
    }
}
