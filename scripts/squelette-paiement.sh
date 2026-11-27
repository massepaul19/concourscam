#!/usr/bin/env bash
# À lancer UNE FOIS par l'architecte, après avoir installé l'archive du squelette.
# Reprend de candidature-service ce qui est commun (pom.xml, sécurité, erreurs) pour paiement-service.
# Ne remplace jamais un fichier qui existe déjà et qui n'est pas vide. Relançable.
set -euo pipefail
cd "$(dirname "$0")/.."

SRC=services/candidature-service
DST=services/paiement-service
PKG_SRC=src/main/java/cm/concourscam/candidature
PKG_DST=src/main/java/cm/concourscam/paiement

[ -d "$SRC" ] || { echo "Introuvable : $SRC" >&2; exit 1; }
[ -d "$DST" ] || { echo "Introuvable : $DST (installer d'abord l'archive du squelette)" >&2; exit 1; }

renommer() {  # candidature -> paiement, sur stdin
  sed -e 's/cm\.concourscam\.candidature/cm.concourscam.paiement/g' \
      -e 's/candidature\.jwk-set-uri/paiement.jwk-set-uri/g' \
      -e 's/candidature-service/paiement-service/g'
}

# 1. pom.xml : celui de candidature-service, sans MinIO, PDF ni QR code (inutiles ici).
if [ -s "$DST/pom.xml" ]; then
  echo "pom.xml : déjà présent, laissé tel quel"
else
  sed -e 's/candidature-service/paiement-service/g' "$SRC/pom.xml" \
    | sed -e '/io\.minio/d' -e '/pdfbox/d' -e '/com\.google\.zxing/d' > "$DST/pom.xml"
  echo "pom.xml : créé"
fi
grep -q -i "kafka" "$DST/pom.xml" || echo "ATTENTION : pas de spring-kafka dans pom.xml (à ajouter pour le TODO 10)"

# 2. Classes communes (sécurité par jeton Keycloak, format des erreurs, pagination).
for c in ApiException Erreur GestionErreurs Pagination Validation SecurityConfig Utilisateur; do
  f="$PKG_DST/$c.java"
  if [ -s "$DST/$f" ]; then
    echo "$c : déjà présent"
  elif [ -f "$SRC/$PKG_SRC/$c.java" ]; then
    renommer < "$SRC/$PKG_SRC/$c.java" > "$DST/$f"
    echo "$c : copié"
  else
    echo "$c : absent de candidature-service, ignoré"
  fi
done

# 3. Mot de passe de développement de la base, le même que celui de candidature-service.
Y="$DST/src/main/resources/application.yml"
PW=$(sed -n 's/^ *password: *//p' "$SRC/src/main/resources/application.yml" | head -1 | tr -d "\"'")
if grep -q "__MOT_DE_PASSE_DEV__" "$Y" && [ -n "$PW" ]; then
  sed -i "s|__MOT_DE_PASSE_DEV__|$PW|" "$Y"
  echo "application.yml : mot de passe de développement renseigné"
fi

echo
echo "Suite : cd $DST && mvn -q compile"
echo "Les erreurs éventuelles viennent d'une classe copiée qui cite une classe propre à candidature-service : la corriger ou la retirer."
