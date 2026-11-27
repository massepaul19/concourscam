package cm.concourscam.notification;

import org.springframework.stereotype.Component;

/** Reçoit les messages de la file RabbitMQ, un SMS à la fois. */
@Component
public class SmsBatchConsumer {

    /**
     * TODO 8 (moyen) : pour chaque message reçu (lotId, candidatureId, texte) :
     * chercher le contact, envoyer avec SmsProvider, enregistrer une Notification (ENVOYE ou ECHEC),
     * puis mettre à jour le Lot (Lot.compter). Un échec sur un candidat ne doit pas arrêter le lot.
     * Quand RabbitMQ sera activé : ajouter @RabbitListener(queues = RabbitConfig.FILE_SMS_LOT).
     */
    public void recevoir(String messageJson) {
        throw new UnsupportedOperationException("TODO 8");
    }
}
