package cm.concourscam.paiement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Mémorise les événements déjà traités (eventId), car Kafka peut livrer deux fois le même message. */
@Entity
@Table(name = "evenement_traite")
public class EvenementTraite {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "traite_le", nullable = false)
    private OffsetDateTime traiteLe;

    protected EvenementTraite() {
        // requis par JPA
    }

    public EvenementTraite(UUID eventId, OffsetDateTime traiteLe) {
        this.eventId = eventId;
        this.traiteLe = traiteLe;
    }

    public UUID getEventId() { return eventId; }
    public OffsetDateTime getTraiteLe() { return traiteLe; }
}
