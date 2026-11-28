#!/usr/bin/env bash
# Tableau de bord des conteneurs de ConcoursCam : menu à sélection, ou commandes directes.
#   ./scripts/dev.sh                    menu : choisir un conteneur, puis une action
#   ./scripts/dev.sh tout               démarre base, Kafka, MinIO, Keycloak et les services
#   ./scripts/dev.sh arreter-tout       arrête tout (les données sont gardées, sauf Keycloak)
#   ./scripts/dev.sh services <nom>...  démarre seulement ces services
#   ./scripts/dev.sh etat               affiche l'état des conteneurs
# Les variables des services sont dans .env.dev.
set -u
cd "$(dirname "$0")/.."

ENV_DEV=".env.dev"
KAFKA="concourscam-kafka-1"
SERVICES="gateway concours-service candidature-service centre-service document-service deliberation-service resultat-service paiement-service notification-service"
PRETS="concours-service candidature-service centre-service document-service deliberation-service resultat-service gateway"
SUJETS="candidature.soumise dossier.valide dossier.rejete paiement.confirme candidat.affecte deliberation.cloturee resultats.publies"
ITEMS=(
  "base|pg-concours|pg-concours (PostgreSQL, port 5433)"
  "kc|keycloak-dev|keycloak-dev (comptes de test, port 8180)"
  "compose:kafka|$KAFKA|kafka (port 9092)"
  "compose:minio|concourscam-minio-1|minio (stockage S3, ports 9000 et 9091)"
  "compose:redis|concourscam-redis-1|redis (cache)"
  "compose:mongodb|concourscam-mongodb-1|mongodb (notifications)"
  "compose:rabbitmq|concourscam-rabbitmq-1|rabbitmq (files de travail)"
  "attente:web|dev-web|web (front pas encore développé)"
  "tunnel:vitrine|tunnel-vitrine|tunnel vitrine (SSH inverse vers le VPS)"
)
for s in $SERVICES; do ITEMS+=("svc:$s|dev-$s|$s"); done

TUNNEL_PID="/tmp/concourscam-tunnel.pid"
TUNNEL_LOG="/tmp/concourscam-tunnel.log"
tunnel_actif() { [ -f "$TUNNEL_PID" ] && kill -0 "$(cat "$TUNNEL_PID")" 2>/dev/null; }
tunnel_demarrer() {
  if tunnel_actif; then echo "  tunnel déjà en marche"; return 0; fi
  setsid ./scripts/vitrine-up.sh >>"$TUNNEL_LOG" 2>&1 </dev/null &
  echo $! > "$TUNNEL_PID"
  sleep 3
  if tunnel_actif; then echo "  tunnel lancé (journal : $TUNNEL_LOG)"; else echo "  tunnel arrêté aussitôt (voir $TUNNEL_LOG)" >&2; fi
}
tunnel_arreter() {
  tunnel_actif || { echo "  tunnel déjà arrêté"; return 0; }
  kill -- "-$(cat "$TUNNEL_PID")" 2>/dev/null || kill "$(cat "$TUNNEL_PID")" 2>/dev/null
  rm -f "$TUNNEL_PID"
  echo "  tunnel arrêté"
}

env_pret() { [ -f .env ] || cp .env.example .env; }

etat() {
  local s
  if [ "$1" = tunnel-vitrine ]; then tunnel_actif && echo "en marche" || echo "arrêté"; return; fi
  s="$(docker container inspect -f '{{.State.Status}}' "$1" 2>/dev/null)" || { echo "absent"; return; }
  if [ "$s" = running ]; then echo "en marche"; else echo "arrêté"; fi
}

pastille() {
  [ "${2%%:*}" = attente ] && { printf '\e[36m◌ en attente\e[0m'; return; }
  case "$(etat "$1")" in
    "en marche") printf '\e[32m● en marche\e[0m' ;;
    "arrêté") printf '\e[33m○ arrêté\e[0m' ;;
    *) printf '\e[90m· absent\e[0m' ;;
  esac
}

tableau() {
  local i=1 it t n l
  for it in "${ITEMS[@]}"; do
    IFS='|' read -r t n l <<<"$it"
    printf '  %2d) %-46s %s\n' "$i" "$l" "$(pastille "$n" "$t")"
    i=$((i + 1))
  done
}

