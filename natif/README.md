# KEVBLAST natif

KEVBLAST en **Kotlin Multiplatform + Compose Multiplatform** : une seule base de code Kotlin pour Android et iOS,
rendue nativement (Skia), avec les vibrations, les sons et les gestes du système. Même jeu que la version web :
mêmes règles, mêmes héros, mêmes arènes, même direction artistique, même sauvegarde.

L'appli Capacitor (`android/`, `ios/`) reste en place tant que la version native n'a pas fait ses preuves ;
les deux s'installent côte à côte (`dev.kevin.kevblast` et `dev.kevin.kevblast.natif`).

## Essayer

- **Android** : à chaque fusion dans `main`, la CI publie
  [kevblast-natif.apk](https://github.com/yankamkevin/kevblast/releases/download/natif-v1.5.0/kevblast-natif.apk)
  (signé avec la clé de Kevin, R8, release).
- **iOS** : sans compte Apple Developer, l'appli est compilée et lancée sur simulateur en CI uniquement.
- **Bureau** (développement) : `./gradlew :composeApp:run` ouvre le jeu dans une fenêtre
  (clavier : ZQSD/WASD + Espace pour le joueur 1, flèches + Entrée pour le joueur 2, Échap pour la pause).

## Modules

| Module | Rôle | Plateformes |
|---|---|---|
| `kit:core` | Socle partagé avec les autres jeux : hasard reproductible (Mulberry32 identique au JS), sauvegarde versionnée, pile d'écrans | JVM, iOS |
| `kit:ui` | Socle partagé, Compose : vibrations, sons, stockage, retour Android, glisser du bord iOS, écran allumé, plein écran | Android, iOS, bureau |
| `core` | Le jeu : moteur (grille, pétards, Surcharge, bonus, malédictions, bots, Finale), modèle, cas d'usage, sauvegarde | JVM, iOS |
| `composeApp` | Présentation (ViewModels, état d'écran) et interface Compose partagée (arène dessinée, menus, commandes) | Android, iOS, bureau |
| `androidApp` | Coquille Android : écran de démarrage, bord à bord, signature, parcours instrumenté | Android |
| `iosApp` | Coquille SwiftUI générée par XcodeGen (`project.yml`) | iOS |

Architecture propre (domain / data / presentation / ui / di), MVVM, Koin, textes dans
`composeResources/values/strings.xml`, espacements et tailles en jetons (`ui/theme/KevTheme.kt`).

## Le jeu web comme spécification

Le jeu web reste la référence. `npm run natif:fixtures` écrit dans `spec/` ce que fait le code JavaScript :
des parties complètes simulées image par image (positions, pétards, flammes, bonus, événements, empreinte
de l'état), les arènes, les souffles et l'enveloppe de sauvegarde. Les tests de conformité Kotlin
(`core/src/jvmTest`) exigent le même résultat, au bit près. La CI web vérifie que `spec/` est à jour.

`npm run natif:sons` rend le synthé WebAudio du jeu en fichiers WAV (mêmes sons, même musique).

## Rendu de l'arène

L'arène est dessinée dans un `Canvas` Compose en unités de jeu (case de 48), comme le canvas web :
sol cuit une fois par manche, ombres, éclairage nocturne par calque soustractif, halos additifs, particules,
lucioles, tremblement et ralenti. Un régulateur allège les effets si les images ralentissent.

## Qualité

- `./gradlew ktlintCheck detekt` : style et analyse statique.
- `./gradlew :core:jvmTest :kit:core:jvmTest koverVerify` : domaine, conformité, couverture ≥ 90 %.
- `./gradlew :composeApp:desktopTest` : ViewModels et parcours d'interface complet (bureau, partie jouée jusqu'au champion en accéléré).
- CI (`.github/workflows/natif.yml`) : tout ce qui précède, APK release lancé sur émulateur, parcours
  instrumenté (joystick et BOUM au doigt, pause par le retour système, partie jusqu'au champion, captures),
  tests Kotlin/Native et lancement sur simulateur iPhone.

Arguments des parcours automatisés : extras `turbo` et `graine` sur Android, `-turbo N -graine N` sur iOS.
