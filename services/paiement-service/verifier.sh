#!/usr/bin/env bash
# Vérifie que paiement-service tourne et que sa base est prête. Usage : ./verifier.sh
set -uo pipefail
echec=0

sante=$(curl -s http://localhost:8083/actuator/health || true)
case "$sante" in
  *'"UP"'*) echo "ok     service : UP" ;;
  *) echo "ECHEC  service : ne répond pas (le lancer avec ./lancer.sh)"; echec=1 ;;
esac

n=$(docker exec pg-concours psql -U concours -d paiement_db -tAc \
  "SELECT count(*) FROM information_schema.tables WHERE table_name IN ('paiement','candidature_connue','evenement_traite')" 2>/dev/null || echo 0)
n="${n//[[:space:]]/}"
if [ "$n" = "3" ]; then
  echo "ok     base : les 3 tables sont présentes"
else
  echo "ECHEC  base : tables manquantes (la base démarre avec ./lancer.sh)"; echec=1
fi

exit "$echec"
