# Guide du développeur front (web et mobile)

Ce guide explique comment travailler sur le web (React) et le mobile (Flutter) sans attendre le backend. Pour lancer le projet, voir `guide-demarrage.md`.

## 1. Le principe

Le front n'appelle qu'**une seule adresse : la gateway** (`http://localhost:8090` en développement). Il ne connaît pas les services. Les routes sont décrites dans `contracts/openapi/` : c'est la référence, pas le code du backend.

## 2. Travailler sans backend

On lance une fausse API qui répond comme la vraie, à partir du contrat :

    npx --yes @stoplight/prism-cli mock contracts/openapi/concours-service.yaml -p 4010
    curl http://localhost:4010/api/concours

Le front pointe sur `http://localhost:4010`. Quand le backend est prêt, on remplace seulement l'adresse par celle de la gateway. Voir `web/.env.example` pour le nom de la variable.

Seul le contrat de `concours-service` est écrit pour le moment. Les autres arriveront à chaque itération.

## 3. Générer le client d'API

Les commandes de génération du client TypeScript (web) et Dart (mobile) sont dans `contracts/README.md`. Ne jamais écrire à la main un appel que le contrat décrit déjà.

## 4. Les conventions à respecter

| Sujet | Règle |
|---|---|
| Authentification | Jeton Keycloak envoyé dans chaque appel : `Authorization: Bearer <jeton>` |
| Routes publiques | Liste des concours et consultation des résultats, sans jeton |
| Pagination | Paramètres `page` et `size` ; la réponse contient `content`, `page`, `size`, `totalElements`, `totalPages` |
| Erreurs | Format standard avec `title`, `status`, `detail` et un `code` stable. Le front lit le `code`, jamais le texte |
| Dates | Format ISO 8601 avec fuseau (exemple : `2027-04-30T17:00:00+01:00`) |
| Montants | Entiers en francs CFA, sans décimales |

Les erreurs 401 (non connecté) et 403 (rôle insuffisant) doivent ramener vers la connexion ou afficher un message clair.

## 5. Qui voit quoi

| Compte | Ce qu'il voit |
|---|---|
| Candidat | Liste des concours, inscription, paiement, suivi du dossier, convocation, résultats |
| Agent d'un établissement | Les concours et dossiers de son établissement seulement |
| Admin d'établissement | Comme l'agent, plus la création des comptes de son établissement |
| Super admin | La gestion des établissements et de leur premier compte |

Le web a deux parties : `features/candidat` et `features/backoffice`. L'interface affiche seulement ce que le rôle permet, mais c'est le backend qui refuse en cas d'abus.

## 6. Branches et livraison

1. Partir de `develop` : `git checkout develop && git pull`.
2. Créer une branche par tâche : `git checkout -b feature/web-liste-concours`.
3. Pousser la branche et ouvrir une Pull Request vers `develop`.
4. Le backend et le front sont ensuite testés ensemble (étape d'intégration du `guide-programmation.md`).

## 7. Par où commencer

1. Liste des concours (`ListeConcours`), car son contrat existe déjà.
2. Connexion et gestion du jeton.
3. Détail d'un concours.
4. Les écrans suivants, à mesure que les contrats arrivent.
