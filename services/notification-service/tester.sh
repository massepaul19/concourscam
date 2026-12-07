#!/usr/bin/env bash
# Teste notification-service de bout en bout : jetons Keycloak, contacts de test, lot SMS, historique, rôles.
# Usage : ./tester.sh            (service lancé avec ./lancer.sh, Keycloak lancé)
# Variables possibles : MDP (mot de passe des comptes), CLIENT (client_id Keycloak), B, KC,
#                       TOKEN_AGENT et TOKEN_CANDIDAT (si tu as déjà les jetons).
cd "$(dirname "$0")"

B="${B:-http://localhost:8086}"
KC="${KC:-http://localhost:8180/realms/concourscam/protocol/openid-connect/token}"
MONGO=mongo-notification
CONC=51ddc396-d9d6-467e-9059-1601b0b62422
C1=7c1b0c52-5b1e-4d52-9a7e-3a8d0c6f2b11
C2=7c1b0c52-5b1e-4d52-9a7e-3a8d0c6f2b12
LIB=../../scripts/test/lib.sh
TMP="$(mktemp)"
ECHECS=0

mongo() { docker exec "$MONGO" mongosh --quiet notification_db --eval "$1" >/dev/null; }
nettoyer() {
  mongo "db.contacts.deleteMany({concoursId:'$CONC'}); db.notifications.deleteMany({concoursId:'$CONC'}); db.lots.deleteMany({concoursId:'$CONC'});" 2>/dev/null
}
trap 'nettoyer; rm -f "$TMP"' EXIT

jeton() {
  curl -s -X POST "$KC" -d grant_type=password -d client_id="$CLIENT" -d username="$1" -d password="$MDP" \
    | python3 -c 'import sys,json;print(json.load(sys.stdin).get("access_token",""))' 2>/dev/null
}

# ---------- jetons ----------
if [ -z "${TOKEN_AGENT:-}" ] || [ -z "${TOKEN_CANDIDAT:-}" ]; then
  CLIENT="${CLIENT:-$(grep -ho 'client_id=[A-Za-z0-9_.-]*' "$LIB" 2>/dev/null | head -1 | cut -d= -f2)}"
  if [ -z "$CLIENT" ]; then
    echo "ECHEC  client_id Keycloak introuvable. Relance : CLIENT=<ton client_id> ./tester.sh"; exit 1
  fi
  if [ -z "${MDP:-}" ]; then read -rsp "Mot de passe des comptes agent1 et candidat1 : " MDP; echo; fi
  TOKEN_AGENT="$(jeton agent1)"
  TOKEN_CANDIDAT="$(jeton candidat1)"
fi
[ -n "$TOKEN_AGENT" ]    || { echo "ECHEC  jeton agent1 non obtenu (Keycloak lancé ? mot de passe ? client $CLIENT ?)"; exit 1; }
[ -n "$TOKEN_CANDIDAT" ] || { echo "ECHEC  jeton candidat1 non obtenu"; exit 1; }

CAND_ID="$(echo "$TOKEN_CANDIDAT" | python3 -c '
import sys,base64,json
p=sys.stdin.read().strip().split(".")[1]
p+="="*(-len(p)%4)
print(json.loads(base64.urlsafe_b64decode(p))["sub"])')"

# ---------- outils de test ----------
req() {  # req METHODE CHEMIN JETON [CORPS]  ->  CODE et BODY
  local args=(-s -o "$TMP" -w '%{http_code}' -X "$1" "$B$2")
  [ -n "$3" ] && args+=(-H "Authorization: Bearer $3")
  [ -n "${4:-}" ] && args+=(-H 'Content-Type: application/json' -d "$4")
  CODE="$(curl "${args[@]}")"; BODY="$(cat "$TMP")"
}
verifier() {  # verifier "nom" attendu obtenu
  if [ "$2" = "$3" ]; then printf "ok     %s\n" "$1"
  else printf "ECHEC  %s (attendu : %s, obtenu : %s)\n" "$1" "$2" "$3"; ECHECS=$((ECHECS+1)); fi
}

curl -s "$B/actuator/health" | grep -q UP || { echo "ECHEC  le service ne répond pas sur $B (lance ./lancer.sh)"; exit 1; }

# ---------- préparation ----------
nettoyer
mongo "db.contacts.insertMany([
 {_id:'$C1', numero:'CC-2027-000001', candidatId:'$CAND_ID', concoursId:'$CONC', telephone:'+237677000011', email:'test@example.com'},
 {_id:'$C2', numero:'CC-2027-000002', candidatId:'autre',    concoursId:'$CONC', telephone:'+237677000100'}
])"

