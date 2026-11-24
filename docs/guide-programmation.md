# Guide de programmation

Ce guide explique **comment l'équipe construit ConcoursCam** : par itérations, un service à la fois, avec les mêmes étapes à chaque fois. À lire avant d'écrire du code.

Il complète :

- `docs/repartition-equipe.md` : **qui** fait quoi ;
- `CONTRIBUTING.md` : règles Git (branches, commits, revues) ;
- `docs/guide-front.md` : ce qu'il faut savoir côté front (connexion, rôles, écrans et routes).

> **Statut** : les commandes sont la procédure cible. Elles fonctionneront quand `docker-compose.yml`, `.env.example`, `scripts/dev-up.sh` et `api-tests/smoke-test.sh` seront remplis. Les routes données en exemple sont des propositions, la référence est toujours `contracts/openapi/`.

---

## 1. Principes

1. **Contrat d'abord.** Avant de coder une route ou un événement, on l'écrit dans `contracts/`. Backend et front travaillent ensuite chacun de leur côté, sur la même définition.
2. **Tranche verticale.** On termine une fonctionnalité de bout en bout (base de données, API, écran, test) avant d'en commencer une autre. On évite d'écrire tout le backend puis tout le front.
3. **Travail en parallèle.** Une fois le contrat validé, le backend, le front et le DevOps avancent en même temps. Le front n'attend pas le backend : il utilise des simulations (`mocks/`).
4. **L'intégration est une étape à part.** Quand backend et front ont chacun terminé, on les réunit sur une branche d'intégration et on teste ensemble.
5. **Rien n'est terminé sans test.** Voir la définition de « terminé » à la section 6.

---

## 2. Les itérations

Ordre proposé, à ajuster selon le temps disponible. Chaque itération produit quelque chose qu'on peut montrer et tester.

| # | Itération | Contenu | On sait que c'est terminé quand... |
|---|---|---|---|
| 0 | Socle | Conteneurs d'infrastructure (PostgreSQL, Redis, MinIO, MongoDB, Kafka, RabbitMQ, Keycloak), realm Keycloak avec les 5 rôles, gateway | `smoke-test.sh` passe et on peut obtenir un jeton Keycloak |
| 1 | `concours-service` (catalogue) | Établissements, filières, concours, règles d'éligibilité, calendrier | Un agent crée un concours, un candidat le voit dans la liste |
| 2 | `candidature-service` (dossier) | Candidat, candidature multi-étapes, pièces (MinIO), contrôle d'éligibilité (patron Strategy) | Un candidat dépose un dossier complet et voit son statut |
| 3 | `paiement-service` | Paiement Mobile Money simulé, événements `candidature.soumise` puis `paiement.confirme` | Un dossier passe à « payé » après un paiement simulé |
| 4 | Instruction et épreuves | Validation ou rejet (candidature), répartition centre et salle (concours), convocation PDF avec QR, notification de base | Un dossier validé reçoit une convocation avec QR code |
| 5 | `deliberation-service` | Anonymat, double correction, moyennes, classement, quotas, liste d'attente | Un classement est calculé à partir de notes saisies |
| 6 | `resultat-service` | Publication, cache Redis, consultation par numéro, listes PDF | Un candidat consulte son résultat, test k6 à 5 000 consultations par minute |
| 7 | Finition | SMS en lot, tableau de bord, scan de présence (mobile), sécurité (ZAP), Kubernetes | Démo complète sur Kubernetes |

---

## 3. Le cycle d'une itération

Le même cycle s'applique à chaque service.

```text
A. Cadrage  ->  B. Contrat  ->  C. Travail en parallèle  ->  D. Tests  ->  E. Intégration  ->  F. Clôture
                                  (backend / front / devops)
```

### A. Cadrage (architecte)

1. Lister les fonctionnalités de l'itération (par exemple « créer un concours », « lister les concours »).
2. Pour chacune : les routes, les rôles autorisés, les événements Kafka éventuels, les règles métier.
3. Créer une fiche de tâche par fonctionnalité et par piste (modèle en section 7).

