#!/usr/bin/env bash
# Après une modification du code : recompile dans le conteneur de dev ; DevTools redémarre le service.
# Usage : ./scripts/dev-reload.sh concours-service
set -euo pipefail
S="${1:?usage: ./scripts/dev-reload.sh <service>}"
docker exec "dev-$S" mvn -B -q -o -f "services/$S/pom.xml" compile
echo "recompilé : le service redémarre dans quelques secondes"
