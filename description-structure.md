# Description de la structure du projet ConcoursCam

Ce document explique à quoi sert chaque dossier et chaque type de fichier du dépôt.
Il s'adresse à toute l'équipe (architecte, backend, front/mobile, DevOps) et aux nouveaux arrivants.

> **À tenir à jour** : toute personne qui ajoute, déplace ou supprime un dossier met ce fichier à jour dans le même commit.
> **État initial** : tous les fichiers ont été créés vides par `scripts/init-concourscam.sh`.

---

## 1. Vue d'ensemble

Le projet est un **monorepo** : un seul dépôt Git contient le backend, le web, le mobile, l'infrastructure et la documentation.

```text
concourscam/
├── services/        Backend : 1 gateway + 6 microservices Spring Boot (Maven)
├── web/             Portail React : candidats et back-office
├── mobile/          Application Flutter : candidats et surveillants
├── contracts/       Contrats d'interface : OpenAPI (REST) et schémas d'événements (Kafka)
├── api-tests/       Tests de connexion et collection de requêtes API (sans interface)
├── mocks/           Serveurs de simulation des API, pour développer le front sans backend
├── infra/           Configuration des conteneurs d'infrastructure (bases, Kafka, Keycloak...)
├── k8s/             Manifests Kubernetes (TEST et PROD)
├── ansible/         Préparation et déploiement des serveurs
├── tests/           Tests transverses : charge (k6), bout en bout (Cypress), sécurité (ZAP)
├── docs/            Documentation et décisions d'architecture
├── scripts/         Scripts utilitaires (dont `scripts/test/` : tests rejouables des services, voir `docs/rapport-candidature-service.md`)
└── (fichiers racine)
```

---

## 2. Fichiers à la racine

| Fichier | Rôle |
|---|---|
| `README.md` | Présentation du projet et démarrage rapide (renvoie vers ce document) |
| `description-structure.md` | Ce document |
| `CONTRIBUTING.md` | Règles de travail : GitFlow, noms de branches, messages de commit, revue de code |
| `.gitignore` | Fichiers exclus de Git (`target/`, `node_modules/`, `.env`...) |
| `.editorconfig` | Indentation et fins de ligne communes à tous les éditeurs |
| `.env.example` | Modèle des variables d'environnement. On le copie en `.env`, qui n'est jamais commité |
| `pom.xml` | POM parent Maven : liste les modules de `services/` et fixe les versions communes |
| `docker-compose.yml` | Décrit les conteneurs du développement local : le socle (bases, messagerie, Keycloak) par défaut, les services Spring Boot avec le profil `apps` |
| `Makefile` | Raccourcis de commandes (démarrer, arrêter, construire, tester) |
| `.gitlab-ci.yml` | Pipeline GitLab CI : build, lint, tests, SonarQube, images Docker, déploiement en TEST |
| `.github/workflows/ci.yml` | Pipeline miroir pour GitHub |
| `sonar-project.properties` | Configuration de l'analyse de qualité SonarQube |

---

## 3. Les 17 conteneurs

Un conteneur n'est **pas un fichier** : c'est une instance en cours d'exécution, créée à partir d'une image.
Le dépôt contient seulement les « recettes » pour les construire et les lancer.

