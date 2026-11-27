# notification-service : fiche de travail (itérations 4 et 7)

> **Mission** : envoyer des SMS et e-mails aux candidats quand quelque chose se passe (candidature reçue, paiement confirmé, dossier validé ou rejeté, convocation, résultats), garder l'historique, et permettre à un agent d'envoyer un SMS à tous les candidats d'un concours. En développement, le SMS est un simulateur qui écrit dans les logs.

Port **8086**. Base **MongoDB `notification_db`**. Issues de suivi **#37** et **#49**. Branche de travail : `feature/notification-service`.

## 1. Comment ça se passe

L'architecte a préparé le squelette : les documents MongoDB, les constructeurs, les routes (qui répondent « 501 pas encore fait ») et la configuration. **Ton travail est de remplir les `TODO`** du code. Chaque `TODO` est numéroté et dit quoi faire ; le contrat dit quoi répondre.

Ne sont **pas** ton travail : la gateway, la CI/CD, Kubernetes, `docker-compose.yml`, l'activation réelle de Kafka et de RabbitMQ. L'architecte s'en charge. Côté conteneur, tu complètes seulement le `Dockerfile` (TODO 11).

Quand tu as fini : tu commites sur ta branche, tu pousses, et tu **renvoies à l'architecte**.

```bash
git checkout -b feature/notification-service
git add services/notification-service
git commit -m "notification-service : <ce que tu as fait>"
git push origin feature/notification-service
```

## 2. À lire (30 minutes)

1. `contracts/openapi/notification-service.yaml` : **le contrat, gelé.** Une route te paraît fausse ? Dis-le à l'architecte.
2. `contracts/events/` : `candidature.soumise`, `paiement.confirme`, `dossier.valide`, `dossier.rejete`, `candidat.affecte`, `resultats.publies`.
3. `services/paiement-service/` : un service déjà fait sur le même modèle. Copie sa manière de gérer les rôles et les erreurs.
4. `docs/guide-programmation.md`, section 6 : la définition de « terminé ».

## 3. Les TODO, dans l'ordre conseillé

| N° | Niveau | Fichier | Quoi |
|---|---|---|---|
| 1 | facile | `pom.xml` | Faire compiler : `cd services/notification-service && mvn -q compile` |
| 2 | facile | `Notification.java` | `marquerEnvoye`, `marquerEchec` (seul un message `EN_ATTENTE` change d'état) |
| 3 | facile | `ModeleMessage.java` | Les textes des messages (160 caractères au plus) |
| 4 | facile | `Dto.java` | `masquerDestinataire` : `+237677000000` devient `+2376****0000` |
| 5 | moyen | `SmsSimulator.java` | Le faux fournisseur de SMS |
| 6 | moyen | `NotificationController.java` | `GET /api/notifications/moi` et `GET /api/notifications` |
| 7 | difficile | `NotificationController.java`, `RabbitConfig.java` | `POST /api/notifications/lots` et `GET .../lots/{id}` |
| 8 | moyen | `SmsBatchConsumer.java`, `Lot.java` | Envoyer un SMS par message de la file, compter les succès et échecs |
| 9 | moyen à difficile | `EvenementsNotification.java` | Réagir à chaque événement (9a à 9f) |
| 10 | facile | `EmailSender.java` | Faux envoi d'e-mail (logs) |
| 11 | facile | `Dockerfile` | Compléter le Dockerfile (4 petits TODO dedans) |

Chaque TODO est un petit commit. Bloqué plus d'une heure ? Demande de l'aide.

## 4. Règles à respecter

- **Jamais de numéro de téléphone complet** dans une réponse, un log ou un événement : toujours masqué.
- **Un candidat ne voit que ses messages** ; une notification d'un autre candidat n'existe pas pour lui (404, jamais 403).
- **Un message ne part qu'une fois** : un événement déjà traité (même `eventId`) est ignoré.
- **Pas d'e-mail ? Seul le SMS part.** Un contact inconnu écrit un avertissement dans les logs mais ne plante pas le service.
- **Un échec d'envoi ne casse rien** : il est enregistré (`ECHEC`) et le service continue.
- **Aucun mot de passe, secret ni adresse en dur dans le code.**

## 5. Lancer et vérifier

**Prérequis** : avoir cloné le dépôt (avec l'accès GitHub donné par l'architecte), et avoir installé **Docker, Java 21 et Maven**. Le premier lancement télécharge l'image `mongo:7` et les dépendances Maven : prévois une bonne connexion.

```bash
cd services/notification-service
./lancer.sh        # démarre MongoDB, puis le service (Ctrl+C pour l'arrêter)
./verifier.sh      # dans un autre terminal : deux lignes « ok » attendues
```

Pour tes essais, appelle directement `http://localhost:8086` (la gateway est le travail de l'architecte). Tant que les TODO ne sont pas faits, les routes répondent 501 : c'est normal.

Kafka et RabbitMQ sont **désactivés** dans `application.yml` pour que le service démarre dès le premier jour. Pour essayer tes écouteurs (TODO 9), appelle les méthodes à la main avec l'exemple JSON du contrat, dans un test.

## 6. Terminé quand

- [ ] le code respecte le contrat ;
- [ ] `mvn -q verify` passe ;
- [ ] le service démarre dans son conteneur et répond sur `/actuator/health` ;
- [ ] un événement `candidature.soumise` d'exemple produit un message `ENVOYE` dans l'historique ;
- [ ] le même événement envoyé deux fois ne produit qu'un message ;
- [ ] les rôles sont vérifiés (un rôle non autorisé reçoit une erreur claire) ;
- [ ] aucune clé ni mot de passe dans Git ;
- [ ] les TODO du code sont tous supprimés.

## 7. Dépendances avec les autres services

- **candidature-service** doit ajouter `telephone` et `email` à l'événement `candidature.soumise`. Travail de l'architecte, pas ici.
- **Front** : avant que ton service marche, il utilise la simulation :
  `npx @stoplight/prism-cli mock contracts/openapi/notification-service.yaml -p 4010`