### B. Contrat (architecte)

1. Branche `feature/contrat-<service>-<fonctionnalité>`.
2. Écrire ou modifier `contracts/openapi/<service>-service.yaml` (routes, paramètres, réponses, erreurs, rôles), et `contracts/events/<evenement>.json` si un événement est concerné.
3. Demande de fusion vers `develop`, relue par le développeur front et le développeur backend.
4. Quand elle est fusionnée, **le contrat est gelé** pour l'itération. Tout changement ultérieur passe par une nouvelle demande de fusion et prévient l'autre côté (section 5).

### C. Travail en parallèle

#### C1. Backend

Branche : `feature/<service>-<fonctionnalité>`, créée depuis `develop`.

1. **Migration** : ajouter `src/main/resources/db/migration/V<n>__<description>.sql` (Flyway). Ne jamais modifier une migration déjà appliquée.
2. **Test d'abord** (TDD) : écrire le test du cas d'usage dans `src/test/`, constater qu'il échoue.
3. **Coder dans l'ordre** : `domain/` (entités et règles), `application/` (cas d'usage), `infrastructure/` (dépôts, Kafka, clients externes), puis `api/` (contrôleurs).
4. **Sécurité** : vérifier les rôles autorisés dans `config/SecurityConfig` d'après le contrat.
5. **Vérifier l'API** : ouvrir Swagger UI du service et comparer avec le contrat. Les routes, les noms de champs et les codes de réponse doivent correspondre exactement.
6. **Lancer en local** :

```bash
# infrastructure seule
docker compose up -d postgresql keycloak redis kafka

# le service, depuis l'IDE ou en ligne de commande
mvn -pl services/<service> spring-boot:run -Dspring-boot.run.profiles=dev
```

7. **Vérifier l'image Docker** : `docker compose up -d --build <service>`, puis `curl http://localhost:<port>/actuator/health`.
8. Petits commits, push, demande de fusion vers `develop`.

#### C2. Front (web et mobile)

Branche : `feature/web-<fonctionnalité>` ou `feature/mobile-<fonctionnalité>`.

1. **Générer le client à partir du contrat** :

```bash
# TypeScript (web)
npx @openapitools/openapi-generator-cli generate \
  -i contracts/openapi/<service>-service.yaml \
  -g typescript-axios \
  -o web/src/api/generated/<service>

# Dart (mobile)
npx @openapitools/openapi-generator-cli generate \
  -i contracts/openapi/<service>-service.yaml \
  -g dart-dio \
  -o mobile/lib/core/api/generated/<service>
```

2. **Lancer la simulation de l'API** (aucun backend nécessaire) :

```bash
npx @stoplight/prism-cli mock contracts/openapi/<service>-service.yaml -p 4010
```

3. **Pointer le front vers la simulation** : dans `web/.env`, `VITE_API_URL=http://localhost:4010`.
4. **Développer les écrans** : pour chaque appel, prévoir l'état de chargement, l'état vide et l'état d'erreur. Masquer ce que le rôle de l'utilisateur ne permet pas.
5. Vérifier : `npm run lint` et `npm run build` passent.
6. Petits commits, push, demande de fusion.

#### C3. DevOps

Branche : `feature/devops-<service>`.

