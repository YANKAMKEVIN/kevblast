# KEVBLAST

Le festival des pétards : un jeu d'arène à bombes original, jouable directement dans le navigateur.

Fais sauter les caisses, ramasse les bonus, piège tes adversaires et sois le dernier debout.

## Jouer

En ligne : https://yankamkevin.github.io/kevblast/ (publié automatiquement à chaque fusion dans `main`).

Sur Android (appli) : sur le téléphone, ouvrir https://github.com/yankamkevin/kevblast/releases/latest/download/kevblast.apk, puis ouvrir le fichier téléchargé et autoriser l'installation (voir « L'appli Android » plus bas).

Hors ligne : `npm start`, puis http://localhost:8000. Le jeu est découpé en modules JavaScript, que les navigateurs refusent d'ouvrir directement en `file://`.

- Jusqu'à 2 joueurs sur le même clavier, plus 0 à 3 bots (Tranquille, Malin, Infernal)
- Joueur 1 : ZQSD (ou WASD) pour bouger, Espace pour poser un pétard
- Joueur 2 : flèches pour bouger, Entrée pour poser un pétard
- Manettes acceptées (A pour poser, Start pour lancer la partie)
- Sur téléphone : joystick et bouton BOUM sous l'arène
- Échap ou P : pause. M : couper la musique

## Première partie

L'accueil n'a qu'un gros bouton, « Allumer la mèche », sous le pouce ; le héros se choisit avec les flèches autour de son portrait, et le reste (joueurs, bots, manches, commandes) est rangé dans « Réglages et commandes ». Un toucher, et la partie démarre.

