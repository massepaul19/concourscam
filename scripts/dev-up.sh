#!/bin/bash
# ./scripts/dev-up.sh         -> lance le socle
# ./scripts/dev-up.sh apps    -> lance le socle + les services
set -e
cd "$(dirname "$0")/.."
[ -f .env ] || cp .env.example .env
if [ "$1" = "apps" ]; then
  docker compose --profile apps up -d --build
else
  docker compose up -d
fi
docker compose ps
