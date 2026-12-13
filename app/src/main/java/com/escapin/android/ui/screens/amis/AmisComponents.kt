package com.escapin.android.ui.screens.amis

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.rememberAsyncImagePainter

import com.escapin.android.R
import com.escapin.android.data.model.Ami
import com.escapin.android.data.model.AmisExemple
import com.escapin.android.data.model.DemandeAmi
import com.escapin.android.data.model.DemandesExemple
import com.escapin.android.ui.components.AppAvatar
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

// Morceaux partagés par les onglets « Mes amis » et « Demandes ».

/**
 * Carte d'une demande d'ami : avatar, nom, « @pseudo · 3 amis en commun » (seulement « @pseudo »
 * tant que le back ne donne pas les amis en commun) et deux boutons. Un clic sur le haut de la
 * carte ([onClick]) ouvre le profil de la personne.
 *
 * Les textes des boutons changent selon l'onglet : « Refuser / Accepter » en haut de Mes amis
 * (maquette), « Supprimer / Ajouter » dans l'onglet Demandes.
 */
@Composable
internal fun DemandeCard(
    demande: DemandeAmi,
    refuserLabel: String,
    accepterLabel: String,
    onRefuser: () -> Unit,
    onAccepter: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val amisEnCommun = demande.amisEnCommun

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, Shapes.medium)
            .border(BorderWidth.thin, colors.borderWarm, Shapes.medium)
            .padding(Spacing.m),
    ) {
        Row(
            modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AvatarAmi(nom = demande.nom, seed = demande.id, url = demande.avatar)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = demande.nom,
                    style = AppTheme.typography.titleMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (amisEnCommun != null) {
                        stringResource(R.string.amis_mutual_friends, "@${demande.pseudo}", amisEnCommun)
                    } else {
                        "@${demande.pseudo}"
                    },
                    style = AppTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(Spacing.l))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            AppButton(
                text = refuserLabel,
                onClick = onRefuser,
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.S,
                modifier = Modifier.width(Sizes.cardButton),
            )
            AppButton(
                text = accepterLabel,
                onClick = onAccepter,
                size = AppButtonSize.S,
                modifier = Modifier.width(Sizes.cardButton),
            )
        }
    }
}

/**
 * Ligne d'un ami : avatar, nom, dernière activité, vignette de l'activité et poubelle.
 *
 * La poubelle ne supprime rien elle-même : elle appelle [onSupprimer], et c'est l'écran qui
 * demande confirmation (voir AmisScreen).
 */
@Composable
internal fun AmiRow(
    ami: Ami,
    maintenant: Long,
    onClick: () -> Unit,
    onSupprimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val activite = ami.activite
    val sousTitre = if (activite != null) {
        stringResource(
            R.string.amis_activity,
            stringResource(R.string.amis_activity_pinned, activite.texte),
            ancienneteTexte(anciennete(activite.quand, maintenant)),
        )
    } else {
        "@${ami.pseudo}"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.s + Spacing.xs), // 12dp : lignes de 72dp comme la maquette
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarAmi(nom = ami.nom, seed = ami.id, url = ami.avatar)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ami.nom,
                style = AppTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sousTitre,
                style = AppTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val photo = activite?.photo
        if (photo != null){
            AsyncImage(
                model = photo,
                contentDescription = null, // le texte de l'activité dit déjà de quoi il s'agit
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(Sizes.friendThumbnail)
                    .clip(Shapes.medium)
                    .background(colors.containerWarm), // visible pendant le chargement
            )
        }
        // IconButton = zone tactile de 48dp, même si l'icône fait 20dp.
        IconButton(onClick = onSupprimer) {
            Icon(
                painter = painterResource(R.drawable.ic_trash),
                contentDescription = stringResource(R.string.amis_remove, ami.nom),
                modifier = Modifier.size(Sizes.iconM),
                tint = colors.textSecondary,
            )
        }
    }
}

/** Avatar d'une ligne : la photo si [url] est fournie, sinon les initiales de [nom]. */
@Composable
internal fun AvatarAmi(nom: String, seed: String, url: String?, modifier: Modifier = Modifier) {
    // Un if, et pas un `?.let { }`, pour que le Painter soit null quand il n'y a pas de photo.
    val photo = if (url != null) rememberAsyncImagePainter(url) else null
    AppAvatar(name = nom, seed = seed, image = photo, modifier = modifier)
}

