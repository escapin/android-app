package com.escapin.android.ui.screens.souvenir

import android.content.Context
import android.content.Intent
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

/**
 * Page détail d'un souvenir (maquette « Souvenir ») : grande photo, titre, lieu, date, personnes
 * présentes, description, galerie et boutons Modifier / Partager.
 *
 * Comme [com.escapin.android.ui.screens.auth.SignInScreen], l'écran ne fait qu'afficher [souvenir] :
 * chargement, favori, navigation et partage sont remontés via les callbacks.
 *
 * [onToggleFavori] ou [onEdit] à `null` : le cœur ou le bouton « Modifier » n'est pas affiché
 * (le back ne permet pas encore de modifier un souvenir, voir SouvenirRoute).
 *
 * La barre du bas n'est pas dedans : elle est commune à plusieurs écrans et se place dans le
 * `Scaffold` qui entoure celui-ci (voir MainActivity).
 */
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

    // Box = éléments empilés : photo, puis feuille crème, puis boutons ronds par-dessus.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm)
            .verticalScroll(rememberScrollState()),
    ) {
        AsyncImage(
            model = souvenir.couverture,
            contentDescription = null, // photo décorative : le titre dit déjà de quoi il s'agit
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.souvenirCover)
                // Visible pendant le chargement de la photo (et dans la Preview).
                .background(colors.containerWarm),
        )

        // Feuille crème : commence Radius.l avant la fin de la photo pour la chevaucher.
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

        // Dernier dans la Box = dessiné au-dessus de la photo.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // L'app est edge-to-edge : sans ça, les boutons passent sous l'heure et la batterie.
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

// ─── Sections de la page ────────────────────────────────────

/** Titre, lieu, chips (date, personnes) et description. */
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

        // FlowRow : les chips passent à la ligne s'il n'y a plus de place.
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

/** Ligne de photos qui défile horizontalement. */
@Composable
private fun SouvenirGalerie(photos: List<String>, onPhotoClick: (String) -> Unit) {
    // LazyRow ne dessine que les photos visibles : rapide même avec 50 photos.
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

/** Boutons « Modifier » et « Partager », de même largeur. Sans [onEdit], « Partager » prend toute la largeur. */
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

/** Bouton rond blanc posé sur la photo (retour, favori). Aussi utilisé par SouvenirEditScreen. */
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

// ─── Logique pure (testée dans SouvenirDateTest) ────────────

/**
 * `2026-08-12` → `12 août 2026`. Rend la chaîne telle quelle si elle n'est pas au format ISO,
 * plutôt que de faire planter l'écran.
 *
 * SimpleDateFormat plutôt que java.time : java.time demande Android 8 (API 26) et l'app
 * démarre à l'API 24.
 */
internal fun formatDateSouvenir(isoDate: String): String {
    val date = try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(isoDate)
    } catch (e: java.text.ParseException) {
        null
    } ?: return isoDate
    return SimpleDateFormat("d MMMM yyyy", Locale.FRENCH).format(date)
}

/** Ouvre la liste des applis de partage d'Android (Messages, WhatsApp…) avec le souvenir. */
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
// Les photos viennent d'Internet : la Preview affiche des rectangles crème à leur place.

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

@Preview(showBackground = true, name = "Lecture seule, sans lieu ni description")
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

@Preview(showBackground = true, name = "Pas favori, sans photos ni amis")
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
