package cm.concourscam.concours;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/** Formes JSON du contrat (schémas de concours-service.yaml). Les champs vides sont omis. */
public final class Dto {
    private Dto() {}

    /** Les heures du contrat sont à l'heure du Cameroun (UTC+01:00). */
    static OffsetDateTime cm(OffsetDateTime t) {
        return t == null ? null : t.withOffsetSameInstant(ZoneOffset.ofHours(1));
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Etablissement(UUID id, String nom, String sigle, String type, String region, String ville,
                                String adresse, String email, String telephone, String siteWeb,
                                OffsetDateTime dateCreation) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EtablissementResume(UUID id, String nom, String sigle) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Filiere(UUID id, UUID etablissementId, String code, String intitule, String description) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Calendrier(OffsetDateTime ouvertureInscriptions, OffsetDateTime clotureInscriptions,
                             LocalDate debutEpreuves, LocalDate finEpreuves,
                             OffsetDateTime publicationResultats) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RegleEligibilite(String type, Integer ageMin, Integer ageMax, LocalDate dateReferenceAge,
                                   List<String> diplomesAcceptes, List<String> seriesAcceptees) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record FiliereOfferte(UUID filiereId, int nombrePlaces, String code, String intitule) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ConcoursResume(UUID id, String intitule, String session, EtablissementResume etablissement,
                                 String statut, boolean inscriptionsOuvertes, int fraisInscription,
                                 OffsetDateTime clotureInscriptions, int totalPlaces) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Concours(UUID id, EtablissementResume etablissement, String intitule, String description,
                           String session, int fraisInscription, String statut, boolean inscriptionsOuvertes,
                           Calendrier calendrier, List<RegleEligibilite> regles, List<FiliereOfferte> filieres,
                           OffsetDateTime dateCreation, OffsetDateTime dateModification) {

        Concours avec(List<RegleEligibilite> r, List<FiliereOfferte> f) {
            return new Concours(id, etablissement, intitule, description, session, fraisInscription, statut,
                    inscriptionsOuvertes, calendrier, r, f, dateCreation, dateModification);
        }
    }
}
