#!/usr/bin/env bash
# Lance notification-service en développement : démarre MongoDB (conteneur), puis le service.
# Usage : ./lancer.sh     (Ctrl+C pour arrêter le service)
set -u
cd "$(dirname "$0")"

MONGO=mongo-notification
PORT_MONGO=27018
PORT_SERVICE=8086

manque() { echo "ECHEC  $1 n'est pas installé. $2"; exit 1; }
command -v docker >/dev/null || manque docker "Installe Docker."
command -v mvn    >/dev/null || manque maven  "Installe Maven."
command -v java   >/dev/null || manque java   "Installe Java 21."
java -version 2>&1 | head -1 | grep -q '"21' || { echo "ECHEC  Java 21 est requis (version actuelle : $(java -version 2>&1 | head -1))"; exit 1; }

if curl -s "http://localhost:${PORT_SERVICE}/actuator/health" | grep -q UP; then
  echo "ok  le service répond déjà sur le port ${PORT_SERVICE} (rien à lancer)"
  exit 0
fi

if docker ps --format '{{.Names}}' | grep -qx "$MONGO"; then
  echo "ok  MongoDB tourne déjà ($MONGO)"
elif docker ps -a --format '{{.Names}}' | grep -qx "$MONGO"; then
  docker start "$MONGO" >/dev/null && echo "ok  MongoDB redémarré ($MONGO)"
else
  echo "Création du conteneur MongoDB (la première fois, l'image mongo:7 est téléchargée)..."
  docker run -d --name "$MONGO" -p "${PORT_MONGO}:27017" mongo:7 >/dev/null || { echo "ECHEC  impossible de créer MongoDB"; exit 1; }
fi

echo "Attente de MongoDB..."
for _ in $(seq 1 30); do
  docker exec "$MONGO" mongosh --quiet --eval 'db.runCommand({ping:1}).ok' 2>/dev/null | grep -q 1 && break
  sleep 1
done

echo "Démarrage du service (port ${PORT_SERVICE})..."
exec mvn -q spring-boot:run
