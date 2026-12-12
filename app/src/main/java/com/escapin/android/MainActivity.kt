package com.escapin.android

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.escapin.android.data.auth.GitHubAuth
import com.escapin.android.data.auth.GitHubSignInResult
import com.escapin.android.data.auth.GoogleSignInResult
import com.escapin.android.data.auth.signInWithGoogle
import com.escapin.android.data.model.AmisExemple
import com.escapin.android.data.model.DemandesExemple
import com.escapin.android.data.model.ProfilExemple
import com.escapin.android.data.model.SouvenirExemple
import com.escapin.android.data.model.enAmi
import com.escapin.android.ui.components.AppBottomNavBar
import com.escapin.android.ui.components.AppTab
import com.escapin.android.ui.screens.amis.AmisScreen
import com.escapin.android.ui.screens.auth.SignInScreen
import com.escapin.android.ui.screens.profil.ProfilEditScreen
import com.escapin.android.ui.screens.profil.ProfilScreen
import com.escapin.android.ui.screens.souvenir.SouvenirDetailScreen
import com.escapin.android.ui.screens.souvenir.SouvenirEditScreen
import com.escapin.android.ui.screens.souvenir.partagerSouvenir
import com.escapin.android.ui.theme.AppTheme
import kotlinx.coroutines.launch

