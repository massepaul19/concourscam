#!/usr/bin/env bash
# Kafka centre -> document : répartition d'un concours, puis affectation reçue et convocation PDF.
# Prérequis : dossier de candidat1 VALIDEE avec centre (pieces.sh puis kafka-centre.sh), salles dans le centre.
# Services lancés avec KAFKA_ACTIF=true : candidature, centre, document.
cd "$(dirname "$0")/../.."
source scripts/test/lib.sh

DOC="${DOC:-http://localhost:8088}"
PSQL="docker exec pg-concours psql -U concours -tA"
SUB="$(echo "$CAND" | jq -Rr 'split(".")[1] | @base64d | fromjson | .sub')"
LIGNE="$($PSQL -d candidature_db -c "SELECT id || ' ' || concours_id || ' ' || numero FROM candidature WHERE statut='VALIDEE' AND centre_id IS NOT NULL AND candidat_id='$SUB' ORDER BY date_creation DESC LIMIT 1")"
[ -n "$LIGNE" ] || { echo "Aucun dossier VALIDEE avec centre pour candidat1 : lance pieces.sh puis kafka-centre.sh" >&2; exit 1; }
read -r ID CONC NUM <<<"$LIGNE"
echo "Dossier : $NUM ($ID), concours $CONC"

etape "Répartition (centre-service)"
appel "1. Répartition du concours" 200 -X POST -H "$AG" -H 'Content-Type: application/json' \
  -d '{"dateEpreuve":"2027-06-01T08:00:00Z"}' "$CTR/api/centres/concours/$CONC/repartition"
sleep 5

etape "Réception par document-service"
noter "2. Affectation enregistrée dans document_db" 1 "$($PSQL -d document_db -c "SELECT count(*) FROM affectation WHERE candidature_id='$ID'")"
CODE="$(curl -s -o "$TMP/conv.pdf" -w '%{http_code}' -H "$A" "$DOC/api/candidatures/$ID/convocation")"
noter "3. Convocation (code HTTP)" 200 "$CODE"
noter "3b. Contenu PDF" PDF "$(file -b "$TMP/conv.pdf" | cut -d' ' -f1)"
bilan
