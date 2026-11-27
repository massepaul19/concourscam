#!/usr/bin/env bash
# Vérifie que notification-service est prêt : le service répond, MongoDB répond.
cd "$(dirname "$0")"
MONGO=mongo-notification
PORT_SERVICE=8086
code=0

if curl -s "http://localhost:${PORT_SERVICE}/actuator/health" | grep -q '"status":"UP"'; then
  echo "ok     service : UP"
else
  echo "ECHEC  service : ne répond pas sur le port ${PORT_SERVICE}. Lance d'abord ./lancer.sh"
  code=1
fi

if docker exec "$MONGO" mongosh --quiet --eval 'db.runCommand({ping:1}).ok' 2>/dev/null | grep -q 1; then
  echo "ok     base : MongoDB répond"
else
  echo "ECHEC  base : MongoDB ne répond pas. Lance ./lancer.sh (il démarre le conteneur $MONGO)"
  code=1
fi
exit $code
