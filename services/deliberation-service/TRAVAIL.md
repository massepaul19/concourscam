# deliberation-service : fiche de travail (itération 7)

**Mission** : copies anonymes, double correction, arbitrage, classement par filière, clôture.

Port **8084**. Base **deliberation_db**. Branche : `feature/deliberation-service`.

## 1. Démarrer

Prérequis : Git, Docker, Java 21, Maven, accès au dépôt. Prévoir une bonne connexion la première fois.

    git clone https://github.com/massepaul19/concourscam.git
    cd concourscam
    git checkout -b feature/deliberation-service
    cd services/deliberation-service
    ./lancer.sh                # démarre la base puis le service (Ctrl+C pour arrêter)
    ./verifier.sh              # dans un autre terminal : deux lignes « ok » attendues

`./lancer.sh --keycloak` démarre aussi Keycloak. Les comptes de test annoncés sont
candidat1 et agent1 : demander à l'architecte les comptes correcteur et président du jury.

Appeler le service directement sur http://localhost:8084. Les routes pas encore
faites répondent 501 (401 sans jeton) : c'est normal.

## 2. À lire

1. `contracts/openapi/deliberation-service.yaml` (gelé : toute remarque va à l'architecte)
2. `contracts/events/candidature.soumise.json` et `deliberation.cloturee.json`
3. `services/candidature-service/` : modèle pour les rôles et les erreurs

## 3. TODO, dans l'ordre

| N° | Niveau | Fichier | Quoi |
|---|---|---|---|
| 1 | facile | Dto.java | Les réponses du contrat |
| 2 | facile | Copie.java | Changements d'état d'une copie |
| 3 | facile | Deliberation.java | Changements d'état de la délibération |
| 4 | moyen | Anonymat.java | Numéro de copie anonyme |
| 5 | facile | EpreuveController, DeliberationController | Épreuves et quotas |
| 6 | moyen | CopieController | Enregistrer une copie |
| 7 | moyen | CopieController, CopieRepository | Copies à corriger |
| 8 | difficile | CopieController | Saisir une note |
| 9 | moyen | CopieController | Écarts et arbitrage |
| 10 | difficile | CalculClassement, DeliberationController | Moyennes et classement |
| 11 | moyen | DeliberationController, ResultatCandidatRepository | Lire le classement |
| 12 | moyen | DeliberationController | Clôture et état |
| 13 | moyen | EvenementsDeliberation, application.yml | Événements Kafka |
| 14 | moyen | DeliberationController | Résultats définitifs |
| 15 | facile | Dockerfile | Compléter le Dockerfile |

## 4. Règles

- Un correcteur ne voit **jamais** le numéro de candidature, ni dans les erreurs ni dans les logs.
- Deux correcteurs différents par copie ; écart de plus de 3 points = arbitrage.
- Après la clôture, plus aucune modification.
- Chaque route vérifie le rôle indiqué dans le contrat.
- Ne jamais modifier V1__deliberation.sql une fois appliqué : créer V2__...
- Ex æquo : le contrat prévoit la plus forte pondération puis la date de naissance.
  Ce service ne reçoit pas la date de naissance : départager provisoirement par
  numéro de candidature et le signaler à l'architecte.

## 5. Envoyer son travail

Un petit commit par TODO.

    git add services/deliberation-service
    git commit -m "deliberation-service : <ce que tu as fait>"
    git push origin feature/deliberation-service

La gateway, la CI/CD, Kubernetes et Keycloak sont gérés par l'architecte.

## 6. Terminé quand

- [ ] `mvn -q verify` passe
- [ ] le contrat est respecté
- [ ] les rôles sont vérifiés
- [ ] plus aucun TODO
