#!/usr/bin/env bash
# Fonctions communes aux scénarios de démonstration ChangeGuard.
# Variables modifiables : BASE (URL de l'API) et GRPCURL (commande grpcurl).
BASE="${BASE:-http://localhost:8080/api/v1}"
GRPCURL="${GRPCURL:-docker run --rm --network host fullstorydev/grpcurl}"

creer_changement() {  # $1 = titre
  curl -s -X POST "$BASE/changes" -H "Content-Type: application/json" \
    -d "{\"title\":\"$1\",\"targetService\":\"target-app\",\"requestedBy\":\"demo\"}" \
    | python3 -c "import sys,json;print(json.load(sys.stdin)['id'])"
}

deployer() {  # $1 = id du changement (synchrone, environ 15 s)
  curl -s -i --max-time 70 -X POST "$BASE/changes/$1/deployments"
  echo
}

etat() {  # $1 = id du changement
  curl -s "$BASE/changes/$1"
  echo
}

vagues() {  # $1 = id du changement
  curl -s "$BASE/changes/$1/waves"
  echo
}

sante() {
  $GRPCURL -plaintext -d '{"service_name":"target-app"}' localhost:9090 \
    changeguard.health.v1.HealthService/GetServiceHealth
}

attendre_sante() {  # $1 = état attendu (SAIN, DEGRADE, EN_PANNE), 60 s maximum
  for _ in $(seq 1 30); do
    if sante 2>/dev/null | grep -q "\"$1\""; then
      echo "Santé de target-app : $1"
      return 0
    fi
    sleep 2
  done
  echo "Etat $1 non atteint après 60 s" >&2
  return 1
}
