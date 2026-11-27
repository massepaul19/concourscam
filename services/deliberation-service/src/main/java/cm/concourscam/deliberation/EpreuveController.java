package cm.concourscam.deliberation;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/deliberations")
public class EpreuveController {

    private final EpreuveRepository epreuves;
    private final DeliberationRepository deliberations;

    EpreuveController(EpreuveRepository epreuves, DeliberationRepository deliberations) {
        this.epreuves = epreuves;
        this.deliberations = deliberations;
    }

    private static Dto.EpreuveReponse reponse(Epreuve e) {
        return new Dto.EpreuveReponse(e.getId(), e.getConcoursId(), e.getIntitule(), e.getCoefficient(),
                e.getDateEpreuve());
    }

    @GetMapping("/concours/{concoursId}/epreuves")
    public List<Dto.EpreuveReponse> lister(@PathVariable("concoursId") UUID concoursId) {
        Utilisateur.courant().exigerUn("agent", "president_jury");
        return epreuves.findByConcoursIdOrderByDateEpreuve(concoursId).stream().map(EpreuveController::reponse).toList();
    }

    @PostMapping("/concours/{concoursId}/epreuves")
    public ResponseEntity<Dto.EpreuveReponse> creer(@PathVariable("concoursId") UUID concoursId,
            @Valid @RequestBody Dto.EpreuveRequete requete) {
        Utilisateur.courant().exiger("agent");
        if (deliberations.cloturee(concoursId)) {
            throw ApiException.conflit("DELIBERATION_CLOTUREE", "La délibération est clôturée.");
        }
        Epreuve e = epreuves.save(new Epreuve(concoursId, requete.intitule(), requete.coefficient(),
                requete.dateEpreuve()));
        return ResponseEntity.created(URI.create("/api/deliberations/concours/" + concoursId + "/epreuves/" + e.getId()))
                .body(reponse(e));
    }
}
