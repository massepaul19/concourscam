# ConcoursCam

Plateforme de gestion des concours d'entrée au Cameroun (grandes écoles, instituts, BTS), de la publication du concours jusqu'à la consultation des résultats.

Le projet part de problèmes réels : files d'attente pour déposer les dossiers, frais payés en banque, listes affichées sur des babillards, fraude sur les diplômes et les actes de naissance, et pic de connexions le jour des résultats.

> **État du projet** : phase de conception. L'arborescence est en place, la plupart des fichiers sont encore vides. Voir la section 9.

---

## 1. Ce que fait le système

| Domaine | Fonctionnalités |
|---|---|
| Gestion des concours | Établissements, filières, centres d'examen, salles, calendrier, règles d'éligibilité paramétrables (âge, diplôme, série du bac) |
| Candidature en ligne | Formulaire multi-étapes, photo d'identité, pièces justificatives, contrôle d'éligibilité et d'unicité du candidat, paiement par MTN MoMo ou Orange Money |
| Instruction des dossiers | Validation ou rejet motivé par un agent, notification du candidat, détection des pièces dupliquées entre candidats |
| Organisation des épreuves | Répartition automatique par centre puis par salle, convocation PDF avec QR code, scan de présence par les surveillants, anonymat (numéro de copie distinct du numéro de candidat) |
| Notes et délibération | Double correction avec alerte si l'écart dépasse 3 points, moyennes pondérées, classement, quotas par filière, liste d'attente |
| Publication des résultats | Listes officielles PDF, consultation par numéro, notification par SMS |
| Administration | Rôles (candidat, agent, surveillant, correcteur, président de jury) et tableau de bord (inscrits par région et filière, taux de présence, montants encaissés) |

---

## 2. Architecture

Architecture en **microservices**, ramenée à **17 conteneurs** : une gateway, huit services métier, et l'infrastructure.

| Conteneur | Rôle |
|---|---|
| `gateway` | Point d'entrée unique, limitation de débit |
| `keycloak` | Authentification et rôles |
| `postgresql` | Une instance, une base par service, plus une pour Keycloak |
| `redis` | Cache des résultats, limitation de débit |
| `minio` | Stockage des pièces, photos et PDF |
| `mongodb` | Historique des notifications |
| `kafka` | Événements métier (mode KRaft) |
| `rabbitmq` | Envois en lot : convocations et SMS |
| `web` | Portail React servi par Nginx |
| `concours-service` | Concours, filières, règles, centres, salles |
| `candidature-service` | Dossiers, éligibilité, instruction, pièces, convocations |
| `paiement-service` | Frais de concours, Mobile Money |
| `deliberation-service` | Anonymat, notes, classement |
| `resultat-service` | Publication et consultation des résultats |
| `notification-service` | SMS, e-mail, push |

**Choix d'architecture**

- Pas d'Eureka ni de Config Server : Kubernetes fournit la découverte de services (DNS interne) et la configuration (ConfigMaps et Secrets).
- `centre` est intégré à `concours-service`, et `document` à `candidature-service`, en packages séparés pour pouvoir les extraire plus tard.
- `resultat-service` reste seul : c'est lui qui encaisse le pic de consultation et qui est mis à l'échelle automatiquement.
- Une seule instance PostgreSQL en développement, avec une base par service. En production, elles peuvent être séparées.

**Communication entre services**

- **REST**, toujours via la gateway pour les clients (web, mobile).
- **Kafka** pour les événements métier : `candidature.soumise`, `paiement.confirme`, `dossier.valide`, `candidat.affecte`, `deliberation.cloturee`, `resultats.publies`.
- **RabbitMQ** pour l'envoi en lot des convocations et des SMS.

Détails : `docs/architecture.md` et `description-structure.md`.

---

## 3. Stack technique

| Couche | Technologies |
|---|---|
| Backend | Java 21, Spring Boot, Spring Cloud Gateway, Maven, Flyway |
| Web | React, TypeScript, Vite |
| Mobile | Flutter |
| Données | PostgreSQL, Redis, MinIO, MongoDB |
| Messagerie | Kafka, RabbitMQ |
| Sécurité | Keycloak (OAuth2 / OpenID Connect) |
| Conteneurs | Docker, Docker Compose (développement), Kubernetes avec Kustomize (TEST et PROD) |
| Outils métier | PDFBox (PDF), ZXing (QR code), OpenCV (photos), Apache POI (Excel), Apache Tika (type des fichiers) |
| Qualité | GitLab CI, SonarQube, Testcontainers, Cypress, k6, OWASP ZAP |

