package cm.concourscam.resultat;

import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Consultation et publication des résultats. Contrat : contracts/openapi/resultat-service.yaml. */
@RestController
@RequestMapping("/api/resultats")
public class ResultatController {

    private final Depot depot;

    ResultatController(Depot depot) {
        this.depot = depot;
    }

    /** Public. Avant la publication ou pour un numéro inconnu, la réponse est la même : rien n'est révélé. */
    @GetMapping("/concours/{concoursId}/candidats/{numero}")
    ResponseEntity<Depot.Resultat> consulter(@PathVariable("concoursId") UUID concoursId,
                                             @PathVariable("numero") String numero) {
        boolean publie = depot.publication(concoursId).map(p -> "PUBLIE".equals(p.statut())).orElse(false);
        Depot.Resultat r = publie ? depot.resultat(concoursId, numero).orElse(null) : null;
        if (r == null) {
            throw new ApiException(404, "RESULTAT_INTROUVABLE", "Résultat introuvable",
                    "Aucun résultat ne correspond à ce numéro.", null);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(60, java.util.concurrent.TimeUnit.SECONDS).cachePublic())
                .body(r);
    }

    @GetMapping("/concours/{concoursId}")
    Depot.Publication etat(@PathVariable("concoursId") UUID concoursId) {
        Utilisateur.courant().exiger("agent");
        return depot.publication(concoursId)
                .orElse(new Depot.Publication(concoursId, "NON_DISPONIBLE", null, null));
    }

    @PostMapping("/concours/{concoursId}/publication")
    Depot.Publication publier(@PathVariable("concoursId") UUID concoursId) {
        Utilisateur.courant().exiger("agent");
        return depot.publier(concoursId).orElseThrow(() -> {
            boolean dejaPublie = depot.publication(concoursId).map(p -> "PUBLIE".equals(p.statut())).orElse(false);
            return dejaPublie
                    ? ApiException.conflit("DEJA_PUBLIES", "Les résultats de ce concours sont déjà publiés.")
                    : ApiException.conflit("RESULTATS_NON_PRETS", "Les résultats de ce concours ne sont pas prêts.");
        });
        // TODO : publier resultats.publies (clé concoursId) quand le publicateur Kafka sera repris.
    }

    /** À faire : PDF avec PDFBox. */
    @GetMapping("/concours/{concoursId}/liste-officielle")
    Object listeOfficielle(@PathVariable("concoursId") UUID concoursId) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "À faire");
    }

    /** À faire : Excel avec POI. */
    @GetMapping("/concours/{concoursId}/export")
    Object exporter(@PathVariable("concoursId") UUID concoursId) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "À faire");
    }
}
