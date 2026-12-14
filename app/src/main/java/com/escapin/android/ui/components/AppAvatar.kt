package com.escapin.android.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Round user avatar showing a photo or colored initials */

enum class AppAvatarSize { Xs, S, M, Xl }

@Composable
fun AppAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: AppAvatarSize = AppAvatarSize.M,
    image: Painter? = null,
    seed: String = name,
    bordered: Boolean = false,
) {
    val palette = avatarPalette()
    val colors = palette[avatarColorIndex(seed, palette.size)]

    Box(
        modifier = modifier
            .size(size.diameter())
            .clip(Shapes.circle)
            .background(colors.container)
            .then(
                if (bordered) Modifier.border(
                    BorderWidth.avatar,
                    AppTheme.colors.background,
                    Shapes.circle
                ) else Modifier
            )
            .clearAndSetSemantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                painter = image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )

        } else {
            Text(
                text = avatarInitials(name),
                style = size.textStyle(),
                color = colors.content,
                maxLines = 1,
            )
        }
    }
}

/** Stable index for seed: hashCode is the same on every device, floorMod avoids negatives */
internal fun avatarColorIndex(seed: String, count: Int): Int {
    require(count > 0) { "count doit être > 0" }
    return Math.floorMod(seed.hashCode(), count)
}

internal fun avatarInitials(name: String): String {
    return name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        // First Unicode code point, so an emoji is not cut in half.
        .joinToString("") { word ->
            word.substring(0, Character.charCount(word.codePointAt(0))).uppercase()
        }
}
private data class AppAvatarColors(val container: Color, val content: Color)

@Composable
private fun avatarPalette(): List<AppAvatarColors> {
    val c = AppTheme.colors
    return listOf(
        AppAvatarColors(c.accent, c.onAccent),
        AppAvatarColors(c.primary, c.onPrimary),
        AppAvatarColors(c.secondaryContainer, c.onSecondaryContainer),
    )
}

private fun AppAvatarSize.diameter(): Dp = when (this) {
    AppAvatarSize.Xs -> Sizes.avatarXs
    AppAvatarSize.S -> Sizes.avatarS
    AppAvatarSize.M -> Sizes.avatarM
    AppAvatarSize.Xl -> Sizes.avatarXl
}

@Composable
private fun AppAvatarSize.textStyle(): TextStyle = when (this) {
    AppAvatarSize.Xs -> AppTheme.typography.labelSmall
    AppAvatarSize.S -> AppTheme.typography.labelMedium
    AppAvatarSize.M -> AppTheme.typography.titleMedium
    AppAvatarSize.Xl -> AppTheme.typography.headlineSmall
}

@Preview(showBackground = true, name = "Initials - Sizes x Colours")
@Composable
private fun AppAvatarInitialsPreview() {
    AppTheme {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            listOf("Tamara Andorine", "Jules", "Carine Lecomte").forEach { name ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppAvatarSize.entries.forEach { size -> AppAvatar(name = name, size = size) }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Image / bordered XL")
@Composable
private fun AppAvatarImagePreview() {
    AppTheme {
        Row(
            modifier = Modifier
                .background(AppTheme.colors.surface)
                .padding(Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val photo = ColorPainter(AppTheme.colors.pinFriends)
            AppAvatarSize.entries.forEach { size -> AppAvatar(name = "Jules Surf", size = size, image = photo) }
            AppAvatar(name = "Tamara Andorine", size = AppAvatarSize.Xl, bordered = true)
            AppAvatar(name = "Jules Surf", size = AppAvatarSize.Xl, image = photo, bordered = true)
        }
    }
}
