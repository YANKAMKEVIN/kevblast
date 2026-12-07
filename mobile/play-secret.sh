#!/usr/bin/env bash
# Range la clé du compte de service Google Play dans les secrets GitHub des dépôts,
# pour que la CI envoie les nouvelles versions en piste interne. À lancer sur ton Mac
# (outil : gh). La clé JSON est téléchargée une seule fois depuis Google Cloud :
# garde-la dans ~/.kevin-android/ avec la clé de signature, jamais dans un dépôt.
#   bash mobile/play-secret.sh                    -> dépôt du dossier courant
#   bash mobile/play-secret.sh kevblast kevlegende -> plusieurs dépôts de Kevin d'un coup
# Chemin de la clé : variable PLAY_JSON, sinon ~/.kevin-android/google-play.json
set -euo pipefail
JSON="${PLAY_JSON:-$HOME/.kevin-android/google-play.json}"
if [ ! -f "$JSON" ]; then
  echo "Clé introuvable : $JSON" >&2
  echo "Télécharge-la depuis Google Cloud (voir docs/google-play.md), puis :" >&2
  echo "  mv ~/Downloads/<fichier>.json ~/.kevin-android/google-play.json && chmod 600 ~/.kevin-android/google-play.json" >&2
  exit 1
fi
grep -q '"type": *"service_account"' "$JSON" || { echo "$JSON n'est pas une clé de compte de service." >&2; exit 1; }
ranger() { # $1 : dépôt (owner/nom) ou vide pour le dépôt du dossier courant
  local R=(); [ -n "$1" ] && R=(-R "$1")
  gh secret set PLAY_SERVICE_ACCOUNT_JSON ${R[@]+"${R[@]}"} < "$JSON"
  echo "Secret Google Play enregistré pour ${1:-$(gh repo view --json nameWithOwner -q .nameWithOwner)}."
}
if [ $# -eq 0 ]; then ranger ""; else for d in "$@"; do ranger "YANKAMKEVIN/$d"; done; fi
