package com.escapin.android.ui.screens.pin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.pin.MAX_PIN_PHOTOS
import com.escapin.android.data.pin.NewPin
import com.escapin.android.data.pin.PinDraft
import com.escapin.android.data.pin.PinVisibility
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.screens.pin.components.PhotosRow
import com.escapin.android.ui.screens.pin.components.PinLocationPreview
import com.escapin.android.ui.screens.pin.components.PinPickerDialog
import com.escapin.android.ui.screens.pin.components.PlaceSearchField
import com.escapin.android.ui.screens.pin.components.SectionTitle
import com.escapin.android.ui.screens.pin.components.VisibilityOption
import com.escapin.android.ui.screens.pin.components.resetPlaceSearch
import com.escapin.android.ui.screens.souvenir.DateField
import com.escapin.android.ui.screens.souvenir.SouvenirDatePicker
import com.escapin.android.ui.screens.souvenir.parseAvecQui
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Screen to create a new pin with place, date, photos and visibility */

private const val MaxTitleLength = 100
private const val MaxDescriptionLength = 2000

private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

@Composable
fun AddPinScreen(
    draft: PinDraft,
    onClose: () -> Unit,
    onSubmit: (NewPin) -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    errorMessage: String? = null,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var visibility by rememberSaveable { mutableStateOf(PinVisibility.Friends) }
    var photos by rememberSaveable { mutableStateOf(draft.photoUris) }
    var latitude by rememberSaveable { mutableDoubleStateOf(draft.latitude) }
    var longitude by rememberSaveable { mutableDoubleStateOf(draft.longitude) }
    var picking by rememberSaveable { mutableStateOf(!draft.located) }
    var date by rememberSaveable { mutableStateOf(draft.date ?: today()) }
    var withWho by rememberSaveable { mutableStateOf("") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var suggested by rememberSaveable { mutableStateOf("") }
    var autoTitle by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current

    // Pre-fills the title with the place name until the user edits it
    LaunchedEffect(latitude, longitude, picking) {
        if (picking || (title.isNotEmpty() && title != autoTitle)) return@LaunchedEffect
        val name = placeName(context, latitude, longitude)?.take(MaxTitleLength) ?: ""
        if (title.isEmpty() || title == autoTitle) {
            title = name
            autoTitle = name
        }
    }

    LaunchedEffect(Unit) {
        resetPlaceSearch()
    }

    val pickPhotos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        photos = (photos + uris.map { it.toString() }).distinct().take(MAX_PIN_PHOTOS)
    }
    val imagesOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    val canSubmit = title.isNotBlank()

    if (picking) {
        PinPickerDialog(
            latitude = latitude,
            longitude = longitude,
            onDismiss = { picking = false },
            onConfirm = { lat, lon, place ->
                if (place != null) {
                    title = place.name.take(MaxTitleLength)
                    suggested = title
                    autoTitle = ""

                } else if (title == suggested && (lat != latitude || lon != longitude)) {
                    title = ""
                }

                latitude = lat
                longitude = lon
                picking = false
            },
        )
    }

    if (showDatePicker) {
        SouvenirDatePicker(
            isoDate = date,
            onConfirm = { date = it; showDatePicker = false },
            onDismiss = { showDatePicker = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm)
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = Spacing.s, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Box(
                modifier = Modifier
                    .size(Sizes.iconButton)
                    .clip(Shapes.circle)
                    .clickable(role = Role.Button, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.add_pin_close),
                    modifier = Modifier.size(Sizes.iconL),
                    tint = colors.ink,
                )
            }

            Text(
                text = stringResource(R.string.add_pin_title),
                style = typography.titleLarge,
                color = colors.ink,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            PlaceSearchField(latitude, longitude, onPick = { place ->
                latitude = place.latitude
                longitude = place.longitude
                title = place.name.take(MaxTitleLength)
                suggested = title
                autoTitle = ""
            })

            PinLocationPreview(latitude = latitude, longitude = longitude, onMove = { picking = true })

            AppTextField(
                value = title,
                onValueChange = { title = it.take(MaxTitleLength) },
                label = stringResource(R.string.add_pin_place_label),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
            )

            DateField(isoDate = date, onClick = { showDatePicker = true })

            AppTextField(
                value = withWho,
                onValueChange = { withWho = it },
                label = stringResource(R.string.souvenir_field_with),
                placeholder = stringResource(R.string.souvenir_field_with_placeholder),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )

            AppTextField(
                value = description,
                onValueChange = { description = it.take(MaxDescriptionLength) },
                label = stringResource(R.string.add_pin_memory_label),
                placeholder = stringResource(R.string.add_pin_memory_placeholder),
                singleLine = false,
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            SectionTitle(stringResource(R.string.add_pin_photos))
            PhotosRow(
                photos = photos,
                canAddMore = photos.size < MAX_PIN_PHOTOS,
                onAdd = { pickPhotos.launch(imagesOnly) },
                onRemove = { uri -> photos = photos - uri },
            )

            SectionTitle(stringResource(R.string.add_pin_visibility))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                VisibilityOption(PinVisibility.Friends, R.string.add_pin_visibility_friends, visibility) { visibility = it }
                VisibilityOption(PinVisibility.Private, R.string.add_pin_visibility_private, visibility) { visibility = it }
                VisibilityOption(PinVisibility.Public, R.string.add_pin_visibility_public, visibility) { visibility = it }
            }

            Spacer(Modifier.height(Spacing.s))
        }

        Surface(color = colors.navBar) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BorderWidth.thin)
                        .background(colors.borderWarm),
                )

                Column(
                    modifier = Modifier
                        .padding(horizontal = Spacing.screen, vertical = Spacing.m)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            style = typography.bodySmall,
                            color = colors.error,
                        )
                    }

                    AppButton(
                        text = stringResource(R.string.add_pin_submit),
                        onClick = {
                            onSubmit(
                                NewPin(
                                    title = title.trim(),
                                    description = description.trim().ifEmpty { null },
                                    latitude = latitude,
                                    longitude = longitude,
                                    visibility = visibility,
                                    photoUris = photos,
                                    date = date,
                                    withWho = parseAvecQui(withWho),
                                ),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        size = AppButtonSize.L,
                        enabled = canSubmit,
                        loading = loading,
                        leadingIcon = painterResource(R.drawable.ic_plus),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Add pin")
@Composable
private fun AddPinScreenPreview() {
    AppTheme {
        AddPinScreen(
            draft = PinDraft(43.3183, -1.9812, located = true),
            onClose = {},
            onSubmit = {},
        )
    }
}
