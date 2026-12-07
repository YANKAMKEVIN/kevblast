# Réponses aux questionnaires Google Play (KEVBLAST)

Play Console › KEVBLAST › *Policy and programs › App content* (« Contenu de l'appli »).
Réponses établies d'après le code : le jeu ne fait **aucune connexion réseau** (aucun `fetch`,
aucune régie publicitaire, aucune mesure d'audience, aucun achat) et la sauvegarde
(réglages, palmarès) reste sur le téléphone (`localStorage`, `src/save.js`). À revoir si cela change.

## Privacy policy (Règles de confidentialité)
URL : `https://yankamkevin.github.io/kevblast/confidentialite.html`
(source : `confidentialite.html` à la racine, publiée par GitHub Pages avec le jeu ; elle n'est
pas embarquée dans l'appli, qui l'ouvre dans le navigateur depuis *Réglages et commandes*).

Adresse de contact publique (fiche Play, classification, page ci-dessus) :
`kevin-creations-contact@googlegroups.com`, commune à tous les jeux Kevin Creations.

## App access (Accès à l'appli)
**All functionality is available without special access** : pas de compte, pas de connexion.

## Ads (Annonces)
**No, my app does not contain ads.**

## Content rating (Classification du contenu)
- Adresse e-mail : `kevin-creations-contact@googlegroups.com`.
- Catégorie : **Game** (jeu).
- Violence : **oui**, violence fantastique de dessin animé (des pétards personnifiés en
  carton s'éliminent par des explosions ; pas de sang, pas d'humains réalistes, les héros
  disparaissent dans des confettis).
- Peur / horreur : non. Sexualité, nudité : non. Langage grossier : non.
- Drogues, alcool, tabac : non. Jeux d'argent (simulés ou réels) : non.
- Interaction entre utilisateurs en ligne, partage de contenu, position : non
  (le jeu à deux se joue sur le même appareil).
- Achats numériques : non.
- Résultat attendu : PEGI 7 environ (violence fantastique légère).

## Target audience (Public cible)
Tranches : **13-15, 16-17 et 18 ans et plus**, comme les autres jeux de Kevin.
Le style dessin animé peut plaire aux enfants : ouvrir aux moins de 13 ans engagerait le
programme Familles (exigences supplémentaires), à décider plus tard.

## Data safety (Sécurité des données)
- *Does your app collect or share any of the required user data types?* **No**.
- Rien n'est collecté ; désinstaller l'appli efface la sauvegarde.

## Government apps, Financial features, Health, News
Non, non, non, non.

## Fiche du Store (Main store listing)
Textes et images versionnés dans `fastlane/metadata/android/fr-FR/`, envoyés par la CI
(`Fiche Google Play`). Catégorie dans *Store settings* : **Jeux › Action**.
Langue par défaut de la fiche : **français (fr-FR)**, la seule langue de la fiche.
Les visuels du jeu sont générés par IA (Codex, voir le README) : le déclarer dans la fiche
et ne pas les présenter comme peints à la main.
Images : `npm run play:images` (icône 512 et bannière 1024 × 500 tirées de `mobile/icone-512.png`
et `art/titre.webp`) ; captures téléphone 1080 × 1920 prises dans le vrai jeu par
`npm run play:captures` (accueil, première explosion, Surcharge, réglages).
