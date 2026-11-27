package cm.concourscam.notification;

import org.springframework.stereotype.Component;

/**
 * Écoute les événements Kafka et envoie le bon message. Les formats sont dans contracts/events/.
 * Tant que Kafka n'est pas activé (voir application.yml), ces méthodes ne sont appelées par personne :
 * pour les essayer, appelle-les à la main avec l'exemple JSON du contrat.
 *
 * Règle pour TOUS les événements : si eventId est déjà dans EvenementTraiteRepository, ne rien faire ;
 * sinon traiter, puis enregistrer l'eventId.
 *
 * Quand Kafka sera activé : ajouter @KafkaListener(topics = "<nom de l'événement>", groupId = "notification-service").
 */
@Component
public class EvenementsNotification {

    /** TODO 9a (moyen) : enregistrer le Contact (téléphone, e-mail s'il existe), puis envoyer ACCUSE_RECEPTION (SMS, et e-mail si présent). */
    public void surCandidatureSoumise(String json) {
        throw new UnsupportedOperationException("TODO 9a");
    }

    /** TODO 9b (moyen) : retrouver le Contact avec le candidatureId, puis envoyer PAIEMENT_CONFIRME. Contact inconnu : écrire un avertissement dans les logs, ne pas planter. */
    public void surPaiementConfirme(String json) {
        throw new UnsupportedOperationException("TODO 9b");
    }

    /** TODO 9c (facile) : envoyer DOSSIER_VALIDE. */
    public void surDossierValide(String json) {
        throw new UnsupportedOperationException("TODO 9c");
    }

    /** TODO 9f (facile) : envoyer DOSSIER_REJETE, sans le motif. */
    public void dossierRejete(String json) {
        throw new UnsupportedOperationException("TODO 9f");
    }

    /** TODO 9d (moyen) : envoyer CONVOCATION avec la salle, le numéro de place et la date. */
    public void surCandidatAffecte(String json) {
        throw new UnsupportedOperationException("TODO 9d");
    }

    /** TODO 9e (difficile) : créer un Lot de type RESULTATS pour le concours et publier un message par contact (comme TODO 7a). */
    public void surResultatsPublies(String json) {
        throw new UnsupportedOperationException("TODO 9e");
    }
}
