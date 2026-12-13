![Logo Escapin : épingle tes voyages et partage-les avec tes potes](docs/assets/escapin-banner.png)

<h1 align="center">Application Android</h1>

<p align="center">
  Application Android d'Escapin (épingler ses voyages sur une carte et les partager avec ses amis), écrite en Kotlin avec Jetpack Compose.
</p>

> **État actuel de `main`** : l'application est au stade de l'interface. Elle ne contacte pas encore le backend : tous les écrans affichent des **données d'exemple en mémoire** (`data/model/*Exemple`), et les modifications sont perdues à la fermeture de l'app.

## Fonctionnalités (branche `main`)

Au lancement, l'app ouvre un **mode démo** (`SHOW_DEMO = true` dans `MainActivity.kt:44`) : une barre de navigation en bas (Carte / Souvenirs / Amis / Profil) permet de passer d'une page à l'autre. L'onglet **Carte** ne fait encore rien.

- **Amis** (page d'ouverture)
  - onglets « Mes amis » et « Demandes » ;
  - liste des amis triée par dernière activité (« a épinglé … · 2 h ») ;
  - retrait d'un ami après confirmation ;
  - demandes reçues : accepter / refuser ;
  - champ « Ajouter un ami par pseudo » : affiche seulement un message (« Demande envoyée à @… »), aucune demande n'est envoyée.
- **Souvenirs** : page détail d'un souvenir (photo, titre, lieu, date, personnes présentes, description, galerie)
  - mise en favori ;
  - partage via la feuille de partage Android ;
  - modification : champs texte, date via un calendrier, photo de couverture et photos de la galerie via le sélecteur de photos Android.
- **Profil** : bannière, avatar (photo ou initiales), compteurs pins / pays / amis, pays visités, liste « Mes voyages »
  - modification du pseudo, prénom, nom, email, ville, de l'avatar et de la bannière ;
  - validation locale : pseudo de 3 à 30 caractères (lettres, chiffres, `.`, `_`, `-`) et format d'email.
- **Connexion** (écran présent mais **non affiché par défaut**, voir [Afficher l'écran de connexion](#afficher-lécran-de-connexion))
  - formulaire email / mot de passe : interface seule, le bouton n'est relié à rien ;
  - **Google** : sélecteur de compte via Credential Manager, affiche l'email du compte choisi dans un Toast ;
  - **GitHub** : OAuth2 « authorization code » + PKCE dans un Custom Tab, retour sur `escapin://auth/github`, affiche un Toast quand le code est reçu.
  
  Aucun jeton n'est envoyé au backend : le code GitHub et l'`idToken` Google sont prévus pour être échangés / vérifiés par le backend (voir `data/auth/`).

Les images d'exemple (avatars, bannière, vignettes) sont chargées depuis `picsum.photos` : une connexion Internet est nécessaire pour les voir.

## Stack

| Élément | Version | Source |
|---|---|---|
| Kotlin | 2.5.0 | `gradle/libs.versions.toml` (`kotlin`) |
| Android Gradle Plugin | 9.5.3 (Kotlin intégré à AGP, pas de plugin `kotlin-android`) | `gradle/libs.versions.toml` (`agp`) |
| Gradle (wrapper) | 9.9.3 | `gradle/wrapper/gradle-wrapper.properties` |
| JDK du daemon Gradle | 25 | `gradle/gradle-daemon-jvm.properties` |
| Cible Java du bytecode | 11 | `app/build.gradle.kts` (`compileOptions`) |
| `compileSdk` | 37, révision mineure 2 | `app/build.gradle.kts` |
| `targetSdk` / `minSdk` | 37 / 24 (Android 7.0) | `app/build.gradle.kts` |
| Jetpack Compose BOM | 2026.12.00 (résout `ui` 1.13.1, `material3` 1.5.0) | `gradle/libs.versions.toml` |
| `activity-compose` | 1.13.0 | idem |
| `core-ktx` | 1.19.1 | idem |
| `lifecycle-runtime-ktx` | 2.11.1 | idem |
| Credential Manager (`credentials`, `credentials-play-services-auth`) | 1.6.0 | idem |
| Google ID (`googleid`) | 1.2.1 | idem |
| AndroidX Browser (Custom Tabs) | 1.10.0 | idem |
| Coil 3 (`coil-compose`, `coil-network-okhttp`) | 3.7.0 | idem |
| Tests : JUnit 4 / AndroidX JUnit / Espresso | 4.13.2 / 1.3.0 / 3.7.0 | idem |

Navigation : pas de bibliothèque de navigation, le passage entre les pages est géré à la main dans `MainActivity.kt` (`DemoApp`).

## Prérequis

- **Android Studio** compatible avec AGP 9.5.3 (son JDK embarqué, le JBR, peut servir de JDK).
- **JDK 25** pour le daemon Gradle. Testé avec le JBR 25.0.4 d'Android Studio comme `JAVA_HOME`.
- **Android SDK** avec la plateforme **API 37.2** (`compileSdk = release(37) { minorApiLevel = 2 }`), installable depuis *SDK Manager*.
- Un **émulateur ou appareil** Android 7.0 (API 24) minimum. Testé sur un émulateur API 37.
- Pour la connexion Google : un appareil avec les services Google Play (dépendance `credentials-play-services-auth`).

## Installation et configuration

### 1. Cloner

```bash
git clone https://github.com/Escapin/android-app.git
cd android-app
```

### 2. Indiquer l'emplacement du SDK Android

Le build échoue sans cette étape (`SDK location not found`). Deux options :

- **Android Studio** : ouvrir le dossier `android-app` ; le fichier `local.properties` est créé automatiquement.
- **Ligne de commande** : créer `local.properties` à la racine (fichier ignoré par Git) :

  ```properties
  # Exemple Windows : utiliser des / (ou des \\ doublés), pas des \ simples
  sdk.dir=C:/Users/<vous>/AppData/Local/Android/Sdk
  ```

  ou définir la variable d'environnement `ANDROID_HOME` vers le dossier du SDK.

`sdk.dir` est la seule clé de `local.properties` utilisée : le build ne lit aucune autre propriété locale.

### 3. Configuration de l'application

L'app ne lit **aucune variable d'environnement** et **aucun `BuildConfig`**. Les identifiants OAuth sont des ressources texte dans `app/src/main/res/values/strings.xml` :

| Ressource | Rôle | Obligatoire | Valeur sur `main` / exemple |
|---|---|---|---|
| `google_web_client_id` (ligne 18) | ID client OAuth Google de type « Application Web » (pas le type Android), passé à Credential Manager comme `serverClientId` | Seulement pour la connexion Google | Déjà renseignée : `356022938722-r58qelahb74pu4lshm6pgta4qap7f0qu.apps.googleusercontent.com` |
| `github_client_id` (ligne 23) | Client ID de l'OAuth App GitHub | Seulement pour la connexion GitHub | Placeholder `REMPLACER_PAR_TON_GITHUB_CLIENT_ID`, à remplacer par `[À FOURNIR : client ID de l'OAuth App GitHub d'Escapin]` |

Côté GitHub, l'« Authorization callback URL » de l'OAuth App doit être exactement `escapin://auth/github` (`GitHubAuth.REDIRECT_URI`, déclarée aussi dans l'`intent-filter` de `AndroidManifest.xml`). Le client secret GitHub ne doit **pas** être mis dans l'app.

Configuration Google Cloud nécessaire pour que la connexion Google fonctionne sur un build de debug : `[À COMPLÉTER : non documentée dans le code]`.

Aucune clé n'est nécessaire pour lancer l'app en mode démo.

### Afficher l'écran de connexion

L'écran de connexion n'est pas accessible depuis la démo. Pour l'afficher au lancement, passer `SHOW_DEMO` à `false` dans `app/src/main/java/com/escapin/android/MainActivity.kt` (ligne 44). Il ne mène encore à aucun autre écran.

## Lancement

**Android Studio** : ouvrir le projet, attendre la synchronisation Gradle, choisir la configuration `app` et un appareil, puis *Run*.

**Ligne de commande** (avec un émulateur démarré ou un appareil branché) :

```bash
./gradlew assembleDebug      # APK : app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug       # installe sur l'appareil connecté
adb shell am start -n com.escapin.android/.MainActivity
```

Sous Windows (PowerShell / cmd), remplacer `./gradlew` par `.\gradlew.bat`.

L'app s'ouvre sur la page **Amis**.

## Tests

```bash
./gradlew test                  # tests unitaires JVM (app/src/test), aucun appareil requis
./gradlew connectedAndroidTest  # tests instrumentés (app/src/androidTest), appareil ou émulateur requis
```

| Suite | Contenu |
|---|---|
| `AmisTest` | ancienneté d'activité, tri des amis, normalisation du pseudo |
| `ProfilTest` | chips de pays, format mois/année, ligne d'identité, nom complet, validation pseudo et email |
| `SouvenirDateTest`, `SouvenirEditTest` | format de date, conversion date ↔ millisecondes, parsing « avec qui » |
| `AvatarColorTest`, `AvatarInitialsTest` | couleur et initiales de l'avatar |
| `ExampleUnitTest`, `ExampleInstrumentedTest` | tests générés par le modèle de projet |

`connectedAndroidTest` désinstalle l'app de l'appareil à la fin : relancer `./gradlew installDebug` ensuite.

## Structure

```
app/src/main/java/com/escapin/android/
├── MainActivity.kt        # point d'entrée, mode démo, retour OAuth GitHub
├── data/
│   ├── auth/              # GoogleAuth.kt (Credential Manager), GitHubAuth.kt (OAuth2 + PKCE)
│   └── model/             # Ami, Profil, Souvenir + données d'exemple
└── ui/
    ├── components/        # composants de base (boutons, champs, avatar, barre du bas…)
    ├── screens/           # amis/, auth/, profil/, souvenir/
    └── theme/             # couleurs, typographie Inter, dimensions
```

## Backend

API : [Escapin/backend](https://github.com/Escapin/backend).

Sur `main`, l'app **n'appelle pas encore l'API** : il n'existe aucune URL d'API à configurer (pas de client HTTP hors Coil pour les images). Repères déjà présents dans le code pour le branchement :

- GitHub : `GitHubSignInResult.Success(code, codeVerifier)` est à envoyer au backend, qui l'échange contre un jeton sur `https://github.com/login/oauth/access_token` avec le client secret.
- Google : `GoogleSignInResult.Success.idToken` est à envoyer au backend, qui le vérifie avant de créer la session.
- Profil : correspondance des champs avec le back, `prenom` = `name`, `nom` = `surname`, `ville` = `homecity` (`data/model/Profil.kt`).

## En cours de développement

Ces fonctionnalités existent seulement sur leur branche et **ne sont pas disponibles sur `main`**.

### `feature/map` (9 commits, dernier le 2026-12-07)

- Écran carte (`ui/screens/map/MapScreen.kt`) avec **MapLibre Compose 0.21.0** et un style basé sur les tuiles **OpenFreeMap** (`app/src/main/assets/map_style.json`, pas de clé API).
- Pins d'exemple (`data/map/FakePins.kt`), regroupement en clusters, carte d'aperçu d'un pin, barre de recherche, bouton flottant, recentrage sur les pins.
- Position de l'utilisateur : ajoute les permissions `ACCESS_FINE_LOCATION` et `ACCESS_COARSE_LOCATION`.
- Sur la branche, l'appel à `MapScreen()` est commenté dans `MainActivity.kt`.
- La branche part de `main` au commit #24 : elle n'a pas les pages Souvenirs, Amis et Profil ni Coil, ajoutés depuis sur `main`, et supprime `ComponentsShowcase.kt`.

### `feature/signup` (4 commits, dernier le 2026-12-07)

- Écran `AuthScreen` avec onglets Connexion / Inscription et formulaire d'inscription (`SignUpForm.kt`).
- Règles de pseudo et suggestions de pseudo à partir du prénom, du nom et de l'email (`data/auth/SignUpModels.kt`).
- Nouveaux composants `AppCheckbox` et `AppPillSwitch`.
- La branche part de `main` au commit #24 et renomme `SignInScreen.kt` en `signIn/SignInForm.kt` : fusion à prévoir avec les écrans ajoutés depuis sur `main`.

## Licence

Projet réalisé dans le cadre d'un cursus scolaire. Le code appartient à l'école : tous droits réservés.

Aucune licence n'est accordée : le code ne peut pas être utilisé, copié, modifié ni redistribué sans l'autorisation de l'école.
