#!/usr/bin/env bash
# deliberation-service : quotas, épreuves, copies, deux corrections, arbitrage, calcul, clôture, Kafka.
# Concours fictif (UUID neuf) et 5 candidats insérés dans candidature_connue : aucune autre dépendance.
# Appelle le service directement (port 8084). Kafka actif (KAFKA_ACTIF=true) pour la vérification finale.
cd "$(dirname "$0")/../.."
source scripts/test/lib.sh

DEL="${DEL:-http://localhost:8084}"
D="$DEL/api/deliberations"
JSON='Content-Type: application/json'
PSQLD="docker exec -i pg-concours psql -U concours -d deliberation_db -q"
SU="Authorization: Bearer $(jeton surveillant1)"
C1="Authorization: Bearer $(jeton correcteur1)"
C2="Authorization: Bearer $(jeton correcteur2)"
PR="Authorization: Bearer $(jeton president1)"

CID="$(cat /proc/sys/kernel/random/uuid)"
F1="$(cat /proc/sys/kernel/random/uuid)"
F2="$(cat /proc/sys/kernel/random/uuid)"
P="TD-${CID:0:8}"
echo "Concours fictif : $CID"
for i in 1 2 3 4 5; do
  f=$F1; [ $((i % 2)) -eq 0 ] && f=$F2
  echo "INSERT INTO candidature_connue VALUES ('$P-$i','$CID','$f');" | $PSQLD
done

etape "Accès"
appel "1. Quotas sans jeton" 401 "$D/concours/$CID/quotas"
appel "2. Candidat sur les quotas" 403 -X PUT -H "$A" -H "$JSON" -d '[]' "$D/concours/$CID/quotas"
appel "3. Correcteur sur le calcul" 403 -X POST -H "$C1" "$D/concours/$CID/calcul"

etape "Quotas et épreuves"
appel "4. Quotas (1 place par filière)" 200 -X PUT -H "$AG" -H "$JSON" \
  -d "[{\"filiereId\":\"$F1\",\"places\":1},{\"filiereId\":\"$F2\",\"places\":1}]" "$D/concours/$CID/quotas"
appel "5. Épreuve 1 (coefficient 2)" 201 -X POST -H "$AG" -H "$JSON" \
  -d '{"intitule":"Mathématiques","coefficient":2,"dateEpreuve":"2027-06-01T08:00:00Z"}' "$D/concours/$CID/epreuves"
E1="$(jq -r '.id' "$TMP/rep.json")"
appel "6. Épreuve 2 (coefficient 1)" 201 -X POST -H "$AG" -H "$JSON" \
  -d '{"intitule":"Français","coefficient":1,"dateEpreuve":"2027-06-02T08:00:00Z"}' "$D/concours/$CID/epreuves"
E2="$(jq -r '.id' "$TMP/rep.json")"

etape "Copies"
saisir() { for i in 1 2 3 4; do
  curl -s -H "$SU" -H "$JSON" -d "{\"numeroCandidature\":\"$P-$i\"}" "$D/epreuves/$1/copies" | jq -r '.id'; done; }
mapfile -t K1 < <(saisir "$E1")
mapfile -t K2 < <(saisir "$E2")
ok1="$(printf '%s\n' "${K1[@]}" | grep -vc '^null$')"; ok2="$(printf '%s\n' "${K2[@]}" | grep -vc '^null$')"
noter "7. 4 copies par épreuve (le candidat 5 est absent)" "4/4" "$ok1/$ok2"
appel "8. Copie en double" 409 -X POST -H "$SU" -H "$JSON" -d "{\"numeroCandidature\":\"$P-1\"}" "$D/epreuves/$E1/copies"
appel "9. Candidat inconnu du concours" 404 -X POST -H "$SU" -H "$JSON" -d '{"numeroCandidature":"INCONNU-1"}' "$D/epreuves/$E1/copies"

etape "Corrections"
corriger() { curl -s -o /dev/null -w '%{http_code}\n' -X PUT -H "$1" -H "$JSON" -d "{\"note\":$3}" "$D/copies/$2/correction"; }
MAUVAIS=0
for i in 0 1 2 3; do
  n=$((i + 1)); a=$((20 - 2 * n)); b=$a; [ "$i" -eq 0 ] && b=6   # écart volontaire : épreuve 1, candidat 1
  [ "$(corriger "$C1" "${K1[$i]}" "$a")" = 200 ] || MAUVAIS=$((MAUVAIS + 1))
  [ "$(corriger "$C2" "${K1[$i]}" "$b")" = 200 ] || MAUVAIS=$((MAUVAIS + 1))
  a=$((15 - n))
  [ "$(corriger "$C1" "${K2[$i]}" "$a")" = 200 ] || MAUVAIS=$((MAUVAIS + 1))
  [ "$(corriger "$C2" "${K2[$i]}" "$a")" = 200 ] || MAUVAIS=$((MAUVAIS + 1))
done
noter "10. 16 corrections acceptées (échecs)" 0 "$MAUVAIS"
appel "11. Même correcteur deux fois" 409 -X PUT -H "$C1" -H "$JSON" -d '{"note":10}' "$D/copies/${K1[1]}/correction"
appel "12. Note hors pas de 0,25" 400 -X PUT -H "$C1" -H "$JSON" -d '{"note":10.1}' "$D/copies/${K2[0]}/correction"

etape "Arbitrage"
appel "14. Liste des écarts" 200 -H "$PR" "$D/epreuves/$E1/ecarts"
noter "14b. Un écart détecté" 1 "$(jq -r 'if type=="array" then length else (.content|length) end' "$TMP/rep.json")"
appel "15. Arbitrage par un correcteur" 403 -X PUT -H "$C1" -H "$JSON" -d '{"note":12,"motif":"Écart important."}' "$D/copies/${K1[0]}/arbitrage"
appel "16. Arbitrage par le président" 200 -X PUT -H "$PR" -H "$JSON" -d '{"note":12,"motif":"Écart important, arbitrage du jury."}' "$D/copies/${K1[0]}/arbitrage"

etape "Calcul et clôture"
appel "17. Calcul" 200 -X POST -H "$PR" "$D/concours/$CID/calcul"
noter "17b. 2 admis (1 place par filière)" 2 "$(jq -r '.nombreAdmis' "$TMP/rep.json")"
appel "18. Classement" 200 -H "$PR" "$D/concours/$CID/classement"
appel "19. Clôture" 200 -X POST -H "$PR" "$D/concours/$CID/cloture"
appel "20. Quotas après clôture" 409 -X PUT -H "$AG" -H "$JSON" -d "[{\"filiereId\":\"$F1\",\"places\":3}]" "$D/concours/$CID/quotas"
appel "21. Copie après clôture" 409 -X POST -H "$SU" -H "$JSON" -d "{\"numeroCandidature\":\"$P-5\"}" "$D/epreuves/$E1/copies"

etape "Kafka"
sleep 3
N="$(docker compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 \
  --topic deliberation.cloturee --from-beginning --timeout-ms 10000 2>/dev/null | grep -c "$CID")"
noter "22. deliberation.cloturee publié une fois" 1 "$N"
bilan
