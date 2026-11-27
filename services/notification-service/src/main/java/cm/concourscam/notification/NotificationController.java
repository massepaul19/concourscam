package cm.concourscam.notification;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Les 4 routes du contrat. Elles répondent 501 tant que les TODO ne sont pas faits.
 * Pour les rôles, les erreurs et la pagination, copie la manière de faire de candidature-service
 * (CandidatureController) : le format des erreurs doit être exactement le même.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    /** TODO 6a (moyen) : GET /api/notifications/moi — rôle candidat. Les notifications du candidat connecté, récentes d'abord, paginées. */
    @GetMapping("/moi")
    public ResponseEntity<Void> mesNotifications() {
        return ResponseEntity.status(501).build();
    }

    /** TODO 6b (moyen) : GET /api/notifications — rôle agent. Filtres canal, statut, candidatureId ; paginé. */
    @GetMapping
    public ResponseEntity<Void> lister() {
        return ResponseEntity.status(501).build();
    }

    /**
     * TODO 7a (difficile) : POST /api/notifications/lots — rôle agent.
     * Vérifier le corps (ANNONCE exige un message de 160 caractères au plus), compter les contacts
     * du concours, enregistrer un Lot, publier un message par contact dans la file RabbitMQ
     * (voir RabbitConfig), puis répondre 202 avec le Lot.
     */
    @PostMapping("/lots")
    public ResponseEntity<Void> lancerLot(@RequestBody Dto.LotRequete requete) {
        return ResponseEntity.status(501).build();
    }

    /** TODO 7b (facile) : GET /api/notifications/lots/{id} — rôle agent. Le lot, ou 404. */
    @GetMapping("/lots/{id}")
    public ResponseEntity<Void> lireLot(@PathVariable String id) {
        return ResponseEntity.status(501).build();
    }
}