// TEMPORAIRE : true = l'app s'ouvre sur la démo (pages Amis, Souvenir et Profil), false = sur la connexion.
// À supprimer quand la navigation entre les écrans existera.
private const val SHOW_DEMO = true

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scope = rememberCoroutineScope()
            AppTheme {
                if (SHOW_DEMO) {
                    DemoApp()
                } else {
                    // TEMPORAIRE : écran de connexion seul, callbacks à brancher avec la navigation.
                    SignInScreen(
                        onSignIn = { _, _ -> },
                        onForgotPassword = {},
                        onSignUp = {},
                        onGoogleSignIn = { scope.launch { testGoogleSignIn() } },
                        onGitHubSignIn = { GitHubAuth.startSignIn(this, getString(R.string.github_client_id)) },
                    )
                }
            }
        }
        // Pas au premier lancement : seulement si Android a recréé l'activité depuis le lien de retour.
        if (savedInstanceState == null) handleGitHubRedirect(intent)
    }

    // singleTask : le retour escapin://auth/github arrive ici quand l'activité existe déjà.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleGitHubRedirect(intent)
    }

    // TEMPORAIRE : affiche le résultat en Toast tant que le backend n'existe pas.
    private fun handleGitHubRedirect(intent: Intent?) {
        val message = when (val result = GitHubAuth.handleRedirect(intent?.data) ?: return) {
            is GitHubSignInResult.Success -> getString(R.string.auth_github_success)
            is GitHubSignInResult.Error -> getString(R.string.auth_github_error, result.message)
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    // TEMPORAIRE : affiche le résultat en Toast tant que le backend n'existe pas.
    private suspend fun testGoogleSignIn() {
        val message = when (val result = signInWithGoogle(this, getString(R.string.google_web_client_id))) {
            is GoogleSignInResult.Success -> getString(R.string.auth_google_success, result.email)
            is GoogleSignInResult.Error -> getString(R.string.auth_google_error, result.message)
            GoogleSignInResult.Cancelled -> return
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}

// TEMPORAIRE : passe d'une page à l'autre avec la barre du bas, en attendant une vraie navigation.
// Seules les pages Souvenirs, Amis et Profil existent : Carte ne fait rien pour l'instant.
@Composable
private fun DemoApp() {
    var onglet by rememberSaveable { mutableStateOf(AppTab.Amis) }
    val changerOnglet: (AppTab) -> Unit = { tab ->
        if (tab != AppTab.Carte) onglet = tab
    }
    when (onglet) {
        AppTab.Amis -> AmisDemo(onSelectTab = changerOnglet)
        AppTab.Profil -> ProfilDemo(onSelectTab = changerOnglet)
        else -> SouvenirDemo(onSelectTab = changerOnglet)
    }
}

// TEMPORAIRE : page Profil (affichage + modification) avec le faux profil, en attendant la
// navigation et l'appel au back.
@Composable
private fun ProfilDemo(onSelectTab: (AppTab) -> Unit) {
    // Comme pour le souvenir : le profil vit ici, les écrans ne font qu'afficher.
    var profil by remember { mutableStateOf(ProfilExemple) }
    var enModification by remember { mutableStateOf(false) }

    // Bouton retour du téléphone pendant la modification = Annuler (sinon il fermerait l'app).
    BackHandler(enabled = enModification) { enModification = false }

    if (enModification) {
        // Pas de barre du bas pendant la modification : on enregistre ou on annule d'abord.
        ProfilEditScreen(
            profil = profil,
            onSave = { modifie ->
                // TEMPORAIRE : le back recevra le profil modifié (et les images à envoyer).
                profil = modifie
                enModification = false
            },
            onCancel = { enModification = false },
        )
    } else {
        Scaffold(
            bottomBar = { AppBottomNavBar(selected = AppTab.Profil, onSelect = onSelectTab) },
            containerColor = AppTheme.colors.backgroundWarm,
        ) { innerPadding ->
            ProfilScreen(
                profil = profil,
                onEdit = { enModification = true },
                // onSettings non branché : l'engrenage est visuel pour l'instant.
                // Seulement le bas : la bannière doit monter jusqu'en haut de l'écran.
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
            )
        }
    }
}

// TEMPORAIRE : page Amis avec les fausses listes, en attendant l'appel au back.
@Composable
private fun AmisDemo(onSelectTab: (AppTab) -> Unit) {
    val context = LocalContext.current
    // Comme pour le souvenir : les listes vivent ici, l'écran ne fait qu'afficher.
    var amis by remember { mutableStateOf(AmisExemple) }
    var demandes by remember { mutableStateOf(DemandesExemple) }

    Scaffold(
        bottomBar = { AppBottomNavBar(selected = AppTab.Amis, onSelect = onSelectTab) },
        containerColor = AppTheme.colors.backgroundWarm,
    ) { innerPadding ->
        AmisScreen(
            amis = amis,
            demandes = demandes,
            onAjouterAmi = { pseudo ->
                // TEMPORAIRE : le back enverra la demande ; ici on se contente d'un Toast.
                Toast.makeText(context, context.getString(R.string.amis_request_sent, pseudo), Toast.LENGTH_SHORT).show()
            },
            onAccepterDemande = { demande ->
                demandes = demandes - demande
                amis = listOf(demande.enAmi()) + amis
            },
            onRefuserDemande = { demande -> demandes = demandes - demande },
            onSupprimerAmi = { ami -> amis = amis - ami },
            // Pas de photo plein écran ici : on respecte la barre d'état en haut et la barre du bas.
            modifier = Modifier.padding(innerPadding),
        )
    }
}

// TEMPORAIRE : page Souvenir (détail + modification) avec la barre du bas et le faux souvenir,
// en attendant la navigation et l'appel au back.
@Composable
private fun SouvenirDemo(onSelectTab: (AppTab) -> Unit) {
    val context = LocalContext.current
    // L'état vit ici, pas dans les écrans : les écrans affichent, celui qui les appelle décide.
    var souvenir by remember { mutableStateOf(SouvenirExemple) }
    var enModification by remember { mutableStateOf(false) }

    // Bouton retour du téléphone pendant la modification = Annuler (sinon il fermerait l'app).
    BackHandler(enabled = enModification) { enModification = false }

    if (enModification) {
        // Pas de barre du bas pendant la modification : on termine ou on annule d'abord.
        SouvenirEditScreen(
            souvenir = souvenir,
            onSave = { modifie ->
                souvenir = modifie
                enModification = false
            },
            onCancel = { enModification = false },
        )
    } else {
        Scaffold(
            bottomBar = { AppBottomNavBar(selected = AppTab.Souvenirs, onSelect = onSelectTab) },
        ) { innerPadding ->
            SouvenirDetailScreen(
                souvenir = souvenir,
                onBack = {},
                onToggleFavori = { souvenir = souvenir.copy(favori = !souvenir.favori) },
                onEdit = { enModification = true },
                onShare = { partagerSouvenir(context, souvenir) },
                // Seulement le bas : la photo doit monter jusqu'en haut de l'écran, sous la barre d'état.
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
            )
        }
    }
}
