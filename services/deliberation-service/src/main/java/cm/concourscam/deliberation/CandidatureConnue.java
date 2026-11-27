package cm.concourscam.deliberation;

import jakarta.persistence.*;
import java.util.UUID;

/** Copie locale des candidatures, remplie par l'événement candidature.soumise. */
@Entity
@Table(name = "candidature_connue")
public class CandidatureConnue {
    @Id private String numeroCandidature;
    private UUID concoursId;
    private UUID filiereId;

    protected CandidatureConnue() {}

    public CandidatureConnue(String numeroCandidature, UUID concoursId, UUID filiereId) {
        this.numeroCandidature = numeroCandidature;
        this.concoursId = concoursId;
        this.filiereId = filiereId;
    }

    public String getNumeroCandidature() { return numeroCandidature; }
    public UUID getConcoursId() { return concoursId; }
    public UUID getFiliereId() { return filiereId; }
}
