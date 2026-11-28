#!/usr/bin/env bash
# Keycloak de développement (port 8180), PERSISTANT : realm et comptes sont gardés dans le volume keycloak-dev-data.
# Première fois : crée le conteneur, importe le realm concourscam et crée les comptes de test (mot de passe demandé).
# Ensuite : redémarre simplement le conteneur existant, sans rien recréer.
#   ./scripts/keycloak-dev.sh          démarre (et crée au besoin)
#   ./scripts/keycloak-dev.sh reset    efface le conteneur et son volume, puis repart de zéro
set -euo pipefail
cd "$(dirname "$0")/.."
set -a; . ./.env; set +a

if [ "${1:-}" = reset ]; then
  docker rm -f keycloak-dev >/dev/null 2>&1 || true
  docker volume rm keycloak-dev-data >/dev/null 2>&1 || true
  echo "Keycloak réinitialisé."
fi

attendre() {
  for i in $(seq 1 90); do
    [ "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8180/realms/concourscam)" = "200" ] && return 0
    sleep 2
  done
  echo "Keycloak ne répond pas (voir : docker logs keycloak-dev)" >&2
  return 1
}

if docker container inspect keycloak-dev >/dev/null 2>&1; then
  docker start keycloak-dev >/dev/null
  echo "Démarrage de Keycloak (données conservées)..."
  attendre
  echo "Keycloak prêt : http://localhost:8180/realms/concourscam"
  exit 0
fi

read -r -s -p "Mot de passe à donner aux comptes de test : " PW; echo
docker run -d --name keycloak-dev -p 8180:8080 \
  -e KC_BOOTSTRAP_ADMIN_USERNAME="$KEYCLOAK_ADMIN" -e KC_BOOTSTRAP_ADMIN_PASSWORD="$KEYCLOAK_ADMIN_PASSWORD" \
  -v keycloak-dev-data:/opt/keycloak/data \
  -v "$PWD/infra/keycloak/realm-concourscam.json":/opt/keycloak/data/import/realm-concourscam.json:ro \
  quay.io/keycloak/keycloak:26.0 start-dev --import-realm >/dev/null
echo "Première création de Keycloak (30 à 90 secondes)..."
attendre
K="docker exec keycloak-dev /opt/keycloak/bin/kcadm.sh"
$K config credentials --server http://localhost:8080 --realm master \
  --user "$KEYCLOAK_ADMIN" --password "$KEYCLOAK_ADMIN_PASSWORD" >/dev/null
for compte in "candidat1:candidat" "agent1:agent" "surveillant1:surveillant" \
    "correcteur1:correcteur" "correcteur2:correcteur" "president1:president_jury"; do
  u="${compte%%:*}"; r="${compte##*:}"
  $K create users -r concourscam -s username="$u" -s enabled=true -s email="$u@example.test" \
    -s emailVerified=true -s firstName="$u" -s lastName=Test >/dev/null
  $K set-password -r concourscam --username "$u" --new-password "$PW"
  $K add-roles -r concourscam --uusername "$u" --rolename "$r"
  echo "  + $u ($r)"
done
echo "Keycloak prêt : http://localhost:8180/realms/concourscam (comptes conservés)"
