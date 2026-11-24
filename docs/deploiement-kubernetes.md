# Déploiement sur Kubernetes (TEST et PROD)

> **Document cible.** Rien n'est encore déployé : le dossier `k8s/` est vide. Ce document fixe la direction, il sera complété quand les premiers services existeront. En développement, on utilise Docker Compose (voir `guide-demarrage.md`).

## 1. Pourquoi Kubernetes

Docker Compose lance les conteneurs sur une seule machine. Kubernetes fait la même chose sur un ou plusieurs serveurs, et ajoute :

- le **redémarrage automatique** d'un conteneur qui plante ;
- la **mise à l'échelle** : plusieurs copies d'un service quand la charge monte (le jour des résultats) ;
- la **découverte de services** et la **configuration** intégrées, ce qui explique l'absence d'Eureka et de Config Server.

## 2. De Compose à Kubernetes

| Dans Docker Compose | Dans Kubernetes |
|---|---|
| Un service | Un **Deployment** (les copies du conteneur) et un **Service** (son adresse interne) |
| Le fichier `.env` | Un **ConfigMap** (valeurs simples) et un **Secret** (mots de passe) |
| Un volume | Un **PersistentVolumeClaim** |
| Les ports ouverts vers l'extérieur | Un **Ingress** (la gateway est l'unique entrée) |
| `depends_on` | Des **sondes de santé** (readiness et liveness) |

## 3. Organisation du dossier `k8s/`

Un dossier **base** commun à tous les environnements, et une variante par environnement (TEST, PROD) qui change seulement ce qui diffère : adresses, nombre de copies, ressources. L'outil est **Kustomize**, intégré à `kubectl`.

Cible de la commande, via le script `scripts/k8s-apply.sh` :

    ./scripts/k8s-apply.sh test
    ./scripts/k8s-apply.sh prod

## 4. Ce qu'on déploie

| Élément | Type | Remarque |
|---|---|---|
| gateway, 6 services métier, web | Deployment | Sans état, on peut en lancer plusieurs copies |
| PostgreSQL, MongoDB, Kafka, RabbitMQ, MinIO, Redis | StatefulSet, ou service géré | Ont des données : voir la décision ouverte n°1 |
| Keycloak | Deployment | Utilise sa base dans PostgreSQL |

## 5. Mise à l'échelle

Seul `resultat-service` est mis à l'échelle automatiquement (HorizontalPodAutoscaler) : il encaisse le pic de consultation (objectif : 5 000 consultations par minute). Les valeurs de départ proposées sont 2 copies minimum et 10 maximum, à régler avec les tests de charge k6.

## 6. Secrets

- Les mots de passe de développement (`concourscam`) ne servent **jamais** en TEST ni en PROD.
- Les vrais mots de passe vont dans des **Secrets Kubernetes**, créés sur le serveur, jamais commités.

## 7. Avant le premier déploiement

1. Les Dockerfile de chaque service fonctionnent.
2. Les images sont construites par la CI GitLab et publiées dans un registre.
3. Les sondes de santé répondent (`/actuator/health` pour les services Spring Boot).
4. Les manifests de `k8s/base/` sont écrits, puis testés d'abord sur TEST.

## 8. Décisions ouvertes

1. **Les bases de données** tournent-elles dans Kubernetes, ou sont-elles des services gérés (hors cluster) ? Le plus simple pour démarrer est dans le cluster, le plus sûr en PROD est hors cluster.
2. **Où héberger** TEST et PROD (serveur loué, fournisseur cloud, ou VPS avec une version légère de Kubernetes comme k3s).
3. **Nom de domaine et HTTPS** : certificat automatique ou manuel.
4. **Sauvegardes** : fréquence, lieu, test de restauration.
