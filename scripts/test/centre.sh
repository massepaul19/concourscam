#!/usr/bin/env bash
# Règle centre : une candidature n'est acceptée que sur un centre ouvert pour le concours.
cd "$(dirname "$0")/../.."
source scripts/test/lib.sh

C="$(concours_ouverts | head -1)"
F="$(premiere_filiere "$C")"
CTR_OK="$(premier_centre "$C")"
echo "Concours testé : $C (centre ouvert : $CTR_OK)"

etape "Règle du centre"
appel "1. Centre inconnu" 400 -X POST -H "$A" -H 'Content-Type: application/json' \
  -d "{\"concoursId\":\"$C\",\"filiereId\":\"$F\",\"centreId\":\"00000000-0000-0000-0000-000000000000\"}" "$GW/api/candidatures"
appel "2. centreId absent" 400 -X POST -H "$A" -H 'Content-Type: application/json' \
  -d "{\"concoursId\":\"$C\",\"filiereId\":\"$F\"}" "$GW/api/candidatures"
appel "3. Centre ouvert (409 si déjà candidat)" "201|409" -X POST -H "$A" -H 'Content-Type: application/json' \
  -d "{\"concoursId\":\"$C\",\"filiereId\":\"$F\",\"centreId\":\"$CTR_OK\"}" "$GW/api/candidatures"
bilan
