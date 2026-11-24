#!/bin/bash
# Arrête tout. Ajouter --volumes pour aussi effacer les données.
cd "$(dirname "$0")/.."
docker compose --profile apps down "$@"
