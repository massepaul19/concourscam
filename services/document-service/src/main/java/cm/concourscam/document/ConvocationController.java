package cm.concourscam.document;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Convocation PDF. Contrat : contracts/openapi/document-service.yaml. */
@RestController
@RequestMapping("/api/candidatures/{candidatureId}/convocation")
public class ConvocationController {

    /**
     * TODO 8 (facile) : renvoyer la convocation PDF (rôle candidat pour sa candidature, ou agent).
     * 404 CONVOCATION_INDISPONIBLE tant que le candidat n'est pas affecté à une salle.
     */
    @GetMapping
    public Object convocation(@PathVariable("candidatureId") UUID candidatureId) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "À faire");
    }
}
