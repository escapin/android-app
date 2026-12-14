package com.escapin.android.ui.screens.pin.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.escapin.android.R
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.screens.memory.components.DateField

/** Text fields of a new pin: title, date, people and description */

@Composable
internal fun PinFormFields(
    title: String,
    onTitleChange: (String) -> Unit,
    date: String,
    onDateClick: () -> Unit,
    withWho: String,
    onWithWhoChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
) {
    AppTextField(
        value = title,
        onValueChange = onTitleChange,
        label = stringResource(R.string.add_pin_place_label),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
    )

    DateField(isoDate = date, onClick = onDateClick)

    AppTextField(
        value = withWho,
        onValueChange = onWithWhoChange,
        label = stringResource(R.string.memory_field_with),
        placeholder = stringResource(R.string.memory_field_with_placeholder),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )

    AppTextField(
        value = description,
        onValueChange = onDescriptionChange,
        label = stringResource(R.string.add_pin_memory_label),
        placeholder = stringResource(R.string.add_pin_memory_placeholder),
        singleLine = false,
        minLines = 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
}