1. Ajouter le service dans `docker-compose.yml` avec un `healthcheck`, ses variables dans `.env.example`, sa dépendance sur PostgreSQL et Keycloak.
2. Ajouter `k8s/base/services/<service>/` (`deployment.yaml`, `service.yaml`) avec les `requests` et `limits` de mémoire et de CPU, et les sondes `readiness` et `liveness` sur `/actuator/health`.
3. Mettre à jour `.gitlab-ci.yml` : build, tests, construction de l'image.
4. Ajouter la route du service dans la gateway (avec l'architecte).

### D. Tests

| Type | Qui | Commande | Ce qu'on vérifie |
|---|---|---|---|
| Unitaires | Backend | `mvn -pl services/<service> test` | Règles métier, cas d'usage |
| Intégration (Testcontainers) | Backend | `mvn -pl services/<service> verify` | Base de données, Kafka, RabbitMQ réels |
| Conformité au contrat | Architecte, Backend | Swagger UI contre `contracts/openapi/` | Les routes et les champs correspondent |
| Front | Front | `npm run lint`, `npm run build` | Le code compile, pas d'erreur de style |
| Test de connexion | Tous | `./api-tests/smoke-test.sh` | Jeton Keycloak, santé de chaque service via la gateway |
| Scénarios API | Backend, Architecte | collection Bruno `api-tests/bruno/` | Les enchaînements métier fonctionnent |
| Bout en bout | Front, Architecte | Cypress (`tests/e2e/`) | Le parcours complet dans le navigateur |

### E. Intégration

À lancer quand **le backend et le front ont chacun leur demande de fusion prête** (ou quand le front pousse un commit à tester).

1. **Créer la branche d'intégration** et y réunir les deux branches :

```bash
git fetch origin
git checkout -b integration/<service> origin/develop
git merge origin/feature/<service>-<fonctionnalité>        # backend
git merge origin/feature/web-<fonctionnalité>              # front
```

2. **Démarrer l'environnement complet** :

```bash
./scripts/dev-up.sh
```

3. **Brancher le front sur la vraie API** : `VITE_API_URL=http://localhost:8090` (la gateway), puis `npm run dev`.
4. **Vérifier**, dans cet ordre :
   - `./api-tests/smoke-test.sh` ;
   - la collection Bruno de l'itération ;
   - le scénario de l'itération, à la main dans le navigateur (section 4 pour l'exemple) ;
   - le test Cypress correspondant s'il existe.
5. **Classer chaque anomalie** :
   - le backend ne respecte pas le contrat : retour au backend ;
   - le front ne respecte pas le contrat : retour au front ;
   - le contrat lui-même est faux ou incomplet : retour à l'étape B.
6. Quand tout passe : demande de fusion de `integration/<service>` vers `develop`, relue par l'architecte.

### F. Clôture

1. La définition de « terminé » (section 6) est respectée.
2. Cocher la ligne correspondante dans la section « Avancement » du `README.md`.
3. Mettre à jour `description-structure.md` si des dossiers ou des fichiers ont changé.
4. Les tags Git sont réservés aux sessions de concours : on n'en pose pas à la fin d'une itération.

---

## 4. Exemple complet : itération 1, `concours-service`

**Objectif** : un agent crée un concours avec ses filières et ses règles, un candidat le voit dans la liste.

**Étape A, cadrage.** Fonctionnalités :

1. Gérer les établissements (agent).
2. Gérer les filières d'un établissement (agent).
3. Créer et publier un concours avec son calendrier et ses règles d'éligibilité (agent).
4. Lister les concours ouverts (public ou candidat).

**Étape B, contrat.** L'architecte écrit `contracts/openapi/concours-service.yaml` (déjà fait, c'est la référence). Résumé des routes :

| Méthode et route | Rôle | Usage |
|---|---|---|
| `GET /api/etablissements`, `GET /api/etablissements/{id}` | public | Lister, consulter les établissements |
| `POST /api/etablissements`, `PUT /api/etablissements/{id}` | agent | Créer, modifier un établissement |
| `GET /api/etablissements/{id}/filieres`, `GET /api/filieres/{id}` | public | Lister, consulter les filières |
| `POST /api/etablissements/{id}/filieres`, `PUT /api/filieres/{id}` | agent | Créer, modifier une filière |
| `GET /api/concours` | public | Liste des concours (filtre `inscriptionsOuvertes=true` pour les concours ouverts) |
| `GET /api/concours/{id}` | public | Détail : calendrier, règles, filières offertes |
| `POST /api/concours`, `PUT /api/concours/{id}` | agent | Créer, modifier un concours en brouillon, avec ses règles et ses filières |
| `PUT /api/concours/{id}/calendrier` | agent | Ajuster les dates (par exemple prolonger les inscriptions) |
| `POST /api/concours/{id}/publication`, `POST /api/concours/{id}/cloture` | agent | Publier, clôturer |

