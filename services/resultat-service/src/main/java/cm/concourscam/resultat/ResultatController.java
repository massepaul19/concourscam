package cm.concourscam.resultat;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Consultation et publication des résultats. Contrat : contracts/openapi/resultat-service.yaml
 * (vérifier les verbes HTTP dans le contrat). Les routes pas encore faites répondent 501.
 * TODO 8 (moyen) : mettre en cache Redis les consultations, et vider le cache à la publication.
 */
@RestController
@RequestMapping("/api/resultats")
public class ResultatController {

    private static ResponseStatusException pasFait() {
        return new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "À faire");
    }

    /**
     * TODO 3 (moyen) : résultat d'un candidat par concours et numéro. Route publique (security: [] dans le contrat) :
     * l'ouvrir aussi dans SecurityConfig. Visible seulement après la publication ; ne montrer que le numéro demandé.
     */
    @GetMapping("/concours/{concoursId}/candidats/{numero}")
    public Object consulter(@PathVariable("concoursId") UUID concoursId, @PathVariable("numero") String numero) { throw pasFait(); }

    /** TODO 4 (moyen) : liste des résultats d'un concours, paginée (paramètres page et taille, voir common.yaml). */
    @GetMapping("/concours/{concoursId}")
    public Object lister(@PathVariable("concoursId") UUID concoursId,
                         @RequestParam(name = "page", defaultValue = "0") int page,
                         @RequestParam(name = "taille", defaultValue = "20") int taille) { throw pasFait(); }

    /** TODO 5 (moyen) : publier les résultats (rôle indiqué dans le contrat). Publie l'événement resultats.publies. */
    @PostMapping("/concours/{concoursId}/publication")
    public Object publier(@PathVariable("concoursId") UUID concoursId) { throw pasFait(); }

    /** TODO 6 (difficile) : liste officielle en PDF (PDFBox est déjà dans pom.xml). */
    @GetMapping("/concours/{concoursId}/liste-officielle")
    public Object listeOfficielle(@PathVariable("concoursId") UUID concoursId) { throw pasFait(); }

    /** TODO 7 (moyen) : export Excel (POI est déjà dans pom.xml). */
    @GetMapping("/concours/{concoursId}/export")
    public Object exporter(@PathVariable("concoursId") UUID concoursId) { throw pasFait(); }
}
