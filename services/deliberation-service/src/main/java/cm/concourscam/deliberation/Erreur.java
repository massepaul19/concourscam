package cm.concourscam.deliberation;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** Format d'erreur du contrat (common.yaml, schéma Erreur). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Erreur(String type, String title, int status, String detail, String instance,
                     String code, String correlationId, String timestamp,
                     List<ErreurChamp> erreurs) {

    public record ErreurChamp(String champ, String message) {}
}
