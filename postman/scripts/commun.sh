# Fonctions partagees par les scripts des routes de change-service
BASE="${BASE:-http://localhost:8080/api/v1}"
ECHECS=0
CORPS="$(mktemp)"
ENTETES="$(mktemp)"
trap 'rm -f "$CORPS" "$ENTETES"' EXIT

ok()    { echo "OK    $1"; }
echec() { echo "ECHEC $1"; ECHECS=$((ECHECS+1)); }

# appel CODE_ATTENDU METHODE CHEMIN [JSON]
appel() {
  local attendu="$1" methode="$2" chemin="$3" json="${4:-}" code
  local args=(-s --max-time 60 -X "$methode" -D "$ENTETES" -o "$CORPS" -w '%{http_code}')
  if [ -n "$json" ]; then
    args+=(-H 'Content-Type: application/json' -d "$json")
  fi
  : > "$CORPS"
  code="$(curl "${args[@]}" "$BASE$chemin" || true)"
  if [ "$code" = "$attendu" ]; then
    ok "$methode $chemin -> $code"
  else
    echec "$methode $chemin -> $code (attendu $attendu) $(cat "$CORPS")"
  fi
}

# contient TEXTE : verifie la derniere reponse
contient() {
  if grep -q "$1" "$CORPS"; then
    ok "reponse contient $1"
  else
    echec "reponse sans $1 : $(cat "$CORPS")"
  fi
}

creer() {
  appel 201 POST /changes '{"title":"Mise a jour du panier v2","targetService":"target-app","requestedBy":"p1@example.com"}'
  ID="$(sed -n 's/.*"id":\([0-9][0-9]*\).*/\1/p' "$CORPS")"
  if [ -z "$ID" ]; then
    echo "Creation impossible : change-service est-il demarre sur $BASE ?"
    exit 1
  fi
}

fin() {
  echo "Echecs : $ECHECS"
  [ "$ECHECS" -eq 0 ]
}
