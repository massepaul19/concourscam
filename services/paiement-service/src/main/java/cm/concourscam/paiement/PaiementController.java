package cm.concourscam.paiement;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Routes du front. Tant qu'une route n'est pas faite, elle répond 501.
 * Le contrat (contracts/openapi/paiement-service.yaml) dit exactement quoi répondre.
 * Pour les rôles et les erreurs, copier la manière de services/candidature-service
 * (CandidatureController, Acces, ApiException).
 */
@RestController
@RequestMapping("/api/paiements")
public class PaiementController {

    // TODO 5 (difficile) : POST /api/paiements, rôle candidat.
    // 1. La candidature existe-t-elle (CandidatureConnue) ET appartient-elle au candidat connecté ? Sinon 404.
    // 2. Un paiement CONFIRME existe déjà ? 409 DEJA_PAYE. Un paiement EN_ATTENTE ? 409 PAIEMENT_EN_COURS.
    // 3. Créer le Paiement (Paiement.initier), demander le paiement à l'opérateur, l'enregistrer.
    // 4. Répondre 202 avec le PaiementReponse.
    @PostMapping
    public ResponseEntity<Void> initier(@RequestBody Dto.DemandePaiement demande) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    // TODO 6 (moyen) : GET /api/paiements, rôles candidat et agent, avec pagination et filtres.
    // Un candidat ne voit que ses paiements ; un agent voit ceux de son établissement.
    @GetMapping
    public ResponseEntity<Void> lister(
            @RequestParam(required = false) UUID candidatureId,
            @RequestParam(required = false) UUID concoursId,
            @RequestParam(required = false) StatutPaiement statut,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    // TODO 6 (facile) : GET /api/paiements/{paiementId}. Le paiement d'un autre candidat : 404, pas 403.
    @GetMapping("/{paiementId}")
    public ResponseEntity<Void> lire(@PathVariable UUID paiementId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    // TODO 7 (moyen) : POST /api/paiements/{paiementId}/verification.
    // Interroger l'opérateur (MobileMoneyProvider.verifier) et mettre à jour le paiement.
    // Sur un paiement déjà définitif, renvoyer simplement le paiement.
    @PostMapping("/{paiementId}/verification")
    public ResponseEntity<Void> verifier(@PathVariable UUID paiementId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
