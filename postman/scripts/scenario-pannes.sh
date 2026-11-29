#!/usr/bin/env bash
# Pannes : arreter le service AVANT de lancer le script
# Usage : scenario-pannes.sh health | approval
. "$(dirname "$0")/commun.sh"

case "${1:-}" in
  health)
    creer
    appel 503 POST "/changes/$ID/deployments"
    appel 200 GET "/changes/$ID"
    contient '"status":"PAUSED"'
    appel 200 POST "/changes/$ID/rollbacks"
    ;;
  approval)
    creer
    appel 503 POST "/changes/$ID/deployments"
    appel 200 GET "/changes/$ID"
    contient '"status":"PENDING_APPROVAL"'
    appel 409 POST "/changes/$ID/rollbacks"
    ;;
  *)
    echo "Usage : scenario-pannes.sh health|approval"
    exit 2
    ;;
esac
fin
