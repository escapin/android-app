package com.escapin.android.ui.screens.amis

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.escapin.android.R
import com.escapin.android.data.model.DemandeAmi
import com.escapin.android.ui.theme.Spacing

/** Requests tab as a LazyListScope extension so the header and search stay in place */
internal fun LazyListScope.demandesItems(
    demandes: List<DemandeAmi>,
    onAjouter: (DemandeAmi) -> Unit,
    onSupprimer: (DemandeAmi) -> Unit,
    onClick: (DemandeAmi) -> Unit = {},
) {
    if (demandes.isEmpty()) {
        item { EmptyText(stringResource(R.string.amis_empty_requests)) }
        return
    }

    item { SectionLabel(stringResource(R.string.amis_requests_received), Modifier.padding(bottom = Spacing.s)) }
    items(demandes, key = { it.id }) { demande ->
        DemandeCard(
            demande = demande,
            refuserLabel = stringResource(R.string.amis_request_delete),
            accepterLabel = stringResource(R.string.amis_request_add),
            onRefuser = { onSupprimer(demande) },
            onAccepter = { onAjouter(demande) },
            onClick = { onClick(demande) },
            modifier = Modifier.padding(bottom = Spacing.s),
        )
    }
}
