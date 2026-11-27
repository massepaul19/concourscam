package cm.concourscam.centre;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Centres, salles et centres ouverts. Contrat : contracts/openapi/centre-service.yaml.
 * Les routes pas encore faites répondent 501 : c'est normal.
 */
@RestController
@RequestMapping("/api/centres")
public class CentreController {

    private static ResponseStatusException pasFait() {
        return new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "À faire");
    }

    /**
     * TODO 3 (moyen) : lister les centres. Route publique (security: [] dans le contrat) :
     * l'ouvrir aussi dans SecurityConfig. Avec concoursId, seulement les centres ouverts pour ce concours.
     */
    @GetMapping
    public Object lister(@RequestParam(name = "concoursId", required = false) UUID concoursId) { throw pasFait(); }

    /** TODO 3 : créer un centre (rôle agent). 201, 400, 409 si le centre existe déjà. */
    @PostMapping
    public Object creer(@RequestBody Map<String, Object> corps) { throw pasFait(); }

    /** TODO 3 : modifier un centre (rôle agent). */
    @PutMapping("/{centreId}")
    public Object modifier(@PathVariable("centreId") UUID centreId, @RequestBody Map<String, Object> corps) { throw pasFait(); }

    /** TODO 3 : supprimer un centre (rôle agent). 409 CENTRE_UTILISE si des candidats y sont affectés. */
    @DeleteMapping("/{centreId}")
    public Object supprimer(@PathVariable("centreId") UUID centreId) { throw pasFait(); }

    /** TODO 4 (moyen) : lister les salles d'un centre (rôles agent et surveillant). */
    @GetMapping("/{centreId}/salles")
    public Object listerSalles(@PathVariable("centreId") UUID centreId) { throw pasFait(); }

    /** TODO 4 : créer une salle (rôle agent). Capacité de 1 à 2000. */
    @PostMapping("/{centreId}/salles")
    public Object creerSalle(@PathVariable("centreId") UUID centreId, @RequestBody Map<String, Object> corps) { throw pasFait(); }

    /** TODO 4 : modifier une salle (rôle agent). */
    @PutMapping("/{centreId}/salles/{salleId}")
    public Object modifierSalle(@PathVariable("centreId") UUID centreId, @PathVariable("salleId") UUID salleId,
                                @RequestBody Map<String, Object> corps) { throw pasFait(); }

    /** TODO 4 : supprimer une salle (rôle agent). */
    @DeleteMapping("/{centreId}/salles/{salleId}")
    public Object supprimerSalle(@PathVariable("centreId") UUID centreId, @PathVariable("salleId") UUID salleId) { throw pasFait(); }

    /** TODO 5 (facile) : fixer les centres ouverts pour un concours (rôle agent). Au moins un centre. 204. */
    @PutMapping("/concours/{concoursId}/ouverts")
    public Object fixerOuverts(@PathVariable("concoursId") UUID concoursId, @RequestBody List<UUID> centres) { throw pasFait(); }
}
