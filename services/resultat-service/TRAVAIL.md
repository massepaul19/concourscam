# resultat-service : fiche de travail (itération 8)

**Mission** : publication et consultation des résultats (service le plus sollicité), listes officielles PDF, export Excel.

Port **8085**. Base **resultat_db**, cache Redis. Branche : `feature/resultat-service`.

## 1. Démarrer

Prérequis : Git, Docker, Java 21, Maven, accès au dépôt. Prévoir une bonne connexion la première fois.

    git clone https://github.com/massepaul19/concourscam.git
    cd concourscam
    git checkout -b feature/resultat-service
    ../../scripts/conc.sh demarrer redis
    cd services/resultat-service
    ./lancer.sh                # démarre la base puis le service (Ctrl+C pour arrêter)
    ./verifier.sh              # dans un autre terminal : deux lignes « ok » attendues

Appeler le service directement sur http://localhost:8085.

## 2. À lire

1. `contracts/openapi/resultat-service.yaml` (gelé : toute remarque va à l'architecte)
2. `contracts/events/deliberation.cloturee.json`
3. `contracts/openapi/deliberation-service.yaml` (route des résultats définitifs)

## 3. TODO, dans l'ordre

Chaque TODO est marqué dans le code par un commentaire `TODO n` (`grep -rn "TODO" src`). Les routes pas encore faites répondent 501 (401 sans jeton) : c'est normal.

| N° | Niveau | Quoi |
|---|---|---|
| 1 | facile | Remplacer `V1__resultat.sql` (modèle vide) : résultats, publication |
| 2 | moyen | Écouter `deliberation.cloturee` (Kafka) et charger les résultats définitifs depuis deliberation-service |
| 3 | moyen | Consultation publique d'un résultat par concours et numéro de candidat |
| 4 | moyen | Liste des résultats d'un concours (paginée) |
| 5 | moyen | Publication : réservée au rôle du contrat, publie `resultats.publies` |
| 6 | difficile | Liste officielle en PDF |
| 7 | moyen | Export Excel |
| 8 | moyen | Cache Redis des consultations, vidé à la publication |

## 4. Règles

- Un résultat n'est visible qu'après la publication.
- Une consultation publique ne montre que le résultat du numéro demandé.
- Chaque route vérifie le rôle indiqué dans le contrat (les routes publiques sont marquées `security: []`).
- Ne jamais modifier une migration déjà poussée : créer V2__...
- Pour tester sans deliberation-service, publier un message `deliberation.cloturee` à la main.

## 5. Envoyer son travail

Un petit commit par TODO.

    git add services/resultat-service
    git commit -m "resultat-service : <ce que tu as fait>"
    git push origin feature/resultat-service

## 6. Terminé quand

- [ ] `mvn -q verify` passe
- [ ] le contrat est respecté
- [ ] les rôles sont vérifiés
- [ ] rien n'est visible avant la publication
