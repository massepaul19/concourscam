#!/usr/bin/env bash
# Décision de l'agent : validation et rejet d'un dossier.
# Consomme deux dossiers SOUMISE (décision définitive) : voir la remise en état dans la doc du script.
cd "$(dirname "$0")/../.."
source scripts/test/lib.sh

PSQL="docker exec pg-concours psql -U concours -d candidature_db -tA"
SUB="$(echo "$CAND" | jq -Rr 'split(".")[1] | @base64d | fromjson | .sub')"
# Dossier prêtable : candidat1 ne doit pas avoir une autre candidature au même concours.
PRETABLE="$($PSQL -c "SELECT c.id FROM candidature c WHERE c.statut='SOUMISE' AND c.numero NOT LIKE 'CC-SEED-%' AND (c.candidat_id='$SUB' OR NOT EXISTS (SELECT 1 FROM candidature x WHERE x.candidat_id='$SUB' AND x.concours_id=c.concours_id)) ORDER BY c.date_creation LIMIT 1")"
mapfile -t SOUM < <($PSQL -c "SELECT id FROM candidature WHERE statut='SOUMISE' AND numero NOT LIKE 'CC-SEED-%' ORDER BY (id::text='$PRETABLE') DESC, date_creation LIMIT 2")
BROUILLON="$($PSQL -c "SELECT id FROM candidature WHERE statut='BROUILLON' LIMIT 1")"
if [ "${#SOUM[@]}" -lt 2 ]; then
  echo "Il faut 2 dossiers SOUMISE en base (il y en a ${#SOUM[@]})." >&2
  exit 1
fi
A_REJETER="${SOUM[0]}"
A_VALIDER="${SOUM[1]}"
JSON='Content-Type: application/json'

# Le dossier à rejeter est prêté à candidat1 pendant le test (puis rendu), pour vérifier ce que le candidat lit.
ORIG="$($PSQL -c "SELECT candidat_id FROM candidature WHERE id='$A_REJETER'")"
restaurer() { $PSQL -c "UPDATE candidature SET candidat_id='$ORIG' WHERE id='$A_REJETER'" >/dev/null; }
trap 'restaurer; rm -rf "$TMP"' EXIT
if [ -n "$PRETABLE" ]; then
  $PSQL -c "UPDATE candidature SET candidat_id='$SUB' WHERE id='$A_REJETER'" >/dev/null
fi
echo "À rejeter : $A_REJETER ; à valider : $A_VALIDER ; brouillon : ${BROUILLON:-aucun}"

etape "Accès"
appel "1. Validation sans jeton" 401 -X POST "$GW/api/candidatures/$A_VALIDER/validation"
appel "2. Candidat sur la validation" 403 -X POST -H "$A" "$GW/api/candidatures/$A_VALIDER/validation"
appel "3. Dossier inconnu" 404 -X POST -H "$AG" "$GW/api/candidatures/00000000-0000-0000-0000-000000000000/validation"

etape "Rejet"
appel "4. Motif trop court" 400 -X POST -H "$AG" -H "$JSON" -d '{"motif":"court"}' "$GW/api/candidatures/$A_REJETER/rejet"
appel "5. Rejet avec motif" 200 -X POST -H "$AG" -H "$JSON" -d '{"motif":"L acte de naissance fourni est illisible."}' "$GW/api/candidatures/$A_REJETER/rejet"
if [ -n "$PRETABLE" ]; then
appel "5b. Le candidat lit son dossier rejeté" 200 -H "$A" "$GW/api/candidatures/$A_REJETER"
noter "5c. Le motif est visible du candidat" oui "$(jq -r 'if .motifRejet then "oui" else "non" end' "$TMP/rep.json")"
else
  echo "5b et 5c ignorés : aucun dossier SOUMISE prêtable à candidat1."
fi
appel "6. Rejeter deux fois" 409 -X POST -H "$AG" -H "$JSON" -d '{"motif":"L acte de naissance fourni est illisible."}' "$GW/api/candidatures/$A_REJETER/rejet"
appel "7. Valider un dossier rejeté" 409 -X POST -H "$AG" "$GW/api/candidatures/$A_REJETER/validation"

etape "Validation"
appel "8. Validation" 200 -X POST -H "$AG" "$GW/api/candidatures/$A_VALIDER/validation"
appel "9. Valider deux fois" 409 -X POST -H "$AG" "$GW/api/candidatures/$A_VALIDER/validation"
appel "10. Rejeter un dossier validé" 409 -X POST -H "$AG" -H "$JSON" -d '{"motif":"Motif assez long pour passer."}' "$GW/api/candidatures/$A_VALIDER/rejet"
if [ -n "$BROUILLON" ]; then
  appel "11. Valider un brouillon" 409 -X POST -H "$AG" "$GW/api/candidatures/$BROUILLON/validation"
fi
bilan
