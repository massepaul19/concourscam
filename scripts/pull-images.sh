#!/bin/bash
# Télécharge toutes les images du socle + les images de base pour construire les services.
# À lancer une seule fois, avec une bonne connexion.
set -e
cd "$(dirname "$0")/.."
docker compose pull
docker pull maven:3.9-eclipse-temurin-21
docker pull eclipse-temurin:21-jre
