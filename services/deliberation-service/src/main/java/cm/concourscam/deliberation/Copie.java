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

    // TODO 2 (facile) : A_CORRIGER -> CORRECTION_1
    public void premiereNote() {
        throw new UnsupportedOperationException("TODO 2");
    }

    // TODO 2 : écart <= 3 -> CORRIGEE (moyenne des deux), sinon ARBITRAGE_REQUIS
    public void secondeNote(BigDecimal note1, BigDecimal note2) {
        throw new UnsupportedOperationException("TODO 2");
    }

    // TODO 2 : seulement depuis ARBITRAGE_REQUIS -> ARBITREE
    public void arbitrer(BigDecimal note, String motif) {
        throw new UnsupportedOperationException("TODO 2");
    }

    public UUID getId() { return id; }
    public UUID getEpreuveId() { return epreuveId; }
    public String getNumeroCandidature() { return numeroCandidature; }
    public String getNumeroCopie() { return numeroCopie; }
    public StatutCopie getStatut() { return statut; }
    public BigDecimal getNoteFinale() { return noteFinale; }
    public String getMotifArbitrage() { return motifArbitrage; }
}
