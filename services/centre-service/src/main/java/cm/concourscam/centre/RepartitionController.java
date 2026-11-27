package cm.concourscam.centre;

import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Répartition des candidats validés, affectations et présences. Contrat : contracts/openapi/centre-service.yaml. */
@RestController
@RequestMapping("/api/centres")
public class RepartitionController {

    private static ResponseStatusException pasFait() {
        return new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "À faire");
    }

    /**
     * TODO 7 (difficile) : répartir les candidats validés (rôle agent), centre choisi puis salle.
     * Écrire les tests d'abord : capacité jamais dépassée, centre respecté, relance sans déplacer les déjà placés.
     * 409 CAPACITE_INSUFFISANTE : rien n'est affecté. Réponse : { affectes, dejaAffectes }.
     */
    @PostMapping("/concours/{concoursId}/repartition")
    public Object repartir(@PathVariable("concoursId") UUID concoursId, @RequestBody Map<String, Object> corps) { throw pasFait(); }

    /** TODO 9 (moyen) : lister les affectations d'un concours, paginé (rôle agent). Paramètres page et taille. */
    @GetMapping("/concours/{concoursId}/affectations")
    public Object affectations(@PathVariable("concoursId") UUID concoursId,
                               @RequestParam(name = "page", defaultValue = "0") int page,
                               @RequestParam(name = "taille", defaultValue = "20") int taille) { throw pasFait(); }

    /** TODO 9 : les affectations du candidat connecté (rôle candidat). */
    @GetMapping("/affectations/moi")
    public Object mesAffectations() { throw pasFait(); }

    /**
     * TODO 10 (moyen) : enregistrer une présence par scan du QR code (rôle surveillant). Corps : { candidatureId }.
     * 404 si le candidat n'a pas d'affectation, 409 PRESENCE_DEJA_ENREGISTREE.
     */
    @PostMapping("/presences")
    public Object enregistrerPresence(@RequestBody Map<String, Object> corps) { throw pasFait(); }
}
