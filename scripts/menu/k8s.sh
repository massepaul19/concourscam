CLUSTER="concourscam"
kc() { kubectl --context "kind-$CLUSTER" "$@"; }

k8s_creer() {
  kind get clusters 2>/dev/null | grep -qx "$CLUSTER" && { echo "cluster déjà présent"; return 0; }
  kind create cluster --name "$CLUSTER" --config k8s/kind.yaml
}

k8s_construire() {
  local d s
  for d in services/*/; do
    s="$(basename "$d")"
    [ -s "$d/Dockerfile" ] || { echo "-- $s : Dockerfile vide, ignoré"; continue; }
    echo "== $s"
    docker run --rm -v "$PWD":/app -v "$HOME/.m2":/root/.m2 -w /app maven:3.9-eclipse-temurin-21 \
      mvn -B -q -f "services/$s/pom.xml" package -DskipTests \
      && docker build -q -t "concourscam/$s:dev" "$d" || echo "✘ $s"
  done
}

k8s_charger_services() {
  local i
  for i in $(docker images --format '{{.Repository}}:{{.Tag}}' | grep '^concourscam/.*:dev$'); do
    kind load docker-image "$i" --name "$CLUSTER"
  done
}

k8s_charger_socle() {
  local i
  for i in postgres:16-alpine redis:7-alpine mongo:7 rabbitmq:3.13-management-alpine apache/kafka:3.8.0 \
           pgsty/silo:latest quay.io/keycloak/keycloak:26.0; do
    kind load docker-image "$i" --name "$CLUSTER" || echo "✘ $i"
  done
}

k8s_appliquer() { # environnement
  local vides
  vides="$(find k8s/base "k8s/overlays/$1" -name '*.yaml' -empty | wc -l)"
  [ "$vides" -eq 0 ] || { echo "$vides manifestes sont encore vides : rien n'est appliqué."; return 1; }
  kc apply -k "k8s/overlays/$1"
}

k8s_logs() {
  local pods
  mapfile -t pods < <(kc -n concourscam get pods -o name 2>/dev/null)
  [ ${#pods[@]} -gt 0 ] || { clear; echo "aucun pod"; pause; return; }
  choisir "Logs d'un pod" "${pods[@]}" || return
  lancer kubectl --context "kind-$CLUSTER" -n concourscam logs -f --tail 100 "${pods[$CHOIX]}"
}

menu_k8s() {
  local e
  while :; do
    if kind get clusters 2>/dev/null | grep -qx "$CLUSTER"; then e="cluster présent"; else e="aucun cluster"; fi
    choisir "Kubernetes : $e" "Créer le cluster" "Construire les images des services" \
      "Charger les images des services" "Charger les images du socle" "Déployer (dev)" "Déployer (test)" \
      "État des pods" "Logs" "Supprimer le cluster" "Retour" || return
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
      *) return ;;
    esac
  done
}
