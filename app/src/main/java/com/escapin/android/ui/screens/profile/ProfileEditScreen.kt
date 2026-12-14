package com.escapin.android.ui.screens.profile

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.model.Profile
import com.escapin.android.data.model.SampleProfile
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.components.RoundIconButton
import com.escapin.android.ui.screens.friends.normalizeUsername
import com.escapin.android.ui.screens.profile.components.ProfileAvatar
import com.escapin.android.ui.screens.profile.components.ProfileBanner
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Elevation
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Edit profile screen: fields are a working copy, only saved when the user taps save */

@Composable
fun ProfileEditScreen(
    profile: Profile,
    onSave: (Profile) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    saving: Boolean = false,
    error: String? = null,
) {
    val colors = AppTheme.colors

    var username by rememberSaveable { mutableStateOf(profile.username) }
    var firstName by rememberSaveable { mutableStateOf(profile.firstName) }
    var lastName by rememberSaveable { mutableStateOf(profile.lastName) }
    var email by rememberSaveable { mutableStateOf(profile.email) }
    var city by rememberSaveable { mutableStateOf(profile.city) }
    var avatar by rememberSaveable { mutableStateOf(profile.avatar) }
    var banner by rememberSaveable { mutableStateOf(profile.banner) }

    // Strip a leading @ that users type out of habit
    val cleanUsername = normalizeUsername(username)
    val usernameInvalid = !isValidUsername(cleanUsername)
    val emailInvalid = !isValidEmail(email.trim())

    // uri is null when the user closes the picker without choosing
    val pickAvatar = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatar = uri.toString()
    }
    val pickBanner = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) banner = uri.toString()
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
        ProfileBanner(url = banner)

        AppButton(
            text = stringResource(R.string.profile_change_banner),
            onClick = { pickBanner.launch(imagesOnly) },
            variant = AppButtonVariant.White,
            size = AppButtonSize.S,
            leadingIcon = painterResource(R.drawable.ic_image),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = Sizes.profileBanner - Spacing.s - Sizes.buttonS, end = Spacing.screen),
        )

        // Initials follow the first and last name being typed
        Box(
            modifier = Modifier.padding(start = Spacing.screen, top = Sizes.profileBanner - Sizes.avatarXl / 2),
        ) {
            ProfileAvatar(
                name = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" "),
                seed = profile.id,
                url = avatar,
                modifier = Modifier
                    .clip(Shapes.circle)
                    .clickable(role = Role.Button, onClick = { pickAvatar.launch(imagesOnly) }),
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(Sizes.iconButton - Spacing.s),
                shape = Shapes.circle,
                color = colors.primary,
                shadowElevation = Elevation.card,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_camera),
                        contentDescription = null, // the change photo button next to it is enough
                        modifier = Modifier.size(Sizes.iconS),
                        tint = colors.onPrimary,
                    )
                }
            }
        }

        AppButton(
            text = stringResource(R.string.profile_change_photo),
            onClick = { pickAvatar.launch(imagesOnly) },
            variant = AppButtonVariant.Secondary,
            size = AppButtonSize.S,
            leadingIcon = painterResource(R.drawable.ic_camera),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = Sizes.profileBanner + Spacing.s, end = Spacing.screen),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Sizes.profileBanner + Sizes.avatarXl / 2 + Spacing.m)
                .padding(horizontal = Spacing.screen, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                text = stringResource(R.string.profile_edit_title),
                style = AppTheme.typography.headlineSmall,
                color = colors.ink,
            )

            AppTextField(
                value = username,
                onValueChange = { username = it },
                label = stringResource(R.string.profile_field_username),
                isError = usernameInvalid,
                errorMessage = stringResource(R.string.profile_username_invalid),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = stringResource(R.string.profile_field_first_name),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = stringResource(R.string.profile_field_last_name),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = email,
                onValueChange = { email = it },
                label = stringResource(R.string.profile_field_email),
                isError = emailInvalid,
                errorMessage = stringResource(R.string.profile_email_invalid),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
            )

            AppTextField(
                value = city,
                onValueChange = { city = it },
                label = stringResource(R.string.profile_field_city),
                placeholder = stringResource(R.string.profile_field_city_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
            )

            Spacer(Modifier.height(Spacing.s))

            if (error != null) {
                Text(
                    text = error,
                    style = AppTheme.typography.bodySmall,
                    color = colors.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                AppButton(
                    text = stringResource(R.string.profile_cancel),
                    onClick = onCancel,
                    variant = AppButtonVariant.Secondary,
                    modifier = Modifier.weight(1f),
                )

                AppButton(
                    text = stringResource(R.string.profile_save),
                    onClick = {
                        onSave(
                            profile.copy(
                                username = cleanUsername,
                                firstName = firstName.trim(),
                                lastName = lastName.trim(),
                                email = email.trim(),
                                city = city.trim(),
                                avatar = avatar,
                                banner = banner,
                            ),
                        )
                    },
                    variant = AppButtonVariant.Primary,
                    enabled = !usernameInvalid && !emailInvalid,
                    loading = saving,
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
}

@Preview(showBackground = true, showSystemUi = true, name = "Edit profile")
@Composable
private fun ProfileEditScreenPreview() {
    AppTheme {
        ProfileEditScreen(profile = SampleProfile, onSave = {}, onCancel = {})
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Save refused by the backend")
@Composable
private fun ProfileEditScreenFailurePreview() {
    AppTheme {
        ProfileEditScreen(
            profile = SampleProfile,
            onSave = {},
            onCancel = {},
            error = "Ce pseudo est déjà pris.",
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Invalid username and email address")
@Composable
private fun ProfileEditScreenErrorsPreview() {
    AppTheme {
        ProfileEditScreen(profile = SampleProfile.copy(username = "ta", email = "tamara@"), onSave = {}, onCancel = {})
    }
}
