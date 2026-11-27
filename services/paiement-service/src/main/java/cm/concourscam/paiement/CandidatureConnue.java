package cm.concourscam.paiement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Une candidature soumise, telle que paiement-service la connaît.
 * Remplie par l'événement candidature.soumise (voir contracts/events/candidature.soumise.json).
 * C'est de là que vient le montant à payer : jamais de la requête du client.
 */
@Entity
@Table(name = "candidature_connue")
public class CandidatureConnue {

    @Id
    @Column(name = "candidature_id")
    private UUID candidatureId;

    @Column(name = "numero", nullable = false)
    private String numero;

    @Column(name = "candidat_id", nullable = false)
    private UUID candidatId;

    @Column(name = "concours_id", nullable = false)
    private UUID concoursId;

    @Column(name = "etablissement_id", nullable = false)
    private UUID etablissementId;

    /** Frais d'inscription en francs CFA (XAF), sans décimales. */
    @Column(name = "frais_inscription", nullable = false)
    private long fraisInscription;

    protected CandidatureConnue() {
        // requis par JPA
    }

    public CandidatureConnue(UUID candidatureId, String numero, UUID candidatId,
                             UUID concoursId, UUID etablissementId, long fraisInscription) {
        this.candidatureId = candidatureId;
        this.numero = numero;
        this.candidatId = candidatId;
        this.concoursId = concoursId;
        this.etablissementId = etablissementId;
        this.fraisInscription = fraisInscription;
    }

    public UUID getCandidatureId() { return candidatureId; }
    public String getNumero() { return numero; }
    public UUID getCandidatId() { return candidatId; }
    public UUID getConcoursId() { return concoursId; }
    public UUID getEtablissementId() { return etablissementId; }
    public long getFraisInscription() { return fraisInscription; }
}
