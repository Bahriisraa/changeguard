#!/usr/bin/env bash
# Scénario 4 : panne d'approval-service -> 503, changement PENDING_APPROVAL
DIR="$(cd "$(dirname "$0")" && pwd)"
source "$DIR/lib.sh"
cd "$DIR/../.." || exit 1
echo "== Scénario 4 : panne d'approval-service =="
docker compose stop approval-service
ID=$(creer_changement "demo panne approval")
echo "Changement $ID créé"
deployer "$ID"
etat "$ID"
docker compose start approval-service
echo "approval-service redémarré."