| # | Conteneur | Rôle | Image | Port DEV (proposé) | Configuration |
|---|---|---|---|---|---|
| 1 | `gateway` | Point d'entrée unique, limitation de débit | construite : `services/gateway/Dockerfile` | 8090 | `services/gateway/src/main/resources/` |
| 2 | `keycloak` | Authentification et rôles | officielle Keycloak | 8180 | `infra/keycloak/realm-concourscam.json` |
| 3 | `postgresql` | Une instance, une base par service + une pour Keycloak | officielle PostgreSQL | 5432 | `infra/postgres/init/01-create-databases.sh` |
| 4 | `redis` | Cache des résultats, limitation de débit | officielle Redis | 6379 | (aucune) |
| 5 | `minio` | Stockage des pièces, photos et PDF | officielle MinIO | 9000 (API), 9001 (console) | `infra/minio/init-buckets.sh` |
| 6 | `mongodb` | Historique des notifications | officielle MongoDB | 27017 | `infra/mongo/init.js` |
| 7 | `kafka` | Bus d'événements métier (mode KRaft) | officielle Kafka | 9092 | `infra/kafka/create-topics.sh` |
| 8 | `rabbitmq` | Files d'envoi en lot (convocations, SMS) | officielle RabbitMQ (avec console) | 5672, 15672 | `infra/rabbitmq/` |
| 9 | `web` | Portail React servi par Nginx | construite : `web/Dockerfile` | 3000 | `web/nginx.conf` |
| 10 | `concours-service` | Concours, filières, règles d'éligibilité | construite : `services/concours-service/Dockerfile` | 8081 | `services/concours-service/src/main/resources/` |
| 11 | `candidature-service` | Dossiers, éligibilité, instruction | construite | 8082 | idem |
| 12 | `paiement-service` | Frais de concours, Mobile Money | construite | 8083 | idem |
| 13 | `deliberation-service` | Anonymat, notes, classement | construite | 8084 | idem |
| 14 | `resultat-service` | Publication et consultation des résultats | construite | 8085 | idem |
| 15 | `notification-service` | SMS, e-mail, push | construite | 8086 | idem |
| 16 | `centre-service` | Centres, salles, répartition, présences | construite | 8087 | idem |
| 17 | `document-service` | Pièces, photos, convocations PDF | construite | 8088 | idem |

**Où est définie chaque recette**

- `Dockerfile` : construit l'image de la gateway, des 8 services et du web.
- `docker-compose.yml` (racine) : lance tout en **développement local**.
- `k8s/base/<composant>/` : lance la même chose en **TEST et PROD** avec Kubernetes.
- `infra/` : fichiers de configuration montés dans les conteneurs d'infrastructure.

**Hors des 15** (profils optionnels, lancés à la demande) : observabilité (Prometheus, Grafana, ELK), SonarQube, ClamAV, serveurs de simulation de `mocks/`.

---

## 4. `services/` : le backend

Un dossier par service, tous construits avec Maven. Le POM parent est à la racine.

```text
services/
├── gateway/                 Spring Cloud Gateway
├── concours-service/
├── candidature-service/
├── paiement-service/
├── deliberation-service/
├── resultat-service/
└── notification-service/
```

### 4.1 Organisation commune d'un service

```text
<service>/
├── pom.xml                      Dépendances et build Maven du service
├── Dockerfile                   Construction de l'image Docker
├── .dockerignore                Fichiers exclus de l'image
├── README.md                    Particularités du service
└── src/
    ├── main/
    │   ├── java/cm/concourscam/<package>/
    │   │   ├── <Nom>Application.java   Point de démarrage Spring Boot
    │   │   ├── api/                    Contrôleurs REST (entrée HTTP)
    │   │   ├── application/            Cas d'usage (services applicatifs)
    │   │   ├── domain/                 Entités et règles métier
    │   │   ├── infrastructure/         Persistance, Kafka, RabbitMQ, clients externes
    │   │   ├── config/                 Sécurité (SecurityConfig), documentation (OpenApiConfig)
    │   │   └── exception/              Gestion centralisée des erreurs HTTP
    │   └── resources/
    │       ├── application.yml         Configuration commune
    │       ├── application-dev.yml     Surcharge pour le développement
    │       ├── application-prod.yml    Surcharge pour la production
    │       ├── logback-spring.xml      Format des logs (JSON pour ELK)
    │       └── db/migration/           Migrations SQL versionnées (Flyway)
    └── test/java/...                   Tests unitaires et d'intégration
```

**Règle de dépendance** : `api` appelle `application`, qui utilise `domain`. `infrastructure` implémente ce dont `application` a besoin.
Le dossier `domain` ne dépend d'aucun framework.

**Migrations** (`V1__xxx.sql`, `V2__xxx.sql`...) : on ne modifie jamais une migration déjà appliquée, on en ajoute une nouvelle.

### 4.2 Communication entre services

**Kafka : événements métier** (schémas dans `contracts/events/`)

| Événement | Publié par | Consommé par |
|---|---|---|
| `candidature.soumise` | candidature-service | paiement-service, notification-service |
| `paiement.confirme` | paiement-service | candidature-service |
| `dossier.valide` | candidature-service | centre-service (lance la répartition), notification-service |
| `candidat.affecte` | centre-service | document-service (convocation), notification-service, deliberation-service |
| `deliberation.cloturee` | deliberation-service | resultat-service |
| `resultats.publies` | resultat-service | notification-service (SMS) |

