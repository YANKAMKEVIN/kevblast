# Publier sur Google Play

Chaîne automatique : chaque fusion dans `main` qui change la version (`package.json`) construit
l'AAB signé, le joue sur émulateur puis l'envoie en **piste interne** Google Play avec la fiche
du Store versionnée ici. Une fusion sans changement de version ne renvoie rien.

| Pièce | Rôle |
|---|---|
| `fastlane/metadata/android/fr-FR/` | fiche du Store : titre (30 car.), description courte (80) et complète (4000), notes de version, icône 512 et bannière 1024 × 500 |
| `fastlane/metadata/android/fr-FR/changelogs/<versionCode>.txt` | « Nouveautés » d'une version (500 car.) ; `default.txt` sinon. versionCode = 1.2.3 → 10203 |
| `fastlane/Fastfile` | `interne` : AAB → piste interne ; `fiche` : fiche seule, sans nouvelle version |
| `mobile/play-fiche.mjs` | contrôle la fiche selon les règles de Google (la CI bloque si elle serait refusée) |
| `mobile/play-images.mjs` | refait l'icône et la bannière à partir des visuels du jeu (`npm run play:images`) |
| `mobile/play-secret.sh` | range la clé du compte de service dans les secrets GitHub d'un ou plusieurs dépôts |
| `.github/workflows/android.yml` | job « Google Play (piste interne) » après la construction et le parcours sur émulateur |
| `.github/workflows/play-fiche.yml` | renvoie la fiche quand `fastlane/metadata` change, ou à la demande |

Signature : l'AAB est signé avec la clé commune de Kevin (`~/.kevin-android/kevin-apps.keystore`,
`mobile/creer-cle.sh`), qui sert de **clé d'importation**. Google garde la clé de signature finale
(« signature d'application Play », à accepter à la création). Conséquence : la version du Play Store
ne s'installe pas par-dessus l'APK des Releases GitHub ; il faut désinstaller celui-ci une fois.

## Une seule fois pour tout le compte (Kevin, ~20 min)

1. **Google Cloud** (console.cloud.google.com, même compte Google que la Play Console) :
   créer un projet « kevin-play », y activer l'API **Google Play Android Developer API**.
2. Dans ce projet : *IAM et administration › Comptes de service › Créer*, nom `publication-play`,
   aucun rôle. Puis *Clés › Ajouter une clé › JSON* : un fichier se télécharge.
   Le ranger : `mv ~/Downloads/<fichier>.json ~/.kevin-android/google-play.json && chmod 600 ~/.kevin-android/google-play.json`
   (c'est un mot de passe : jamais dans un dépôt, jamais envoyé par message).
3. **Play Console › Utilisateurs et autorisations › Inviter** l'adresse du compte de service
   (`publication-play@kevin-play.iam.gserviceaccount.com`) avec, au niveau du compte :
   « Afficher les infos sur l'appli », « Publier des applis dans les canaux de test »,
   « Gérer la présence sur le Play Store ». Pas d'accès production : la mise en production reste un geste manuel.
4. **Testeurs** : créer un Google Group (ex. `kevin-testeurs@googlegroups.com`) et y inscrire
   les testeurs une fois pour toutes. On l'ajoute ensuite à chaque appli au lieu de retaper les adresses.
5. Ranger la clé dans les dépôts : `bash mobile/play-secret.sh kevblast` (plusieurs noms possibles).

## Pour chaque nouvelle appli (Kevin, ~30 min, l'API ne sait pas le faire)

1. Play Console › *Créer une application* : nom, langue **français (France)**, jeu ou appli, gratuite.
2. Donner au compte de service, sur cette appli, le droit « Modifier et supprimer les applis
   en brouillon » (*Utilisateurs et autorisations › compte de service › Ajouter une appli*).
   La fusion suivante dans `main` (ou « Run workflow » sur main) envoie alors le premier AAB
   en brouillon sur la piste interne, avec la fiche complète. Le nom de paquet est alors **définitif**.
3. Remplir les questionnaires (*Contenu de l'appli*) : règles de confidentialité (URL), accès,
   annonces, classification du contenu, public cible, sécurité des données.
4. Ajouter le Google Group des testeurs au test interne.

Ensuite, tout est automatique : monter la version, fusionner, la CI envoie en piste interne.
Pour renvoyer sans fusion : onglet *Actions › Android › Run workflow* sur `main`.

## Vers la production (compte personnel récent)

Google exige d'abord un **test fermé avec au moins 12 testeurs inscrits pendant 14 jours d'affilée**,
puis une demande d'accès à la production dans la console. Le même Google Group peut servir
pour le test fermé de toutes les applis. La promotion en production reste un geste manuel.

## Sans la CI (dépôts privés)

Les mêmes voies marchent sur le Mac, depuis le dossier du jeu :

```bash
bundle install
npm run mobile:sync && (cd android && ./gradlew bundleRelease)   # avec KEV_KEYSTORE et KEV_KEYSTORE_PASSWORD
PLAY_SERVICE_ACCOUNT_JSON="$(cat ~/.kevin-android/google-play.json)" \
  bundle exec fastlane interne aab:android/app/build/outputs/bundle/release/app-release.aab version_code:10701
```
