#!/usr/bin/env bash
# Kafka candidature -> centre : valider un dossier SOUMISE AVEC centre, puis vérifier candidat_valide.
# Consomme un dossier SOUMISE (validation définitive). Services lancés avec KAFKA_ACTIF=true.
cd "$(dirname "$0")/../.."
source scripts/test/lib.sh

PSQL="docker exec pg-concours psql -U concours -tA"
ID="$($PSQL -d candidature_db -c "SELECT id FROM candidature WHERE statut='SOUMISE' AND centre_id IS NOT NULL ORDER BY date_creation DESC LIMIT 1")"
[ -n "$ID" ] || { echo "Aucun dossier SOUMISE avec centre : lance d'abord ./scripts/test/pieces.sh" >&2; exit 1; }
NUM="$($PSQL -d candidature_db -c "SELECT numero FROM candidature WHERE id='$ID'")"
echo "Dossier : $NUM ($ID)"

etape "Validation"
appel "1. Validation du dossier avec centre" 200 -X POST -H "$AG" "$GW/api/candidatures/$ID/validation"
sleep 5
etape "Réception par centre-service"
noter "2. Candidat enregistré dans candidat_valide" 1 "$($PSQL -d centre_db -c "SELECT count(*) FROM candidat_valide WHERE candidature_id='$ID'")"
noter "3. Candidat connu de la délibération" 1 "$($PSQL -d deliberation_db -c "SELECT count(*) FROM candidature_connue WHERE numero_candidature='$NUM'")"
bilan
