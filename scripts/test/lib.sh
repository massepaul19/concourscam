#!/usr/bin/env bash
# Fonctions communes des scripts de test. Ne se lance pas seul : les autres scripts le chargent.
# Variables utiles : GW (adresse de la gateway), PW (mot de passe des comptes de test, demandé si absent).
GW="${GW:-http://localhost:8090}"
KC="${KC:-http://localhost:8180/realms/concourscam/protocol/openid-connect/token}"
CTR="${CTR:-http://localhost:8087}"   # centre-service (route publique GET /api/centres)

command -v jq >/dev/null || { echo "jq est requis : sudo apt install jq" >&2; exit 1; }

if [ -z "${PW:-}" ]; then
  read -r -s -p "Mot de passe des comptes de test : " PW
  echo
  export PW
fi

jeton() {
  curl -s -d client_id=concourscam-web -d grant_type=password -d "username=$1" \
    --data-urlencode "password=$PW" "$KC" | jq -r '.access_token // empty'
}

CAND="$(jeton candidat1)"
AGENT="$(jeton agent1)"
if [ -z "$CAND" ] || [ -z "$AGENT" ]; then
  echo "Jeton impossible : mot de passe faux ou Keycloak arrêté ?" >&2
  exit 1
fi
A="Authorization: Bearer $CAND"
AG="Authorization: Bearer $AGENT"

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
OK=0
KO=0

etape() {
  echo
  echo "### $1"
}

# noter <libellé> <attendu, alternatives séparées par |> <obtenu> [détail]
noter() {
  local label="$1" attendu="$2" obtenu="$3" detail="${4:-}" marque="ok   "
  if [[ "|$attendu|" == *"|$obtenu|"* ]]; then
    OK=$((OK + 1))
  else
    KO=$((KO + 1))
    marque="ECHEC"
  fi
  printf '%s %-52s attendu %-10s obtenu %-8s %s\n' "$marque" "$label" "$attendu" "$obtenu" "$detail"
}

# appel <libellé> <code attendu> <arguments curl...> : le corps de la réponse reste dans $TMP/rep.json
appel() {
  local label="$1" attendu="$2" http detail
  shift 2
  http="$(curl -s -o "$TMP/rep.json" -w '%{http_code}' "$@" || true)"
  detail="$(jq -r '.code // .statut // empty' "$TMP/rep.json" 2>/dev/null || true)"
  noter "$label" "$attendu" "$http" "$detail"
}

bilan() {
  echo
  echo "Bilan : $OK ok, $KO échec(s)"
  [ "$KO" -eq 0 ]
}

# profil_json <date de naissance> <série> : profil de test du candidat
profil_json() {
  printf '{"nom":"Mballa","prenoms":"Aïcha Carine","dateNaissance":"%s","lieuNaissance":"Yaoundé","sexe":"FEMININ","nationalite":"Camerounaise","telephone":"+237677000000","diplome":"BACCALAUREAT","serie":"%s","anneeObtentionDiplome":2026}' "$1" "$2"
}

# Enregistre le profil de test sans rien afficher (utile avant de créer une candidature).
assurer_profil() {
  curl -s -o /dev/null -X PUT -H "$A" -H 'Content-Type: application/json' \
    -d "$(profil_json 2008-05-14 C)" "$GW/api/candidats/moi" || true
}

# Affiche l'identifiant de chaque concours dont les inscriptions sont ouvertes (toutes les pages).
concours_ouverts() {
  local p=0 rep total
  while :; do
    rep="$(curl -s -H "$A" "$GW/api/concours?size=5&page=$p")"
    echo "$rep" | jq -r '.content[]? | select(.inscriptionsOuvertes==true) | .id'
    total="$(echo "$rep" | jq -r '.totalPages // 0')"
    p=$((p + 1))
    [ "$p" -lt "$total" ] || break
  done
}

# premiere_filiere <concours> : identifiant de la première filière du concours
premiere_filiere() {
  curl -s "$GW/api/concours/$1" | jq -r '.filieres[0].filiereId // empty'
}

# concours_avec_regle <type de règle> <concours...> : premier concours qui a une règle de ce type
concours_avec_regle() {
  local t="$1" c n
  shift
  for c in "$@"; do
    n="$(curl -s "$GW/api/concours/$c" | jq -r --arg t "$t" '[.regles[]? | select(.type==$t)] | length')"
    if [ "$n" != "0" ] && [ -n "$n" ]; then
      echo "$c"
      return 0
    fi
  done
  return 0
}

# premier_centre <concours> : identifiant du premier centre ouvert pour ce concours
premier_centre() {
  curl -s "$CTR/api/centres?concoursId=$1" | jq -r '.[0].id // empty'
}

# Affiche l'identifiant d'un brouillon du candidat. S'il n'en a pas, en crée un sur le premier
# concours ouvert où il est éligible et n'a pas encore candidaté.
obtenir_brouillon() {
  local id c f code ctr
  id="$(curl -s -H "$A" "$GW/api/candidatures/moi" | jq -r '[.[]? | select(.statut=="BROUILLON")][0].id // empty')"
  if [ -n "$id" ]; then
    echo "$id"
    return 0
  fi
  for c in $(concours_ouverts); do
    f="$(premiere_filiere "$c")"
    [ -n "$f" ] || continue
    ctr="$(premier_centre "$c")"
    [ -n "$ctr" ] || continue
    code="$(curl -s -o "$TMP/cree.json" -w '%{http_code}' -X POST -H "$A" -H 'Content-Type: application/json' \
      -d "{\"concoursId\":\"$c\",\"filiereId\":\"$f\",\"centreId\":\"$ctr\"}" "$GW/api/candidatures" || true)"
    if [ "$code" = "201" ]; then
      jq -r '.id' "$TMP/cree.json"
      return 0
    fi
  done
  return 1
}
