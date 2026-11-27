#!/usr/bin/env bash
# centre-service : répartition, affectations et présence.
# Concours fictif et validés fictifs, insérés directement dans centre_db : aucune donnée réelle n'est touchée.
# Rejouable : les données du concours fictif sont effacées au début.
cd "$(dirname "$0")/../.."
source scripts/test/lib.sh

SURV="$(jeton surveillant1)"
if [ -z "$SURV" ]; then
  echo "Jeton surveillant1 impossible : le compte existe-t-il ? (scripts/keycloak-dev.sh le crée)" >&2
  exit 1
fi
SV="Authorization: Bearer $SURV"
JSON='Content-Type: application/json'
PSQL="docker exec pg-concours psql -U concours -d centre_db -tA"
CONC=00000000-0000-4000-8000-00000000c001
SUB="$(echo "$CAND" | jq -Rr 'split(".")[1] | @base64d | fromjson | .sub')"
DATE='{"dateEpreuve":"2027-04-20T08:00:00+01:00"}'
V1=00000000-0000-4000-8000-0000000000b1
V2=00000000-0000-4000-8000-0000000000b2
V3=00000000-0000-4000-8000-0000000000b3
V4=00000000-0000-4000-8000-0000000000b4
V5=00000000-0000-4000-8000-0000000000b5
INCONNU=00000000-0000-4000-8000-0000000000ff
NOM_CTR="Centre Test Répartition"
LISTE="$CTR/api/centres/concours/$CONC/affectations"

# Préparation : centre et deux salles de 2 places, ouverts pour le concours fictif.
curl -s -o /dev/null -X POST -H "$AG" -H "$JSON" -d "{\"nom\":\"$NOM_CTR\",\"ville\":\"Yaoundé\"}" "$CTR/api/centres" || true
CTRID="$(curl -s "$CTR/api/centres" | jq -r --arg n "$NOM_CTR" '[.[] | select(.nom==$n)][0].id // empty')"
[ -n "$CTRID" ] || { echo "Centre de test introuvable : centre-service tourne-t-il sur $CTR ?" >&2; exit 1; }
for s in A B; do
  curl -s -o /dev/null -X POST -H "$AG" -H "$JSON" -d "{\"nom\":\"Test Salle $s\",\"capacite\":2}" "$CTR/api/centres/$CTRID/salles" || true
done
curl -s -o /dev/null -X PUT -H "$AG" -H "$JSON" -d "[\"$CTRID\"]" "$CTR/api/centres/concours/$CONC/ouverts" || true
$PSQL -c "DELETE FROM presence WHERE affectation_id IN (SELECT id FROM affectation WHERE concours_id='$CONC'); DELETE FROM affectation WHERE concours_id='$CONC'; DELETE FROM candidat_valide WHERE concours_id='$CONC';" >/dev/null

# valide <candidature> <candidat> <numéro>
valide() { $PSQL -c "INSERT INTO candidat_valide VALUES ('$1','$CONC','$2','$3','$CTRID') ON CONFLICT DO NOTHING" >/dev/null; }
# plan : le contenu de la liste, sous la forme numéro:salle:place;...
plan() { curl -s -H "$AG" "$LISTE?size=10" | jq -r '[.content[] | "\(.numero):\(.salle):\(.numeroPlace)"] | join(";")'; }
P1="CC-TEST-000001:Test Salle A:1;CC-TEST-000002:Test Salle A:2;CC-TEST-000003:Test Salle B:1"
echo "Centre de test : $CTRID ; concours fictif : $CONC"

etape "Accès à la répartition"
appel "1. Sans jeton" 401 -X POST -H "$JSON" -d "$DATE" "$CTR/api/centres/concours/$CONC/repartition"
appel "2. Candidat" 403 -X POST -H "$A" -H "$JSON" -d "$DATE" "$CTR/api/centres/concours/$CONC/repartition"
appel "3. Surveillant" 403 -X POST -H "$SV" -H "$JSON" -d "$DATE" "$CTR/api/centres/concours/$CONC/repartition"
appel "4. dateEpreuve absente" 400 -X POST -H "$AG" -H "$JSON" -d '{}' "$CTR/api/centres/concours/$CONC/repartition"

