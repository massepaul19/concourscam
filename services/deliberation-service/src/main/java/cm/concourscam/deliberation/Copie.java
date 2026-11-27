package cm.concourscam.deliberation;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "copie")
public class Copie {
    @Id private UUID id = UUID.randomUUID();
    private UUID epreuveId;
    private String numeroCandidature;
    private String numeroCopie;
    @Enumerated(EnumType.STRING) private StatutCopie statut = StatutCopie.A_CORRIGER;
    @Column(precision = 4, scale = 2) private BigDecimal noteFinale;
    private String motifArbitrage;

    protected Copie() {}

    public Copie(UUID epreuveId, String numeroCandidature, String numeroCopie) {
        this.epreuveId = epreuveId;
        this.numeroCandidature = numeroCandidature;
        this.numeroCopie = numeroCopie;
    }

    public void premiereNote() {
        if (statut != StatutCopie.A_CORRIGER) {
            throw ApiException.conflit("COPIE_DEJA_CORRIGEE", "Cette copie a déjà une première correction.");
        }
        statut = StatutCopie.CORRECTION_1;
    }

    /** Écart de 3 points au plus : moyenne des deux notes ; au-delà : arbitrage. */
    public void secondeNote(BigDecimal note1, BigDecimal note2) {
        if (statut != StatutCopie.CORRECTION_1) {
            throw ApiException.conflit("COPIE_DEJA_CORRIGEE", "Cette copie n'attend pas de seconde correction.");
        }
        if (note1.subtract(note2).abs().compareTo(new BigDecimal("3")) > 0) {
            statut = StatutCopie.ARBITRAGE_REQUIS;
        } else {
            statut = StatutCopie.CORRIGEE;
            noteFinale = note1.add(note2).divide(new BigDecimal("2"), 2, java.math.RoundingMode.HALF_UP);
        }
    }

    public void arbitrer(BigDecimal note, String motif) {
        if (statut != StatutCopie.ARBITRAGE_REQUIS) {
            throw ApiException.conflit("ARBITRAGE_NON_REQUIS", "Cette copie n'est pas en attente d'arbitrage.");
        }
        statut = StatutCopie.ARBITREE;
        noteFinale = note;
        motifArbitrage = motif;
    }

    public UUID getId() { return id; }
    public UUID getEpreuveId() { return epreuveId; }
    public String getNumeroCandidature() { return numeroCandidature; }
    public String getNumeroCopie() { return numeroCopie; }
    public StatutCopie getStatut() { return statut; }
    public BigDecimal getNoteFinale() { return noteFinale; }
    public String getMotifArbitrage() { return motifArbitrage; }
}
