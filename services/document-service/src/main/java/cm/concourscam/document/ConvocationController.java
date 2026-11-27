package cm.concourscam.document;

import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Convocation PDF. Contrat : contracts/openapi/document-service.yaml. */
@RestController
@RequestMapping("/api/candidatures/{candidatureId}/convocation")
public class ConvocationController {

    private final ClientCandidature candidatures;
    private final DepotAffectation depot;
    private final GenerateurConvocation generateur;

    ConvocationController(ClientCandidature candidatures, DepotAffectation depot,
                          GenerateurConvocation generateur) {
        this.candidatures = candidatures;
        this.depot = depot;
        this.generateur = generateur;
    }

    @GetMapping
    ResponseEntity<byte[]> convocation(@PathVariable("candidatureId") UUID candidatureId,
                                       @RequestHeader("Authorization") String jeton) {
        ClientCandidature.Dossier d = candidatures.lire(candidatureId, jeton);
        DepotAffectation.Affectation a = depot.trouver(candidatureId).orElseThrow(() ->
                new ApiException(404, "CONVOCATION_INDISPONIBLE", "Convocation indisponible",
                        "Le candidat n'est pas encore affecté à une salle.", null));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=convocation-" + a.numero() + ".pdf")
                .body(generateur.generer(a, d.candidat().nom(), d.candidat().prenoms()));
    }
}
