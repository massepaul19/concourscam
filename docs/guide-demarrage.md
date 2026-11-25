# Guide de démarrage

Ce guide permet à un nouveau développeur de lancer ConcoursCam sur sa machine, sans rien configurer à la main.

## 1. Ce qu'il faut avoir

- Docker et Docker Compose
- Git
- 8 Go de RAM libres
- Une bonne connexion pour la première fois (environ 3 Go à télécharger)

## 2. Récupérer le projet

    git clone https://github.com/massepaul19/concourscam.git
    cd concourscam
    git checkout develop

Pour travailler, créer une branche par tâche : `git checkout -b feature/nom-de-la-tache`.

## 3. Télécharger les images (une seule fois)

    ./scripts/pull-images.sh
    ./scripts/pull-deps.sh        # dépendances Maven, web, mobile

Ces scripts téléchargent PostgreSQL, Redis, MinIO, MongoDB, Kafka, RabbitMQ, Keycloak et les images de base Java. Ensuite, tout fonctionne sans connexion.

## 4. Lancer le projet

    ./scripts/dev-up.sh          # le socle : bases de données, messagerie, Keycloak
    ./scripts/dev-up.sh apps     # le socle + les services Spring Boot

Le fichier `.env` est créé automatiquement. Les mots de passe de développement sont tous `concourscam`.

Au premier lancement, PostgreSQL crée tout seul les 6 bases (une par service). Attendre environ une minute que Keycloak soit prêt.

## 5. Vérifier que ça tourne

    docker compose ps

Tous les conteneurs doivent être « running » ou « healthy ».

| Composant | Adresse |
|---|---|
| Gateway (API) | http://localhost:8090 |
| Keycloak | http://localhost:8180 (admin / concourscam) |
| MinIO (console) | http://localhost:9001 |
| RabbitMQ (console) | http://localhost:15672 |

## 6. Arrêter

    ./scripts/dev-down.sh               # arrête, garde les données
    ./scripts/dev-down.sh --volumes     # arrête et efface toutes les données

## 7. Problèmes fréquents

| Problème | Solution |
|---|---|
| Port déjà utilisé | Changer le port dans `.env` (GATEWAY_PORT, KEYCLOAK_PORT, WEB_PORT) |
| Les bases n'ont pas été créées | `./scripts/dev-down.sh --volumes` puis relancer |
| Un conteneur redémarre en boucle | `docker compose logs <nom-du-service>` |
| Manque de mémoire | Lancer le socle seul, sans `apps` |

## 8. Pour le dev front

Pas besoin de lancer le backend au début : utiliser la simulation des API (voir `mocks/README.md` et `contracts/README.md`).

## Les scripts

Le rôle de chaque script du dossier `scripts/` et l'ordre de lancement d'une session de travail sont décrits dans [scripts/README.md](../scripts/README.md).
