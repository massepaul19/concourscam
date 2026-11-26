# Guide de démarrage

Toutes les commandes se lancent depuis la racine du projet.

## 1. Installation (une seule fois)

Prérequis : Docker, Docker Compose, Git, 8 Go de RAM libres, environ 3 Go à télécharger.

```bash
git clone https://github.com/massepaul19/concourscam.git
cd concourscam
git checkout develop
./scripts/pull-images.sh
./scripts/pull-deps.sh
```

## 2. L'essentiel

| Je veux... | Commande |
|---|---|
| Démarrer pour développer | `./scripts/conc.sh demarrer dev` |
| Arrêter le mode développement | `./scripts/conc.sh arreter dev` |
| Démarrer l'infrastructure seule | `./scripts/conc.sh demarrer socle` |
| Démarrer tout le projet | `./scripts/conc.sh demarrer tout` |
| Arrêter l'infrastructure et le projet complet | `./scripts/conc.sh arreter tout` |
| Voir l'état des conteneurs | `./scripts/conc.sh etat` |
| Voir les logs | `./scripts/conc.sh logs <nom>` |
| Voir l'aide | `./scripts/conc.sh aide` |

Pour un seul élément : `./scripts/conc.sh demarrer <nom>` ou `arreter <nom>`.

Ne pas mélanger le mode développement avec `socle` ou `tout` : certains ports sont communs.
`demarrer tout` peut échouer tant que tous les services ne sont pas programmés.

## 3. Les conteneurs

### Mode développement

| Nom | Rôle | Port |
|---|---|---|
| `pg-concours` | Base PostgreSQL de concours-service | 5433 |
| `keycloak-dev` | Connexion et comptes de test (`candidat1`, `agent1`) | 8180 |
| `gateway` | Point d'entrée de l'API | 8090 |
| `concours-service` | Établissements, filières, concours | 8081 |

### Socle

| Nom | Rôle | Port |
|---|---|---|
| `postgresql` | Bases de données relationnelles | 5432 |
| `redis` | Cache | 6379 |
| `minio` | Stockage des fichiers | 9000, console 9091 |
| `mongodb` | Base de documents | 27017 |
| `kafka` | Événements entre services | 9092 |
| `rabbitmq` | Files de messages | 5672, console 15672 |
| `keycloak` | Connexion et rôles | 8180 |

### Services à venir

| Nom | Rôle | Port prévu |
|---|---|---|
| `candidature-service` | Dossiers de candidature | 8082 |
| `paiement-service` | Paiements | 8083 |
| `deliberation-service` | Notes et classement | 8084 |
| `resultat-service` | Publication des résultats | 8085 |
| `notification-service` | Notifications | 8086 |

## 4. Développer

```bash
./scripts/conc.sh demarrer dev
./scripts/conc.sh logs concours-service      # attendre "Started ConcoursApplication"
./scripts/dev-reload.sh concours-service     # après une modification Java
```

Routes d'écriture (jeton nécessaire) : `./scripts/conc.sh demarrer keycloak-dev`.

Tunnel vers le VPS pour le dev front : `./scripts/vitrine-up.sh`. Il expose aussi Keycloak sur Internet : mot de passe long, ou Keycloak arrêté.

Vérifier :

```bash
curl -s "http://localhost:8090/api/etablissements?size=1"
```

## 5. Web et mobile

```bash
cd web && npm install && npm run dev
cd mobile && flutter pub get && flutter run
```

## 6. Problèmes fréquents

| Problème | Solution |
|---|---|
| Port déjà utilisé | `./scripts/conc.sh etat`, puis arrêter l'autre mode |
| Un service ne démarre pas | `./scripts/conc.sh logs <nom>` |
| Manque de mémoire | Utiliser `demarrer dev` plutôt que `tout` |
| Repartir de zéro (socle) | `./scripts/dev-down.sh --volumes` (**efface les données**) |

## 7. Accès et documents utiles

| Console | Adresse | Identifiants |
|---|---|---|
| Keycloak (socle) | http://localhost:8180 | admin / concourscam |
| MinIO | http://localhost:9091 | voir `.env` |
| RabbitMQ | http://localhost:15672 | voir `.env` |

- Rôle des scripts et obtention d'un jeton : [scripts/README.md](../scripts/README.md)
- Contrats et simulation des API : [contracts/README.md](../contracts/README.md)
- Méthode de travail : [guide-programmation.md](guide-programmation.md)