**Étape C1, backend.**

1. `V1__catalogue.sql` : tables établissement, filière, concours, règle d'éligibilité, calendrier.
2. Tests sur `Concours` et `RegleEligibilite` (par exemple : un concours dont la date de clôture est passée n'est plus « ouvert »).
3. Code : `catalogue/domain`, `catalogue/application`, `catalogue/infrastructure`, `catalogue/api`.
4. Sécurité : `POST` et `PUT` réservés au rôle `agent`, `GET` ouverts.
5. Swagger contre le contrat, puis image Docker.

**Étape C2, front.**

1. Générer le client TypeScript de `concours-service`.
2. Lancer la simulation sur le port 4010.
3. Écrans candidat : `ListeConcours` (et le détail d'un concours).
4. Écrans back-office : `Concours` (créer, modifier), `Filieres`.

**Étape C3, DevOps.** `concours-service` dans `docker-compose.yml`, avec sa base `concours`. Manifests dans `k8s/base/services/concours-service/`.

**Étape D, tests.** Tests unitaires du domaine, test d'intégration avec Testcontainers (PostgreSQL), requêtes Bruno pour créer puis lister un concours.

**Étape E, intégration.** Scénario à jouer à la main :

1. Se connecter comme agent.
2. Créer un établissement, une filière, un concours avec une règle d'âge et des dates.
3. Se déconnecter, ouvrir la liste des concours en tant que candidat.
4. Vérifier que le concours apparaît avec ses filières et ses dates.
5. Se connecter comme candidat et vérifier que créer un concours est refusé.

**Étape F, clôture.** README coché, structure à jour.

---

## 5. Règles de coordination

**Branches et commits**

- Jamais de poussée directe sur `main` ni `develop` : tout passe par une demande de fusion.
- Une revue au minimum. L'architecte relit tout ce qui touche `contracts/`.
- Messages de commit : `feat(concours): créer un concours`, `fix(paiement): ...`, `test(...)`, `docs(...)`, `chore(...)`.

**Changer un contrat gelé**

1. Ouvrir une demande de fusion qui ne touche que `contracts/`.
2. Décrire la différence (champ ajouté, route modifiée) et dire qui est concerné (backend, front, ou les deux).
3. Ne fusionner qu'après accord des personnes concernées.
4. Les changements qui ne cassent rien (ajouter un champ facultatif) sont préférables à ceux qui cassent (renommer ou supprimer un champ).

**Blocages**

- Le front est bloqué par un backend en retard : il continue sur la simulation.
- Le backend est bloqué par un choix métier : l'architecte tranche et note la décision dans `docs/adr/` si elle est structurante.
- Un conteneur ne démarre pas : prévenir le DevOps avec la sortie de `docker compose logs <service>`.

**Qui intègre.** L'architecte, ou la personne qu'il désigne. Les autres ne fusionnent pas dans `develop` sans passer par l'étape E.

---

## 6. Définition de « terminé »

Une fonctionnalité est terminée quand :

- [ ] le contrat est à jour et le code le respecte ;
- [ ] les tests unitaires et d'intégration passent ;
- [ ] le service démarre dans son conteneur et répond sur `/actuator/health` ;
- [ ] le front fonctionne contre la vraie API (étape E) ;
- [ ] le scénario de l'itération a été joué à la main ;
- [ ] les rôles sont vérifiés (un rôle non autorisé reçoit une erreur claire) ;
- [ ] aucune clé ni mot de passe n'est dans Git ;
- [ ] `README.md` et `description-structure.md` sont à jour.

---

## 7. Modèle de fiche de tâche

À copier dans chaque ticket (GitLab ou GitHub).

```text
Titre : [concours-service] Créer un concours
Piste : backend | front | devops
Itération : 1
Contrat : contracts/openapi/concours-service.yaml (POST /api/concours)
Rôle concerné : agent

À faire :
- ...

Critères d'acceptation :
- ...

Dépend de : (autre fiche, ou « rien »)
Terminé quand : définition de « terminé » (section 6) respectée
```
