#!/usr/bin/env bash
# deliberation-service : quotas, épreuves, copies anonymes, double correction, arbitrage, calcul, clôture.
# Concours fictif (UUID aléatoire à chaque lancement) et candidatures fictives insérées dans deliberation_db.
# Rejouable : rien n'est effacé, chaque lancement utilise de nouveaux identifiants.
cd "$(dirname "$0")/../.."
source scripts/test/lib.sh

for compte in correcteur1 correcteur2 president1; do
  if [ -z "$(jeton $compte)" ]; then
    echo "Jeton $compte impossible : le compte existe-t-il ? (scripts/keycloak-dev.sh)" >&2
    exit 1
  fi
done
C1H="Authorization: Bearer $(jeton correcteur1)"
C2H="Authorization: Bearer $(jeton correcteur2)"
PR="Authorization: Bearer $(jeton president1)"
JSON='Content-Type: application/json'
DLB="${DLB:-http://localhost:8084}"
B="$DLB/api/deliberations"
PSQL="docker exec pg-concours psql -U concours -d deliberation_db -tA"
uuid() { cat /proc/sys/kernel/random/uuid; }

CONC="$(uuid)"
AUTRE="$(uuid)"
FIL="$(uuid)"
SUF="$(uuid | cut -c1-8)"
CB="$B/concours/$CONC"
DATE='2027-04-20T07:00:00Z'
declare -A NUM CM CF
for i in 1 2 3 4; do
  NUM[$i]="CC-TD-$SUF-$i"
  $PSQL -c "INSERT INTO candidature_connue VALUES ('${NUM[$i]}','$CONC','$FIL') ON CONFLICT DO NOTHING" >/dev/null
done
echo "Concours fictif : $CONC ; filière : $FIL"

# corrige <jeton> <note> <copie> : appel silencieux pour les corrections en série
corrige() { curl -s -o /dev/null -X PUT -H "$1" -H "$JSON" -d "{\"note\":$2}" "$B/copies/$3/correction"; }

etape "Accès"
appel "1. Sans jeton" 401 "$CB/epreuves"
appel "2. Candidat sur les épreuves" 403 -H "$A" "$CB/epreuves"
appel "3. Correcteur crée une épreuve" 403 -X POST -H "$C1H" -H "$JSON" \
  -d "{\"intitule\":\"Épreuve de test\",\"coefficient\":1,\"dateEpreuve\":\"$DATE\"}" "$CB/epreuves"

etape "Quotas"
appel "4. Liste de quotas vide" 400 -X PUT -H "$AG" -H "$JSON" -d '[]' "$CB/quotas"
appel "5. Places négatives" 400 -X PUT -H "$AG" -H "$JSON" -d "[{\"filiereId\":\"$FIL\",\"places\":-1}]" "$CB/quotas"
appel "6. Quota de 2 places" 200 -X PUT -H "$AG" -H "$JSON" -d "[{\"filiereId\":\"$FIL\",\"places\":2}]" "$CB/quotas"
appel "7. Relecture des quotas" 200 -H "$AG" "$CB/quotas"
noter "7b. 1 quota de 2 places" "1/2" "$(jq -r '"\(length)/\(.[0].places)"' "$TMP/rep.json")"

etape "Épreuves"
appel "8. Épreuve Maths (coef 3)" 201 -X POST -H "$AG" -H "$JSON" \
  -d "{\"intitule\":\"Mathématiques\",\"coefficient\":3,\"dateEpreuve\":\"$DATE\"}" "$CB/epreuves"
EM="$(jq -r '.id' "$TMP/rep.json")"
appel "9. Épreuve Français (coef 2)" 201 -X POST -H "$AG" -H "$JSON" \
  -d "{\"intitule\":\"Français\",\"coefficient\":2,\"dateEpreuve\":\"$DATE\"}" "$CB/epreuves"
EF="$(jq -r '.id' "$TMP/rep.json")"
appel "10. Liste des épreuves" 200 -H "$AG" "$CB/epreuves"
noter "10b. 2 épreuves" 2 "$(jq -r 'length' "$TMP/rep.json")"

etape "Copies et anonymat"
appel "11. Candidat enregistre une copie" 403 -X POST -H "$A" -H "$JSON" -d "{\"numeroCandidature\":\"${NUM[1]}\"}" "$B/epreuves/$EM/copies"
for i in 1 2 3 4; do
  appel "12.$i Copie maths du candidat $i" 201 -X POST -H "$AG" -H "$JSON" -d "{\"numeroCandidature\":\"${NUM[$i]}\"}" "$B/epreuves/$EM/copies"
  CM[$i]="$(jq -r '.id' "$TMP/rep.json")"
  if [ "$i" = 1 ]; then
    noter "12b. Numéro de copie anonyme (A-xxxx)" true "$(jq -r '.numeroCopie | test("^A-[0-9]{4,6}$")' "$TMP/rep.json")"
    noter "12c. La réponse ne contient pas le numéro de candidature" false "$(jq -r 'tostring | contains("CC-TD")' "$TMP/rep.json")"
  fi
  appel "13.$i Copie français du candidat $i" 201 -X POST -H "$AG" -H "$JSON" -d "{\"numeroCandidature\":\"${NUM[$i]}\"}" "$B/epreuves/$EF/copies"
  CF[$i]="$(jq -r '.id' "$TMP/rep.json")"
