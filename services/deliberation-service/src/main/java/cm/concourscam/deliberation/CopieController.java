package cm.concourscam.deliberation;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/deliberations")
public class CopieController {

    private static ResponseEntity<Object> pasEncoreFait() {
        return ResponseEntity.status(501).build();
    }

    // TODO 6 (moyen) : rôles surveillant, agent ; ne jamais renvoyer la candidature
    @PostMapping("/epreuves/{epreuveId}/copies")
    public ResponseEntity<Object> enregistrer(@PathVariable UUID epreuveId,
            @Valid @RequestBody Dto.CopieRequete requete) { return pasEncoreFait(); }

    // TODO 7 (moyen) : rôle correcteur ; paginé
    @GetMapping("/epreuves/{epreuveId}/copies-a-corriger")
    public ResponseEntity<Object> aCorriger(@PathVariable UUID epreuveId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) { return pasEncoreFait(); }

    // TODO 8 (difficile) : rôle correcteur ; la note finale ne lui est jamais renvoyée
    @PutMapping("/copies/{copieId}/correction")
    public ResponseEntity<Object> corriger(@PathVariable UUID copieId,
            @Valid @RequestBody Dto.CorrectionRequete requete) { return pasEncoreFait(); }

    // TODO 9 (moyen) : rôles president_jury, agent ; paginé
    @GetMapping("/epreuves/{epreuveId}/ecarts")
    public ResponseEntity<Object> ecarts(@PathVariable UUID epreuveId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) { return pasEncoreFait(); }

    // TODO 9 : rôle president_jury
    @PutMapping("/copies/{copieId}/arbitrage")
    public ResponseEntity<Object> arbitrer(@PathVariable UUID copieId,
            @Valid @RequestBody Dto.ArbitrageRequete requete) { return pasEncoreFait(); }
}
