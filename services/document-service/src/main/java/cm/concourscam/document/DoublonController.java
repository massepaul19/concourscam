package cm.concourscam.document;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Pièces suspectées d'être dupliquées entre candidats. Contrat : contracts/openapi/document-service.yaml. */
@RestController
@RequestMapping("/api/documents")
public class DoublonController {

    /**
     * TODO 5 (moyen) : lister les doublons d'un concours (rôle agent) : une ligne par paire de candidatures
     * ayant une pièce de même empreinte SHA-256 et de même type. Le rejet reste une décision de l'agent.
     */
    @GetMapping("/concours/{concoursId}/doublons")
    public Object doublons(@PathVariable("concoursId") UUID concoursId) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "À faire");
    }
}
