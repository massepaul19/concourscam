#!/usr/bin/env bash
# Range les tâches comme docs/guide-programmation.md : une étape par itération,
# avec les pistes Contrat / Backend / Front / DevOps / Intégration. Relançable.
set -uo pipefail
O=massepaul19; R=$O/concourscam; P=8
M0="Itération 0 : socle"
M1="Itération 1 : concours-service (catalogue)"
M2="Itération 2 : candidature-service (dossier)"
M3="Itération 3 : paiement-service"
M4="Itération 4 : instruction et épreuves"
M5="Itération 5 : deliberation-service"
M6="Itération 6 : resultat-service"
M7="Itération 7 : finition"

for l in "contrat:1d76db" "integration:b60205"; do gh label create "${l%%:*}" -R "$R" --color "${l##*:}" --force >/dev/null; done

EXIST=$(gh api "repos/$R/milestones?state=all&per_page=100" --jq '.[].title')
for m in "$M0" "$M1" "$M2" "$M3" "$M4" "$M5" "$M6" "$M7"; do
  if ! grep -Fxq -- "$m" <<< "$EXIST"; then gh api "repos/$R/milestones" -f title="$m" >/dev/null && echo "jalon : $m"; fi
done

e() { gh issue edit "$1" -R "$R" --title "$2" --milestone "$3" >/dev/null && echo "  ~ #$1"; }
e 1  "[0 · Docs] Guide GitHub Actions et tunnel (PDF)" "$M0"
e 2  "[0 · Docs] Vérifier CONTRIBUTING.md (branches, commits, contrat d'abord)" "$M0"
e 3  "[0 · Docs] Retirer deploiement-compose.md de la liste (remplacé par guide-demarrage.md)" "$M0"
e 4  "[0 · Docs] ADR : stockage objet S3 (Silo en développement, choix de production à décider)" "$M0"
e 6  "[0 · Docs] Remplacer GitLab CI par GitHub Actions dans les documents (dont guide-programmation.md)" "$M0"
e 14 "[0 · Backend] Squelettes des 7 services : classe principale et endpoint de santé" "$M0"
e 15 "[0 · DevOps] api-tests/smoke-test.sh (jeton Keycloak, santé via la gateway)" "$M0"
e 17 "[0 · DevOps] Keycloak : realm, 5 rôles et etablissementId dans le jeton" "$M0"
e 18 "[0 · DevOps] Dockerfile des 7 services (cache Maven)" "$M0"
e 7  "[1 · Métier] Valider les règles d'éligibilité (5 questions)" "$M1"
e 8  "[1 · Métier] Règles métier : comptes, rôles, établissements" "$M1"
e 16 "[1 · Backend] concours-service : tables et routes (établissements, filières, concours)" "$M1"
e 21 "[1 · Front] Web candidat : liste et détail des concours" "$M1"
e 22 "[1 · Front] Web : connexion Keycloak et gestion du jeton" "$M1"
e 19 "[1 · DevOps] Workflow de déploiement du web vers le VPS" "$M1"
e 9  "[2 · Contrat] candidature-service (OpenAPI)" "$M2"
e 10 "[3 · Contrat] paiement-service (OpenAPI)" "$M3"
e 13 "[4 · Contrat] notification-service (OpenAPI)" "$M4"
e 5  "[4 · Contrat] Événement dossier.rejete (evenements-kafka.md, contracts/events)" "$M4"
e 11 "[5 · Contrat] deliberation-service (OpenAPI)" "$M5"
e 12 "[6 · Contrat] resultat-service (OpenAPI)" "$M6"
e 24 "[6 · DevOps] Test de charge k6 : 5 000 consultations par minute" "$M6"
e 20 "[7 · DevOps] Workflow Flutter web et APK" "$M7"
e 23 "[7 · DevOps] Manifests Kubernetes (k8s/base) et k8s-apply.sh" "$M7"

