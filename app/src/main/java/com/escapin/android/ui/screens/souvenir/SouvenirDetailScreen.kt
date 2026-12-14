package com.escapin.android.ui.screens.souvenir

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.escapin.android.R
import com.escapin.android.data.model.Souvenir
import com.escapin.android.data.model.SouvenirExemple
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.components.AppChip
import com.escapin.android.ui.components.AppChipVariant
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Elevation
import com.escapin.android.ui.theme.Radius
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing
import java.text.SimpleDateFormat
import java.util.Locale

/** Souvenir detail screen: photo, title, place, date, people, description, gallery and buttons */

@Composable
fun SouvenirDetailScreen(
    souvenir: Souvenir,
    onBack: () -> Unit,
    onToggleFavori: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    onPhotoClick: (url: String) -> Unit = {},
) {
    val colors = AppTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm)
            .verticalScroll(rememberScrollState()),
    ) {
        AsyncImage(
            model = souvenir.couverture,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.souvenirCover)
                .background(colors.containerWarm),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Sizes.souvenirCover - Radius.l)
                .clip(Shapes.sheet)
                .background(colors.backgroundWarm)
                .padding(horizontal = Spacing.screen, vertical = Spacing.l),
        ) {
            SouvenirInfos(souvenir)

            if (souvenir.photos.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.m))
                SouvenirGalerie(photos = souvenir.photos, onPhotoClick = onPhotoClick)
            }

            Spacer(Modifier.height(Spacing.l))
            SouvenirActions(onEdit = onEdit, onShare = onShare)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                // App is edge-to-edge, so buttons must stay below the status bar
                .statusBarsPadding()
                .padding(Spacing.m),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RoundIconButton(
                icon = R.drawable.ic_chevron_left,
                contentDescription = stringResource(R.string.souvenir_back),
                onClick = onBack,
                tint = colors.ink,
            )
            if (onToggleFavori != null) {
                RoundIconButton(
                    icon = if (souvenir.favori) R.drawable.ic_heart_filled else R.drawable.ic_heart,
                    contentDescription = stringResource(
                        if (souvenir.favori) R.string.souvenir_favorite_remove else R.string.souvenir_favorite_add,
                    ),
                    onClick = onToggleFavori,
                    tint = colors.primary,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SouvenirInfos(souvenir: Souvenir) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography

    Column {
        Text(
            text = souvenir.titre,
            style = typography.headlineSmall,
            color = colors.ink,
        )

        // Le lieu est facultatif côté back : pas de ligne vide avec juste l'icône.
        if (souvenir.lieu.isNotBlank()) {
            Spacer(Modifier.height(Spacing.xs))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_map_pin),
                    contentDescription = null,
                    modifier = Modifier.size(Sizes.iconS),
                    tint = colors.primary,
                )
                Text(
                    text = souvenir.lieu,
                    style = typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        Spacer(Modifier.height(Spacing.s))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            AppChip(text = formatDateSouvenir(souvenir.date), variant = AppChipVariant.Info)

            if (souvenir.avecQui.isNotEmpty()) {
                AppChip(
                    text = stringResource(R.string.souvenir_with, souvenir.avecQui.joinToString(", ")),
                    variant = AppChipVariant.Info,
                )
            }
        }

        // La description aussi est facultative.
        if (souvenir.description.isNotBlank()) {
            Spacer(Modifier.height(Spacing.m))

            Text(
                text = souvenir.description,
                style = typography.bodyMedium,
                color = colors.ink,
            )
        }
    }
}

@Composable
private fun SouvenirGalerie(photos: List<String>, onPhotoClick: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        items(photos) { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(Sizes.souvenirPhoto)
                    .clip(Shapes.medium)
                    .background(AppTheme.colors.containerWarm)
                    .clickable { onPhotoClick(url) },
            )
        }
    }
}

@Composable
private fun SouvenirActions(onEdit: (() -> Unit)?, onShare: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        if (onEdit != null) {
            AppButton(
                text = stringResource(R.string.souvenir_edit),
                onClick = onEdit,
                variant = AppButtonVariant.Secondary,
                leadingIcon = painterResource(R.drawable.ic_pencil),
                modifier = Modifier.weight(1f),
            )
        }
        AppButton(
            text = stringResource(R.string.souvenir_share),
            onClick = onShare,
            variant = AppButtonVariant.Primary,
            leadingIcon = painterResource(R.drawable.ic_share),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun RoundIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(Sizes.iconButton),
        shape = Shapes.circle,
        color = AppTheme.colors.background,
        shadowElevation = Elevation.card,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                modifier = Modifier.size(Sizes.iconM),
                tint = tint,
            )
        }
    }
}

// SimpleDateFormat instead of java.time because the app supports API 24
internal fun formatDateSouvenir(isoDate: String): String {
    val date = try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(isoDate)
    } catch (e: java.text.ParseException) {
        null
    } ?: return isoDate

    return SimpleDateFormat("d MMMM yyyy", Locale.FRENCH).format(date)
}

fun partagerSouvenir(context: Context, souvenir: Souvenir) {
    val texte = if (souvenir.lieu.isNotBlank()) {
        context.getString(R.string.souvenir_share_text, souvenir.titre, souvenir.lieu)
    } else {
        context.getString(R.string.souvenir_share_text_no_place, souvenir.titre)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texte)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.souvenir_share)))
}

// ─── Previews ───────────────────────────────────────────────

@Preview(showBackground = true, showSystemUi = true, name = "Souvenir")
@Composable
private fun SouvenirDetailScreenPreview() {
    AppTheme {
        SouvenirDetailScreen(
            souvenir = SouvenirExemple,
            onBack = {},
            onToggleFavori = {},
            onEdit = {},
            onShare = {},
        )
    }
}

@Preview(showBackground = true, name = "Read only, with no place or description")
@Composable
private fun SouvenirDetailScreenLectureSeulePreview() {
    AppTheme {
        SouvenirDetailScreen(
            souvenir = SouvenirExemple.copy(lieu = "", description = ""),
            onBack = {},
            onToggleFavori = null,
            onEdit = null,
            onShare = {},
        )
    }
}

@Preview(showBackground = true, name = "Not a favourite, with no photos or friends")
@Composable
private fun SouvenirDetailScreenMinimalPreview() {
    AppTheme {
        SouvenirDetailScreen(
            souvenir = SouvenirExemple.copy(favori = false, photos = emptyList(), avecQui = emptyList()),
            onBack = {},
            onToggleFavori = {},
            onEdit = {},
            onShare = {},
        )
    }
}
