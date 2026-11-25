#!/usr/bin/env bash
# Crée les étiquettes, le tableau GitHub Projects et les tâches du projet.
# Relançable : les tâches déjà créées (même titre) sont ignorées.
set -uo pipefail
OWNER=massepaul19; REPO=concourscam; R="$OWNER/$REPO"

echo "==> Étiquettes"
for l in "docs:0075ca" "backend:5319e7" "frontend:0e8a16" "devops:d93f0b" "métier:fbca04" "iteration-1:c5def5" "iteration-2:bfdadc"; do
  gh label create "${l%%:*}" -R "$R" --color "${l##*:}" --force >/dev/null
done

echo "==> Tableau"
NUM=$(gh project list --owner "$OWNER" --format json --jq '.projects[] | select(.title=="ConcoursCam") | .number' | head -n1)
if [ -z "$NUM" ]; then
  NUM=$(gh project create --owner "$OWNER" --title "ConcoursCam" --format json --jq '.number')
  gh project link "$NUM" --owner "$OWNER" --repo "$R" >/dev/null 2>&1
fi
echo "Tableau n°$NUM"

EXIST=$(gh issue list -R "$R" --state all --limit 300 --json title --jq '.[].title')
t() { # titre | étiquettes | description
  if grep -Fxq -- "$1" <<< "$EXIST"; then echo "  = $1"; return; fi
  url=$(gh issue create -R "$R" --title "$1" --label "$2" --body "$3") || { echo "  ! échec : $1"; return; }
  gh project item-add "$NUM" --owner "$OWNER" --url "$url" >/dev/null && echo "  + $1"
}

echo "==> Tâches"
t "Documenter GitHub Actions et le tunnel (PDF)" "docs,devops" "Guide : secrets, CI, déploiement, tunnel vitrine-up.sh, Nginx."
t "Vérifier CONTRIBUTING.md (branches, commits, contrat d'abord)" "docs" "Le fichier existe déjà : relire et valider."
t "Retirer deploiement-compose.md de la liste (remplacé par guide-demarrage.md)" "docs" ""
t "ADR : stockage objet S3 (Silo en développement, choix de production à décider)" "docs,devops" "MinIO n'a plus d'image officielle. Puis renommer en « stockage S3 » dans README, architecture.md, .env.example, description-structure.md."
t "Ajouter l'événement dossier.rejete (evenements-kafka.md et contracts/events)" "docs,backend" ""
t "Remplacer GitLab CI par GitHub Actions dans les documents" "docs,devops" "description-structure.md, deploiement-kubernetes.md, README."
t "Valider les règles d'éligibilité avec le métier (5 questions)" "métier" "Voir docs/regles-eligibilite.md, section 5."
t "Écrire le document des règles métier : comptes, rôles, établissements" "docs,métier" "Super admin, admin d'établissement, agents, traçabilité des frais."
t "Contrat OpenAPI de candidature-service" "backend,iteration-1" "Formulaire multi-étapes, pièces justificatives, contrôle d'éligibilité. À faire relire par le dev front."
t "Contrat OpenAPI de paiement-service" "backend,iteration-2" ""
t "Contrat OpenAPI de deliberation-service" "backend,iteration-2" ""
t "Contrat OpenAPI de resultat-service" "backend,iteration-2" ""
t "Contrat OpenAPI de notification-service" "backend,iteration-2" ""
t "Squelettes des 7 services : classe principale et endpoint de santé" "backend,iteration-1" "/actuator/health sur chaque service."
t "api-tests/smoke-test.sh" "backend,iteration-1" ""
t "concours-service : tables et premières routes (établissements, concours)" "backend,iteration-1" "Dépend des réponses métier."
t "Keycloak : realm, rôles et etablissementId dans le jeton" "backend,devops" ""
t "Dockerfile des 7 services (cache Maven)" "devops,iteration-1" ""
t "Workflow de déploiement du web vers le VPS" "devops,frontend" "rsync vers /var/www/concourscam."
t "Workflow Flutter web et APK" "devops,frontend" ""
t "Web : liste des concours (ListeConcours)" "frontend,iteration-1" "Contrat de concours-service, via Prism."
t "Web : connexion Keycloak et gestion du jeton" "frontend,iteration-1" ""
t "Manifests Kubernetes (k8s/base) et script k8s-apply.sh" "devops" ""
t "Tests de charge k6 (5 000 consultations par minute)" "devops" ""
gh issue list -R "$R" --state open --limit 200 --json url --jq "sort_by(.number)[].url" | while read -r u; do gh project item-add "$NUM" --owner "$OWNER" --url "$u" >/dev/null && echo "  > tableau : $u"; done
echo "==> Terminé : https://github.com/users/$OWNER/projects/$NUM"
