# Contribuer à ConcoursCam

**Version provisoire (25 novembre 2026).** L'équipe se met en place : les rôles et les règles seront précisés et ce fichier sera revu.

## Qui fait quoi (provisoire)

| Personne | Rôle |
|---|---|
| Paul-Basthylle | architecture, DevOps, back-end |
| Estelle | front-end (web) |
| Donald | à préciser |

## Le contrat d'abord

Chaque service a un contrat dans `contracts/openapi/`. Il est écrit au début de l'itération du service et reste **gelé** pendant l'itération. Le back-end l'implémente route par route ; le front travaille dessus avec la simulation Prism avant que le back-end soit prêt (`contracts/README.md`, section 3). Pour modifier un contrat : `contracts/README.md`, section 7.

## Les tâches

- Les tâches sont des issues GitHub, rangées par **jalon** : un jalon = une itération. Chaque itération se termine par un scénario d'intégration qui relie le back-end et le front.
- Prendre une tâche : se l'assigner. La fermer quand elle est terminée.

## Branches

Une tâche, une branche : `<piste>/<numéro>-<sujet>`, par exemple `front/21-liste-concours`. Pistes : `contrat`, `backend`, `front`, `devops`, `docs`. On ne pousse pas de travail inachevé sur `main`.

## Commits

En français, au présent : `périmètre: ce qui change`.

Exemples : `concours: écriture des concours`, `contracts: README à jour`, `scripts: README`.

## Demandes de fusion

- Une demande par tâche, avec `Closes #numéro` dans la description.
- Les changements de contrat font l'objet d'une demande séparée, qui ne touche que `contracts/`.
- Le back-end : `mvn test` doit passer.

## Ce qu'on ne commite jamais

Mots de passe, clés, jetons, le fichier `.env`, et `scripts/vitrine-up.sh` (il contient les informations du serveur). Si un secret est commité par erreur, le dire tout de suite : il faut le changer, l'effacer du dépôt ne suffit pas.
