#!/usr/bin/env bash
# Démarre Keycloak de développement (port 8180, base interne jetable) avec le realm concourscam,
# puis crée deux comptes de test : candidat1 (rôle candidat) et agent1 (rôle agent).
# Les comptes disparaissent à l'arrêt : relancer le script les recrée. Arrêt : docker stop keycloak-dev
set -euo pipefail
cd "$(dirname "$0")/.."
set -a; . ./.env; set +a
read -r -s -p "Mot de passe à donner aux comptes de test : " PW; echo
docker rm -f keycloak-dev >/dev/null 2>&1 || true
docker run -d --rm --name keycloak-dev -p 8180:8080 \
  -e KC_BOOTSTRAP_ADMIN_USERNAME="$KEYCLOAK_ADMIN" -e KC_BOOTSTRAP_ADMIN_PASSWORD="$KEYCLOAK_ADMIN_PASSWORD" \
  -v "$PWD/infra/keycloak/realm-concourscam.json":/opt/keycloak/data/import/realm-concourscam.json:ro \
  quay.io/keycloak/keycloak:26.0 start-dev --import-realm >/dev/null
echo "Démarrage de Keycloak (30 à 90 secondes)..."
for i in $(seq 1 90); do
  [ "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8180/realms/concourscam)" = "200" ] && break
  sleep 2
done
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
echo "Keycloak prêt : http://localhost:8180/realms/concourscam"
