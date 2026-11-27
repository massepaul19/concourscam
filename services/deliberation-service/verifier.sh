#!/usr/bin/env bash
# Vérifie que deliberation-service tourne et que sa base est prête. Usage : ./verifier.sh
set -uo pipefail
echec=0

sante=$(curl -s http://localhost:8084/actuator/health || true)
case "$sante" in
  *'"UP"'*) echo "ok     service : UP" ;;
  *) echo "ECHEC  service : ne répond pas (le lancer avec ./lancer.sh)"; echec=1 ;;
esac

n=$(docker exec pg-concours psql -U concours -d deliberation_db -tAc \
  "SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_name IN ('candidature_connue','epreuve','copie','correction','quota','deliberation','resultat_candidat')" 2>/dev/null || echo 0)
n="${n//[[:space:]]/}"
if [ "$n" = "7" ]; then
  echo "ok     base : les 7 tables sont présentes"
else
  echo "ECHEC  base : tables manquantes (la base démarre avec ./lancer.sh)"; echec=1
fi

exit "$echec"