---

## 4. Structure du dépôt

Monorepo : un seul dépôt pour tout le projet.

```text
concourscam/
├── services/     Backend : gateway + 6 microservices Spring Boot
├── web/          Portail React (candidats et back-office)
├── mobile/       Application Flutter (candidats et surveillants)
├── contracts/    Contrats : OpenAPI (REST) et schémas d'événements (Kafka)
├── api-tests/    Tests de connexion et requêtes API, sans interface
├── mocks/        Simulations des API pour développer le front sans backend
├── infra/        Configuration des conteneurs d'infrastructure
├── k8s/          Manifests Kubernetes
├── ansible/      Préparation et déploiement des serveurs
├── tests/        Tests de charge, bout en bout, sécurité
├── docs/         Documentation et décisions d'architecture
└── scripts/      Scripts utilitaires
```

Description détaillée de chaque dossier et fichier : **[description-structure.md](description-structure.md)**.

---

## 5. Prérequis

| Outil | Version | Pour quoi faire |
|---|---|---|
| Docker et Docker Compose | récent | Lancer les conteneurs |
| JDK | 21 | Backend |
| Maven | 3.9 ou plus | Backend |
| Node.js | 20 ou plus | Web |
| Flutter | stable | Mobile |
| Bruno ou Postman | | Tester les API (collection dans `api-tests/bruno/`) |

Mémoire conseillée : 8 Go de RAM libres pour lancer les 17 conteneurs.

---

## 6. Démarrer le projet

> Les commandes ci-dessous sont la procédure cible. Elles fonctionneront quand `docker-compose.yml`, `.env.example` et `scripts/dev-up.sh` seront remplis (voir section 9).

### 6.1 Premier lancement

```bash
git clone https://github.com/massepaul19/concourscam.git concourscam
cd concourscam
cp .env.example .env        # puis adapter les valeurs si besoin
./scripts/pull-images.sh     # images Docker
./scripts/pull-deps.sh       # dépendances Maven, web, mobile
./scripts/dev-up.sh         # lance les conteneurs d'infrastructure et les services
```

Pour arrêter : `./scripts/dev-down.sh`.

### 6.2 Travailler sur une seule partie

**Infrastructure seule** (PostgreSQL, Redis, MinIO, MongoDB, Kafka, RabbitMQ, Keycloak), pour développer un service depuis l'IDE :

```bash
docker compose up -d postgresql redis minio mongodb kafka rabbitmq keycloak
```

**Un service Spring Boot** depuis la racine :

```bash
mvn -pl services/concours-service spring-boot:run -Dspring-boot.run.profiles=dev
```

**Le web** :

```bash
cd web
cp .env.example .env
npm install
npm run dev
```

**Le mobile** (la première fois, générer les dossiers `android/` et `ios/`) :

```bash
cd mobile
flutter create --org cm.concourscam --project-name concourscam_mobile .
flutter pub get
flutter run
```

**Développer le front sans backend** : lancer les simulations des API, voir `mocks/README.md`.

### 6.3 Adresses en développement