done
appel "14. Copie en double" 409 -X POST -H "$AG" -H "$JSON" -d "{\"numeroCandidature\":\"${NUM[1]}\"}" "$B/epreuves/$EM/copies"
appel "15. Candidature inconnue" 404 -X POST -H "$AG" -H "$JSON" -d '{"numeroCandidature":"CC-INCONNU-0"}' "$B/epreuves/$EM/copies"

etape "Corrections"
appel "16. Copies à corriger (correcteur1)" 200 -H "$C1H" "$B/epreuves/$EM/copies-a-corriger"
noter "16b. 4 copies" 4 "$(jq -r '.totalElements' "$TMP/rep.json")"
noter "16c. Aucun numéro de candidature visible" false "$(jq -r 'tostring | contains("CC-TD")' "$TMP/rep.json")"
appel "17. Agent sur les copies à corriger" 403 -H "$AG" "$B/epreuves/$EM/copies-a-corriger"
appel "18. Note hors pas de 0,25" 400 -X PUT -H "$C1H" -H "$JSON" -d '{"note":10.1}' "$B/copies/${CM[1]}/correction"
appel "19. Agent corrige" 403 -X PUT -H "$AG" -H "$JSON" -d '{"note":10}' "$B/copies/${CM[1]}/correction"
appel "20. Première correction" 200 -X PUT -H "$C1H" -H "$JSON" -d '{"note":16}' "$B/copies/${CM[1]}/correction"
noter "20b. Statut CORRECTION_1" CORRECTION_1 "$(jq -r '.statut' "$TMP/rep.json")"
noter "20c. Pas de note finale renvoyée" null "$(jq -r '.noteFinale' "$TMP/rep.json")"
appel "21. Même correcteur deux fois" 409 -X PUT -H "$C1H" -H "$JSON" -d '{"note":16}' "$B/copies/${CM[1]}/correction"
noter "21b. Code MEME_CORRECTEUR" true "$(jq -r 'tostring | contains("MEME_CORRECTEUR")' "$TMP/rep.json")"
appel "22. Calcul avec des copies non corrigées" 409 -X POST -H "$PR" "$CB/calcul"
noter "22b. Code CORRECTIONS_INCOMPLETES" true "$(jq -r 'tostring | contains("CORRECTIONS_INCOMPLETES")' "$TMP/rep.json")"
appel "23. Seconde correction (écart 0)" 200 -X PUT -H "$C2H" -H "$JSON" -d '{"note":16}' "$B/copies/${CM[1]}/correction"
noter "23b. Statut CORRIGEE" CORRIGEE "$(jq -r '.statut' "$TMP/rep.json")"

# Corrections en série : maths (16/16, 14/9, 9/11, 6/6) et français (14/14, 12/12, 10/10, 8/8)
M1=(0 16 14 9 6); M2=(0 16 9 11 6); F=(0 14 12 10 8)
for i in 2 3 4; do corrige "$C1H" "${M1[$i]}" "${CM[$i]}"; corrige "$C2H" "${M2[$i]}" "${CM[$i]}"; done
for i in 1 2 3 4; do corrige "$C1H" "${F[$i]}" "${CF[$i]}"; corrige "$C2H" "${F[$i]}" "${CF[$i]}"; done
appel "24. Plus rien à corriger (correcteur1, maths)" 200 -H "$C1H" "$B/epreuves/$EM/copies-a-corriger"
noter "24b. 0 copie" 0 "$(jq -r '.totalElements' "$TMP/rep.json")"