**RabbitMQ : envois en lot.** document-service publie les convocations, notification-service les consomme et envoie les SMS.

### 4.3 Détail par service

**`gateway`** : point d'entrée unique de toutes les API.
- `config/SecurityConfig` : vérification des jetons Keycloak ; `RateLimiterConfig` : limitation de débit (Redis) ; `CorsConfig` : origines autorisées pour le front.
- `filter/CorrelationIdFilter` : identifiant de requête propagé aux services ; `RequestLoggingFilter` : journalisation.

**`concours-service`** (PostgreSQL) : le catalogue des concours.
- `catalogue/` : `Etablissement`, `Filiere`, `Concours`, `RegleEligibilite` (paramètres âge, diplôme, série du bac), `Calendrier` (ouverture, clôture, épreuves, résultats), avec leurs services, contrôleurs et dépôts.
- Migrations : `V1__catalogue.sql`.

**`centre-service`** (PostgreSQL) : centres d'examen et répartition.
- `domain/` : `Centre`, `Salle` (capacité), `Affectation` (candidat, salle, place), `Presence` (scan par les surveillants).
- `application/` : `CentreService`, `RepartitionService` (centre choisi, puis salle), `PresenceService`.
- `infrastructure/kafka/` : `DossierValideListener` (écoute `dossier.valide`), `CandidatAffectePublisher` (publie `candidat.affecte`).
- Migrations : `V1__centre.sql`.

**`document-service`** (PostgreSQL + MinIO) : pièces, photos et convocations.
- `domain/` : `PieceJustificative`, `Convocation`.
- `application/` : `PieceService`, `ConvocationService`, `DoublonDetectionService` (pièces dupliquées entre candidats).
- `infrastructure/` : `storage/MinioStorageAdapter`, `pdf/` (`ConvocationPdfGenerator` avec PDFBox, `QrCodeGenerator` avec ZXing), `image/PhotoNormalizer` (OpenCV), `scan/` (`TikaFileScanner`, `ClamAvScanner` optionnel), `kafka/` (écoute `candidat.affecte`), `rabbit/ConvocationBatchPublisher`.
- Migrations : `V1__document.sql`.

**`candidature-service`** (PostgreSQL) : le dossier du candidat.
- `domain/` : `Candidat`, `Candidature`, `StatutCandidature`, `Instruction` (validation ou rejet motivé).
- `domain/eligibility/` : patron **Strategy** des règles d'éligibilité. `EligibilityRule` est l'interface, `AgeRule`, `DiplomeRule`, `SerieBacRule` les règles, `EligibilityEngine` les applique selon le concours.
- `application/` : `CandidatureService`, `InstructionService`.
- `infrastructure/` :
  - `external/EtatCivilClient` : API EtatCivil+ simulée (vérification des actes).
  - `kafka/` : publie `dossier.valide` et `dossier.rejete`, écoute `paiement.confirme`.
- Migrations : `V1__candidatures.sql`.

**`paiement-service`** (PostgreSQL) : frais de concours.
- `domain/` : `Paiement`, `StatutPaiement`, `Operateur` (MTN MoMo, Orange Money), `FraisConcours`.
- `api/WebhookController` : réception des confirmations envoyées par les opérateurs.
- `infrastructure/mobilemoney/` : `MobileMoneyProvider` (interface), `MtnMomoProvider`, `OrangeMoneyProvider`, `MobileMoneySimulator` (pour le développement et les tests).
- `application/ReconciliationService` : rapprochement des paiements.