À la toute première manche, une main fantôme désigne le bouton BOUM (la touche Espace au clavier) : le reste de l'écran s'assombrit jusqu'au premier pétard, puis la main s'en va pour de bon (retenu dans la sauvegarde). En fin de partie, les titres de victoire changent d'une fois à l'autre, une phrase nomme la performance et la prochaine récompense arrive en dernier ; après une défaite, l'écran dit ce qui t'a éliminé (ta propre flamme, celle d'un adversaire ou la Finale) et « Revanche » relance en un toucher.

## L'identité : papier de pétard et fête foraine

L'interface est fabriquée avec ce dont parle le jeu : un paquet de pétards posé dans la nuit du festival.

- **Matière** : papier de pétard rouge (#D9261C) imprimé d'un treillis et de points d'or, encadré d'un double filet doré ; les fenêtres (réglages, pause, fins), l'étiquette du titre et les étiquettes des joueurs en sont faites. L'arène est encadrée comme une baraque foraine.
- **Lettrage** : Rubik Mono One pour les titres, boutons et HUD ; Nunito pour le texte courant.
- **Boutons** : l'action est une étiquette de paquet (or, coins coupés, filet rouge), les actions secondaires des tickets de manège (papier blanc, encre rouge, encoches, talon perforé). BOUM est le pétard vu du dessus.
- **Verbe** : « Allumer la mèche » remplace « Jouer ».
- **Mouvement** : la mèche du bouton principal grésille (étincelle, braises) ; en manche, le minuteur est une mèche tendue au-dessus de l'arène qui se consume jusqu'à l'étiquette du temps, puis la Finale. Tout s'arrête sous « réduire les animations ».

## La Surcharge (mécanique signature)

Garde la touche bombe enfoncée pour charger ton pétard :
- À moitié chargé : explosion 2 cases plus loin
- Chargé à fond : flamme rose qui traverse 2 caisses
- Pendant la charge, tu ralentis

## Les héros : les Pétards Vivants

Les pièces d'artifice elles-mêmes, en carton peint, avec des bras et des jambes en caoutchouc.

| Héros | Qui c'est | Pouvoir |
|---|---|---|
| Kev | La bombe boxeuse, fanfaron au grand cœur | Flamme vive : commence avec 3 cases de portée |
| Nova | La fusée pilote, toujours pressée | Turbo : commence plus rapide |
| Pip | Les pétards jumeaux, deux têtes et zéro accord | Double mèche : commence avec 2 pétards |
| Mox | La boule fumigène, zen dans sa bulle | Bulle : un bouclier offert à chaque manche |

Dans l'arène, chaque héros a trois vues peintes (face, dos, profil, en miroir vers la gauche) que le code anime : petits bonds et dandinement en marchant, respiration au repos, tremblement pendant la Surcharge. Mox flotte, Nova laisse des traits de vitesse, un anneau à sa couleur repère chaque joueur. Chacun a ses répliques (K.O., victoire de manche, titre), choisies sans toucher au hasard de la partie pour qu'une graine rejoue toujours la même partie. L'écran du champion montre sa pose de victoire.

## Visuels
L'affiche du menu, le sol, les murs, les caisses, les héros (portrait, pose de victoire, trois vues d'arène) et les 7 bonus sont peints avec Codex (`art/`, WebP, 31 images). Les prompts sont dans `tools/art/prompts.json` ; les images de héros joignent la planche de référence `tools/art/references/petards_vivants.jpg` pour garder le même design partout. `tools/art/generer.sh` les génère et `tools/art/finir.py` redimensionne, détoure le fond magenta, découpe la fiche de modèle de chaque héros en trois vues et exporte en WebP. Le jeu reste jouable si une image manque : le dessin procédural d'origine prend le relais (`src/art.js`).

Les arènes ont leurs propres prompts (`tools/art/arenes.json`, 30 images) : un concept par arène (`tools/art/concepts/`), joint ensuite à chaque visuel de cette arène pour garder ses matières et sa lumière, puis son sol, son pilier, sa caisse, sa borne et son décor de fond (`art/arenes/`). `tools/art/rogner.py` recadre les objets détourés au plus juste. Une arène n'est chargée que si elle figure dans `PAINTED_ARENAS` (`src/art.js`), ce que vérifient les tests.

## Les bonus

Pétard en plus, portée, vitesse, bouclier, coup de pied (pousse les bombes), étoile (flamme max).
Attention à la spirale violette : une malédiction (touches inversées, escargot, pétards en folie, mèche courte) que tu peux refiler en touchant un adversaire.

## Les arènes : le Grand Festival

Chaque arène est un lieu de la fête, à une heure différente de la nuit :

| Arène | Ambiance | Piliers | Caisses |
|---|---|---|---|
| Place du Marché | crépuscule doré, étals rayés, fanions, confettis | bornes-fontaines à lanterne | caisses de pétards |
| Jardin des Lanternes | heure bleue, cerisiers, lucioles et pétales | lanternes de pierre moussues | paniers de fleurs et de fusées |
| Quai des Fusées | nuit au port, eau qui scintille, braises | bittes d'amarrage | tonneaux de poudre et fusées bâchées |
| Nuit des Lanternes | minuit dans une cour de temple : on n'y voit que ce qui brille | grandes lanternes laquées | piles de lampions |
| Lac Gelé | aurore boréale sur la glace, neige | blocs de glace à lanterne | caisses-cadeaux enneigées |

Le sol peint est calé sur les 13 x 11 cases. Piliers, caisses et bornes sont peints en trois quarts, comme les héros, et dessinés rangée par rangée pour que ce qui est devant passe devant. Une clôture de bornes reliées par des guirlandes (fanions, lampions ou ampoules) qui se balancent fait le tour du plateau, et le décor peint du lieu s'étend derrière lui. Les lanternes, les mèches et les flammes éclairent vraiment l'arène (`src/lumiere.js`), et chaque lieu a son ambiance animée (`src/decor.js`). Le décor n'utilise jamais le hasard de la partie : une graine rejoue toujours la même partie. Après 2 minutes, la Finale referme l'arène en spirale.

Côté téléphone : seuls les visuels de l'arène jouée sont attendus (les autres arrivent en arrière-plan), les objets sont réduits une seule fois à leur taille d'affichage, les ombres et les bornes immobiles sont peintes dans le sol, la lumière est calculée au quart de la résolution, et si les images ralentissent durablement le jeu retire de lui-même les halos les plus coûteux.

## Technique

HTML, CSS et JavaScript sans dépendance ni étape de construction : dessin sur canvas, sons générés avec la Web Audio API. Le code est typé (JSDoc vérifié par TypeScript en mode strict) et découpé par rôle :

| Fichier | Rôle |
|---|---|
| `src/config.js` | Données : héros, arènes, bonus, plafonds, niveaux des bots, numéro de version |
| `src/state.js` | État de la partie et requêtes sur la grille |
| `src/rules.js` | Règles : arène, pétards, flammes, bonus, malédictions, Finale, manches (sans DOM) |
| `src/ai.js` | Bots : carte du danger, recherche de chemin, choix de la cible (sans DOM) |
| `src/rng.js` | Hasard reproductible (même graine, même partie) |
| `src/save.js` | Sauvegarde versionnée |
| `src/render.js` | Dessin de l'arène (ordre de profondeur, pétards, flammes, héros) |
| `src/decor.js` | Décor des arènes : sol, piliers, caisses, clôture et guirlandes, fond peint, ambiance animée |
| `src/lumiere.js` | Éclairage : obscurité teintée et halos des lanternes, mèches et flammes |
| `src/input.js` | Clavier, manettes, commandes tactiles |
| `src/ui.js` | Enchaînement accueil -> partie -> fin, barre des joueurs, horloge, pause |
| `src/menu.js` | Accueil à un seul gros bouton « Allumer la mèche » et fenêtre des réglages et commandes |
| `src/habillage/meche.js` | Le verbe, la mèche qui grésille près du bouton principal, le minuteur-mèche de la manche |
| `src/habillage/etiquette.js` | Boutons : étiquette de paquet (action) et ticket de manège (secondaire) |
| `src/habillage/*.css` | Habillage, un fichier par composant : papier de pétard, étiquettes, HUD, mèche (la mise en page reste dans `style.css`) |
| `src/fin.js` | Écrans de fin de manche et de partie (éléments en file, toutes les 300 ms) |
| `src/praise.js` | Fin de partie sans DOM : titres de victoire, phrase de performance, raison d'une élimination, prochaine récompense |
| `src/guide.js` | Premier geste guidé, sans DOM : quoi désigner selon l'état |
| `src/coach.js` | Main fantôme et bulle du premier geste (DOM) |
| `src/profil.js` | Sauvegarde chargée au démarrage, partagée par l'interface |
| `src/audio.js` | Sons et musique |
| `src/main.js` | Boucle de jeu |
| `src/natif.js` | Appli Android : bouton retour, pause en arrière-plan (aussi dans le navigateur) |

## Google Play

Chaque fusion dans `main` qui change la version construit l'AAB signé, le joue sur émulateur puis l'envoie en piste interne Google Play avec la fiche du Store versionnée dans `fastlane/metadata/android/fr-FR/` (textes, icône, bannière, captures prises dans le vrai jeu). La fiche est contrôlée selon les règles de Google par les tests. Mode d'emploi : `docs/google-play.md` ; réponses aux questionnaires : `docs/google-play-questionnaires.md`. Politique de confidentialité : https://yankamkevin.github.io/kevblast/confidentialite.html (lien dans *Réglages et commandes*).

## L'appli Android

Le même jeu, emballé avec [Capacitor](https://capacitorjs.com) dans une vraie appli Android (`dev.kevin.kevblast`), qui marche sans connexion :

- Plein écran (barres système masquées, un glissement depuis le bord les rappelle), écran toujours allumé pendant qu'on joue, portrait comme paysage, caméra perforée du Galaxy S24 évitée.
- Bouton retour du téléphone : met la partie en pause, puis la reprend ; après la victoire, revient au menu ; ferme les réglages s'ils sont ouverts ; depuis l'accueil, ferme l'appli. Entre deux manches il ne fait rien (pas de sortie par erreur).
- Appel, verrouillage, autre appli : la partie se met en pause et le son se coupe (aussi dans le navigateur quand l'onglet est caché).
- Icône et écran de démarrage tirés des visuels peints (Kev sur le ciel de feux d'artifice de l'affiche), générés par `npm run mobile:icones`.
- Polices embarquées (`fonts/`, licence OFL, Rubik Mono One tirée de `@fontsource/rubik-mono-one`, licence dans `fonts/OFL-rubik-mono-one.txt`) : plus aucun appel à Google Fonts, ni dans l'appli ni sur le web.
- Palmarès et réglages gardés dans l'appli (même sauvegarde versionnée que sur le web).

**Installer sur le téléphone** : chaque fusion dans `main` publie l'APK sur la page [Releases](https://github.com/yankamkevin/kevblast/releases). Sur le S24 : ouvrir le lien `releases/latest/download/kevblast.apk`, télécharger, ouvrir le fichier, autoriser « Installer des applis inconnues » pour le navigateur la première fois. Pour que les versions suivantes s'installent par-dessus sans perdre le palmarès, elles doivent toutes être signées avec la même clé : lancer une fois `bash mobile/creer-cle.sh` sur le Mac (crée la clé dans `~/.kevin-android/`, jamais dans le dépôt, et remplit les secrets `ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` du dépôt). Sans ces secrets, l'APK est signé avec une clé de debug jetable : il s'installe, mais chaque nouvelle version demande de désinstaller l'ancienne. La même clé sert pour tous les jeux et pour le Play Store plus tard. Sur chaque PR, l'APK est aussi téléchargeable dans les artefacts de l'action « Android ».

**Construire soi-même** (Java 21 et SDK Android requis) :

```bash
npm install
npm run mobile:apk     # -> android/app/build/outputs/apk/release/app-release.apk
npm run mobile:test    # parcours complet sur un téléphone branché en USB (débogage USB activé) ou un émulateur
```

| Fichier | Rôle |
|---|---|
| `capacitor.config.json` | Identifiant et nom de l'appli |
| `mobile/mobile.config.json` | Fichiers du jeu embarqués, sources de l'icône |
| `mobile/build-www.mjs` | Copie le jeu dans `mobile/www` et vérifie que tout est embarqué, rien chargé d'Internet |
| `mobile/icones.mjs` | Icônes (adaptative, ronde, classique) et écran de démarrage depuis les visuels |
| `mobile/creer-cle.sh` | Crée la clé de signature sur le Mac et la range dans les secrets GitHub |
| `android/` | Projet Android (version = celle de `package.json`, plein écran dans `MainActivity.java`) |
| `tests/android.mjs` | Parcours complet sur Android |
| `mobile/GABARIT.md` | Comment appliquer la même chose à un autre jeu web |

## Appli iOS

Le même jeu existe en appli iPhone et iPad (Capacitor), construite et lancée sur un simulateur iPhone à chaque PR (`.github/workflows/ios.yml`, `tests/ios.mjs`).

- **Usages d'iOS** : plein écran sans barre d'état, indicateur d'accueil discret (un premier glisser du bas ne quitte pas la partie par mégarde), interface hors de l'encoche et de la barre d'accueil (`env(safe-area-inset-*)`), pas de rebond de la page. Le **glisser depuis le bord gauche** fait ce que fait le bouton retour d'Android ; l'appli ne se ferme jamais d'elle-même (règle de l'App Store). En arrière-plan, la partie se met en pause.
- **Icône et démarrage** : `npm run mobile:icones-ios` (même source que l'icône Android).
- **Version** : `npm run mobile:ios` reprend la version de `package.json` (et le numéro de build, comme le versionCode d'Android).

```bash
npm run mobile:ios      # jeu construit -> ios/ (Mac avec Xcode pour la suite)
open ios/App/App.xcodeproj
```

**Ce qu'il reste à faire de ton côté (Kevin)** : sans compte Apple Developer (99 $ par an), l'appli n'est pas signée ; elle tourne sur le simulateur mais ne s'installe ni sur un vrai iPhone, ni sur TestFlight, ni sur l'App Store. Avec le compte, il faudra créer l'identifiant `dev.kevin.kevblast` dans App Store Connect et ajouter aux secrets du dépôt le certificat de distribution et une clé d'API App Store Connect ; la CI pourra alors publier sur TestFlight.

## Sauvegarde

Les réglages (joueurs, héros, bots, manches), la musique, le premier geste guidé (fait ou non) et le palmarès (parties jouées, titres par héros) sont gardés dans le navigateur (`localStorage`, clé `kevblast.sauvegarde`). Le format est versionné : toute évolution ajoute une étape à `migrate()` dans `src/save.js`. Une sauvegarde abîmée ou venant d'une version plus récente n'est jamais écrasée en silence : elle est mise de côté sous `kevblast.sauvegarde.abimee` et le jeu repart des réglages par défaut. Si le stockage est bloqué (navigation privée), le jeu fonctionne sans sauvegarder.

## Tests

```bash
npm install
npx playwright install chromium
npm test              # tout ce que lance la CI
npm run types         # vérification des types
npm run unit          # règles, bots, héros, sauvegarde, 11 parties complètes simulées (Node, ~5 s)
npm run smoke         # fumée : ordinateur, iPhone SE, Pixel 7 couché (captures dans test-results/)
npm run partie        # partie complète dans Chromium : menu -> champion -> sauvegarde -> rechargement
npm run grille        # grille top 10 en portrait (412 × 915, 360 × 640) : accueil, premier geste, contrastes, cibles, fins
npm run mobile:test   # parcours complet de l'appli sur Android (téléphone branché ou émulateur)
```

- Les parties simulées jouent 4 bots jusqu'au champion à chaque niveau de difficulté et vérifient à chaque image qu'aucun joueur ni pétard n'entre dans un mur. Elles ont trouvé un vrai bug : la Finale ne refermait jamais la ligne du centre, et deux survivants là faisaient durer la manche sans fin.
- `?graine=N` rejoue exactement la même partie ; `?turbo=N` l'accélère (utilisé par `npm run partie`).
- Le parcours Android (`tests/android.mjs`, sur émulateur dans la CI) installe l'APK et vérifie : démarrage, 31 visuels et polices embarqués, pont natif, partie lancée au doigt, joystick, bouton BOUM, cadence d'images, bouton retour (pause puis reprise), passage en arrière-plan, paysage, sortie de l'appli, aucune erreur JavaScript ni plantage natif. Captures et journal dans les artefacts `captures-android`.
- La CI GitHub (`.github/workflows/tests.yml` pour le jeu, `.github/workflows/android.yml` pour l'APK) lance tout sur chaque PR ; GitHub Pages publie directement la branche `main` (fichier `.nojekyll`).
