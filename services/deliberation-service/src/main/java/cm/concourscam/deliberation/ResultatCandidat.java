package cm.concourscam.deliberation;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "resultat_candidat")
public class ResultatCandidat {
    @Id private UUID id = UUID.randomUUID();
    private UUID concoursId;
    private UUID filiereId;
    private String numeroCandidature;
    @Column(precision = 4, scale = 2) private BigDecimal moyenne;
    private int rang;
    @Enumerated(EnumType.STRING) private Decision decision;
    private Integer rangListeAttente;

    protected ResultatCandidat() {}

    public ResultatCandidat(UUID concoursId, UUID filiereId, String numeroCandidature,
                            BigDecimal moyenne, int rang, Decision decision, Integer rangListeAttente) {
        this.concoursId = concoursId;
        this.filiereId = filiereId;
        this.numeroCandidature = numeroCandidature;
        this.moyenne = moyenne;
        this.rang = rang;
        this.decision = decision;
        this.rangListeAttente = rangListeAttente;
    }

    public UUID getFiliereId() { return filiereId; }
    public String getNumeroCandidature() { return numeroCandidature; }
    public BigDecimal getMoyenne() { return moyenne; }
    public int getRang() { return rang; }
    public Decision getDecision() { return decision; }
    public Integer getRangListeAttente() { return rangListeAttente; }
}
