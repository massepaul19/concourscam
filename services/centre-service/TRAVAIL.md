# centre-service : fiche de travail (itération 5)

**Mission** : centres d'examen, salles et capacités, répartition des candidats validés (centre choisi, puis salle), présences.

Port **8087**. Base **centre_db**. Branche : `feature/centre-service`.

## 1. Démarrer

Prérequis : Git, Docker, Java 21, Maven, accès au dépôt. Prévoir une bonne connexion la première fois.

    git clone https://github.com/massepaul19/concourscam.git
    cd concourscam
    git checkout -b feature/centre-service
    cd services/centre-service
    ./lancer.sh                # démarre la base puis le service (Ctrl+C pour arrêter)
    ./verifier.sh              # dans un autre terminal : deux lignes « ok » attendues

`./lancer.sh --keycloak` démarre aussi Keycloak (comptes de test candidat1 et agent1 ;
demander à l'architecte un compte surveillant). Appeler le service directement sur http://localhost:8087.

## 2. À lire

1. `contracts/openapi/centre-service.yaml` (gelé : toute remarque va à l'architecte)
2. `contracts/events/dossier.valide.json` et `candidat.affecte.json`
3. `services/deliberation-service/` : modèle pour les rôles, les erreurs et Kafka

## 3. TODO, dans l'ordre

Chaque TODO est marqué dans le code par un commentaire `TODO n` (`grep -rn "TODO" src`). Les routes pas encore faites répondent 501 (401 sans jeton) : c'est normal.
Un test avant le code pour les TODO 7 et 8.

| N° | Niveau | Quoi |
|---|---|---|
| 1 | facile | Remplacer `V1__centre.sql` (modèle vide) par les tables : centre, salle, centres ouverts par concours, affectation, présence |
| 2 | facile | Entités et dépôts : Centre, Salle, Affectation |
| 3 | moyen | Routes des centres : liste publique (avec `concoursId`), création, modification, suppression (409 `CENTRE_UTILISE`) |
| 4 | moyen | Routes des salles d'un centre |
| 5 | facile | `PUT /api/centres/concours/{concoursId}/ouverts` : centres ouverts pour un concours |
| 6 | moyen | Écouter `dossier.valide` (Kafka) : mémoriser le candidat et le centre choisi |
| 7 | difficile | `POST .../repartition` : répartir par centre puis par salle (409 `CAPACITE_INSUFFISANTE`, rien n'est affecté) |
| 8 | moyen | Publier `candidat.affecte` pour chaque candidat placé |
| 9 | moyen | Lister les affectations d'un concours (paginé) et `affectations/moi` |
| 10 | moyen | `POST /api/centres/presences` : scan du QR code (404 sans affectation, 409 `PRESENCE_DEJA_ENREGISTREE`) |

## 4. Règles

- Une salle n'est jamais remplie au-delà de sa capacité.
- Relancer la répartition ne place que les nouveaux validés, sans déplacer les autres.
- Chaque route vérifie le rôle indiqué dans le contrat.
- Ne jamais modifier une migration déjà poussée : créer V2__...
- Le service qui publie `dossier.valide` (candidature-service) n'est pas encore codé : pour tester, publier un message à la main sur le sujet Kafka.
- Valeurs provisoires du contrat : salles remplies dans l'ordre de leur nom, candidats dans l'ordre de leur numéro.

## 5. Envoyer son travail

Un petit commit par TODO.

    git add services/centre-service
    git commit -m "centre-service : <ce que tu as fait>"
    git push origin feature/centre-service

La gateway, la CI/CD, Kubernetes et Keycloak sont gérés par l'architecte.

## 6. Terminé quand

- [ ] `mvn -q verify` passe
- [ ] le contrat est respecté
- [ ] les rôles sont vérifiés
- [ ] les tests de répartition passent (capacité, centre choisi, relance)
