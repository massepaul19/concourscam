package cm.concourscam.notification;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Un envoi groupé de SMS (convocations, résultats, annonce). */
@Document("lots")
public class Lot {

    @Id
    private String id;
    private String concoursId;
    private String type;          // CONVOCATION, RESULTATS ou ANNONCE
    private String message;       // texte libre, seulement pour ANNONCE
    private StatutLot statut;
    private int total;
    private int envoyes;
    private int echecs;
    private Instant creeLe;

    public Lot(String concoursId, String type, String message, int total) {
        this.id = UUID.randomUUID().toString();
        this.concoursId = concoursId;
        this.type = type;
        this.message = message;
        this.total = total;
        this.statut = total == 0 ? StatutLot.TERMINE : StatutLot.EN_COURS;
        this.creeLe = Instant.now();
    }

    /** Compte un envoi réussi ou raté ; passe à TERMINE quand tout est traité. */
    public void compter(boolean reussi) {
        if (reussi) envoyes++; else echecs++;
        if (envoyes + echecs >= total) statut = StatutLot.TERMINE;
    }

    public String getId() { return id; }
    public String getConcoursId() { return concoursId; }
    public String getType() { return type; }
    public String getMessage() { return message; }
    public StatutLot getStatut() { return statut; }
    public int getTotal() { return total; }
    public int getEnvoyes() { return envoyes; }
    public int getEchecs() { return echecs; }
    public Instant getCreeLe() { return creeLe; }
}
