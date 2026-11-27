# Événements Kafka

Un **événement** est un message qui dit « ceci vient de se produire ». Le service qui le publie ne sait pas qui l'écoute : chaque service intéressé réagit de son côté. Voir `architecture.md` pour le contexte.

## 1. Les sept événements

| Événement | Publié par | Écouté par | Effet chez celui qui écoute |
|---|---|---|---|
| `candidature.soumise` | candidature-service | notification-service | Envoie l'accusé de réception |
| `paiement.confirme` | paiement-service | candidature-service, notification-service | Passe le dossier à « payé », envoie la confirmation |
| `dossier.valide` | candidature-service | notification-service, centre-service | Prévient le candidat que son dossier est accepté |
| `dossier.rejete` | candidature-service | notification-service | Prévient le candidat que son dossier est rejeté |
| `candidat.affecte` | centre-service | deliberation-service, notification-service, document-service | Connaît la salle du candidat, envoie la convocation |
| `deliberation.cloturee` | deliberation-service | resultat-service | Prépare les résultats pour la publication |
| `resultats.publies` | resultat-service | notification-service, candidature-service | Envoie les SMS, met à jour le statut final du dossier |

`concours-service` ne publie ni n'écoute d'événement : les autres services lui posent leurs questions par REST (règles d'éligibilité).

## 2. Le déroulement d'un candidat

    candidature.soumise  ->  paiement.confirme  ->  dossier.valide
              ->  candidat.affecte  ->  (épreuves)  ->  deliberation.cloturee
              ->  resultats.publies

Un dossier rejeté s'arrête à `dossier.rejete`.

## 3. Format d'un événement

Chaque événement est un JSON avec la même enveloppe :

    {
      "eventId": "b3f1c0de-...",
      "type": "paiement.confirme",
      "version": 1,
      "occurredAt": "2027-04-12T10:32:00+01:00",
      "data": {
        "candidatureId": "...",
        "montant": 25000,
        "operateur": "MTN_MOMO"
      }
    }

Le contenu de `data` est décrit pour chaque événement dans `contracts/events/<evenement>.json`.

## 4. Règles

1. **Nom du sujet Kafka = nom de l'événement** (par exemple `paiement.confirme`).
2. **Clé du message = identifiant du dossier** (`candidatureId`), pour que les événements d'un même candidat arrivent dans l'ordre.
3. **Un événement peut arriver deux fois.** Celui qui écoute doit pouvoir le traiter sans effet en double, en gardant les `eventId` déjà traités.
4. **Pas de données sensibles.** Un événement ne transporte que des identifiants et le strict nécessaire, jamais les notes d'un candidat ni ses pièces. Seule exception : `candidature.soumise` transporte le téléphone et l'e-mail du candidat, pour que `notification-service` puisse lui écrire. Ces deux champs ne sont jamais écrits dans les logs, ni repris dans un autre événement.
5. **Contrat d'abord.** Un nouvel événement ou un nouveau champ commence par une modification dans `contracts/events/`.
6. **Un événement publié n'est jamais modifié.** On ajoute un champ facultatif, ou on crée une nouvelle `version`.

## 5. Ce qui ne passe pas par Kafka

- Une réponse immédiate (« ce concours est-il ouvert ? ») : appel REST.
- L'envoi en lot (5 000 convocations ou SMS) : file RabbitMQ.
