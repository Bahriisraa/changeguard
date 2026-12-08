#!/usr/bin/env bash
# Scénario 1 : déploiement sain -> COMPLETED (3 vagues SUCCEEDED, environ 15 s)
DIR="$(cd "$(dirname "$0")" && pwd)"
source "$DIR/lib.sh"
echo "== Scénario 1 : déploiement sain =="
ID=$(creer_changement "demo sain")
echo "Changement $ID créé"
deployer "$ID"
vagues "$ID"
etat "$ID"