**`deliberation-service`** (PostgreSQL) : anonymat, notes et classement.
- `domain/` : `Epreuve`, `Copie` (le numéro de copie est distinct du numéro de candidat), `Correction` (double correction, alerte si l'écart dépasse 3 points), `Note`, `Moyenne` (pondérée), `Classement`, `QuotaFiliere`, `ListeAttente`.
- `application/` : `AnonymatService`, `CorrectionService`, `MoyenneService`, `ClassementService`, `DeliberationService`.

**`resultat-service`** (Redis + PostgreSQL) : le service soumis au pic de consultation. C'est lui qui est mis à l'échelle automatiquement (HPA).
- `application/ConsultationService` : consultation par numéro, en lisant d'abord le cache.
- `infrastructure/cache/ResultatCache` : cache Redis.
- `infrastructure/pdf/ListeOfficiellePdfGenerator` : listes officielles PDF ; `infrastructure/export/ListeExcelExporter` : export Excel (Apache POI).
- `infrastructure/kafka/` : `DeliberationClotureeListener`, `ResultatsPubliesPublisher`.

**`notification-service`** (MongoDB + RabbitMQ) : SMS, e-mail, push.
- `domain/` : `Notification` (document MongoDB), `Canal`, `ModeleMessage`.
- `infrastructure/sms/` : `SmsProvider` (interface) et `SmsSimulator` ; `mail/EmailSender` ; `mongo/NotificationRepository`.
- `infrastructure/rabbit/` : `RabbitConfig`, `SmsBatchConsumer`, `ConvocationConsumer` ; `kafka/EventsListener` : écoute les événements à notifier.

---

## 5. `web/` : portail React (Vite + TypeScript)

| Chemin | Rôle |
|---|---|
| `package.json`, `vite.config.ts`, `tsconfig.json`, `index.html` | Configuration du projet et du build |
| `Dockerfile`, `nginx.conf` | Construction de l'image : build statique servi par Nginx |
| `.env.example` | Variables du front (adresse de la gateway, adresse de Keycloak) |
| `src/main.tsx`, `App.tsx`, `router.tsx` | Démarrage, structure de l'application, routes |
| `src/api/` | Un client HTTP par service, tous appelés via la gateway (`client.ts` : configuration commune) |
| `src/auth/` | Connexion Keycloak (`keycloak.ts`, `AuthProvider.tsx`) et protection des routes par rôle (`ProtectedRoute.tsx`) |
| `src/features/candidat/pages/` | Écrans candidat : `Accueil`, `ListeConcours`, `Inscription` (multi-étapes), `SuiviDossier`, `Paiement`, `Convocation`, `Resultats` |
| `src/features/candidat/components/` | `StepperInscription`, `UploadPieces`, `PhotoCapture` |
| `src/features/backoffice/pages/` | Écrans établissements : `Dashboard`, `Concours`, `Filieres`, `Centres`, `Dossiers`, `Notes`, `Deliberation`, `Utilisateurs` |
| `src/components/` | Composants partagés : `Layout`, `Navbar`, `Footer` |
| `src/hooks/`, `src/types/`, `src/utils/`, `src/styles/` | Hooks (`useAuth`), types TypeScript, fonctions utilitaires, CSS global |
| `src/i18n/` | Traductions `fr.json` et `en.json` |

---

## 6. `mobile/` : application Flutter

| Chemin | Rôle |
|---|---|
| `pubspec.yaml`, `analysis_options.yaml` | Dépendances et règles d'analyse du code |
| `lib/main.dart`, `lib/app.dart` | Démarrage et structure de l'application |
| `lib/core/` | Socle commun : `api/` (client HTTP), `auth/` (connexion), `router/`, `theme/`, `storage/` (stockage sécurisé du jeton) |
| `lib/features/auth/` | Écran de connexion |
| `lib/features/dossier/` | Suivi du dossier (candidat) |
| `lib/features/convocation/` | Affichage de la convocation avec QR code |
| `lib/features/resultats/` | Consultation des résultats |
| `lib/features/presence/` | Scan de présence (surveillants) |
| `test/` | Tests Flutter |

Chaque fonctionnalité est découpée en `data/` (accès à l'API), `domain/` (modèles) et `presentation/` (écrans).
Les dossiers `android/` et `ios/` sont générés par `flutter create --org cm.concourscam --project-name concourscam_mobile .` lancé dans `mobile/`.

---

## 7. `contracts/` : source de vérité des interfaces

Les contrats sont écrits **avant** le code. Backend, front et mobile s'y réfèrent.

| Chemin | Rôle |
|---|---|
| `contracts/openapi/<service>.yaml` | Contrat REST de chaque service : routes, paramètres, réponses, erreurs. Sert à générer les clients TypeScript et Dart et les serveurs de simulation |
| `contracts/events/<evenement>.json` | Schéma du message de chaque événement Kafka (6 événements, voir 4.2) |
| `contracts/README.md` | Conventions d'appel des API : URL, authentification, erreurs, pagination, formats. À lire avant d'écrire un client |
| `contracts/openapi/common.yaml` | Composants partagés par tous les contrats : erreurs, pagination |

Toute modification d'une API ou d'un événement commence par une modification ici.

---

## 8. `api-tests/` et `mocks/` : travailler sans front

| Chemin | Rôle |
|---|---|
| `api-tests/smoke-test.sh` | Test de connexion : obtient un jeton Keycloak, puis appelle la santé de chaque service via la gateway |
| `api-tests/bruno/` | Collection de requêtes (Bruno) avec un environnement par cible (`environments/dev.bru`). Versionnée dans Git |
| `api-tests/README.md` | Mode d'emploi |
| `mocks/docker-compose.mocks.yml` | Lance des serveurs de simulation à partir de `contracts/openapi/` |
| `mocks/README.md` | Mode d'emploi |

Les devs front peuvent travailler contre les simulations avant que le backend soit prêt.

---

## 9. `infra/` : configuration des conteneurs d'infrastructure

| Chemin | Rôle |
|---|---|
| `postgres/init/01-create-databases.sh` | Crée les bases (une par service, plus Keycloak) et leurs utilisateurs au premier démarrage |
| `keycloak/realm-concourscam.json` | Realm Keycloak importé : clients, rôles (candidat, agent, surveillant, correcteur, président de jury) |
| `kafka/create-topics.sh` | Crée les topics des 6 événements |
| `rabbitmq/definitions.json`, `rabbitmq.conf` | Files, échanges et configuration |
| `minio/init-buckets.sh` | Crée les buckets (pièces, photos, convocations, listes) |
| `mongo/init.js` | Crée la base et l'utilisateur de notification-service |
| `clamav/README.md` | Utilisation de l'antivirus optionnel |
| `observability/` | Profil optionnel : `prometheus/prometheus.yml`, `grafana/` (sources de données et tableaux de bord), `elk/logstash.conf` |

---

## 10. `k8s/` : Kubernetes (Kustomize)

| Chemin | Rôle |
|---|---|
| `base/kustomization.yaml` | Liste toutes les ressources de la base |
| `base/namespace.yaml` | Espace de noms |
| `base/configmap-global.yaml`, `secrets.example.yaml` | Configuration commune et modèle de secrets (les vrais secrets ne sont jamais commités) |
| `base/ingress.yaml` | Entrée HTTP depuis l'extérieur |
| `base/<postgresql, redis, minio, mongodb, kafka, rabbitmq>/` | `statefulset.yaml` (avec volume) et `service.yaml` |
| `base/<keycloak, gateway, web>/` | `deployment.yaml` et `service.yaml` |
| `base/services/<service>/` | `deployment.yaml` et `service.yaml` ; `resultat-service` a en plus `hpa.yaml` (mise à l'échelle automatique) |
| `optional/clamav/` | Antivirus, hors des 17 conteneurs |
| `overlays/dev`, `test`, `prod` | Écarts par environnement (ressources, répliques, domaines, TLS en prod) |

Déploiement : `kubectl apply -k k8s/overlays/<environnement>`.
La découverte de services (à la place d'Eureka) est assurée par le DNS interne de Kubernetes, la configuration (à la place de Config Server) par les ConfigMaps et les Secrets.

---

## 11. `ansible/` : mise en production

| Chemin | Rôle |
|---|---|
| `ansible.cfg`, `inventory/hosts.ini`, `group_vars/all.yml` | Configuration, liste des serveurs, variables communes |
| `playbooks/harden-server.yml` | Sécurisation du serveur (SSH, pare-feu, mises à jour) |
| `playbooks/install-k3s.yml` | Installation de Kubernetes (k3s) |
| `playbooks/deploy.yml` | Déploiement de l'application |

---

## 12. `tests/` : tests transverses

Les tests propres à un service sont dans `services/<service>/src/test/`.

| Chemin | Rôle |
|---|---|
| `load/k6/resultats-consultation.js` | Test de charge : 5 000 consultations de résultats par minute |
| `load/k6/inscriptions.js` | Test de charge des inscriptions |
| `e2e/cypress/` | Tests de bout en bout du portail (`e2e/inscription-complete.cy.ts`, `e2e/consultation-resultats.cy.ts`) |
| `security/zap/zap-baseline.conf` | Analyse de sécurité OWASP ZAP (téléversement de fichiers, accès aux dossiers) |

---

## 13. `docs/` et `scripts/`

**`docs/`**

| Fichier | Contenu |
|---|---|
| `architecture.md` | Vue d'ensemble de l'architecture |
| `evenements-kafka.md` | Description détaillée des événements et des flux |
| `regles-eligibilite.md` | Règles d'éligibilité et paramètres |
| `deploiement-compose.md`, `deploiement-kubernetes.md` | Procédures de déploiement |
| `repartition-equipe.md` | Qui fait quoi |
| `guide-programmation.md` | Méthode de travail par itération : étapes backend, front, conteneur, tests, intégration |
| `guide-demarrage.md` | Lancer le projet sur sa machine : récupération, téléchargement des images, lancement, arrêt |
| `guide-front.md` | Guide des développeurs front : connexion, rôles, écrans et routes API, erreurs, simulations |
| `guide-ci-tunnel.pdf` | Clé SSH de déploiement, secrets GitHub, tunnel, Nginx, tableau des tâches |
| `guide-github-actions.md` | Workflows GitHub Actions : ce que chacun fait, les lancer et les suivre depuis le terminal, dépannage |
| `adr/0001-quinze-conteneurs.md` | Décision : limiter l'architecture à 15 conteneurs |
| `adr/0002-postgresql-unique-plusieurs-bases.md` | Décision : une instance PostgreSQL, une base par service |
| `adr/0003-sans-eureka-ni-config-server.md` | Décision : Kubernetes remplace Eureka et Config Server |

**`scripts/`**

| Script | Rôle |
|---|---|
| `init-concourscam.sh` | A généré l'arborescence vide de ce dépôt |
| `dev-up.sh`, `dev-down.sh` | Démarrer et arrêter l'environnement de développement |
| `pull-images.sh` | Télécharger toutes les images Docker en une fois, avec une bonne connexion |
| `pull-deps.sh` | Télécharger toutes les dépendances (Maven, npm, Flutter) en une fois, après pull-images.sh |
| `build-all.sh` | Compiler les services et construire les images |
| `k8s-apply.sh` | Appliquer un environnement Kubernetes |
| `tag-session.sh` | Poser un tag Git de version pour une session de concours |

---

## 14. Qui travaille où

| Rôle | Dossiers principaux |
|---|---|
| Architecte / Lead | `contracts/`, `docs/adr/`, `services/gateway/`, règles d'éligibilité, intégrations (Mobile Money, SMS, EtatCivil+) |
| Backend | `services/*` (hors gateway), migrations SQL |
| Frontend / Mobile | `web/`, `mobile/`, lecture de `contracts/openapi/`, `mocks/`, `docs/guide-front.md` |
| `guide-ci-tunnel.pdf` | Clé SSH de déploiement, secrets GitHub, tunnel, Nginx, tableau des tâches |
| `guide-github-actions.md` | Workflows GitHub Actions : ce que chacun fait, les lancer et les suivre depuis le terminal, dépannage |
| DevOps | `infra/`, `k8s/`, `ansible/`, `tests/load/`, `docker-compose.yml`, `.gitlab-ci.yml` |

---

## 15. Où ajouter quoi

| Je veux... | Je modifie |
|---|---|
| Ajouter une route API | `contracts/openapi/<service>.yaml`, puis `api/` du service |
| Ajouter un événement Kafka | `contracts/events/`, `docs/evenements-kafka.md`, `infra/kafka/create-topics.sh`, les deux services concernés |
| Ajouter une table | une nouvelle migration dans `db/migration/` du service |
| Ajouter un conteneur | `docker-compose.yml`, `k8s/base/`, `infra/` si besoin, une décision dans `docs/adr/`, et ce document |
| Ajouter un écran web | `web/src/features/` et la route dans `router.tsx` |
