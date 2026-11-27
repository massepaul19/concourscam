#!/usr/bin/env bash
# document-service : photo d'identité (détection de visage OpenCV, recadrage 413 x 531 px, JPEG).
# Appelle document-service directement (port 8088) : la gateway envoie encore les pièces à candidature-service.
# Images de test, hors du dépôt : ~/photos-test/visage.jpg et ~/photos-test/sans-visage.jpg
set -euo pipefail
. "$(dirname "$0")/lib.sh"

DOC="${DOC:-http://localhost:8088}"
VISAGE="${VISAGE:-$HOME/photos-test/visage.jpg}"
SANS="${SANS:-$HOME/photos-test/sans-visage.jpg}"
for f in "$VISAGE" "$SANS"; do
  [ -f "$f" ] || { echo "Image de test absente : $f" >&2; exit 1; }
done

assurer_profil
if ! ID="$(obtenir_brouillon)" || [ -z "$ID" ]; then
  echo "Aucun brouillon et aucun concours libre pour candidat1." >&2
  echo "Pour repartir de zéro : ./scripts/conc.sh demarrer keycloak-dev" >&2
  exit 1
fi
echo "Candidature testée : $ID"
P="$DOC/api/candidatures/$ID/pieces"

echo 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==' | base64 -d > "$TMP/minuscule.png"
echo "%PDF-1.4 pas une image" > "$TMP/fausse.pdf"
# Normalisée : la liste des pièces donne l'état de la photo
photo() { curl -s -H "$A" "$P" | jq -r "[(.content? // .)[] | select(.type==\"PHOTO_IDENTITE\")][0] | $1"; }

etape "Photo avec visage"
appel "1. Photo avec visage" 201 -X POST -H "$A" -F type=PHOTO_IDENTITE -F "fichier=@$VISAGE;type=image/jpeg" "$P"
PID="$(jq -r '.id // empty' "$TMP/rep.json")"
noter "1b. Marquée normalisée" true "$(photo '.normalisee')"
curl -s -o "$TMP/dl.jpg" -H "$A" "$P/$PID/contenu" || true
noter "2. Contenu en JPEG" JPEG "$(file -b "$TMP/dl.jpg" | cut -d' ' -f1)"
noter "2b. Dimensions 413 x 531" 413x531 "$(file -b "$TMP/dl.jpg" | grep -oE '[0-9]+x[0-9]+, components' | cut -d, -f1)"

etape "Photos refusées"
appel "3. Photo sans visage" 400 -X POST -H "$A" -F type=PHOTO_IDENTITE -F "fichier=@$SANS;type=image/jpeg" "$P"
noter "3b. Code PHOTO_INUTILISABLE" true "$(jq -r 'tostring | contains("PHOTO_INUTILISABLE")' "$TMP/rep.json")"
appel "4. Image trop petite (1 x 1)" 400 -X POST -H "$A" -F type=PHOTO_IDENTITE -F "fichier=@$TMP/minuscule.png;type=image/png" "$P"
appel "5. Fichier qui n'est pas une image" 400 -X POST -H "$A" -F type=PHOTO_IDENTITE -F "fichier=@$TMP/fausse.pdf;type=application/pdf" "$P"
noter "6. La bonne photo est toujours là, normalisée" "$PID/true" "$(photo '"\(.id)/\(.normalisee)"')"
bilan
