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

    public void marquerCalculee() {
        if (statut == StatutDeliberation.CLOTUREE) {
            throw ApiException.conflit("DELIBERATION_CLOTUREE", "La délibération est clôturée.");
        }
        statut = StatutDeliberation.CALCULEE;
        calculeLe = Instant.now();
    }

    public void cloturer() {
        if (statut == StatutDeliberation.CLOTUREE) {
            throw ApiException.conflit("DELIBERATION_CLOTUREE", "La délibération est déjà clôturée.");
        }
        if (statut != StatutDeliberation.CALCULEE) {
            throw ApiException.conflit("CALCUL_NON_FAIT", "Le calcul n'a pas été fait.");
        }
        statut = StatutDeliberation.CLOTUREE;
        clotureeLe = Instant.now();
    }

    public UUID getConcoursId() { return concoursId; }
    public StatutDeliberation getStatut() { return statut; }
    public Instant getCalculeLe() { return calculeLe; }
    public Instant getClotureeLe() { return clotureeLe; }
}
