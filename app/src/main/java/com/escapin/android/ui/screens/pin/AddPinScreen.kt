package com.escapin.android.ui.screens.pin

import com.escapin.android.ui.screens.souvenir.DateField
import com.escapin.android.ui.screens.souvenir.SouvenirDatePicker
import com.escapin.android.ui.screens.souvenir.parseAvecQui
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.sp
import com.escapin.android.data.pin.PinDraft
import kotlinx.coroutines.launch
import org.maplibre.compose.camera.CameraUpdate
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.escapin.android.R
import com.escapin.android.data.pin.MAX_PIN_PHOTOS
import com.escapin.android.data.pin.NewPin
import com.escapin.android.data.pin.PinVisibility
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.components.AppChip
import com.escapin.android.ui.components.AppChipVariant
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Radius
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position

private const val MAP_STYLE_ASSET = "map_style.json" // même style que MapScreen
private const val PREVIEW_ZOOM = 14.0
private const val MaxTitleLength = 100
private val PreviewHeight = 150.dp
private val PreviewShape = RoundedCornerShape(Radius.l)
private val PinWidth = 28.dp
private val PinHeight = 38.dp

private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

/** Add pin screen */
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

    // Pré-remplit le nom tant que l'utilisateur ne l'a pas modifié.
    LaunchedEffect(latitude, longitude, picking) {
        if (picking || (title.isNotEmpty() && title != autoTitle)) return@LaunchedEffect
        val name = placeName(context, latitude, longitude)?.take(MaxTitleLength) ?: ""
        if (title.isEmpty() || title == autoTitle) {
            title = name
            autoTitle = name
        }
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
                    title = "" // le pin a bougé : on recherche le nouveau nom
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
                onValueChange = { description = it },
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
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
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

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = AppTheme.typography.titleMedium,
        color = AppTheme.colors.ink,
    )
}

@Composable
private fun VisibilityOption(
    value: PinVisibility,
    labelRes: Int,
    selected: PinVisibility,
    onSelect: (PinVisibility) -> Unit,
) {
    AppChip(
        text = stringResource(labelRes),
        variant = AppChipVariant.Choice,
        selected = value == selected,
        onClick = { onSelect(value) },
    )
}

/** Small map */
@Composable
private fun PinLocationPreview(
    latitude: Double,
    longitude: Double,
    onMove: () -> Unit,
) {
    val colors = AppTheme.colors
    if (LocalInspectionMode.current) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PreviewHeight)
                .clip(PreviewShape)
                .background(colors.containerWarm),
        )
        return
    }
    val context = LocalContext.current
    val styleJson = remember {
        context.assets.open(MAP_STYLE_ASSET).bufferedReader().use { it.readText() }
    }
    val mapState = rememberMapState(
        baseStyle = BaseStyle.Json(styleJson),
        initialCameraPosition = CameraPosition(
            center = Position(longitude = longitude, latitude = latitude),
            zoom = PREVIEW_ZOOM,
        ),
    ) {}

    // Suit une position venue de la recherche.
    LaunchedEffect(latitude, longitude) {
        mapState.animateCamera(CameraUpdate(center = Position(longitude = longitude, latitude = latitude)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(PreviewHeight)
            .clip(PreviewShape)
            .border(BorderWidth.thin, colors.borderWarm, PreviewShape),
    ) {
        MaplibreMap(
            modifier = Modifier.fillMaxSize(),
            state = mapState,
            overlay = {}, // crédit discret ci-dessous à la place du bandeau
        )

        Box(Modifier.fillMaxSize().clickable(onClick = onMove))
        MapCredit(Modifier.align(Alignment.BottomStart))

        Image(
            painter = painterResource(R.drawable.ic_pin_mine),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -(PinHeight / 2))
                .size(PinWidth, PinHeight),
        )

        AppButton(
            text = stringResource(R.string.add_pin_move),
            onClick = onMove,
            modifier = Modifier.align(Alignment.BottomEnd).padding(Spacing.m),
            variant = AppButtonVariant.White,
        )
    }
}

@Composable
private fun PhotosRow(
    photos: List<String>,
    canAddMore: Boolean,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    val colors = AppTheme.colors
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        items(photos, key = { it }) { uri ->
            Box(modifier = Modifier.size(Sizes.souvenirPhoto)) {
                AsyncImage(
                    model = uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(Shapes.medium)
                        .background(colors.containerWarm),
                )
                Surface(
                    onClick = { onRemove(uri) },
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
                            contentDescription = stringResource(R.string.add_pin_photo_remove),
                            modifier = Modifier.size(Sizes.iconS),
                            tint = colors.ink,
                        )
                    }
                }
            }
        }
        if (canAddMore) {
            item {
                Box(
                    modifier = Modifier
                        .size(Sizes.souvenirPhoto)
                        .clip(Shapes.medium)
                        .border(BorderWidth.focus, colors.accent, Shapes.medium)
                        .clickable(role = Role.Button, onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = stringResource(R.string.add_pin_photo_add),
                        modifier = Modifier.size(Sizes.iconL),
                        tint = colors.accent,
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
