package cm.concourscam.deliberation;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "correction")
public class Correction {
    @Id private UUID id = UUID.randomUUID();
    private UUID copieId;
    private String correcteurId;
    @Column(precision = 4, scale = 2) private BigDecimal note;
    private Instant saisieLe = Instant.now();

    protected Correction() {}

    public Correction(UUID copieId, String correcteurId, BigDecimal note) {
        this.copieId = copieId;
        this.correcteurId = correcteurId;
        this.note = note;
    }

    public UUID getCopieId() { return copieId; }
    public String getCorrecteurId() { return correcteurId; }
    public BigDecimal getNote() { return note; }
    public Instant getSaisieLe() { return saisieLe; }
}
