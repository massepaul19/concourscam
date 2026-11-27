package cm.concourscam.deliberation;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "epreuve")
public class Epreuve {
    @Id private UUID id = UUID.randomUUID();
    private UUID concoursId;
    private String intitule;
    @Column(precision = 4, scale = 2) private BigDecimal coefficient;
    private Instant dateEpreuve;

    protected Epreuve() {}

    public Epreuve(UUID concoursId, String intitule, BigDecimal coefficient, Instant dateEpreuve) {
        this.concoursId = concoursId;
        this.intitule = intitule;
        this.coefficient = coefficient;
        this.dateEpreuve = dateEpreuve;
    }

    public UUID getId() { return id; }
    public UUID getConcoursId() { return concoursId; }
    public String getIntitule() { return intitule; }
    public BigDecimal getCoefficient() { return coefficient; }
    public Instant getDateEpreuve() { return dateEpreuve; }
}
