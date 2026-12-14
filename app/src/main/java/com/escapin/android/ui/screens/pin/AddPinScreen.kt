package com.escapin.android.ui.screens.pin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.pin.MAX_PIN_PHOTOS
import com.escapin.android.data.pin.NewPin
import com.escapin.android.data.pin.PinDraft
import com.escapin.android.data.pin.PinVisibility
import com.escapin.android.ui.screens.memory.components.MemoryDatePicker
import com.escapin.android.ui.screens.memory.parseWithWho
import com.escapin.android.ui.screens.pin.components.PhotosRow
import com.escapin.android.ui.screens.pin.components.PinLocationPreview
import com.escapin.android.ui.screens.pin.components.PinPickerDialog
import com.escapin.android.ui.screens.pin.components.AddPinBottomBar
import com.escapin.android.ui.screens.pin.components.AddPinHeader
import com.escapin.android.ui.screens.pin.components.PinFormFields
import com.escapin.android.ui.screens.pin.components.PlaceSearchField
import com.escapin.android.ui.screens.pin.components.SectionTitle
import com.escapin.android.ui.screens.pin.components.VisibilityOption
import com.escapin.android.ui.screens.pin.components.resetPlaceSearch
import com.escapin.android.ui.theme.AppTheme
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
        MemoryDatePicker(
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
        AddPinHeader(onClose = onClose)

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

            PinFormFields(
                title = title,
                onTitleChange = { title = it.take(MaxTitleLength) },
                date = date,
                onDateClick = { showDatePicker = true },
                withWho = withWho,
                onWithWhoChange = { withWho = it },
                description = description,
                onDescriptionChange = { description = it.take(MaxDescriptionLength) },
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

        AddPinBottomBar(
            errorMessage = errorMessage,
            canSubmit = canSubmit,
            loading = loading,
            onSubmit = {
                onSubmit(
                    NewPin(
                        title = title.trim(),
                        description = description.trim().ifEmpty { null },
                        latitude = latitude,
                        longitude = longitude,
                        visibility = visibility,
                        photoUris = photos,
                        date = date,
                        withWho = parseWithWho(withWho),
                    ),
                )
            },
        )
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