etape "Arbitrage (copie maths du candidat 2 : 14 et 9)"
appel "25. Écarts de l'épreuve de maths" 200 -H "$PR" "$B/epreuves/$EM/ecarts"
noter "25b. 1 écart de 5 points" "1/5" "$(jq -r '"\(.totalElements)/\(.content[0].ecart)"' "$TMP/rep.json")"
appel "26. Correcteur sur les écarts" 403 -H "$C1H" "$B/epreuves/$EM/ecarts"
appel "27. Calcul avec un arbitrage en attente" 409 -X POST -H "$PR" "$CB/calcul"
noter "27b. Code ARBITRAGES_EN_ATTENTE" true "$(jq -r 'tostring | contains("ARBITRAGES_EN_ATTENTE")' "$TMP/rep.json")"
appel "28. Agent arbitre" 403 -X PUT -H "$AG" -H "$JSON" -d '{"note":12,"motif":"Motif de test valide"}' "$B/copies/${CM[2]}/arbitrage"
appel "29. Arbitrage du président" 200 -X PUT -H "$PR" -H "$JSON" -d '{"note":12,"motif":"Écart supérieur à 3 points"}' "$B/copies/${CM[2]}/arbitrage"
noter "29b. ARBITREE, note finale 12" "ARBITREE/12" "$(jq -r '"\(.statut)/\(.noteFinale)"' "$TMP/rep.json")"
appel "30. Arbitrage une deuxième fois" 409 -X PUT -H "$PR" -H "$JSON" -d '{"note":13,"motif":"Motif de test valide"}' "$B/copies/${CM[2]}/arbitrage"
appel "31. Arbitrage d'une copie sans écart" 409 -X PUT -H "$PR" -H "$JSON" -d '{"note":13,"motif":"Motif de test valide"}' "$B/copies/${CM[1]}/arbitrage"

etape "Calcul et classement (2 places : 2 admis, 1 en attente, 1 refusé)"
appel "32. Classement avant calcul" 409 -H "$PR" "$CB/classement"
appel "33. Agent lance le calcul" 403 -X POST -H "$AG" "$CB/calcul"
appel "34. Calcul" 200 -X POST -H "$PR" "$CB/calcul"
noter "34b. 4 candidats : 2 admis, 1 attente, 1 refusé" "4/2/1/1" \
  "$(jq -r '"\(.nombreCandidats)/\(.nombreAdmis)/\(.nombreListeAttente)/\(.nombreRefuses)"' "$TMP/rep.json")"
appel "35. Classement" 200 -H "$PR" "$CB/classement"
noter "35b. Rangs 1 2 3 4" "1 2 3 4" "$(jq -r '[.content[].rang] | join(" ")' "$TMP/rep.json")"
noter "35c. Décisions" "ADMIS ADMIS LISTE_ATTENTE REFUSE" "$(jq -r '[.content[].decision] | join(" ")' "$TMP/rep.json")"
noter "35d. Moyenne du premier (15,2)" 15.2 "$(jq -r '.content[0].moyenne' "$TMP/rep.json")"
noter "35e. Le premier est le candidat 1" "${NUM[1]}" "$(jq -r '.content[0].numeroCandidature' "$TMP/rep.json")"
noter "35f. Rang 1 sur la liste d'attente pour le 3e" 1 "$(jq -r '.content[2].rangListeAttente' "$TMP/rep.json")"
appel "36. Filtre decision=ADMIS" 200 -H "$PR" "$CB/classement?decision=ADMIS"
noter "36b. 2 admis" 2 "$(jq -r '.totalElements' "$TMP/rep.json")"
appel "37. Taille 0" 400 -H "$PR" "$CB/classement?size=0"
appel "38. Candidat sur le classement" 403 -H "$A" "$CB/classement"
appel "39. Calcul rejoué" 200 -X POST -H "$PR" "$CB/calcul"

etape "Clôture"
appel "40. Clôture sans calcul (autre concours)" 409 -X POST -H "$PR" "$B/concours/$AUTRE/cloture"
noter "40b. Code CALCUL_NON_FAIT" true "$(jq -r 'tostring | contains("CALCUL_NON_FAIT")' "$TMP/rep.json")"
appel "41. Agent clôture" 403 -X POST -H "$AG" "$CB/cloture"
appel "42. Clôture" 200 -X POST -H "$PR" "$CB/cloture"
noter "42b. Statut CLOTUREE" CLOTUREE "$(jq -r '.statut' "$TMP/rep.json")"
appel "43. Clôture deux fois" 409 -X POST -H "$PR" "$CB/cloture"
appel "44. Calcul après clôture" 409 -X POST -H "$PR" "$CB/calcul"
appel "45. Épreuve après clôture" 409 -X POST -H "$AG" -H "$JSON" \
  -d "{\"intitule\":\"Tard\",\"coefficient\":1,\"dateEpreuve\":\"$DATE\"}" "$CB/epreuves"
appel "46. Quotas après clôture" 409 -X PUT -H "$AG" -H "$JSON" -d "[{\"filiereId\":\"$FIL\",\"places\":5}]" "$CB/quotas"
appel "47. État de la délibération" 200 -H "$AG" "$CB"
noter "47b. CLOTUREE" CLOTUREE "$(jq -r '.statut' "$TMP/rep.json")"
appel "48. Résultats définitifs (agent, réservé au rôle service)" 403 -H "$AG" "$CB/resultats-definitifs"
bilan
