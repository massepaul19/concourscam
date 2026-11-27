package cm.concourscam.deliberation;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/deliberations/concours/{concoursId}")
public class DeliberationController {

    private static ResponseEntity<Object> pasEncoreFait() {
        return ResponseEntity.status(501).build();
    }

    // TODO 5 : rôles agent, president_jury
    @GetMapping("/quotas")
    public ResponseEntity<Object> lireQuotas(@PathVariable UUID concoursId) { return pasEncoreFait(); }

    // TODO 5 : rôle agent ; remplace tous les quotas
    @PutMapping("/quotas")
    public ResponseEntity<Object> fixerQuotas(@PathVariable UUID concoursId,
            @RequestBody List<Dto.@Valid QuotaDto> quotas) { return pasEncoreFait(); }

    // TODO 10 : rôle president_jury
    @PostMapping("/calcul")
    public ResponseEntity<Object> calculer(@PathVariable UUID concoursId) { return pasEncoreFait(); }

    // TODO 11 (moyen) : rôles president_jury, agent
    @GetMapping("/classement")
    public ResponseEntity<Object> classement(@PathVariable UUID concoursId,
            @RequestParam(required = false) UUID filiereId,
            @RequestParam(required = false) Decision decision,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) { return pasEncoreFait(); }

    // TODO 12 (moyen) : rôle president_jury
    @PostMapping("/cloture")
    public ResponseEntity<Object> cloturer(@PathVariable UUID concoursId) { return pasEncoreFait(); }

    // TODO 12 : rôles agent, president_jury
    @GetMapping
    public ResponseEntity<Object> etat(@PathVariable UUID concoursId) { return pasEncoreFait(); }

    // TODO 14 (moyen) : rôle service ; seulement si CLOTUREE
    @GetMapping("/resultats-definitifs")
    public ResponseEntity<Object> resultatsDefinitifs(@PathVariable UUID concoursId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) { return pasEncoreFait(); }
}
