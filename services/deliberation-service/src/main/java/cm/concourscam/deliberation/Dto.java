package cm.concourscam.deliberation;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Requêtes et réponses du contrat. */
public final class Dto {
    private Dto() {}

    public record EpreuveRequete(
        @NotBlank @Size(min = 2, max = 120) String intitule,
        @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("20") BigDecimal coefficient,
        @NotNull Instant dateEpreuve) {}

    public record CopieRequete(@NotBlank String numeroCandidature) {}

    public record CorrectionRequete(
        @NotNull @DecimalMin("0") @DecimalMax("20") BigDecimal note) {}

    public record ArbitrageRequete(
        @NotNull @DecimalMin("0") @DecimalMax("20") BigDecimal note,
        @NotBlank @Size(min = 5, max = 500) String motif) {}

    public record QuotaDto(@NotNull UUID filiereId, @Min(0) int places) {}

    public record EpreuveReponse(UUID id, UUID concoursId, String intitule, BigDecimal coefficient,
                                 Instant dateEpreuve) {}

    public record CopieReponse(UUID id, UUID epreuveId, String numeroCopie, StatutCopie statut) {}

    public record CopieACorriger(UUID id, String numeroCopie) {}

    public record CorrectionResultat(UUID copieId, String numeroCopie, StatutCopie statut, BigDecimal noteFinale) {}

    public record Ecart(UUID copieId, String numeroCopie, BigDecimal note1, BigDecimal note2, BigDecimal ecart) {}

    public record DeliberationReponse(UUID concoursId, StatutDeliberation statut, Instant calculeLe,
                                      Instant clotureeLe) {}

    public record ResumeCalcul(UUID concoursId, int nombreCandidats, int nombreAdmis, int nombreListeAttente,
                               int nombreRefuses, Instant calculeLe) {}

    public record LigneClassement(int rang, String numeroCandidature, UUID filiereId, BigDecimal moyenne,
                                  Decision decision, Integer rangListeAttente) {}
}
