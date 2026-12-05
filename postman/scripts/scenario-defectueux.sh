#!/usr/bin/env bash
# Scenario defectueux : service EN_PANNE, rollback automatique
. "$(dirname "$0")/commun.sh"

creer
appel 200 POST "/changes/$ID/deployments"
appel 200 GET "/changes/$ID"
contient '"status":"ROLLED_BACK"'
appel 409 POST "/changes/$ID/rollbacks"
fin
