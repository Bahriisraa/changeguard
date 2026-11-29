#!/usr/bin/env bash
# Scenario sain : trois vagues saines, COMPLETED
. "$(dirname "$0")/commun.sh"

creer
if grep -qi '^location:' "$ENTETES"; then ok "en-tete Location"; else echec "pas d'en-tete Location"; fi
appel 200 GET /changes
appel 200 GET "/changes/$ID"
appel 404 GET /changes/999999
appel 400 POST /changes '{"title":""}'
appel 200 POST "/changes/$ID/deployments"
appel 200 GET "/changes/$ID"
contient '"status":"COMPLETED"'
appel 200 GET "/changes/$ID/waves"
contient '"percentage":100'
appel 409 POST "/changes/$ID/deployments"
appel 200 POST "/changes/$ID/rollbacks"
contient '"status":"ROLLED_BACK"'
fin
