package cm.concourscam.notification;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Reçoit les messages de la file RabbitMQ, un SMS à la fois.
 * Format : {"lotId":"...","candidatureId":"...","texte":"..."}.
 * À l'activation de RabbitMQ : ajouter @RabbitListener(queues = RabbitConfig.FILE_SMS_LOT) sur recevoir.
 */
@Component
public class SmsBatchConsumer {

    private static final Logger LOG = LoggerFactory.getLogger(SmsBatchConsumer.class);

    private final ContactRepository contacts;
    private final NotificationRepository notifications;
    private final LotRepository lots;
    private final SmsProvider sms;
    private final ObjectMapper json;

    public SmsBatchConsumer(ContactRepository contacts, NotificationRepository notifications,
                            LotRepository lots, SmsProvider sms, ObjectMapper json) {
        this.contacts = contacts;
        this.notifications = notifications;
        this.lots = lots;
        this.sms = sms;
        this.json = json;
    }

    public void recevoir(String messageJson) {
        String lotId;
        String candidatureId;
        String texte;
        try {
            JsonNode n = json.readTree(messageJson);
            lotId = n.path("lotId").asText();
            candidatureId = n.path("candidatureId").asText();
            texte = n.path("texte").asText();
        } catch (Exception e) {
            LOG.warn("Message de lot illisible, ignoré : {}", e.getMessage());
            return;
        }
        Lot lot = lots.findById(lotId).orElse(null);
        if (lot == null) {
            LOG.warn("Lot {} introuvable, message ignoré", lotId);
            return;
        }
        boolean reussi = false;
        try {
            Contact c = contacts.findById(candidatureId).orElse(null);
            if (c == null || c.telephone() == null) {
                LOG.warn("Contact inconnu pour la candidature {} (lot {})", candidatureId, lotId);
            } else {
                Notification notif = new Notification(candidatureId, c.candidatId(), c.concoursId(), Canal.SMS,
                        TypeNotification.valueOf(lot.getType()), c.telephone(), texte);
                ResultatEnvoi r;
                try {
                    r = sms.envoyer(c.telephone(), texte);
                } catch (Exception e) {
                    r = ResultatEnvoi.echec("erreur du fournisseur : " + e.getMessage());
                }
                if (r.ok()) notif.marquerEnvoye(); else notif.marquerEchec(r.erreur());
                notifications.save(notif);
                reussi = r.ok();
            }
        } catch (Exception e) {
            LOG.warn("Échec d'envoi pour la candidature {} : {}", candidatureId, e.getMessage());
        }
        lot.compter(reussi);
        lots.save(lot);
    }
}
