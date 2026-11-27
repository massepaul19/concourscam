package cm.concourscam.paiement;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Réception des confirmations envoyées par les opérateurs. Route publique, protégée par signature. */
@RestController
@RequestMapping("/api/webhooks/paiements")
public class WebhookController {

    // TODO 8 (difficile) : POST /api/webhooks/paiements/{operateur}.
    // 1. Calculer le HMAC-SHA256 du corps reçu, avec le secret de l'opérateur (application.yml).
    //    Le corps arrive en texte brut (String) : il faut la signature du texte exact reçu.
    // 2. Le comparer à l'en-tête X-Signature. Différent ou absent : 401 SIGNATURE_INVALIDE.
    // 3. Retrouver le paiement par la référence (PaiementRepository.findByReferenceOperateur) :
    //    inconnu = 404. Passer à CONFIRME ou ECHEC selon "resultat".
    // 4. Si le paiement vient de passer à CONFIRME, publier paiement.confirme (TODO 10).
    // 5. Répondre 204. Une même confirmation reçue deux fois ne change rien et répond aussi 204.
    @PostMapping("/{operateur}")
    public ResponseEntity<Void> recevoir(
            @PathVariable Operateur operateur,
            @RequestHeader(value = "X-Signature", required = false) String signature,
            @RequestBody String corps) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