etape "Capacité (4 places, 5 validés)"
valide $V1 "$SUB" CC-TEST-000001
valide $V2 00000000-0000-4000-8000-0000000000c2 CC-TEST-000002
valide $V3 00000000-0000-4000-8000-0000000000c3 CC-TEST-000003
valide $V4 00000000-0000-4000-8000-0000000000c4 CC-TEST-000004
valide $V5 00000000-0000-4000-8000-0000000000c5 CC-TEST-000005
appel "5. Capacité insuffisante" 409 -X POST -H "$AG" -H "$JSON" -d "$DATE" "$CTR/api/centres/concours/$CONC/repartition"
noter "6. Rien n'a été affecté" 0 "$($PSQL -c "SELECT count(*) FROM affectation WHERE concours_id='$CONC'")"
$PSQL -c "DELETE FROM candidat_valide WHERE concours_id='$CONC' AND numero IN ('CC-TEST-000004','CC-TEST-000005')" >/dev/null

etape "Répartition et relance"
appel "7. Répartir 3 validés" 200 -X POST -H "$AG" -H "$JSON" -d "$DATE" "$CTR/api/centres/concours/$CONC/repartition"
noter "7b. 3 placés, 0 déjà placé" "3/0" "$(jq -r '"\(.affectes)/\(.dejaAffectes)"' "$TMP/rep.json")"
noter "8. Salles remplies dans l'ordre" "$P1" "$(plan)"
valide $V4 00000000-0000-4000-8000-0000000000c4 CC-TEST-000004
appel "9. Relance avec un nouveau validé" 200 -X POST -H "$AG" -H "$JSON" -d "$DATE" "$CTR/api/centres/concours/$CONC/repartition"
noter "9b. 1 placé, 3 déjà placés" "1/3" "$(jq -r '"\(.affectes)/\(.dejaAffectes)"' "$TMP/rep.json")"
noter "10. Les premiers n'ont pas bougé" "$P1;CC-TEST-000004:Test Salle B:2" "$(plan)"
appel "11. Relance sans nouveau validé" 200 -X POST -H "$AG" -H "$JSON" -d "$DATE" "$CTR/api/centres/concours/$CONC/repartition"
noter "11b. 0 placé, 4 déjà placés" "0/4" "$(jq -r '"\(.affectes)/\(.dejaAffectes)"' "$TMP/rep.json")"
noter "12. Centre choisi respecté" "$NOM_CTR" "$(curl -s -H "$AG" "$LISTE?size=10" | jq -r '[.content[].centre] | unique | join(",")')"

etape "Affectations"
appel "13. Page 0, taille 2" 200 -H "$AG" "$LISTE?page=0&size=2"
noter "13b. 2 éléments, 4 au total, 2 pages" "2/4/2" "$(jq -r '"\(.content|length)/\(.totalElements)/\(.totalPages)"' "$TMP/rep.json")"
appel "14. Taille 0" 400 -H "$AG" "$LISTE?size=0"
appel "15. Candidat sur la liste" 403 -H "$A" "$LISTE"
appel "16. Mes affectations (candidat1)" 200 -H "$A" "$CTR/api/centres/affectations/moi"
noter "16b. Une affectation, la bonne" "1 CC-TEST-000001" "$(jq -r '"\(length) \(.[0].numero)"' "$TMP/rep.json")"
appel "17. Agent sur mes affectations" 403 -H "$AG" "$CTR/api/centres/affectations/moi"

etape "Présence"
appel "18. Candidat sans affectation" 404 -X POST -H "$SV" -H "$JSON" -d "{\"candidatureId\":\"$INCONNU\"}" "$CTR/api/centres/presences"
appel "19. Candidat sur la présence" 403 -X POST -H "$A" -H "$JSON" -d "{\"candidatureId\":\"$V1\"}" "$CTR/api/centres/presences"
appel "20. Agent sur la présence" 403 -X POST -H "$AG" -H "$JSON" -d "{\"candidatureId\":\"$V1\"}" "$CTR/api/centres/presences"
appel "21. Présence enregistrée" 201 -X POST -H "$SV" -H "$JSON" -d "{\"candidatureId\":\"$V1\"}" "$CTR/api/centres/presences"
appel "22. Présence deux fois" 409 -X POST -H "$SV" -H "$JSON" -d "{\"candidatureId\":\"$V1\"}" "$CTR/api/centres/presences"
appel "23. Le candidat se voit présent" 200 -H "$A" "$CTR/api/centres/affectations/moi"
noter "23b. present vaut true" true "$(jq -r '.[0].present' "$TMP/rep.json")"
bilan
