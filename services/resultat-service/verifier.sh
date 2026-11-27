#!/usr/bin/env bash
# Vérifie que resultat-service tourne et que sa base est prête. Usage : ./verifier.sh
set -uo pipefail
echec=0

sante=$(curl -s http://localhost:8085/actuator/health || true)
case "$sante" in
  *'"UP"'*) echo "ok     service : UP" ;;
  *) echo "ECHEC  service : ne répond pas (le lancer avec ./lancer.sh)"; echec=1 ;;
esac

n=$(docker exec pg-concours psql -U concours -d resultat_db -tAc \
  "SELECT count(*) FROM information_schema.tables WHERE table_name='flyway_schema_history'" 2>/dev/null || echo 0)
n="${n//[[:space:]]/}"
if [ "$n" = "1" ]; then
  echo "ok     base : migrations Flyway appliquées"
else
  echo "ECHEC  base : migrations absentes (la base démarre avec ./lancer.sh)"; echec=1
fi

exit "$echec"
