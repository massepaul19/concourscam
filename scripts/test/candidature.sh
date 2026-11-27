#!/usr/bin/env bash
# Parcours de base de candidature-service via la gateway : sécurité, profil, création de candidature,
# doublon, soumission refusée sans pièces, vue de l'agent, contrôle d'éligibilité.
# Le concours et la filière sont choisis seuls (premier concours ouvert). Pour les imposer :
#   ./scripts/test/candidature.sh <CONCOURS_ID> <FILIERE_ID>
set -euo pipefail
. "$(dirname "$0")/lib.sh"

mapfile -t OUVERTS < <(concours_ouverts)
if [ "${#OUVERTS[@]}" -eq 0 ]; then
  echo "Aucun concours ouvert aux inscriptions : rien à tester." >&2
  exit 1
fi
CONCOURS="${1:-${OUVERTS[0]}}"
FILIERE="${2:-$(premiere_filiere "$CONCOURS")}"
echo "Concours testé : $CONCOURS (filière $FILIERE)"
CORPS="{\"concoursId\":\"$CONCOURS\",\"filiereId\":\"$FILIERE\",\"centreId\":\"$(premier_centre "$CONCOURS")\"}"

etape "Sécurité"
appel "1. Sans jeton" 401 "$GW/api/candidats/moi"
appel "2. Agent sur une route candidat" 403 -H "$AG" "$GW/api/candidats/moi"

etape "Profil"
appel "3. Enregistrer le profil" 200 -X PUT -H "$A" -H 'Content-Type: application/json' -d "$(profil_json 2008-05-14 C)" "$GW/api/candidats/moi"
appel "4. Relire le profil" 200 -H "$A" "$GW/api/candidats/moi"

etape "Candidature"
appel "5. Créer la candidature (409 si déjà faite)" "201|409" -X POST -H "$A" -H 'Content-Type: application/json' -d "$CORPS" "$GW/api/candidatures"
appel "6. Doublon" 409 -X POST -H "$A" -H 'Content-Type: application/json' -d "$CORPS" "$GW/api/candidatures"
appel "7. Mes candidatures" 200 -H "$A" "$GW/api/candidatures/moi"
ID="$(jq -r --arg c "$CONCOURS" '[.[]? | select(.concours.id==$c)][0].id // empty' "$TMP/rep.json")"
if [ -n "$ID" ]; then
  STATUT="$(jq -r --arg c "$CONCOURS" '[.[]? | select(.concours.id==$c)][0].statut' "$TMP/rep.json")"
  appel "8. Soumission sans pièces (ou déjà soumise)" 409 -X POST -H "$A" "$GW/api/candidatures/$ID/soumission"
  if [ "$STATUT" = "BROUILLON" ]; then ATTENDU=404; else ATTENDU=200; fi
  appel "9. Agent lit la candidature ($STATUT)" "$ATTENDU" -H "$AG" "$GW/api/candidatures/$ID"
fi

etape "Éligibilité (le profil est modifié puis remis en l'état)"
CS="$(concours_avec_regle SERIE_BAC "${OUVERTS[@]}")"
if [ -n "$CS" ]; then
  CORPS_S="{\"concoursId\":\"$CS\",\"filiereId\":\"$(premiere_filiere "$CS")\",\"centreId\":\"$(premier_centre "$CS")\"}"
  curl -s -o /dev/null -X PUT -H "$A" -H 'Content-Type: application/json' -d "$(profil_json 2008-05-14 A)" "$GW/api/candidats/moi" || true
  appel "10. Série hors liste (409 si déjà candidat)" "422|409" -X POST -H "$A" -H 'Content-Type: application/json' -d "$CORPS_S" "$GW/api/candidatures"
else
  echo "10. Aucun concours ouvert avec une règle de série : test ignoré"
fi
CA="$(concours_avec_regle AGE "${OUVERTS[@]}")"
if [ -n "$CA" ]; then
  CORPS_A="{\"concoursId\":\"$CA\",\"filiereId\":\"$(premiere_filiere "$CA")\",\"centreId\":\"$(premier_centre "$CA")\"}"
  curl -s -o /dev/null -X PUT -H "$A" -H 'Content-Type: application/json' -d "$(profil_json 1990-01-01 C)" "$GW/api/candidats/moi" || true
  appel "11. Âge hors limites (409 si déjà candidat)" "422|409" -X POST -H "$A" -H 'Content-Type: application/json' -d "$CORPS_A" "$GW/api/candidatures"
else
  echo "11. Aucun concours ouvert avec une règle d'âge : test ignoré"
fi
assurer_profil

bilan
