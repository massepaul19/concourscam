package cm.concourscam.deliberation;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "quota")
public class Quota {
    @Id private UUID id = UUID.randomUUID();
    private UUID concoursId;
    private UUID filiereId;
    private int places;

    protected Quota() {}

    public Quota(UUID concoursId, UUID filiereId, int places) {
        this.concoursId = concoursId;
        this.filiereId = filiereId;
        this.places = places;
    }

    public UUID getConcoursId() { return concoursId; }
    public UUID getFiliereId() { return filiereId; }
    public int getPlaces() { return places; }
}
