package cm.concourscam.notification;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Un message envoyé (ou à envoyer) à un candidat. Stocké dans MongoDB. */
@Document("notifications")
public class Notification {

    @Id
    private String id;
    private String candidatureId;
    private String candidatId;
    private String concoursId;
    private Canal canal;
    private TypeNotification type;
    private StatutNotification statut;
    private String destinataire;   // numéro complet ou e-mail : JAMAIS renvoyé tel quel par l'API
    private String message;
    private Instant creeLe;
    private Instant envoyeLe;
    private String erreur;

    public Notification(String candidatureId, String candidatId, String concoursId, Canal canal,
                        TypeNotification type, String destinataire, String message) {
        this.id = UUID.randomUUID().toString();
        this.candidatureId = candidatureId;
        this.candidatId = candidatId;
        this.concoursId = concoursId;
        this.canal = canal;
        this.type = type;
        this.destinataire = destinataire;
        this.message = message;
        this.statut = StatutNotification.EN_ATTENTE;
        this.creeLe = Instant.now();
    }

    /** Passe à ENVOYE, seulement si le message est EN_ATTENTE. */
    public void marquerEnvoye() {
        if (statut != StatutNotification.EN_ATTENTE) return;
        this.statut = StatutNotification.ENVOYE;
        this.envoyeLe = Instant.now();
    }

    /** Passe à ECHEC et garde la raison, seulement si le message est EN_ATTENTE. */
    public void marquerEchec(String raison) {
        if (statut != StatutNotification.EN_ATTENTE) return;
        this.statut = StatutNotification.ECHEC;
        this.erreur = raison;
    }

    public String getId() { return id; }
    public String getCandidatureId() { return candidatureId; }
    public String getCandidatId() { return candidatId; }
    public String getConcoursId() { return concoursId; }
    public Canal getCanal() { return canal; }
    public TypeNotification getType() { return type; }
    public StatutNotification getStatut() { return statut; }
    public String getDestinataire() { return destinataire; }
    public String getMessage() { return message; }
    public Instant getCreeLe() { return creeLe; }
    public Instant getEnvoyeLe() { return envoyeLe; }
    public String getErreur() { return erreur; }
}
