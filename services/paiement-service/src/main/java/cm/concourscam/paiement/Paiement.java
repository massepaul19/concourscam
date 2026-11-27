package cm.concourscam.paiement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Un paiement des frais d'inscription. La table est décrite dans V1__paiements.sql. */
@Entity
@Table(name = "paiement")
public class Paiement {

    @Id
    private UUID id;

    @Column(name = "candidature_id", nullable = false)
    private UUID candidatureId;

    @Column(name = "concours_id", nullable = false)
    private UUID concoursId;

    @Column(name = "numero_candidature", nullable = false)
    private String numeroCandidature;

    @Column(name = "candidat_id", nullable = false)
    private UUID candidatId;

    @Column(name = "etablissement_id", nullable = false)
    private UUID etablissementId;

    /** En francs CFA (XAF), sans décimales. */
    @Column(name = "montant", nullable = false)
    private long montant;

    @Enumerated(EnumType.STRING)
    @Column(name = "operateur", nullable = false)
    private Operateur operateur;

    /** Numéro complet du payeur. Ne jamais le renvoyer tel quel : voir Dto.masquerTelephone. */
    @Column(name = "telephone", nullable = false)
    private String telephone;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false)
    private StatutPaiement statut;

    @Column(name = "motif_echec")
    private String motifEchec;

    @Column(name = "reference_operateur")
    private String referenceOperateur;

    @Column(name = "date_creation", nullable = false)
    private OffsetDateTime dateCreation;

    @Column(name = "expire_le", nullable = false)
    private OffsetDateTime expireLe;

    @Column(name = "date_confirmation")
    private OffsetDateTime dateConfirmation;

    protected Paiement() {
        // requis par JPA
    }

    /** Crée un paiement EN_ATTENTE pour une candidature connue. Le montant vient de la candidature. */
    public static Paiement initier(CandidatureConnue candidature, Operateur operateur, String telephone,
                                   OffsetDateTime maintenant, int minutesAvantExpiration) {
        Paiement p = new Paiement();
        p.id = UUID.randomUUID();
        p.candidatureId = candidature.getCandidatureId();
        p.concoursId = candidature.getConcoursId();
        p.numeroCandidature = candidature.getNumero();
        p.candidatId = candidature.getCandidatId();
        p.etablissementId = candidature.getEtablissementId();
        p.montant = candidature.getFraisInscription();
        p.operateur = operateur;
        p.telephone = telephone;
        p.statut = StatutPaiement.EN_ATTENTE;
        p.dateCreation = maintenant;
        p.expireLe = maintenant.plusMinutes(minutesAvantExpiration);
        return p;
    }

    // TODO 2 (facile) : écrire les trois changements d'état ci-dessous.
    // Règle : seul un paiement EN_ATTENTE peut changer d'état. Sinon, ne rien faire
    // (un message peut arriver deux fois, ce ne doit jamais provoquer d'erreur).

    /** EN_ATTENTE vers CONFIRME : mémoriser la référence de l'opérateur et la date de confirmation. */
    public void confirmer(String referenceOperateur, OffsetDateTime quand) {
        throw new UnsupportedOperationException("TODO 2");
    }

    /** EN_ATTENTE vers ECHEC : mémoriser le motif (SOLDE_INSUFFISANT, REFUSE_PAR_LE_CLIENT...). */
    public void echouer(String motif) {
        throw new UnsupportedOperationException("TODO 2");
    }

    /** EN_ATTENTE vers EXPIRE. */
    public void expirer() {
        throw new UnsupportedOperationException("TODO 2");
    }

    public UUID getId() { return id; }
    public UUID getCandidatureId() { return candidatureId; }
    public UUID getConcoursId() { return concoursId; }
    public String getNumeroCandidature() { return numeroCandidature; }
    public UUID getCandidatId() { return candidatId; }
    public UUID getEtablissementId() { return etablissementId; }
    public long getMontant() { return montant; }
    public Operateur getOperateur() { return operateur; }
    public String getTelephone() { return telephone; }
    public StatutPaiement getStatut() { return statut; }
    public String getMotifEchec() { return motifEchec; }
    public String getReferenceOperateur() { return referenceOperateur; }
    public OffsetDateTime getDateCreation() { return dateCreation; }
    public OffsetDateTime getExpireLe() { return expireLe; }
    public OffsetDateTime getDateConfirmation() { return dateConfirmation; }
}
