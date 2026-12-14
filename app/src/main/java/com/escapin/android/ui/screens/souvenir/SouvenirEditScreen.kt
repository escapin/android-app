package com.escapin.android.ui.screens.souvenir

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.escapin.android.R
import com.escapin.android.data.model.Souvenir
import com.escapin.android.data.model.SouvenirExemple
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Radius
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Edit souvenir screen: fields are a working copy, only saved when the user taps save */

@Composable
fun SouvenirEditScreen(
    souvenir: Souvenir,
    onSave: (Souvenir) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography

    var titre by rememberSaveable { mutableStateOf(souvenir.titre) }
    var lieu by rememberSaveable { mutableStateOf(souvenir.lieu) }
    var date by rememberSaveable { mutableStateOf(souvenir.date) }
    var avecQui by rememberSaveable { mutableStateOf(souvenir.avecQui.joinToString(", ")) }
    var description by rememberSaveable { mutableStateOf(souvenir.description) }
    var couverture by rememberSaveable { mutableStateOf(souvenir.couverture) }
    var photos by remember { mutableStateOf(souvenir.photos) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Title is the only required field
    val titreInvalide = titre.isBlank()

    val choisirCouverture = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) couverture = uri.toString()
    }
    val ajouterPhotos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        photos = photos + uris.map { it.toString() }
    }
    val imagesSeulement = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm)
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        AsyncImage(
            model = couverture,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.souvenirCover)
                .background(colors.containerWarm),
        )

        AppButton(
            text = stringResource(R.string.souvenir_change_cover),
            onClick = { choisirCouverture.launch(imagesSeulement) },
            variant = AppButtonVariant.White,
            size = AppButtonSize.S,
            leadingIcon = painterResource(R.drawable.ic_image),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    top = Sizes.souvenirCover - Radius.l - Spacing.s - Sizes.buttonS,
                    end = Spacing.m
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Sizes.souvenirCover - Radius.l)
                .clip(Shapes.sheet)
                .background(colors.backgroundWarm)
                .padding(horizontal = Spacing.screen, vertical = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                text = stringResource(R.string.souvenir_edit_title),
                style = typography.headlineSmall,
                color = colors.ink,
            )

            AppTextField(
                value = titre,
                onValueChange = { titre = it },
                label = stringResource(R.string.souvenir_field_title),
                isError = titreInvalide,
                errorMessage = stringResource(R.string.souvenir_title_required),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = lieu,
                onValueChange = { lieu = it },
                label = stringResource(R.string.souvenir_field_place),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )

            DateField(
                isoDate = date,
                onClick = { showDatePicker = true },
            )

            AppTextField(
                value = avecQui,
                onValueChange = { avecQui = it },
                label = stringResource(R.string.souvenir_field_with),
                placeholder = stringResource(R.string.souvenir_field_with_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = description,
                onValueChange = { description = it },
                label = stringResource(R.string.souvenir_field_description),
                singleLine = false,
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            Text(
                text = stringResource(R.string.souvenir_photos),
                style = typography.titleMedium,
                color = colors.ink,
            )

            PhotosEditables(
                photos = photos,
                onAdd = { ajouterPhotos.launch(imagesSeulement) },
                onRemove = { url -> photos = photos - url },
            )

            Spacer(Modifier.height(Spacing.s))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                AppButton(
                    text = stringResource(R.string.souvenir_cancel),
                    onClick = onCancel,
                    variant = AppButtonVariant.Secondary,
                    modifier = Modifier.weight(1f),
                )

                AppButton(
                    text = stringResource(R.string.souvenir_save),
                    onClick = {
                        onSave(
                            souvenir.copy(
                                titre = titre.trim(),
                                lieu = lieu.trim(),
                                date = date,
                                avecQui = parseAvecQui(avecQui),
                                description = description.trim(),
                                couverture = couverture,
                                photos = photos,
                            ),
                        )
                    },
                    variant = AppButtonVariant.Primary,
                    enabled = !titreInvalide,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(Spacing.m),
        ) {
            RoundIconButton(
                icon = R.drawable.ic_chevron_left,
                contentDescription = stringResource(R.string.souvenir_back),
                onClick = onCancel,
                tint = colors.ink,
            )
        }
    }

    if (showDatePicker) {
        SouvenirDatePicker(
            isoDate = date,
            onConfirm = { nouvelleDate ->
                date = nouvelleDate
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
internal fun DateField(isoDate: String, onClick: () -> Unit) {
    Box {
        AppTextField(
            value = formatDateSouvenir(isoDate),
            onValueChange = {},
            label = stringResource(R.string.souvenir_field_date),
        )

        // Transparent layer on top catches the click so the keyboard never opens
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(Shapes.medium)
                .clickable(role = Role.Button, onClick = onClick),
        )

        Icon(
            painter = painterResource(R.drawable.ic_calendar),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = Spacing.m)
                .size(Sizes.iconM),
            tint = AppTheme.colors.textSecondary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SouvenirDatePicker(
    isoDate: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = isoDateToMillis(isoDate))

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) onConfirm(millisToIsoDate(millis)) else onDismiss()
                },
            ) {
                Text(stringResource(R.string.date_picker_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.souvenir_cancel))
            }
        },
    ) {
        DatePicker(state = state)
    }
}

@Composable
private fun PhotosEditables(
    photos: List<String>,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    val colors = AppTheme.colors

    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        items(photos) { url ->
            Box(modifier = Modifier.size(Sizes.souvenirPhoto)) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .clip(Shapes.medium)
                        .background(colors.containerWarm),
                )

                Surface(
                    onClick = { onRemove(url) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Spacing.xs)
                        .size(Sizes.avatarXs),
                    shape = Shapes.circle,
                    color = colors.background,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.souvenir_remove_photo),
                            modifier = Modifier.size(Sizes.iconS),
                            tint = colors.ink,
                        )
                    }
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .size(Sizes.souvenirPhoto)
                    .clip(Shapes.medium)
                    .border(BorderWidth.thin, colors.border, Shapes.medium)
                    .background(colors.surface)
                    .clickable(role = Role.Button, onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = stringResource(R.string.souvenir_add_photo),
                    modifier = Modifier.size(Sizes.iconL),
                    tint = colors.primary,
                )
            }
        }
    }
}

internal fun parseAvecQui(texte: String): List<String> {
    return texte.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

// Calendar uses UTC midnight milliseconds, so stay in UTC to avoid a one-day shift
private fun isoUtcFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
    isLenient = false
}

internal fun isoDateToMillis(isoDate: String): Long? {
    try {
        return isoUtcFormat().parse(isoDate)?.time

    } catch (e: ParseException) {
        return null
    }
}

internal fun millisToIsoDate(millis: Long): String = isoUtcFormat().format(Date(millis))

@Preview(showBackground = true, showSystemUi = true, name = "Edit the souvenir")
@Composable
private fun SouvenirEditScreenPreview() {
    AppTheme {
        SouvenirEditScreen(souvenir = SouvenirExemple, onSave = {}, onCancel = {})
    }
}

@Preview(showBackground = true, name = "Empty title (error)")
@Composable
private fun SouvenirEditScreenErrorPreview() {
    AppTheme {
        SouvenirEditScreen(souvenir = SouvenirExemple.copy(titre = ""), onSave = {}, onCancel = {})
    }
}
