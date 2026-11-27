# paiement-service : fiche de travail (itération 3)

> **Mission** : permettre à un candidat de payer les frais d'inscription de son concours par Mobile Money (MTN MoMo, Orange Money), et prévenir les autres services quand c'est payé. En développement, les opérateurs sont remplacés par un simulateur.

Port **8083**. Base **`paiement_db`**. Issue de suivi **#32**. Branche de travail : `feature/paiement-service`.

## 1. Comment ça se passe

L'architecte a préparé le squelette : les entités, les constructeurs, les routes (qui répondent « 501 pas encore fait ») et les tables. **Ton travail est de remplir les `TODO`** du code. Chaque `TODO` est numéroté et dit quoi faire ; il n'y a rien à inventer, le contrat dit quoi répondre.

Ne sont **pas** ton travail : la gateway, la CI/CD, Kubernetes, le déploiement, `docker-compose.yml`. L'architecte s'en charge. Côté conteneur, tu complètes seulement le `Dockerfile` (TODO 12).

Quand tu as fini : tu commites sur ta branche, tu pousses, et tu **renvoies à l'architecte** pour qu'il relise, intègre et teste.

```bash
git checkout -b feature/paiement-service
# ... ton travail ...
git add services/paiement-service
git commit -m "paiement-service : <ce que tu as fait>"
git push origin feature/paiement-service
```

## 2. À lire (dans cet ordre, 30 minutes)

1. `contracts/openapi/paiement-service.yaml` : **le contrat. Il est gelé.** Si une route te paraît fausse, dis-le à l'architecte, ne la change pas toi-même.
2. `contracts/events/candidature.soumise.json` et `contracts/events/paiement.confirme.json`.
3. `services/candidature-service/` : le service de référence. Pour les rôles et les erreurs, copie sa manière de faire (`CandidatureController`, `Acces`, `ApiException`) : le format des erreurs doit être exactement le même.
4. `docs/guide-programmation.md`, section 6 : la définition de « terminé ».

## 3. Les TODO, dans l'ordre conseillé

Niveaux : **facile** (quelques lignes), **moyen** (une fonctionnalité), **difficile** (plusieurs étapes).

| N° | Niveau | Fichier | Quoi |
|---|---|---|---|
| 1 | facile | `pom.xml` | Faire compiler le projet : `cd services/paiement-service && mvn -q compile`. Corriger ce qui ne compile pas |
| 2 | facile | `Paiement.java` | `confirmer`, `echouer`, `expirer` : seul un paiement `EN_ATTENTE` change d'état |
| 3 | facile | `Dto.java` | `masquerTelephone` : `+237677000000` devient `+2376****0000` |
| 4 | moyen | `MobileMoneySimulator.java` | Le faux opérateur (règles écrites dans la classe) |
| 5 | difficile | `PaiementController.java` | `POST /api/paiements` |
| 6 | moyen | `PaiementController.java`, `PaiementRepository.java` | `GET /api/paiements` (liste, filtres) et `GET /api/paiements/{id}` |
| 7 | moyen | `PaiementController.java` | `POST /api/paiements/{id}/verification` |
| 8 | difficile | `WebhookController.java` | Le webhook : signature HMAC-SHA256, puis confirmation |
| 9 | facile | `ExpirationPaiements.java` | Faire expirer les paiements en retard |
| 10 | difficile | `EvenementsPaiement.java` | Écouter `candidature.soumise` (10a), publier `paiement.confirme` (10b) |
| 11 | facile | `SecurityConfig.java` | Laisser passer sans jeton la route `/api/webhooks/**` (la signature la protège) |
| 12 | facile | `Dockerfile` | Compléter le Dockerfile (les 4 petits TODO dedans) |

Chaque TODO est un petit commit. Si tu bloques plus d'une heure sur un point, demande de l'aide plutôt que de t'acharner.

## 4. Règles à respecter

- **Le montant ne vient jamais du client** : il vient de `CandidatureConnue` (événement `candidature.soumise`).
- **Une candidature d'un autre candidat est introuvable** : 404, jamais 403.
- **Un seul paiement `EN_ATTENTE` ou `CONFIRME` par candidature** : 409 `PAIEMENT_EN_COURS` ou `DEJA_PAYE`. La base le garantit aussi.
- **`paiement.confirme` est publié une seule fois** par paiement.
- **Jamais de numéro de téléphone complet** dans une réponse ou un événement.
- **Aucun mot de passe, secret ni adresse en dur dans le code** : tout est dans `application.yml`, et peut être remplacé par une variable d'environnement.
- **On ne modifie jamais `V1__paiements.sql`** une fois appliqué : un changement de table passe par un nouveau fichier `V2__...sql`.

## 5. Lancer et vérifier

**Prérequis** : avoir cloné le dépôt `concourscam` (avec l'accès GitHub que l'architecte t'a donné), et avoir installé **Docker, Java 21 et Maven**. Le premier lancement télécharge des dépendances : prévois une bonne connexion.

Tout se lance depuis ce dossier, avec deux petits scripts :

```bash
cd services/paiement-service
./lancer.sh              # démarre la base, puis le service (Ctrl+C pour l'arrêter)
./verifier.sh            # dans un autre terminal : le service répond-il, la base est-elle prête ?
```

- `./lancer.sh --keycloak` démarre aussi Keycloak, pour tester avec de vrais jetons (comptes `candidat1` et `agent1`). Il te demande un mot de passe : choisis-en un simple et note-le.
- `./verifier.sh` doit afficher deux lignes `ok`. Si une ligne affiche `ECHEC`, lis le message : il dit quoi faire.
- Les routes du front passent par la gateway (`:8090`), que l'architecte configure. Pour tes essais, appelle directement `http://localhost:8083`.

Tant que les TODO ne sont pas faits, les routes répondent 501. C'est normal.

## 6. Terminé quand

- [ ] le code respecte le contrat (comparer avec Swagger UI) ;
- [ ] `mvn -q verify` passe ;
- [ ] le script de test fourni par l'architecte (`scripts/test/paiement.sh`) passe ;
- [ ] le service démarre dans son conteneur et répond sur `/actuator/health` ;
- [ ] `paiement.confirme` est publié une seule fois ;
- [ ] les rôles sont vérifiés (un rôle non autorisé reçoit une erreur claire) ;
- [ ] aucune clé ni mot de passe dans Git ;
- [ ] les TODO du code sont tous supprimés.

## 7. Dépendances avec les autres services

- **candidature-service** doit publier `candidature.soumise` et écouter `paiement.confirme`. Ce travail est fait par l'architecte, pas ici. En attendant, teste ton écoute en envoyant à la main l'exemple de `contracts/events/candidature.soumise.json`.
- **Front** : les écrans de paiement (#33) utilisent le contrat. Avant que ton service marche, ils utilisent la simulation :
  `npx @stoplight/prism-cli mock contracts/openapi/paiement-service.yaml -p 4010`