| Composant | Adresse |
|---|---|
| Gateway (point d'entrée des API) | http://localhost:8090 |
| Keycloak | http://localhost:8180 |
| Portail web (conteneur) | http://localhost:3000 |
| concours-service | http://localhost:8081 |
| candidature-service | http://localhost:8082 |
| paiement-service | http://localhost:8083 |
| deliberation-service | http://localhost:8084 |
| resultat-service | http://localhost:8085 |
| notification-service | http://localhost:8086 |
| MinIO (API / console) | http://localhost:9000 / http://localhost:9091 |
| RabbitMQ (console) | http://localhost:15672 |
| PostgreSQL | localhost:5432 |
| Redis | localhost:6379 |
| MongoDB | localhost:27017 |
| Kafka | localhost:9092 |

Les clients (web, mobile) n'appellent que la gateway. Les ports des services servent au débogage.

---

## 7. Tester les API

1. **Swagger UI** de chaque service (springdoc), par exemple `http://localhost:8081/swagger-ui.html`.
2. **Collection Bruno** dans `api-tests/bruno/`, versionnée dans Git.
3. **Test de connexion** : `./api-tests/smoke-test.sh` obtient un jeton Keycloak puis appelle la santé de chaque service via la gateway.
4. **Tests d'intégration** avec Testcontainers dans chaque service.

---

## 8. Équipe et façon de travailler

| Rôle | Responsabilités | Personne |
|---|---|---|
| Architecte / Lead | Architecture, contrats, gateway, règles d'éligibilité, intégrations (Mobile Money, SMS, EtatCivil+) | à compléter |
| Backend | Services métier, migrations SQL | à compléter |
| Frontend / Mobile | Portail React, application Flutter | à compléter |
| DevOps | Docker Compose, Kubernetes, CI/CD, tests de charge, sauvegardes | à compléter |

**Méthode** : le projet avance par itérations, un service à la fois, avec les mêmes étapes à chaque fois (contrat, backend, front, conteneur, tests, intégration). Voir **[docs/guide-programmation.md](docs/guide-programmation.md)**.

**Règles de base**

- **Contrat d'abord** : toute nouvelle route ou tout nouvel événement commence par une modification dans `contracts/`.
- **GitFlow** : branches `main`, `develop`, `feature/*`, `release/*`, `hotfix/*`. Un tag par session de concours. Voir `CONTRIBUTING.md`.
- **Structure à jour** : toute modification de l'arborescence met à jour `description-structure.md` dans le même commit.
- **Migrations** : on ne modifie jamais une migration déjà appliquée, on en ajoute une nouvelle.
- **Secrets** : jamais dans Git. Seul `.env.example` est versionné.

---

## 9. Avancement

- [x] Architecture décidée (17 conteneurs, Kubernetes)
- [x] Arborescence du dépôt créée
- [x] Description de la structure (`description-structure.md`)
- [x] README (ce document)
- [x] Guide de programmation (`docs/guide-programmation.md`)
- [x] Conventions des API (`contracts/README.md`) et composants communs (`contracts/openapi/common.yaml`)
- [x] Contrat OpenAPI de `concours-service` (catalogue, itération 1)
- [x] `candidature-service` (itération 2) validé en mode développement : profil, candidatures, pièces, soumission, vue agent ; 27 tests rejouables (`scripts/test/`), rapport dans `docs/rapport-candidature-service.md`
- [ ] Contrats OpenAPI des autres services et schémas d'événements Kafka
- [ ] `docker-compose.yml`, `.env.example`, initialisation PostgreSQL
- [ ] Répartition des tâches (`docs/repartition-equipe.md`, `CONTRIBUTING.md`, `docs/guide-front.md`)
- [ ] Squelettes des services et test de connexion
- [ ] Manifests Kubernetes et CI/CD
- [ ] Tests de charge (5 000 consultations par minute sur `resultat-service`)

---

## 10. Documentation

| Document | Contenu |
|---|---|
| [description-structure.md](description-structure.md) | Rôle de chaque dossier et fichier |
| [docs/guide-programmation.md](docs/guide-programmation.md) | Méthode de travail par itération |
| [docs/guide-demarrage.md](docs/guide-demarrage.md) | Lancer le projet sur sa machine |
| [contracts/README.md](contracts/README.md) | Comment appeler les API : conventions, erreurs, authentification, pagination |
| [docs/architecture.md](docs/architecture.md) | Architecture détaillée |
| [docs/evenements-kafka.md](docs/evenements-kafka.md) | Événements et flux |
| [docs/regles-eligibilite.md](docs/regles-eligibilite.md) | Règles d'éligibilité |
| [docs/guide-front.md](docs/guide-front.md) | Guide des développeurs front |
| [docs/repartition-equipe.md](docs/repartition-equipe.md) | Qui fait quoi |
| [docs/deploiement-compose.md](docs/deploiement-compose.md) | Déploiement en développement |
| [docs/deploiement-kubernetes.md](docs/deploiement-kubernetes.md) | Déploiement TEST et PROD |
| [docs/adr/](docs/adr/) | Décisions d'architecture |
