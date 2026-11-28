CLUSTER="concourscam"
# Services présents dans le cluster : lus dans kustomization.yaml.
k8s_liste() {
  grep -oE '(^- gateway|services/[a-z0-9-]+)/deployment.yaml' k8s/base/kustomization.yaml \
    | sed -E 's#/deployment.yaml##; s#^- ##; s#services/##' | tr '\n' ' '
}
SERVICES_K8S="$(k8s_liste)"
kc() { kubectl --context "kind-$CLUSTER" "$@"; }

k8s_creer() {
  kind get clusters 2>/dev/null | grep -qx "$CLUSTER" && { echo "cluster déjà présent"; return 0; }
  kind create cluster --name "$CLUSTER" --config k8s/kind.yaml
}

k8s_construire() {
  local d s
  for s in ${1:-$SERVICES_K8S}; do
    d="services/$s/"
    [ -s "$d/Dockerfile" ] || { echo "-- $s : Dockerfile vide, ignoré"; continue; }
    echo "== $s"
    docker run --rm -v "$PWD":/app -v "$HOME/.m2":/root/.m2 -w /app maven:3.9-eclipse-temurin-21 \
      mvn -B -q -f "services/$s/pom.xml" package -DskipTests \
      && docker build -q -t "concourscam/$s:dev" "$d" || echo "✘ $s"
  done
}

# Remplace "kind load", qui échoue sur les images multi-plateformes.
k8s_charger() { # image
  docker save "$1" | docker exec -i "$CLUSTER-control-plane" ctr -n k8s.io images import - >/dev/null \
    && echo "✔ $1" || { echo "✘ $1"; return 1; }
}

k8s_charger_services() {
  local i
  for i in $(docker images --format '{{.Repository}}:{{.Tag}}' | grep '^concourscam/.*:dev$'); do
    k8s_charger "$i"
  done
}

k8s_charger_socle() {
  local i
  for i in postgres:16-alpine redis:7-alpine mongo:7 rabbitmq:3.13-management-alpine apache/kafka:3.8.0 \
           pgsty/silo:latest quay.io/keycloak/keycloak:26.0; do
    k8s_charger "$i"
  done
}

k8s_appliquer() { # environnement
  local c
  [ -s "k8s/overlays/$1/kustomization.yaml" ] || { echo "L'environnement $1 n'est pas encore écrit."; return 1; }
  [ -f .env ] || { echo ".env absent (copie .env.example)"; return 1; }
  for c in POSTGRES_USER POSTGRES_PASSWORD {CONCOURS,CANDIDATURE,PAIEMENT,DELIBERATION,RESULTAT,CENTRE,DOCUMENT,KEYCLOAK}_DB_PASSWORD; do
    grep -q "^$c=." .env || { echo "Variable absente de .env : $c"; return 1; }
  done
  kc apply -f k8s/base/namespace.yaml || return 1
  kc -n concourscam create secret generic concourscam-secrets --from-env-file=.env \
    --dry-run=client -o yaml | kc apply -f - || return 1
  kc -n concourscam create configmap pg-init --from-file=infra/postgres/init \
    --dry-run=client -o yaml | kc apply -f - || return 1
  kc -n concourscam create configmap keycloak-realm --from-file=infra/keycloak \
    --dry-run=client -o yaml | kc apply -f - || return 1
  kc apply -k "k8s/overlays/$1"
}

