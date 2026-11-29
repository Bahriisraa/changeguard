#!/usr/bin/env bash
HOST=${HOST:-localhost:9090}
# Verifie SAIN / DEGRADE / EN_PANNE a la main (lance les 3 mesures puis lit l'etat dans les 10 s)
DIR="$(dirname "$0")"
for n in 0 4 8; do
  svc=demo-$n
  for i in 1 2 3; do "$DIR/04_report_metrics.sh" $svc 20 $n 120 >/dev/null; done
  echo "erreurs=$n/20 -> "; "$DIR/02_get_health.sh" $svc
done
