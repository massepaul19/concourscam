package cm.concourscam.notification;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Écoute les événements Kafka et envoie le bon message. Formats : contracts/events/.
 * Un eventId déjà traité est ignoré. Quand Kafka sera activé : ajouter
 * @KafkaListener(topics = "<nom de l'événement>", groupId = "notification-service") sur chaque méthode.
 */
@Component
public class EvenementsNotification {

    private static final Logger LOG = LoggerFactory.getLogger(EvenementsNotification.class);

    private final ObjectMapper json;
    private final EvenementTraiteRepository traites;
    private final ContactRepository contacts;
    private final NotificationRepository notifications;
    private final SmsProvider sms;
    private final EmailSender email;
    private final LotService lotService;

    public EvenementsNotification(ObjectMapper json, EvenementTraiteRepository traites, ContactRepository contacts,
                                  NotificationRepository notifications, SmsProvider sms, EmailSender email,
                                  LotService lotService) {
        this.json = json;
        this.traites = traites;
        this.contacts = contacts;
        this.notifications = notifications;
        this.sms = sms;
        this.email = email;
        this.lotService = lotService;
    }

    /** 9a : enregistre le contact, puis envoie l'accusé de réception (SMS, et e-mail si présent). */
    public void surCandidatureSoumise(String message) {
        JsonNode evt = lire(message);
        if (dejaTraite(evt)) return;
        JsonNode d = evt.path("data");
        Contact c = new Contact(d.path("candidatureId").asText(), d.path("numero").asText(),
                d.path("candidatId").asText(), d.path("concoursId").asText(),
                d.path("telephone").asText(), d.hasNonNull("email") ? d.path("email").asText() : null);
        contacts.save(c);
        envoyer(c, TypeNotification.ACCUSE_RECEPTION, ModeleMessage.texte(TypeNotification.ACCUSE_RECEPTION, c.numero()));
        marquerTraite(evt);
    }

    /** 9b */
    public void surPaiementConfirme(String message) {
        simple(message, TypeNotification.PAIEMENT_CONFIRME);
    }

    /** 9c */
    public void surDossierValide(String message) {
        simple(message, TypeNotification.DOSSIER_VALIDE);
    }

    /** 9f : sans le motif. */
    public void dossierRejete(String message) {
        simple(message, TypeNotification.DOSSIER_REJETE);
    }

    /** 9d : convocation avec centre, salle, place et date. */
    public void surCandidatAffecte(String message) {
        JsonNode evt = lire(message);
        if (dejaTraite(evt)) return;
        JsonNode d = evt.path("data");
        Contact c = contacts.findById(d.path("candidatureId").asText()).orElse(null);
        if (c == null) {
            LOG.warn("Contact inconnu pour la candidature {} (candidat.affecte), message ignoré",
                    d.path("candidatureId").asText());
            return;
        }
        String texte = ModeleMessage.convocation(c.numero(), d.path("centre").asText(), d.path("salle").asText(),
                d.path("numeroPlace").asInt(), OffsetDateTime.parse(d.path("dateEpreuve").asText()));
        envoyer(c, TypeNotification.CONVOCATION, texte);
        marquerTraite(evt);
    }

    /** 9e : un lot RESULTATS pour tous les contacts du concours. */
    public void surResultatsPublies(String message) {
        JsonNode evt = lire(message);
        if (dejaTraite(evt)) return;
        String concoursId = evt.path("data").path("concoursId").asText();
        Lot lot = lotService.lancer(concoursId, "RESULTATS", null);
        LOG.info("Lot RESULTATS {} lancé pour le concours {} ({} messages)", lot.getId(), concoursId, lot.getTotal());
        marquerTraite(evt);
    }

    // ---------- outils ----------

    private void simple(String message, TypeNotification type) {
        JsonNode evt = lire(message);
        if (dejaTraite(evt)) return;
        String candidatureId = evt.path("data").path("candidatureId").asText();
        Contact c = contacts.findById(candidatureId).orElse(null);
        if (c == null) {
            LOG.warn("Contact inconnu pour la candidature {} ({}), message ignoré", candidatureId, type);
            return;
        }
        envoyer(c, type, ModeleMessage.texte(type, c.numero()));
        marquerTraite(evt);
    }

    /** SMS toujours ; e-mail seulement si le contact en a un. Un échec est enregistré, jamais propagé. */
    private void envoyer(Contact c, TypeNotification type, String texte) {
        if (c.telephone() != null && !c.telephone().isBlank()) {
            Notification n = new Notification(c.candidatureId(), c.candidatId(), c.concoursId(),
                    Canal.SMS, type, c.telephone(), texte);
            ResultatEnvoi r;
            try {
                r = sms.envoyer(c.telephone(), texte);
            } catch (Exception e) {
                r = ResultatEnvoi.echec("erreur du fournisseur : " + e.getMessage());
            }
            if (r.ok()) n.marquerEnvoye(); else n.marquerEchec(r.erreur());
            notifications.save(n);
        }
        if (c.email() != null && !c.email().isBlank()) {
            Notification n = new Notification(c.candidatureId(), c.candidatId(), c.concoursId(),
                    Canal.EMAIL, type, c.email(), texte);
            ResultatEnvoi r;
            try {
                r = email.envoyer(c.email(), texte);
            } catch (Exception e) {
                r = ResultatEnvoi.echec("erreur d'envoi : " + e.getMessage());
            }
            if (r.ok()) n.marquerEnvoye(); else n.marquerEchec(r.erreur());
            notifications.save(n);
        }
    }

    private JsonNode lire(String message) {
        try {
            return json.readTree(message);
        } catch (Exception e) {
            throw new IllegalArgumentException("Événement illisible : " + e.getMessage(), e);
        }
    }

    private boolean dejaTraite(JsonNode evt) {
        String eventId = evt.path("eventId").asText();
        if (traites.existsById(eventId)) {
            LOG.info("Événement {} déjà traité, ignoré", eventId);
            return true;
        }
        return false;
    }

    private void marquerTraite(JsonNode evt) {
        traites.save(new EvenementTraite(evt.path("eventId").asText(), evt.path("type").asText(), Instant.now()));
    }
}
