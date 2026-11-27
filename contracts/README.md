# Contrats d'interface

Ce dossier décrit **comment les parties du système se parlent**. Il est la référence commune du backend, du web et du mobile : on y écrit une règle une seule fois, et tout le monde s'y conforme.

Ce n'est pas du code de l'application. Ce sont des fichiers de description, lisibles par les humains et par les outils :

- les humains les lisent sous forme de documentation (section 2) ;
- les outils en tirent des **simulations d'API** et du **code client** (TypeScript, Dart) (section 3).

---

## 1. Contenu du dossier

| Fichier | Rôle |
|---|---|
| `openapi/common.yaml` | Éléments partagés : format d'erreur, pagination, réponses d'erreur standard |
| `openapi/<service>-service.yaml` | Contrat REST d'un service : routes, paramètres, réponses, droits |
| `events/<evenement>.json` | Schéma des messages Kafka (écrits plus tard) |

**État des contrats**

| Service | Contrat | État |
|---|---|---|
| `concours-service` | `openapi/concours-service.yaml` | Écrit (itération 1) : catalogue (établissements, filières, concours). Lecture et écriture implémentées. Centres et salles à venir |
| `candidature-service` | `openapi/candidature-service.yaml` | Écrit et validé (itération 2) : profil, candidatures, pièces, soumission, vue agent. 27 tests, voir `docs/rapport-candidature-service.md`. Contrat 1.1 écrit (statuts payée, validée, rejetée ; validation et rejet par l'agent), code à faire |
| `paiement-service` | `openapi/paiement-service.yaml` | Écrit (itération 3) : paiement Mobile Money, webhook, vérification. Squelette et fiche de travail dans `services/paiement-service/` |
| `deliberation-service` | `openapi/deliberation-service.yaml` | Écrit (itération 7) : épreuves, copies anonymes, double correction, arbitrage, classement, clôture |
| `resultat-service` | `openapi/resultat-service.yaml` | Écrit (itération 8) : consultation publique, publication, listes officielles |
| `notification-service` | `openapi/notification-service.yaml` | Écrit (itération 4) : historique des messages, envoi en lot. Squelette et fiche de travail dans `services/notification-service/` |
| centre-service | openapi/centre-service.yaml | Écrit (itération 5) : centres, salles, répartition, présences. Squelette et fiche de travail dans services/centre-service/ |
| document-service | openapi/document-service.yaml | Écrit (itération 6) : pièces, photo normalisée, doublons, convocation PDF. Squelette et fiche de travail dans services/document-service/ |

### Routes de `concours-service` : ce qui répond déjà

| Route | État |
|---|---|
| `GET /api/etablissements`, `GET /api/etablissements/{id}`, `GET /api/etablissements/{id}/filieres` | Implémentée |
| `GET /api/filieres/{id}` | Implémentée |
| `GET /api/concours`, `GET /api/concours/{id}` | Implémentée |
| `POST` et `PUT` des établissements, `POST /api/etablissements/{id}/filieres`, `PUT /api/filieres/{id}`, `POST` et `PUT` des concours | Implémentée (réservée aux agents) |
| `PUT /api/concours/{id}/calendrier`, `POST .../publication`, `POST .../cloture` | Implémentée (réservée aux agents) |

Pour une route « pas encore implémentée », utiliser la simulation Prism (section 3). Ce tableau est mis à jour à chaque route livrée.

**Routes réservées aux agents** : elles exigent un jeton Keycloak avec le rôle `agent` (sans jeton : `401 NON_AUTHENTIFIE`, autre rôle : `403 ACCES_REFUSE`). Pour obtenir un jeton de test, voir `scripts/README.md`.

**Rythme** : un contrat par itération. Il est gelé pendant l'itération (section 7), le backend l'implémente route par route, et le contrat de l'itération suivante s'écrit ensuite.

---

## 2. Lire la documentation

Pour afficher un contrat sous forme de page web lisible :

```bash
npx @redocly/cli preview-docs contracts/openapi/concours-service.yaml
```

Pour en faire un fichier HTML à partager :

```bash
npx @redocly/cli build-docs contracts/openapi/concours-service.yaml -o concours-service.html
```

On peut aussi coller le contenu du fichier sur https://editor.swagger.io pour le parcourir.

Chaque route indique : qui peut l'appeler, ce qu'elle attend, ce qu'elle renvoie, et les erreurs possibles.

---

## 3. Commencer à travailler à partir d'un contrat

### Développeur web ou mobile

1. **Lire** la documentation du contrat (section 2) et les conventions (section 4).
2. **Lancer la simulation de l'API**. Aucun backend n'est nécessaire, les réponses contiennent des données d'exemple réalistes :

```bash
npx @stoplight/prism-cli mock contracts/openapi/concours-service.yaml -p 4010
```

L'API simulée répond sur `http://localhost:4010`. Elle refuse une requête qui ne respecte pas le contrat (jeton absent sur une route protégée, corps invalide), ce qui permet de détecter ses erreurs avant l'intégration.

3. **Générer le client** (optionnel mais recommandé) :

```bash
# TypeScript (web)
npx @openapitools/openapi-generator-cli generate \
  -i contracts/openapi/concours-service.yaml \
  -g typescript-axios \
  -o web/src/api/generated/concours

# Dart (mobile)
npx @openapitools/openapi-generator-cli generate \
  -i contracts/openapi/concours-service.yaml \
  -g dart-dio \
  -o mobile/lib/core/api/generated/concours
```

   Si le contrat change, le code généré change aussi, et les écarts apparaissent à la compilation. Le dossier `generated/` ne se modifie jamais à la main.

4. **Basculer sur la vraie API** quand le backend est prêt : remplacer l'adresse `http://localhost:4010` par celle de la gateway `http://localhost:8090`, ou celle du tunnel pendant les créneaux du développeur backend (section 4). Rien d'autre ne doit changer.

### Développeur backend

1. Implémenter les routes exactement comme le contrat les décrit (chemins, noms de champs, codes de réponse, erreurs).
2. Ouvrir Swagger UI du service et comparer avec le contrat.
3. Si le contrat paraît faux ou incomplet, ne pas coder autre chose : proposer une modification du contrat (voir section 6).

---

## 4. Conventions communes

### Adresses

| Environnement | Adresse de base |
|---|---|
| Développement (gateway) | `http://localhost:8090` |
| Simulation (Prism) | `http://localhost:4010` |
| Développement partagé (tunnel) | `https://concourscam.services-ztf.com` : répond seulement pendant les créneaux du développeur backend |

Les clients n'appellent que la gateway. Toutes les routes commencent par `/api`. Il n'y a pas de numéro de version dans l'adresse : à la place, un contrat est gelé pour toute la durée d'une itération (voir `docs/guide-programmation.md`).

### Quelle adresse utiliser ?

```bash
# Cas 1 : vous êtes le développeur backend, l'application tourne sur votre poste
BASE=http://localhost:8090

# Cas 2 : vous êtes développeur web ou mobile et le backend est démarré chez le développeur backend
BASE=https://concourscam.services-ztf.com
# Avant de l'utiliser, vérifier qu'il est bien démarré :
#   200        = oui, vous pouvez travailler
#   502 / 504  = non (pas de créneau en cours) : passez au cas 3
curl -s -o /dev/null -w "%{http_code}\n" "$BASE/api/etablissements?size=1"

# Cas 3 : le backend n'est pas démarré, ou la route n'est pas encore implémentée
# (voir « Routes de concours-service : ce qui répond déjà ») : simulation Prism
BASE=http://localhost:4010
```

Dans tous les cas, le reste ne change pas : mêmes chemins, mêmes réponses. Seul `BASE` change.

### Développer à distance, sans partager le code

Le backend n'est pas hébergé sur un serveur : il tourne sur le poste du développeur backend, et un tunnel le rend joignable depuis le VPS.

1. Le développeur backend annonce un **créneau** (par exemple « 14 h à 16 h ») et démarre l'application.
2. Pendant ce créneau, le développeur web ou mobile appelle l'adresse du tunnel, comme n'importe quelle API, sans rien installer. Il n'a besoin ni du code backend, ni de la base de données.
3. En dehors des créneaux, l'adresse ne répond pas : utiliser la simulation Prism (section 3).

L'adresse du tunnel mène à la gateway : les chemins sont les mêmes qu'en local (`/api/concours`...). Seule la base de l'adresse change.

**CORS** : un front qui tourne dans le navigateur (par exemple sur `http://localhost:3000`) appelle une autre origine. Le navigateur bloque la réponse tant que la gateway n'autorise pas cette origine. La gateway autorise `http://localhost:3000` et `https://concourscam.services-ztf.com`. Pour une autre origine, le signaler au développeur backend.

### Noms et formats

| Sujet | Règle |
|---|---|
| Ressources | Noms au pluriel, en français, sans accent : `/api/concours`, `/api/etablissements`, `/api/filieres` |
| Champs JSON | `camelCase`, en français comme le métier : `fraisInscription`, `clotureInscriptions` |
| Identifiants | UUID, par exemple `c0a8e3d1-5f42-4b9e-a7c6-1d8e2f3a4b50` |
| Dates et heures | ISO 8601 avec fuseau, par exemple `2027-04-30T17:00:00+01:00`. Le Cameroun est en UTC+01:00 |
| Dates seules | `2027-06-14` |
| Montants | Entiers en francs CFA (XAF), sans décimales : `25000` |
| Valeurs fixes | En majuscules : `BROUILLON`, `PUBLIE`, `GRANDE_ECOLE` |
| Téléphone | Format international sans espace : `+237677000000` |
| Contenu | `Content-Type: application/json`, texte en UTF-8 |

### Verbes HTTP

| Verbe | Usage | Réponse de succès |
|---|---|---|
| `GET` | Lire, sans effet de bord | `200` |
| `POST` sur une collection | Créer | `201`, avec l'en-tête `Location` et la ressource créée dans le corps |
| `PUT` | Remplacer une ressource complète | `200` avec la ressource |
| `POST` sur une action | Déclencher une transition (`/publication`, `/cloture`) | `200` avec la ressource |

On renvoie la ressource complète à un `PUT`, pas seulement les champs modifiés. Les champs marqués `readOnly` dans le contrat (identifiants, dates de création, valeurs calculées) sont ignorés s'ils sont envoyés.

### Pagination, tri, filtres

Les listes qui peuvent grossir sont paginées :

| Paramètre | Sens | Défaut |
|---|---|---|
| `page` | Numéro de page, à partir de 0 | `0` |
| `size` | Éléments par page, 100 au maximum | `20` |
| `sort` | `champ,direction` : `intitule,asc` | selon la route |

Réponse :

```json
{
  "content": [ ],
  "page": 0,
  "size": 20,
  "totalElements": 42,
  "totalPages": 3
}
```

Les filtres sont des paramètres de requête nommés d'après le champ filtré (`region=CENTRE`, `inscriptionsOuvertes=true`). La recherche libre utilise `q`.

---

## 5. Authentification et rôles

L'authentification est assurée par **Keycloak** (OAuth2 / OpenID Connect).

1. Le client obtient un jeton d'accès auprès de Keycloak (`http://localhost:8180` en développement).
2. Il l'envoie à chaque requête protégée : `Authorization: Bearer <jeton>`.
3. Les rôles de l'utilisateur sont dans le jeton. Le client s'en sert pour **masquer** ce qui est interdit, mais c'est toujours le serveur qui décide.

| Rôle | Qui |
|---|---|
| `candidat` | Personne qui passe le concours |
| `agent` | Agent d'un établissement : gère le catalogue, instruit les dossiers |
| `surveillant` | Surveille les épreuves, scanne la présence |
| `correcteur` | Corrige les copies anonymes |
| `president_jury` | Préside la délibération |

Dans chaque contrat, une route marquée « **Accès : public** » ne demande pas de jeton. Les autres indiquent le rôle requis (champ `x-roles`).

---

## 6. Erreurs

Toutes les erreurs ont le même format, inspiré de la norme RFC 7807, avec le type de contenu `application/problem+json` :

```json
{
  "title": "Requête invalide",
  "status": 400,
  "detail": "Un ou plusieurs champs sont invalides.",
  "instance": "/api/concours",
  "code": "VALIDATION_ECHEC",
  "correlationId": "5d0b8f1e-3c2a-4a77-9f1b-0e6f2a9c7d44",
  "timestamp": "2027-03-02T09:14:25+01:00",
  "erreurs": [
    { "champ": "intitule", "message": "Ce champ est obligatoire." }
  ]
}
```

- Le client **décide** d'après `code` (stable) et **affiche** `detail` ou `erreurs[].message`.
- `erreurs` n'est présent que pour les erreurs de validation.
- `correlationId` permet de retrouver la requête dans les logs : à communiquer à l'équipe en cas de problème.

| HTTP | `code` | Quand |
|---|---|---|
| 400 | `VALIDATION_ECHEC` | Un champ est manquant ou invalide |
| 401 | `NON_AUTHENTIFIE` | Jeton absent ou expiré : reconnecter l'utilisateur |
| 403 | `ACCES_REFUSE` | Le rôle ne permet pas cette action |
| 404 | `RESSOURCE_INTROUVABLE` | La ressource n'existe pas, ou n'est pas visible pour ce rôle |
| 409 | `DOUBLON`, `ETAT_INVALIDE`, ou un code propre au service | Conflit avec l'état actuel |
| 429 | `TROP_DE_REQUETES` | Limite de débit dépassée : attendre `Retry-After` secondes |
| 500 | `ERREUR_INTERNE` | Erreur inattendue côté serveur |

Les codes propres à un service (par exemple `CONCOURS_NON_MODIFIABLE`) sont décrits dans son contrat, sur les routes concernées. Les erreurs `429` et `500` peuvent survenir sur n'importe quelle route, même si elles ne sont pas répétées partout.

---

## 7. Modifier un contrat

Un contrat est **gelé** pendant une itération. Pour le changer :

1. Ouvrir une demande de fusion qui ne touche que `contracts/`.
2. Décrire ce qui change et qui est concerné (backend, web, mobile).
3. Ne fusionner qu'après accord des personnes concernées.
4. Préférer les changements qui ne cassent rien (ajouter un champ facultatif, ajouter une route) à ceux qui cassent (renommer ou supprimer un champ, rendre un champ obligatoire).

Avant de fusionner, vérifier que le fichier reste valide :

```bash
npx @redocly/cli lint contracts/openapi/concours-service.yaml
```

Détails de la méthode : `docs/guide-programmation.md`, sections 3 et 5.