ALL=$(gh issue list -R "$R" --state all --limit 300 --json title --jq '.[].title')
n() { # titre | étiquettes | jalon | étape du guide
  if grep -Fxq -- "$1" <<< "$ALL"; then echo "  = $1"; return; fi
  u=$(gh issue create -R "$R" --title "$1" --label "$2" --milestone "$3" \
      --body "Étape $4 du cycle d'une itération (docs/guide-programmation.md, section 3). Terminé quand la définition de « terminé » (section 6) est respectée.") || { echo "  ! échec : $1"; return; }
  gh project item-add "$P" --owner "$O" --url "$u" >/dev/null && echo "  + $1"
}
n "[1 · Front] Back-office : écrans Concours et Filières" "frontend" "$M1" "C2"
n "[1 · DevOps] concours-service dans docker-compose (base concours) et k8s" "devops" "$M1" "C3"
n "[1 · Intégration] Scénario : l'agent crée un concours, le candidat le voit" "integration" "$M1" "E"
n "[2 · Backend] candidature-service : dossier multi-étapes, pièces (stockage S3), contrôle d'éligibilité" "backend" "$M2" "C1"
n "[2 · Front] Web candidat : formulaire de candidature et suivi du dossier" "frontend" "$M2" "C2"
n "[2 · DevOps] candidature-service dans docker-compose et k8s" "devops" "$M2" "C3"
n "[2 · Intégration] Scénario : un candidat dépose un dossier complet et voit son statut" "integration" "$M2" "E"
n "[3 · Backend] paiement-service : Mobile Money simulé, événements candidature.soumise et paiement.confirme" "backend" "$M3" "C1"
n "[3 · Front] Web et mobile : paiement et statut « payé »" "frontend" "$M3" "C2"
n "[3 · DevOps] paiement-service dans docker-compose et k8s" "devops" "$M3" "C3"
n "[3 · Intégration] Scénario : un dossier passe à « payé » après un paiement simulé" "integration" "$M3" "E"
n "[4 · Backend] Validation ou rejet (candidature), répartition centre et salle (concours), convocation PDF avec QR" "backend" "$M4" "C1"
n "[4 · Backend] notification-service : notifications de base (Kafka)" "backend" "$M4" "C1"
n "[4 · Front] Back-office : instruction des dossiers ; candidat : convocation" "frontend" "$M4" "C2"
n "[4 · DevOps] notification-service dans docker-compose et k8s (RabbitMQ)" "devops" "$M4" "C3"
n "[4 · Intégration] Scénario : un dossier validé reçoit une convocation avec QR code" "integration" "$M4" "E"
n "[5 · Backend] deliberation-service : anonymat, double correction, moyennes, classement, quotas, liste d'attente" "backend" "$M5" "C1"
n "[5 · Front] Back-office : saisie des notes et classement" "frontend" "$M5" "C2"
n "[5 · DevOps] deliberation-service dans docker-compose et k8s" "devops" "$M5" "C3"
n "[5 · Intégration] Scénario : un classement est calculé à partir de notes saisies" "integration" "$M5" "E"
n "[6 · Backend] resultat-service : publication, cache Redis, consultation par numéro, listes PDF" "backend" "$M6" "C1"
n "[6 · Front] Web : consultation du résultat" "frontend" "$M6" "C2"
n "[6 · DevOps] resultat-service dans docker-compose et k8s" "devops" "$M6" "C3"
n "[6 · Intégration] Scénario : un candidat consulte son résultat" "integration" "$M6" "E"
n "[7 · Backend] SMS en lot (RabbitMQ)" "backend" "$M7" "C1"
n "[7 · Front] Tableau de bord" "frontend" "$M7" "C2"
n "[7 · Front] Mobile : scan de présence" "frontend" "$M7" "C2"
n "[7 · DevOps] Sécurité : analyse ZAP" "devops" "$M7" "C3"
n "[7 · Intégration] Démo complète sur Kubernetes" "integration" "$M7" "E"

echo "==> Anciens jalons"
for t in "Itération 0 : socle et documentation" "Itération 1 : concours-service" "Itération 2 : candidature et paiement" "Itération 3 : délibération, résultats, notifications" "Plus tard : Kubernetes et charge"; do
  num=$(gh api "repos/$R/milestones?state=all&per_page=100" --jq ".[] | select(.title==\"$t\") | .number")
  [ -n "$num" ] && gh api -X DELETE "repos/$R/milestones/$num" >/dev/null && echo "  - $t"
done
echo "==> Terminé : https://github.com/users/$O/projects/$P"
