package cm.concourscam.deliberation;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "deliberation")
public class Deliberation {
    @Id private UUID concoursId;
    @Enumerated(EnumType.STRING) private StatutDeliberation statut = StatutDeliberation.OUVERTE;
    private Instant calculeLe;
    private Instant clotureeLe;

    protected Deliberation() {}

    public Deliberation(UUID concoursId) { this.concoursId = concoursId; }

    // TODO 3 (facile) : interdit si CLOTUREE, sinon CALCULEE et date
    public void marquerCalculee() {
        throw new UnsupportedOperationException("TODO 3");
    }

    // TODO 3 : seulement depuis CALCULEE, sinon erreur du contrat
    public void cloturer() {
        throw new UnsupportedOperationException("TODO 3");
    }

    public UUID getConcoursId() { return concoursId; }
    public StatutDeliberation getStatut() { return statut; }
    public Instant getCalculeLe() { return calculeLe; }
    public Instant getClotureeLe() { return clotureeLe; }
}
