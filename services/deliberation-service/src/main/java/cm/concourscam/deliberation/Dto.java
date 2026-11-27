package cm.concourscam.deliberation;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Corps des requêtes. TODO 1 : ajouter les réponses, d'après les schémas du contrat. */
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
}
