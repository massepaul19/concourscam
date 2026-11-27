package cm.concourscam.deliberation;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/deliberations")
public class EpreuveController {

    private static ResponseEntity<Object> pasEncoreFait() {
        return ResponseEntity.status(501).build();
    }

    // TODO 5 (facile) : rôles agent, president_jury
    @GetMapping("/concours/{concoursId}/epreuves")
    public ResponseEntity<Object> lister(@PathVariable UUID concoursId) { return pasEncoreFait(); }

    // TODO 5 : rôle agent ; refus si CLOTUREE ; réponse 201 avec Location
    @PostMapping("/concours/{concoursId}/epreuves")
    public ResponseEntity<Object> creer(@PathVariable UUID concoursId,
            @Valid @RequestBody Dto.EpreuveRequete requete) { return pasEncoreFait(); }
}
