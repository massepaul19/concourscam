# ConcoursCam : les quatre profils du projet

Ce document explique ce que chaque profil fait **dans ce projet**, ce qu'il décide, ce qu'il livre et ce qu'il doit lire en premier. Il sert à se répartir le travail sans se marcher dessus.

ConcoursCam est une plateforme de concours d'entrée dans les établissements du Cameroun, en microservices. Le front n'appelle qu'un point d'entrée : la **gateway**.

| Profil | Qui | En une phrase |
|---|---|---|
| Architecte | _à renseigner_ | Décide comment le système est découpé et ce que chaque morceau promet aux autres |
| Back-end | _à renseigner_ | Écrit les services qui respectent ces promesses |
| Front-end | _à renseigner_ | Construit l'application que voient les candidats et les agents |
| DevOps | _à renseigner_ | Fait que tout se lance, se teste et se déploie de la même façon pour tout le monde |

## 1. Architecte

**Mission.** Garder le système cohérent : quels services existent, qui parle à qui, quelles données appartiennent à quel service, comment on sécurise, quelles conventions on suit.

**Il décide :**
- le découpage en services et les règles métier importantes (par exemple : un candidat doit satisfaire toutes les règles d'éligibilité du concours) ;
- le **contrat** de chaque service : routes, formats, codes d'erreur, rôles autorisés ;
- les conventions communes : format des erreurs, pagination, formats de dates, rôles `candidat` et `agent`.

**Il livre :** les contrats OpenAPI (`contracts/openapi/*.yaml`), le README des contrats, les décisions écrites quand un choix est discutable.

**Lit en premier :** `contracts/README.md`, `common.yaml`, puis les contrats des services.

**Il ne fait pas :** le code des services, ni les scripts de déploiement. Mais il valide qu'ils respectent le contrat.

## 2. Développeur back-end

**Mission.** Transformer un contrat en service qui marche.

**Il décide :** comment le code est organisé dans un service, les requêtes, les migrations de base (Flyway), les tests. Il ne change **pas** le contrat seul : toute différence avec le contrat se discute avec l'architecte.

**Il livre :** un service qui démarre, des migrations versionnées, un rapport de test qui montre ce qui marche réellement (voir `docs/rapport-candidature-service.md`).

**Lit en premier :** le contrat de son service, `docs/guide-programmation.md`, `docs/guide-demarrage.md`.

**Il ne fait pas :** les écrans, ni l'infrastructure.

## 3. Développeur front-end

**Mission.** Construire l'application web : parcours du candidat (profil, candidature, pièces, soumission) et parcours de l'agent.

**Il décide :** l'interface, la navigation, la gestion des états de chargement et d'erreur côté écran.

**Il livre :** l'application, qui appelle **uniquement la gateway**.

**Règles pour le front :**
- Les contrats OpenAPI sont la référence. Si une réponse réelle diffère du contrat, on le signale au back-end ou à l'architecte, on ne contourne pas en silence.
- Toutes les erreurs ont le même format (`status`, `title`, `detail`, `code`, ...). Afficher `detail` à l'utilisateur, décider de la logique avec `code`.
- Ne jamais recalculer ce que le serveur calcule (par exemple `piecesManquantes`).

**Il ne fait pas :** de modification des services ou des contrats.

## 4. DevOps

**Mission.** Que n'importe qui puisse lancer le projet avec une ou deux commandes, et que le déploiement soit reproductible.

**Il décide :** les conteneurs, les ports, les variables d'environnement, les workflows GitHub Actions, le déploiement sur le VPS.

**Il livre :** `docker-compose.yml`, `scripts/conc.sh` et les autres scripts, les Dockerfiles, le tunnel pour le dev front, les guides d'installation.

**Lit en premier :** `README.md`, `scripts/README.md`, `docs/guide-github-actions.md`, `docs/guide-ci-tunnel.pdf`.

**Il ne fait pas :** de logique métier. Si un service ne démarre pas à cause du code, c'est un sujet back-end.

## 5. Démarrer pour le front

### Ce qu'il faut lire, dans cet ordre

1. `README.md` : vue d'ensemble.
2. `contracts/README.md` : conventions (URL, authentification, erreurs, pagination).
3. `contracts/openapi/concours-service.yaml` et `candidature-service.yaml` : les routes à appeler.
4. `docs/rapport-candidature-service.md` : ce qui a été **réellement testé**, et ce qui ne l'est pas encore.

### Deux façons de travailler

**A. Sans backend.** Utiliser la simulation de l'API à partir des contrats (outil Prism, adresse `http://localhost:4010`, voir `contracts/README.md`). Les données sont fictives, mais les formats sont les bons.

**B. Avec le vrai backend, via le tunnel.** Quand le développeur back-end est en ligne et a ouvert le tunnel (`./scripts/vitrine-up.sh`), le front appelle `https://concourscam.services-ztf.com`. Les vraies données sont renvoyées par sa machine : si le tunnel est fermé, l'adresse ne répond pas, c'est normal. À convenir ensemble par créneaux.

### S'authentifier

Les comptes de test sont `candidat1` (rôle `candidat`) et `agent1` (rôle `agent`). Le mot de passe et l'adresse publique de Keycloak sont donnés directement par le développeur back-end, pas écrits dans le dépôt : le tunnel expose Keycloak sur Internet.

Le jeton obtenu est envoyé dans l'en-tête `Authorization: Bearer <jeton>`.

### Ce qui n'est pas encore fiable

La liste complète est dans la section 4 du rapport de test : envoi des pièces, soumission réussie et vue de l'agent ne sont pas encore vérifiés.
