package cm.concourscam.notification;

import jakarta.servlet.http.HttpServletRequest;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** Transforme toutes les erreurs en application/problem+json, comme le contrat. */
@RestControllerAdvice
public class GestionErreurs {

    private static final Logger log = LoggerFactory.getLogger(GestionErreurs.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Erreur> api(ApiException e, HttpServletRequest req) {
        return reponse(e.status(), e.title(), e.getMessage(), e.code(), e.erreurs(), req, nouvelId());
    }

    /** Ex. : un identifiant qui n'est pas un UUID, ou « size=abc ». */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Erreur> typeInvalide(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        var champ = new Erreur.ErreurChamp(e.getName(), "Valeur invalide.");
        return reponse(400, "Requête invalide", "Un ou plusieurs champs sont invalides.",
                "VALIDATION_ECHEC", List.of(champ), req, nouvelId());
    }

    /** Corps absent ou JSON mal formé. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Erreur> jsonIllisible(HttpMessageNotReadableException e, HttpServletRequest req) {
        return reponse(400, "Requête invalide", "Le corps de la requête est absent ou n'est pas un JSON valide.",
                "VALIDATION_ECHEC", null, req, nouvelId());
    }

    /** Fichier plus gros que la limite de Spring (5 Mo). */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Erreur> fichierTropGros(MaxUploadSizeExceededException e, HttpServletRequest req) {
        return reponse(400, "Requête invalide", "Le fichier dépasse 5 Mo.",
                "FICHIER_TROP_GROS", null, req, nouvelId());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Erreur> autre(Exception e, HttpServletRequest req) {
        String id = nouvelId();
        if (e instanceof ErrorResponse er) {           // erreurs de Spring : route inconnue, méthode refusée...
            int s = er.getStatusCode().value();
            if (s == 404) {
                return reponse(404, "Ressource introuvable", "Aucune route ne correspond à cette adresse.",
                        "RESSOURCE_INTROUVABLE", null, req, id);
            }
            String code = s == 400 ? "VALIDATION_ECHEC" : "REQUETE_INVALIDE";
            return reponse(s, "Requête invalide", "La requête n'est pas acceptée.", code, null, req, id);
        }
        log.error("[{}] Erreur inattendue sur {}", id, req.getRequestURI(), e);
        return reponse(500, "Erreur interne", "Une erreur inattendue s'est produite.",
                "ERREUR_INTERNE", null, req, id);
    }

    private static String nouvelId() { return UUID.randomUUID().toString(); }

    private static ResponseEntity<Erreur> reponse(int status, String title, String detail, String code,
                                                  List<Erreur.ErreurChamp> erreurs,
                                                  HttpServletRequest req, String correlationId) {
        var corps = new Erreur("about:blank", title, status, detail, req.getRequestURI(), code, correlationId,
                OffsetDateTime.now(ZoneOffset.ofHours(1)).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                erreurs);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(corps);
    }
}