# ---------- sécurité ----------
req GET /api/notifications "";                 verifier "sans jeton : 401" 401 "$CODE"
req GET /api/notifications "$TOKEN_CANDIDAT";  verifier "candidat sur la liste agent : 403" 403 "$CODE"
req GET /api/notifications/moi "$TOKEN_AGENT"; verifier "agent sur /moi : 403" 403 "$CODE"
req POST /api/notifications/lots "$TOKEN_CANDIDAT" '{"concoursId":"'$CONC'","type":"RESULTATS"}'
verifier "candidat lance un lot : 403" 403 "$CODE"

# ---------- validation ----------
req POST /api/notifications/lots "$TOKEN_AGENT" '{"concoursId":"'$CONC'","type":"ANNONCE"}'
verifier "ANNONCE sans message : 400" 400 "$CODE"
LONG="$(printf 'x%.0s' $(seq 1 161))"
req POST /api/notifications/lots "$TOKEN_AGENT" '{"concoursId":"'$CONC'","type":"ANNONCE","message":"'$LONG'"}'
verifier "message de 161 caractères : 400" 400 "$CODE"
req POST /api/notifications/lots "$TOKEN_AGENT" '{"concoursId":"'$CONC'","type":"INCONNU"}'
verifier "type inconnu : 400" 400 "$CODE"
req POST /api/notifications/lots "$TOKEN_AGENT" '{"concoursId":"pas-un-uuid","type":"RESULTATS"}'
verifier "concoursId invalide : 400" 400 "$CODE"
req GET "/api/notifications?size=0" "$TOKEN_AGENT"; verifier "size=0 : 400" 400 "$CODE"
req GET "/api/notifications?statut=BIDON" "$TOKEN_AGENT"; verifier "statut inconnu : 400" 400 "$CODE"

# ---------- lot SMS ----------
req POST /api/notifications/lots "$TOKEN_AGENT" '{"concoursId":"'$CONC'","type":"ANNONCE","message":"ConcoursCam : test d envoi."}'
verifier "lancer un lot : 202" 202 "$CODE"
verifier "lot : total 2" 2 "$(echo "$BODY" | jq -r .total)"
LOT="$(echo "$BODY" | jq -r .id)"

req GET "/api/notifications/lots/$LOT" "$TOKEN_AGENT"
verifier "lot : statut TERMINE" TERMINE "$(echo "$BODY" | jq -r .statut)"
verifier "lot : 1 envoyé" 1 "$(echo "$BODY" | jq -r .envoyes)"
verifier "lot : 1 échec (numéro en 00)" 1 "$(echo "$BODY" | jq -r .echecs)"
req GET /api/notifications/lots/inconnu "$TOKEN_AGENT"; verifier "lot inconnu : 404" 404 "$CODE"

# ---------- historique ----------
req GET "/api/notifications?size=100" "$TOKEN_AGENT"
verifier "agent : liste 200" 200 "$CODE"
FILTRE="[.content[] | select(.candidatureId==\"$C1\" or .candidatureId==\"$C2\")]"
verifier "agent : 2 messages de test" 2 "$(echo "$BODY" | jq "$FILTRE | length")"
verifier "agent : 1 ENVOYE" 1 "$(echo "$BODY" | jq "$FILTRE | map(select(.statut==\"ENVOYE\")) | length")"
verifier "agent : 1 ECHEC" 1 "$(echo "$BODY" | jq "$FILTRE | map(select(.statut==\"ECHEC\")) | length")"
echo "$BODY" | grep -q '+237677000011' && verifier "aucun numéro complet dans la réponse" absent present \
  || verifier "aucun numéro complet dans la réponse" absent absent
req GET "/api/notifications?statut=ECHEC&size=100" "$TOKEN_AGENT"
verifier "filtre statut=ECHEC" 1 "$(echo "$BODY" | jq "$FILTRE | length")"

# ---------- côté candidat ----------
req GET /api/notifications/moi "$TOKEN_CANDIDAT"
verifier "candidat : 200" 200 "$CODE"
verifier "candidat : voit seulement son message" 1 "$(echo "$BODY" | jq '.content | length')"
verifier "candidat : numéro masqué" "+2376****0011" "$(echo "$BODY" | jq -r '.content[0].destinataire')"
verifier "candidat : statut ENVOYE" ENVOYE "$(echo "$BODY" | jq -r '.content[0].statut')"

echo
if [ $ECHECS -eq 0 ]; then echo "Tout passe. Regarde aussi les logs de ./lancer.sh : « SMS vers +2376****0011 : ... »"
else echo "$ECHECS test(s) en échec."; fi
exit $ECHECS
