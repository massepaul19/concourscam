#!/usr/bin/env bash
# Lance deliberation-service en développement : démarre la base, puis le service.
# Usage : ./lancer.sh [--keycloak]     (Ctrl+C pour arrêter le service)
#   --keycloak : démarre aussi Keycloak (comptes de test candidat1 et agent1), pour tester avec de vrais jetons.
set -euo pipefail
cd "$(dirname "$0")"
RACINE="$(cd ../.. && pwd)"

for c in docker mvn java; do
  command -v "$c" >/dev/null || { echo "Il faut installer : $c (voir la section Prérequis de TRAVAIL.md)" >&2; exit 1; }
done
java -version 2>&1 | grep -q 'version "21' || echo "ATTENTION : Java 21 est attendu pour ce projet."

if curl -s -o /dev/null http://localhost:8084/actuator/health; then
  echo "Le port 8084 répond déjà : deliberation-service tourne peut-être dans un autre terminal." >&2
  exit 1
fi

echo "1/3 Base de données (crée aussi deliberation_db)"
"$RACINE/scripts/conc.sh" demarrer pg-concours

if [ "${1:-}" = "--keycloak" ]; then
  echo "2/3 Keycloak (il demande un mot de passe pour les comptes de test)"
  "$RACINE/scripts/conc.sh" demarrer keycloak-dev
else
  echo "2/3 Keycloak : ignoré (ajouter --keycloak pour tester avec de vrais jetons)"
fi

echo "3/3 deliberation-service sur http://localhost:8084 (Ctrl+C pour arrêter)"
echo "    Pour vérifier, dans un autre terminal : ./verifier.sh"
exec mvn -q spring-boot:run