/** Petit titre de section (« Récemment actifs », « Demandes reçues »). */
@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = AppTheme.typography.labelLarge,
        color = AppTheme.colors.textSecondary,
        modifier = modifier,
    )
}

/** Message affiché quand une liste est vide. */
@Composable
internal fun EmptyText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = AppTheme.typography.bodyMedium,
        color = AppTheme.colors.textSecondary,
        modifier = modifier.padding(vertical = Spacing.l),
    )
}

@Composable
private fun ancienneteTexte(a: Anciennete): String = when (a.unite) {
    Anciennete.Unite.Maintenant -> stringResource(R.string.time_now)
    Anciennete.Unite.Minutes -> stringResource(R.string.time_minutes, a.valeur)
    Anciennete.Unite.Heures -> stringResource(R.string.time_hours, a.valeur)
    Anciennete.Unite.Hier -> stringResource(R.string.time_yesterday)
    Anciennete.Unite.Jours -> stringResource(R.string.time_days, a.valeur)
    Anciennete.Unite.Semaines -> stringResource(R.string.time_weeks, a.valeur)
}

// ─── Logique pure (testée dans AmisTest) ────────────────────

/** Temps écoulé depuis une activité, prêt à être mis en texte (« 2 h », « hier », « 3 j »). */
internal data class Anciennete(val unite: Unite, val valeur: Int = 0) {
    enum class Unite { Maintenant, Minutes, Heures, Hier, Jours, Semaines }
}

private const val MINUTE = 60 * 1000L
private const val HEURE = 60 * MINUTE
private const val JOUR = 24 * HEURE

/**
 * Transforme « il y a N millisecondes » en unité lisible. Une date dans le futur (horloge du
 * téléphone en retard sur le serveur) compte comme « à l'instant ».
 */
internal fun anciennete(quand: Long, maintenant: Long): Anciennete {
    val ecart = maintenant - quand
    return when {
        ecart < MINUTE -> Anciennete(Anciennete.Unite.Maintenant)
        ecart < HEURE -> Anciennete(Anciennete.Unite.Minutes, (ecart / MINUTE).toInt())
        ecart < JOUR -> Anciennete(Anciennete.Unite.Heures, (ecart / HEURE).toInt())
        ecart < 2 * JOUR -> Anciennete(Anciennete.Unite.Hier)
        ecart < 7 * JOUR -> Anciennete(Anciennete.Unite.Jours, (ecart / JOUR).toInt())
        else -> Anciennete(Anciennete.Unite.Semaines, (ecart / (7 * JOUR)).toInt())
    }
}

/** Les amis les plus récemment actifs d'abord ; ceux qui n'ont jamais rien publié à la fin. */
internal fun trierParActivite(amis: List<Ami>): List<Ami> =
    amis.sortedByDescending { it.activite?.quand ?: Long.MIN_VALUE }

/** « @Jules.Surf  » → « Jules.Surf » : enlève les espaces et le « @ » qu'on tape par habitude. */
internal fun normaliserPseudo(saisie: String): String = saisie.trim().removePrefix("@").trim()

// ─── Previews ───────────────────────────────────────────────

@Preview(showBackground = true, name = "Carte de demande")
@Composable
private fun DemandeCardPreview() {
    AppTheme {
        DemandeCard(
            demande = DemandesExemple.first(),
            refuserLabel = "Refuser",
            accepterLabel = "Accepter",
            onRefuser = {},
            onAccepter = {},
            modifier = Modifier.padding(Spacing.m),
        )
    }
}

@Preview(showBackground = true, name = "Ligne d'un ami")
@Composable
private fun AmiRowPreview() {
    AppTheme {
        Column(Modifier.padding(horizontal = Spacing.m)) {
            AmisExemple.forEach { ami ->
                AmiRow(ami = ami, maintenant = System.currentTimeMillis(), onClick = {}, onSupprimer = {})
            }
        }
    }
}
