#!/usr/bin/env bash
# Pièces, soumission et vue de l'agent. Reprend un brouillon du candidat, ou en crée un sur un
# concours ouvert libre. La candidature passe à SOUMISE : relancer le script en prend une autre.
# Pour repartir de zéro (nouveaux comptes de test) : ./scripts/conc.sh demarrer keycloak-dev
set -euo pipefail
. "$(dirname "$0")/lib.sh"

assurer_profil
if ! ID="$(obtenir_brouillon)" || [ -z "$ID" ]; then
  echo "Aucun brouillon et aucun concours libre pour candidat1." >&2
  echo "Pour repartir de zéro : ./scripts/conc.sh demarrer keycloak-dev" >&2
  exit 1
fi
DET="$(curl -s -H "$A" "$GW/api/candidatures/$ID")"
CONCOURS_ID="$(echo "$DET" | jq -r '.concours.id')"
FILIERE="$(echo "$DET" | jq -r '.filiere.filiereId')"
echo "Candidature testée : $ID (concours $CONCOURS_ID)"

# Fichiers de test, tous créés localement : aucun téléchargement
echo "%PDF-1.4 acte de naissance de test" > "$TMP/acte.pdf"
echo "%PDF-1.4 diplome de test" > "$TMP/diplome.pdf"
echo 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==' | base64 -d > "$TMP/photo.png"
echo "texte brut" > "$TMP/note.txt"
{ echo "%PDF-1.4"; head -c 5500000 /dev/zero; } > "$TMP/gros.pdf"

VISAGE="${VISAGE:-$HOME/photos-test/visage.jpg}"
[ -f "$VISAGE" ] || { echo "Image de test absente : $VISAGE" >&2; exit 1; }

P="$GW/api/candidatures/$ID/pieces"

etape "Pièces"
appel "1. Acte de naissance (PDF)" 201 -X POST -H "$A" -F type=ACTE_NAISSANCE -F "fichier=@$TMP/acte.pdf;type=application/pdf" "$P"
PID="$(jq -r '.id // empty' "$TMP/rep.json")"
appel "2. Diplôme (PDF)" 201 -X POST -H "$A" -F type=DIPLOME -F "fichier=@$TMP/diplome.pdf;type=application/pdf" "$P"
appel "3. Photo d'identité (JPEG)" 201 -X POST -H "$A" -F type=PHOTO_IDENTITE -F "fichier=@$VISAGE;type=image/jpeg" "$P"
appel "4. Format refusé (texte)" 400 -X POST -H "$A" -F type=AUTRE -F "fichier=@$TMP/note.txt;type=text/plain" "$P"
appel "5. Fichier trop gros (5,5 Mo)" 400 -X POST -H "$A" -F type=AUTRE -F "fichier=@$TMP/gros.pdf;type=application/pdf" "$P"
noter "6. Plus aucune pièce manquante" "[]" "$(curl -s -H "$A" "$GW/api/candidatures/$ID" | jq -c '.piecesManquantes')"
HTTP_DL="$(curl -s -o "$TMP/dl.pdf" -w '%{http_code}' -H "$A" "$P/$PID/contenu" || true)"
noter "7. Téléchargement par le candidat" 200 "$HTTP_DL"
if cmp -s "$TMP/acte.pdf" "$TMP/dl.pdf"; then
  noter "8. Contenu identique à l'original" oui oui
else
  noter "8. Contenu identique à l'original" oui non
fi

etape "Vue de l'agent avant soumission"
appel "9. Agent lit un brouillon" 404 -H "$AG" "$GW/api/candidatures/$ID"

etape "Soumission"
appel "10. Soumission (dossier complet)" 200 -X POST -H "$A" "$GW/api/candidatures/$ID/soumission"
appel "11. Modifier la filière après soumission" 409 -X PUT -H "$A" -H 'Content-Type: application/json' -d "{\"filiereId\":\"$FILIERE\"}" "$GW/api/candidatures/$ID"
appel "12. Ajouter une pièce après soumission" 409 -X POST -H "$A" -F type=CNI -F "fichier=@$TMP/photo.png;type=image/png" "$P"

etape "Vue de l'agent après soumission"
appel "13. Agent lit la candidature soumise" 200 -H "$AG" "$GW/api/candidatures/$ID"
appel "14. Agent télécharge une pièce" 200 -H "$AG" "$P/$PID/contenu"
appel "15. Agent liste les candidatures du concours" 200 -H "$AG" "$GW/api/candidatures?concoursId=$CONCOURS_ID&size=5"
echo "     candidatures vues par l'agent : $(jq -r '.totalElements // empty' "$TMP/rep.json" 2>/dev/null || true)"
appel "16. Candidat sur la liste agent" 403 -H "$A" "$GW/api/candidatures?concoursId=$CONCOURS_ID"

bilan
