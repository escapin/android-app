package com.escapin.android.data.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/** Result type and call for Google sign-in with Credential Manager */

sealed interface GoogleSignInResult {
    /** The [idToken] is sent to the backend, which checks it before creating the session */
    data class Success(val idToken: String, val email: String, val displayName: String?) : GoogleSignInResult

    data object Cancelled : GoogleSignInResult

    data class Error(val message: String) : GoogleSignInResult
}

/** Opens the Google account picker; webClientId is the Web application OAuth client ID, not the Android one */
suspend fun signInWithGoogle(context: Context, webClientId: String): GoogleSignInResult {
    // Sign-in-with-Google flow: lists all device accounts, not only already authorized ones
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build())
        .build()

    return try {
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val google = GoogleIdTokenCredential.createFrom(credential.data)
            GoogleSignInResult.Success(idToken = google.idToken, email = google.id, displayName = google.displayName)

        } else {
            GoogleSignInResult.Error("Type de credential inattendu : ${credential.type}")
        }

    } catch (_: GetCredentialCancellationException) {
        GoogleSignInResult.Cancelled

    } catch (e: GetCredentialException) {
        GoogleSignInResult.Error(e.message ?: e.type)

    } catch (e: GoogleIdTokenParsingException) {
        GoogleSignInResult.Error(e.message ?: "Token Google illisible")
    }
}
