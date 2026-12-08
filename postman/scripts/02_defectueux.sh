#!/usr/bin/env bash
# Scénario 2 : mauvais changement (BAD_CHANGE=true) -> santé EN_PANNE -> ROLLED_BACK
DIR="$(cd "$(dirname "$0")" && pwd)"
source "$DIR/lib.sh"
cd "$DIR/../.." || exit 1
echo "== Scénario 2 : changement défectueux =="
BAD_CHANGE=true docker compose up -d --force-recreate target-app
attendre_sante EN_PANNE || exit 1
ID=$(creer_changement "demo defectueux")
echo "Changement $ID créé"
deployer "$ID"
vagues "$ID"
etat "$ID"
echo "Retour au mode normal..."
BAD_CHANGE=false docker compose up -d --force-recreate target-app
