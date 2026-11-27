# Architecture de ConcoursCam

Ce document explique comment le système est construit et pourquoi. Pour lancer le projet, voir `guide-demarrage.md`.

## 1. Vue d'ensemble

ConcoursCam est une application en **microservices** : au lieu d'un gros programme, six petits services indépendants, chacun responsable d'un domaine. Ils tournent chacun dans leur conteneur Docker.

    Web (React)    Mobile (Flutter)
          \            /
           \          /
          GATEWAY :8090  <---- vérifie le jeton (Keycloak)
          /  |  |  |  \  \
         /   |  |  |   \  \
    concours candidature paiement deliberation resultat notification
     :8081     :8082      :8083      :8084      :8085     :8086
        |         |          |          |          |          |
     PostgreSQL (une base par service)                   MongoDB
                 MinIO (fichiers)    Redis (cache)     RabbitMQ
                         Kafka (événements entre services)

## 2. Les 17 conteneurs

| Groupe | Conteneurs |
|---|---|
| Entrée | `gateway`, `web` |
| Services métier | `concours-service`, `candidature-service`, `paiement-service`, `deliberation-service`, `resultat-service`, `notification-service`, `centre-service`, `document-service` |
| Sécurité | `keycloak` |
| Données | `postgresql`, `redis`, `minio`, `mongodb` |
| Messagerie | `kafka`, `rabbitmq` |

## 3. Le rôle de chaque service

| Service | Responsabilité |
|---|---|
| concours-service | Concours, établissements, filières, règles d'éligibilité |
| candidature-service | Dossiers des candidats, éligibilité, instruction |
| centre-service | Centres, salles, répartition, présences |
| document-service | Pièces justificatives, photos, convocations PDF |
| paiement-service | Frais de concours, paiement Mobile Money (MTN MoMo, Orange Money) |
| deliberation-service | Anonymat, saisie des notes, double correction, classement |
| resultat-service | Publication et consultation des résultats (le plus sollicité) |
| notification-service | Envoi des SMS, e-mails et notifications, historique |

## 4. Les règles d'architecture

1. **Un seul point d'entrée.** Le web et le mobile n'appellent que la gateway. Ils ne connaissent pas les services.
2. **Une base par service.** Un service ne lit jamais la base d'un autre. Pour obtenir une donnée d'un autre domaine, il passe par son API ou par un événement.
3. **Contrat d'abord.** Toute route ou tout événement est d'abord décrit dans `contracts/`, puis codé.
4. **Pas de partage de code métier** entre services. Chacun peut évoluer et être déployé seul.
5. **Aucun secret dans Git.** Mots de passe dans `.env` en développement, Secrets Kubernetes en production.

## 5. Comment les services communiquent

| Mode | Utilisé pour | Outil |
|---|---|---|
| Appel direct (REST) | Une réponse immédiate est nécessaire | HTTP via la gateway |
| Événement | Prévenir les autres qu'un fait s'est produit | Kafka |
| File de travail | Envois en lot (convocations, SMS) | RabbitMQ |

Événements prévus : `candidature.soumise`, `paiement.confirme`, `dossier.valide`, `candidat.affecte`, `deliberation.cloturee`, `resultats.publies`. Le détail est dans `evenements-kafka.md`.

Exemple : quand un candidat paie, `paiement-service` publie `paiement.confirme`. `candidature-service` l'écoute et passe le dossier à « payé ». `notification-service` l'écoute aussi et envoie un SMS. Aucun de ces services n'appelle directement les autres.

## 6. Sécurité

- **Keycloak** gère les comptes et les rôles : candidat, agent, surveillant, correcteur, président de jury.
- Le client se connecte à Keycloak et reçoit un **jeton**. Il l'envoie dans chaque appel.
- La **gateway** vérifie le jeton et limite le débit (avec Redis). Chaque service vérifie ensuite le rôle.
- Les routes publiques (liste des concours, consultation des résultats) n'exigent pas de jeton.

## 7. Où vont les données

| Donnée | Stockage | Raison |
|---|---|---|
| Concours, dossiers, paiements, notes | PostgreSQL | Données structurées, transactions |
| Photos, pièces justificatives, PDF | MinIO | Fichiers volumineux |
| Résultats consultés souvent | Redis | Réponse rapide au pic du jour des résultats |
| Historique des notifications | MongoDB | Documents de forme variable, écriture rapide |

## 8. Environnements

| Environnement | Outil | Usage |
|---|---|---|
| Développement | Docker Compose | Sur la machine de chaque développeur |
| TEST | Kubernetes | Validation, tests de charge |
| PROD | Kubernetes | Production, mise à l'échelle automatique de `resultat-service` |

## 9. Choix et raisons

- **Pas d'Eureka ni de Config Server** : Kubernetes fournit déjà la découverte de services et la configuration.
- **`centre` dans `concours-service`**, **`document` dans `candidature-service`** : en packages séparés, pour les extraire plus tard si nécessaire.
- **`resultat-service` seul** : c'est lui qui encaisse le pic de consultation, donc c'est lui qu'on multiplie.
- **Une instance PostgreSQL** en développement : plus léger. En production, les bases peuvent être séparées.