k8s_logs() {
  local pods
  mapfile -t pods < <(kc -n concourscam get pods -o name 2>/dev/null)
  [ ${#pods[@]} -gt 0 ] || { clear; echo "aucun pod"; pause; return; }
  choisir "Logs d'un pod" "${pods[@]}" || return
  lancer kubectl --context "kind-$CLUSTER" -n concourscam logs -f --tail 100 "${pods[$CHOIX]}"
}

# Comptes de test dans le Keycloak du cluster (sans effet sur ceux qui existent déjà).
k8s_comptes() {
  local pw compte u r
  read -r -s -p "Mot de passe à donner aux comptes de test : " pw; echo
  [ -n "$pw" ] || return 1
  K() { kc -n concourscam exec deploy/keycloak -- /opt/keycloak/bin/kcadm.sh "$@"; }
  kc -n concourscam exec deploy/keycloak -- sh -c '/opt/keycloak/bin/kcadm.sh config credentials --server http://localhost:8080 --realm master --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD"' || return 1
  for compte in candidat1:candidat agent1:agent surveillant1:surveillant correcteur1:correcteur correcteur2:correcteur president1:president_jury; do
    u="${compte%%:*}"; r="${compte##*:}"
    K create users -r concourscam -s username="$u" -s enabled=true -s email="$u@example.test" \
      -s emailVerified=true -s firstName="$u" -s lastName=Test >/dev/null 2>&1 || { echo "  = $u existe déjà"; continue; }
    K set-password -r concourscam --username "$u" --new-password "$pw" && K add-roles -r concourscam --uusername "$u" --rolename "$r" && echo "  + $u ($r)"
  done
}

# Crée dans le PostgreSQL du cluster les bases du script d'initialisation qui manquent.
k8s_bases() {
  kc -n concourscam rollout status statefulset/postgresql --timeout=180s || return 1
  local db user cle
  while read -r _ db user cle; do
    cle="${cle//[\"\$]/}"
    kc -n concourscam exec postgresql-0 -- sh -c "psql -U \$POSTGRES_USER -d postgres -tAc \"SELECT 1 FROM pg_database WHERE datname='$db'\" | grep -q 1 && exit 0
      psql -U \$POSTGRES_USER -d postgres -c \"CREATE USER $user WITH PASSWORD '\$$cle'\" -c \"CREATE DATABASE $db OWNER $user\"" </dev/null
  done < <(grep -h '^create_db ' infra/postgres/init/*.sh)
}

k8s_ajouter() {
  local d n candidats=() base
  for d in services/*/; do
    n="$(basename "$d")"
    [ -f "$d/pom.xml" ] && [[ " $(k8s_liste) " != *" $n "* ]] && candidats+=("$n")
  done
  [ ${#candidats[@]} -gt 0 ] || { clear; echo "Tous les services sont déjà dans le cluster."; pause; return; }
  choisir "Service à ajouter" "${candidats[@]}" "Retour" || return
  [ "$CHOIX" -lt "${#candidats[@]}" ] || return
  n="${candidats[$CHOIX]}"
  choisir "Base de données de $n" "postgres" "mongodb" "aucune" || return
  base=(postgres mongodb aucune)
  base="${base[$CHOIX]}"
  clear
  python3 scripts/menu/ajouter-service.py "$n" "$base" || { pause; return; }
  SERVICES_K8S="$(k8s_liste)"
  if confirmer "Construire et déployer $n maintenant ?"; then
    k8s_construire "$n" && k8s_charger "concourscam/$n:dev" && k8s_appliquer dev && k8s_bases
  fi
  pause
}

menu_k8s() {
  local e
  while :; do
    if kind get clusters 2>/dev/null | grep -qx "$CLUSTER"; then e="cluster présent"; else e="aucun cluster"; fi
    choisir "Kubernetes : $e" "Créer le cluster" "Construire les images des services" \
      "Charger les images des services" "Charger les images du socle" "Déployer (dev)" "Déployer (test)" \
      "État des pods" "Logs" "Supprimer le cluster" "Créer les comptes de test Keycloak" "Redémarrer les services" "Ajouter un service" "Retour" || return
    case $CHOIX in
      0) lancer k8s_creer ;;
      1) lancer k8s_construire ;;
      2) lancer k8s_charger_services ;;
      3) lancer k8s_charger_socle ;;
      4) lancer k8s_appliquer dev ;;
      5) lancer k8s_appliquer test ;;
      6) lancer kc -n concourscam get pods,svc,ingress -o wide ;;
      7) k8s_logs ;;
      8) clear; confirmer "Supprimer le cluster $CLUSTER et ses données ?" && lancer kind delete cluster --name "$CLUSTER" ;;
      9) lancer k8s_comptes ;;
      10) lancer kc -n concourscam rollout restart deploy -l tier=app ;;
      11) k8s_ajouter ;;
      *) return ;;
    esac
  done
}
