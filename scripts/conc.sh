#!/usr/bin/env bash
# Pilote tous les conteneurs de ConcoursCam. Aide : ./scripts/conc.sh aide
set -euo pipefail
cd "$(dirname "$0")/.."

SOCLE="postgresql redis minio mongodb kafka rabbitmq keycloak"
SERVICES="gateway concours-service candidature-service paiement-service deliberation-service resultat-service notification-service"
# Services déjà programmés : en ajouter un ici dès qu'il démarre.
PRETS="concours-service candidature-service gateway"

aide() {
  cat <<TXT
Usage : ./scripts/conc.sh <action> [cible]

Actions
  demarrer <cible>   démarre
  arreter  <cible>   arrête (les données sont gardées)
  logs     <nom>     affiche les logs en direct (Ctrl+C pour quitter)
  etat               liste les conteneurs
  aide               cette aide

Cibles
  dev            base + services programmés ($PRETS)
  socle          $SOCLE
  tout           socle + tous les services (Docker Compose)
  pg-concours    base de concours-service
  keycloak-dev   Keycloak avec les comptes de test
  <conteneur>    un conteneur du socle
  <service>      un service en mode développement
TXT
}

est_dans() { [[ " $2 " == *" $1 "* ]]; }
existe() { docker container inspect "$1" >/dev/null 2>&1; }
env_pret() { [ -f .env ] || cp .env.example .env; }

# Crée les bases des services s'il en manque (sans effet si elles existent déjà).
creer_bases() {
  local b e
  for b in candidature_db paiement_db deliberation_db; do
    e=$(docker exec pg-concours psql -U concours -d concours_db -tAc "SELECT 1 FROM pg_database WHERE datname='$b'")
    [ "$e" = 1 ] || docker exec pg-concours psql -U concours -d concours_db -c "CREATE DATABASE $b;" >/dev/null
  done
}

demarrer_base() {
  if existe pg-concours; then
    docker start pg-concours >/dev/null
  else
    docker run -d --name pg-concours -p 5433:5432 \
      -e POSTGRES_USER=concours -e POSTGRES_PASSWORD=concours -e POSTGRES_DB=concours_db \
      -v pg-concours:/var/lib/postgresql/data postgres:16 >/dev/null
  fi
  echo "pg-concours : démarrage..."
  for _ in $(seq 1 30); do
    if docker exec pg-concours pg_isready -h 127.0.0.1 -U concours >/dev/null 2>&1; then
      creer_bases
      echo "pg-concours : prêt (port 5433)"
      return 0
    fi
    sleep 1
  done
  echo "pg-concours ne répond pas : ./scripts/conc.sh logs pg-concours" >&2
  return 1
}

# Même conteneur que dev-service.sh, mais en arrière-plan.
demarrer_service() {
  docker rm -f "dev-$1" >/dev/null 2>&1 || true
  docker run -d --name "dev-$1" --network host \
    -v "$PWD":/app -v "$HOME/.m2":/root/.m2 -w /app \
    maven:3.9-eclipse-temurin-21 \
    mvn -B -f "services/$1/pom.xml" spring-boot:run >/dev/null
  echo "$1 : lancé. Suivre : ./scripts/conc.sh logs $1"
}

demarrer() {
  case "$1" in
    dev)
      demarrer_base
      env_pret; docker compose up -d minio
      for s in $PRETS; do demarrer_service "$s"; done ;;
    socle) env_pret; docker compose up -d ;;
    tout) env_pret; docker compose --profile apps up -d --build ;;
    pg-concours) demarrer_base ;;
    keycloak-dev) ./scripts/keycloak-dev.sh ;;
    *)
      if est_dans "$1" "$SOCLE"; then
        env_pret; docker compose up -d "$1"
      elif est_dans "$1" "$SERVICES"; then
        if [ "$1" = concours-service ] || [ "$1" = candidature-service ]; then demarrer_base; fi
        demarrer_service "$1"
      else
        echo "Cible inconnue : $1" >&2; aide; exit 1
      fi ;;
  esac
}

arreter_un() {
  if existe "$1"; then docker stop "$1" >/dev/null; echo "$1 : arrêté"; fi
}

arreter() {
  case "$1" in
    dev)
      for s in $SERVICES; do arreter_un "dev-$s"; done
      arreter_un keycloak-dev
      arreter_un pg-concours ;;
    socle|tout) docker compose --profile apps stop ;;
    pg-concours|keycloak-dev) arreter_un "$1" ;;
    *)
      if est_dans "$1" "$SOCLE"; then
        docker compose stop "$1"
      elif est_dans "$1" "$SERVICES"; then
        arreter_un "dev-$1"
        docker compose --profile apps stop "$1"
      else
        echo "Cible inconnue : $1" >&2; aide; exit 1
      fi ;;
  esac
}

logs() {
  if existe "dev-$1"; then docker logs -f --tail 100 "dev-$1"
  elif existe "$1"; then docker logs -f --tail 100 "$1"
  else docker compose --profile apps logs -f --tail 100 "$1"
  fi
}

action="${1:-aide}"
case "$action" in
  demarrer) demarrer "${2:?cible manquante (voir : ./scripts/conc.sh aide)}" ;;
  arreter)  arreter "${2:?cible manquante (voir : ./scripts/conc.sh aide)}" ;;
  logs)     logs "${2:?nom manquant}" ;;
  etat)     docker ps -a --format 'table {{.Names}}\t{{.Status}}\t{{.Ports}}' ;;
  aide)     aide ;;
  *)        echo "Action inconnue : $action" >&2; aide; exit 1 ;;
esac
