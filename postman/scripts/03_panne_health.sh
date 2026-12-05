#!/usr/bin/env bash
# Scénario 3 : panne de health-service -> 503, changement PAUSED
DIR="$(cd "$(dirname "$0")" && pwd)"
source "$DIR/lib.sh"
cd "$DIR/../.." || exit 1
echo "== Scénario 3 : panne de health-service =="
docker compose stop health-service
ID=$(creer_changement "demo panne health")
echo "Changement $ID créé"
deployer "$ID"
etat "$ID"
docker compose start health-service
echo "health-service redémarré : attendre environ 2 minutes avant un nouveau déploiement."