# Crée les bases citées dans les application.yml (sans effet si elles existent déjà).
creer_bases() {
  local b
  for b in $(grep -ho "5433/[A-Za-z0-9_]*" services/*/src/main/resources/application.yml | cut -d/ -f2 | sort -u); do
    docker exec pg-concours psql -U concours -d concours_db -tAc "SELECT 1 FROM pg_database WHERE datname='$b'" | grep -q 1 \
      || docker exec pg-concours psql -U concours -d concours_db -c "CREATE DATABASE $b;" >/dev/null
  done
}

demarrer_base() {
  if docker container inspect pg-concours >/dev/null 2>&1; then
    docker start pg-concours >/dev/null
  else
    docker run -d --name pg-concours -p 5433:5432 \
      -e POSTGRES_USER=concours -e POSTGRES_PASSWORD=concours -e POSTGRES_DB=concours_db \
      -v pg-concours:/var/lib/postgresql/data postgres:16 >/dev/null
  fi
  local i
  for i in $(seq 1 30); do
    if docker exec pg-concours pg_isready -h 127.0.0.1 -U concours >/dev/null 2>&1; then
      creer_bases
      echo "  pg-concours prêt (port 5433)"
      return 0
    fi
    sleep 1
  done
  echo "  pg-concours ne répond pas" >&2
  return 1
}

creer_sujets() {
  local t i
  for i in $(seq 1 30); do
    docker exec "$KAFKA" /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list >/dev/null 2>&1 && break
    sleep 2
  done
  for t in $SUJETS; do
    docker exec "$KAFKA" /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 \
      --create --if-not-exists --topic "$t" --partitions 1 --replication-factor 1 >/dev/null 2>&1
  done
  echo "  sujets Kafka vérifiés"
}

# Un service en arrière-plan : variables de .env.dev, puis celles du terminal (KAFKA_ACTIF) par-dessus.
demarrer_service() {
  local envf=()
  [ -f "$ENV_DEV" ] && envf=(--env-file "$ENV_DEV")
  docker rm -f "dev-$1" >/dev/null 2>&1 || true
  docker run -d --name "dev-$1" --network host "${envf[@]}" -e KAFKA_ACTIF \
    -v "$PWD":/app -v "$HOME/.m2":/root/.m2 -w /app \
    maven:3.9-eclipse-temurin-21 \
    mvn -B -f "services/$1/pom.xml" spring-boot:run >/dev/null
  echo "  $1 : lancé"
}

# Attend « Started ... Application » dans les logs de chaque service (4 minutes au plus).
attendre_services() {
  local s fin=$((SECONDS + 240)) restants=("$@") suite
  while [ ${#restants[@]} -gt 0 ] && [ "$SECONDS" -lt "$fin" ]; do
    suite=()
    for s in "${restants[@]}"; do
      if docker logs "dev-$s" 2>&1 | grep -q "Started .*Application in"; then
        echo "  ✔ $s prêt"
      elif [ "$(etat "dev-$s")" != "en marche" ]; then
        echo "  ✘ $s arrêté (voir : docker logs dev-$s)"
      else
        suite+=("$s")
      fi
    done
    restants=("${suite[@]+"${suite[@]}"}")
    [ ${#restants[@]} -gt 0 ] && sleep 5
  done
  for s in "${restants[@]+"${restants[@]}"}"; do
    echo "  … $s pas encore prêt (voir : docker logs -f dev-$s)"
  done
}

demarrer_un() { # type
  case "${1%%:*}" in
    base) demarrer_base ;;
    kc) ./scripts/keycloak-dev.sh ;;
    compose)
      env_pret
      docker compose up -d "${1#*:}"
      [ "${1#*:}" = kafka ] && creer_sujets ;;
    attente) echo "  ${1#*:} : en attente (pas encore développé)" ;;
    tunnel) tunnel_demarrer ;;
    svc) demarrer_service "${1#*:}" ;;
  esac
}

arreter_un() {
  if [ "$1" = tunnel-vitrine ]; then tunnel_arreter; return; fi
  docker stop "$1" >/dev/null 2>&1 && echo "  $1 arrêté"
}

tout() {
  echo "==> Base"
  demarrer_base || return 1
  echo "==> Kafka et MinIO"
  env_pret
  docker compose up -d kafka minio redis mongodb rabbitmq
  creer_sujets
  echo "==> Keycloak"
  if [ "$(etat keycloak-dev)" = "en marche" ]; then
    echo "  keycloak-dev déjà en marche"
  else
    ./scripts/keycloak-dev.sh
  fi
  echo "==> Services"
  local s
  for s in $PRETS; do demarrer_service "$s"; sleep 3; done
  attendre_services $PRETS
}

arreter_tout() {
  local s
  for s in $SERVICES; do arreter_un "dev-$s"; done
  tunnel_actif && tunnel_arreter
  arreter_un keycloak-dev
  docker compose stop kafka minio redis mongodb rabbitmq >/dev/null 2>&1 && echo "  infrastructure arrêtée"
  arreter_un pg-concours
}

# Ouvre psql dans la base choisie.
bases() {
  local dbs i=1 d n
  mapfile -t dbs < <(docker exec pg-concours psql -U concours -d concours_db -tAc \
    "SELECT datname FROM pg_database WHERE datistemplate = false ORDER BY 1")
  echo
  for d in "${dbs[@]}"; do printf '  %d) %s\n' "$i" "$d"; i=$((i + 1)); done
  read -rp "Base à ouvrir (Entrée pour revenir) : " n
  if [[ "$n" =~ ^[0-9]+$ ]] && [ "$n" -ge 1 ] && [ "$n" -le "${#dbs[@]}" ]; then
    echo "(\\dt liste les tables, \\q quitte)"
    docker exec -it pg-concours psql -U concours -d "${dbs[$((n - 1))]}"
  fi
}

# Sélection à la flèche : choisir "titre" option... ; l'index choisi est dans $CHOIX ; code 1 si q ou Échap.
choisir() {
  local titre="$1" i k rest sel=0 n
  shift
  local opts=("$@")
  n=${#opts[@]}
  while :; do
    clear
    printf '%b\n\n' "$titre"
    for i in "${!opts[@]}"; do
      if [ "$i" -eq "$sel" ]; then printf '  \e[7m> %b\e[0m\n' "${opts[$i]}"; else printf '    %b\n' "${opts[$i]}"; fi
    done
    printf '\n  ↑/↓ choisir · Entrée valider · q retour\n'
    IFS= read -rsn1 k || return 1
    case "$k" in
      $'\e')
        rest=""
        read -rsn2 -t 0.1 rest || true
        case "$rest" in
          '[A') sel=$(( (sel - 1 + n) % n )) ;;
          '[B') sel=$(( (sel + 1) % n )) ;;
          *) return 1 ;;
        esac ;;
      k) sel=$(( (sel - 1 + n) % n )) ;;
      j) sel=$(( (sel + 1) % n )) ;;
      q|Q) return 1 ;;
      '') CHOIX=$sel; return 0 ;;
    esac
  done
}

pause() { read -rp "Entrée pour revenir au menu... " _; }

# Menu d'un conteneur : les actions dépendent de son état.
actions() { # type conteneur libellé
  local t="$1" n="$2" l="$3" e labels
  while :; do
    e="$(etat "$n")"
    if [ "$e" = "en marche" ]; then
      labels=(logs redemarrer arreter shell)
      [ "${t%%:*}" = base ] && labels+=(bases)
      [ "${t%%:*}" = tunnel ] && labels=(logs redemarrer arreter)
    else
      labels=(demarrer)
    fi
    labels+=(retour)
    choisir "$l : $e" "${labels[@]}" || return
    case "${labels[$CHOIX]}" in
      demarrer)
        clear; demarrer_un "$t"
        [ "${t%%:*}" = svc ] && attendre_services "${t#*:}"
        pause ;;
      redemarrer)
        clear; arreter_un "$n"; demarrer_un "$t"
        [ "${t%%:*}" = svc ] && attendre_services "${t#*:}"
        pause ;;
      arreter) clear; arreter_un "$n"; pause ;;
      logs)
        clear
        trap ':' INT
        if [ "${t%%:*}" = tunnel ]; then tail -n 50 -f "$TUNNEL_LOG"; else docker logs -f --tail 100 "$n"; fi
        trap - INT ;;
      shell) clear; docker exec -it "$n" bash || docker exec -it "$n" sh ;;
      bases) clear; bases ;;
      retour) return ;;
    esac
  done
}

menu() {
  local opts it t n l i
  while :; do
    opts=()
    for it in "${ITEMS[@]}"; do
      IFS='|' read -r t n l <<<"$it"
      opts+=("$(printf '%-46s %s' "$l" "$(pastille "$n" "$t")")")
    done
    opts+=("Tout démarrer" "Tout arrêter" "Quitter")
    choisir "ConcoursCam : conteneurs" "${opts[@]}" || break
    i=$CHOIX
    if [ "$i" -lt "${#ITEMS[@]}" ]; then
      IFS='|' read -r t n l <<<"${ITEMS[$i]}"
      actions "$t" "$n" "$l"
    elif [ "$i" -eq "${#ITEMS[@]}" ]; then
      clear; tout; pause
    elif [ "$i" -eq $(( ${#ITEMS[@]} + 1 )) ]; then
      clear; arreter_tout; pause
    else
      break
    fi
  done
  clear
}

case "${1:-menu}" in
  menu) menu ;;
  tout) tout ;;
  arreter-tout) arreter_tout ;;
  etat) tableau ;;
  services)
    shift
    [ $# -gt 0 ] || { echo "usage : ./scripts/dev.sh services <nom>..." >&2; exit 1; }
    for s in "$@"; do
      case " $SERVICES " in *" $s "*) ;; *) echo "Service inconnu : $s" >&2; exit 1 ;; esac
    done
    for s in "$@"; do demarrer_service "$s"; sleep 3; done
    attendre_services "$@" ;;
  *) sed -n '2,8p' "$0" ;;
esac
