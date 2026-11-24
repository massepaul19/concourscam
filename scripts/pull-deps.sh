#!/usr/bin/env bash
# Télécharge toutes les dépendances du projet (Maven, npm, Flutter) sans compiler.
# À lancer après ./scripts/pull-images.sh, avec une bonne connexion.
set -euo pipefail
cd "$(dirname "$0")/.."

echo "==> Dépendances Maven (gateway et 6 services)"
docker run --rm -v "$PWD":/app -v "$HOME/.m2":/root/.m2 -w /app \
  maven:3.9-eclipse-temurin-21 \
  mvn -B dependency:resolve-plugins dependency:go-offline

if [ -f web/package.json ]; then
  if command -v npm >/dev/null; then
    echo "==> Dépendances du web (npm)"
    (cd web && npm install)
  else
    echo "!! npm absent : dépendances du web ignorées"
  fi
else
  echo "-- web/package.json absent : web ignoré"
fi

if [ -f mobile/pubspec.yaml ]; then
  if command -v flutter >/dev/null; then
    echo "==> Dépendances du mobile (Flutter)"
    (cd mobile && flutter pub get)
  else
    echo "!! flutter absent : dépendances du mobile ignorées"
  fi
else
  echo "-- mobile/pubspec.yaml absent : mobile ignoré"
fi

echo "==> Terminé. Étape suivante : ./scripts/dev-up.sh"
