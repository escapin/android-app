package com.escapin.android.ui.screens.profil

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
import com.escapin.android.data.model.ProfilExemple
import com.escapin.android.data.model.Voyage
import com.escapin.android.ui.components.AppAvatar
import com.escapin.android.ui.components.AppAvatarSize
import com.escapin.android.ui.components.AppChip
import com.escapin.android.ui.components.AppChipVariant
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing
import com.escapin.android.ui.theme.StatNumber

/** Building blocks of the profile screens: banner, avatar, stats, country chips and trip row */

@Composable
internal fun ProfilBanniere(url: String?, modifier: Modifier = Modifier) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .height(Sizes.profilBanner)
            .background(AppTheme.colors.containerWarm),
    )
}

@Composable
internal fun ProfilAvatar(nom: String, seed: String, url: String?, modifier: Modifier = Modifier) {
    // Plain if, so the painter is null when there is no photo
    val photo = if (url != null) rememberAsyncImagePainter(url) else null
    AppAvatar(
        name = nom,
        size = AppAvatarSize.Xl,
        image = photo,
        seed = seed,
        bordered = true,
        modifier = modifier,
    )
}

@Composable
internal fun StatsCard(nbPins: Int, nbPays: Int, nbAmis: Int, modifier: Modifier = Modifier) {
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
        Stat(valeur = nbPins, libelle = pluralStringResource(R.plurals.profil_stat_pins, nbPins), modifier = Modifier.weight(1f))
        StatSeparateur()
        Stat(valeur = nbPays, libelle = stringResource(R.string.profil_stat_countries), modifier = Modifier.weight(1f))
        StatSeparateur()
        Stat(valeur = nbAmis, libelle = pluralStringResource(R.plurals.profil_stat_friends, nbAmis), modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Stat(valeur: Int, libelle: String, modifier: Modifier = Modifier) {
    Column(
        // Screen reader reads the number and label as one phrase
        modifier = modifier.clearAndSetSemantics { contentDescription = "$valeur $libelle" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = valeur.toString(), style = StatNumber, color = AppTheme.colors.primary)
        Text(text = libelle, style = AppTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
    }
}

@Composable
private fun StatSeparateur() {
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
internal fun PaysChips(pays: List<String>, modifier: Modifier = Modifier) {
    val chips = chipsPays(pays)

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        chips.visibles.forEach { nom -> AppChip(text = nom, variant = AppChipVariant.Info) }
        if (chips.reste > 0) {
            AppChip(text = stringResource(R.string.profil_more_countries, chips.reste), variant = AppChipVariant.Info)
        }
    }
}

@Composable
internal fun VoyageRow(voyage: Voyage, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
            model = voyage.photo,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(Sizes.voyageThumbnail)
                .clip(Shapes.small)
                .background(colors.containerWarm),
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(
                text = voyage.titre,
                style = AppTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = pluralStringResource(
                    R.plurals.profil_trip_meta,
                    voyage.nbPins,
                    formatMoisAnnee(voyage.mois),
                    voyage.nbPins,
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
private fun StatsEtPaysPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .background(AppTheme.colors.backgroundWarm)
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            StatsCard(nbPins = 39, nbPays = 9, nbAmis = 24)
            PaysChips(pays = ProfilExemple.pays)
            PaysChips(pays = listOf("Grèce", "Portugal"))
        }
    }
}

@Preview(showBackground = true, name = "Travel range")
@Composable
private fun VoyageRowPreview() {
    AppTheme {
        Column(modifier = Modifier.padding(horizontal = Spacing.screen)) {
            VoyageRow(voyage = ProfilExemple.voyages.first(), onClick = {})
            VoyageRow(voyage = ProfilExemple.voyages.first().copy(nbPins = 1), onClick = {})
        }
    }
}
