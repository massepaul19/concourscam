#!/usr/bin/env bash
# Mode développement : un service, un conteneur, rechargement automatique (Spring DevTools).
# Usage : ./scripts/dev-service.sh concours-service
set -euo pipefail
cd "$(dirname "$0")/.."
S="${1:?usage: ./scripts/dev-service.sh <service>   (ex. concours-service, gateway)}"
docker rm -f "dev-$S" >/dev/null 2>&1 || true
exec docker run -it --rm --name "dev-$S" --network host --env-file .env.dev -e KAFKA_ACTIF \
  -v "$PWD":/app -v "$HOME/.m2":/root/.m2 -w /app \
  maven:3.9-eclipse-temurin-21 \
  mvn -B -f "services/$S/pom.xml" spring-boot:run
