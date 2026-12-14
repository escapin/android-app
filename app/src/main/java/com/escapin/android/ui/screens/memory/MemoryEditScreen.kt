package com.escapin.android.ui.screens.memory

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.escapin.android.R
import com.escapin.android.data.model.Memory
import com.escapin.android.data.model.SampleMemory
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.components.RoundIconButton
import com.escapin.android.ui.screens.memory.components.DateField
import com.escapin.android.ui.screens.memory.components.EditablePhotos
import com.escapin.android.ui.screens.memory.components.MemoryDatePicker
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Radius
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Edit memory screen: fields are a working copy, only saved when the user taps save */

@Composable
fun MemoryEditScreen(
    memory: Memory,
    onSave: (Memory) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography

    var title by rememberSaveable { mutableStateOf(memory.title) }
    var place by rememberSaveable { mutableStateOf(memory.place) }
    var date by rememberSaveable { mutableStateOf(memory.date) }
    var withWho by rememberSaveable { mutableStateOf(memory.withWho.joinToString(", ")) }
    var description by rememberSaveable { mutableStateOf(memory.description) }
    var cover by rememberSaveable { mutableStateOf(memory.cover) }
    var photos by remember { mutableStateOf(memory.photos) }
    var showDatePicker by remember { mutableStateOf(false) }

    val titleInvalid = title.isBlank()

    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) cover = uri.toString()
    }
    val addPhotos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        photos = photos + uris.map { it.toString() }
    }
    val imagesOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm)
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        AsyncImage(
            model = cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.memoryCover)
                .background(colors.containerWarm),
        )

        AppButton(
            text = stringResource(R.string.memory_change_cover),
            onClick = { pickCover.launch(imagesOnly) },
            variant = AppButtonVariant.White,
            size = AppButtonSize.S,
            leadingIcon = painterResource(R.drawable.ic_image),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    top = Sizes.memoryCover - Radius.l - Spacing.s - Sizes.buttonS,
                    end = Spacing.m
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Sizes.memoryCover - Radius.l)
                .clip(Shapes.sheet)
                .background(colors.backgroundWarm)
                .padding(horizontal = Spacing.screen, vertical = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                text = stringResource(R.string.memory_edit_title),
                style = typography.headlineSmall,
                color = colors.ink,
            )

            AppTextField(
                value = title,
                onValueChange = { title = it },
                label = stringResource(R.string.memory_field_title),
                isError = titleInvalid,
                errorMessage = stringResource(R.string.memory_title_required),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = place,
                onValueChange = { place = it },
                label = stringResource(R.string.memory_field_place),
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
                value = withWho,
                onValueChange = { withWho = it },
                label = stringResource(R.string.memory_field_with),
                placeholder = stringResource(R.string.memory_field_with_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = description,
                onValueChange = { description = it },
                label = stringResource(R.string.memory_field_description),
                singleLine = false,
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            Text(
                text = stringResource(R.string.memory_photos),
                style = typography.titleMedium,
                color = colors.ink,
            )

            EditablePhotos(
                photos = photos,
                onAdd = { addPhotos.launch(imagesOnly) },
                onRemove = { url -> photos = photos - url },
            )

            Spacer(Modifier.height(Spacing.s))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                AppButton(
                    text = stringResource(R.string.memory_cancel),
                    onClick = onCancel,
                    variant = AppButtonVariant.Secondary,
                    modifier = Modifier.weight(1f),
                )

                AppButton(
                    text = stringResource(R.string.memory_save),
                    onClick = {
                        onSave(
                            memory.copy(
                                title = title.trim(),
                                place = place.trim(),
                                date = date,
                                withWho = parseWithWho(withWho),
                                description = description.trim(),
                                cover = cover,
                                photos = photos,
                            ),
                        )
                    },
                    variant = AppButtonVariant.Primary,
                    enabled = !titleInvalid,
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
                contentDescription = stringResource(R.string.memory_back),
                onClick = onCancel,
                tint = colors.ink,
            )
        }
    }

    if (showDatePicker) {
        MemoryDatePicker(
            isoDate = date,
            onConfirm = { newDate ->
                date = newDate
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Edit the souvenir")
@Composable
private fun MemoryEditScreenPreview() {
    AppTheme {
        MemoryEditScreen(memory = SampleMemory, onSave = {}, onCancel = {})
    }
}

@Preview(showBackground = true, name = "Empty title (error)")
@Composable
private fun MemoryEditScreenErrorPreview() {
    AppTheme {
        MemoryEditScreen(memory = SampleMemory.copy(title = ""), onSave = {}, onCancel = {})
    }
}
