package cm.concourscam.candidature;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Formats JSON du contrat contracts/openapi/candidature-service.yaml. */
final class Dto {
    private Dto() {}

    public record Candidat(UUID id, String email, String nom, String prenoms, LocalDate dateNaissance,
                           String lieuNaissance, String sexe, String nationalite, String telephone,
                           String diplome, String serie, Integer anneeObtentionDiplome,
                           OffsetDateTime dateCreation, OffsetDateTime dateModification) {}

    public record CandidatResume(UUID id, String nom, String prenoms, LocalDate dateNaissance,
                                 String diplome, String serie) {}

    public record EtablissementResume(UUID id, String nom, String sigle) {}

    public record ConcoursReference(UUID id, String intitule, String session,
                                    EtablissementResume etablissement, Integer fraisInscription) {}

    public record ConcoursCourt(UUID id, String intitule, String session) {}

    public record FiliereReference(UUID filiereId, String code, String intitule) {}

    public record Piece(UUID id, String type, String nomFichier, String typeMime, long taille,
                        OffsetDateTime dateAjout) {}

    public record CandidatureCreation(UUID concoursId, UUID filiereId, UUID centreId) {}

    public record RejetRequete(String motif) {}

    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record DecisionDossier(UUID id, String numero, String statut, OffsetDateTime decideLe,
                                  String motifRejet) {}

    public record CandidatureModification(UUID filiereId) {}

    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Candidature(UUID id, String numero, String statut, CandidatResume candidat,
                              ConcoursReference concours, FiliereReference filiere, List<Piece> pieces,
                              List<String> piecesManquantes, OffsetDateTime dateCreation,
                              OffsetDateTime dateSoumission, String motifRejet) {

        Candidature avecPieces(List<Piece> liste) {
            return new Candidature(id, numero, statut, candidat, concours, filiere, liste,
                    Referentiels.manquantes(liste.stream().map(Piece::type).toList()),
                    dateCreation, dateSoumission, motifRejet);
        }
    }

    public record CandidatureResume(UUID id, String numero, String statut, CandidatResume candidat,
                                    ConcoursCourt concours, FiliereReference filiere,
                                    List<String> piecesManquantes, OffsetDateTime dateSoumission) {

        CandidatureResume avecPieces(List<Piece> liste) {
            return new CandidatureResume(id, numero, statut, candidat, concours, filiere,
                    Referentiels.manquantes(liste.stream().map(Piece::type).toList()), dateSoumission);
        }
    }

    // ---- Ce que renvoie concours-service (on ne garde que ce dont on a besoin) ----

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ConcoursDistant(UUID id, String intitule, String session, EtablissementResume etablissement,
                                  String statut, boolean inscriptionsOuvertes, Integer fraisInscription,
                                  List<RegleDistante> regles, List<FiliereDistante> filieres) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RegleDistante(String type, Integer ageMin, Integer ageMax, LocalDate dateReferenceAge,
                                List<String> diplomesAcceptes, List<String> seriesAcceptees) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FiliereDistante(UUID filiereId, Integer nombrePlaces, String code, String intitule) {}
}
