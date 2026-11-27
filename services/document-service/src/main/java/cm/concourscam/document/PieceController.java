package cm.concourscam.document;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Pièces justificatives. Mêmes URL et mêmes erreurs que dans candidature-service (à reprendre de là-bas).
 * Contrat : contracts/openapi/document-service.yaml. Les routes pas encore faites répondent 501.
 */
@RestController
@RequestMapping("/api/candidatures/{candidatureId}/pieces")
public class PieceController {

    private static ResponseStatusException pasFait() {
        return new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "À faire");
    }

    /** TODO 2 (moyen) : lister les pièces d'une candidature (rôles candidat et agent). */
    @GetMapping
    public Object lister(@PathVariable("candidatureId") UUID candidatureId) { throw pasFait(); }

    /**
     * TODO 2 : ajouter une pièce (rôle candidat). PDF, JPEG, PNG, 5 Mo au maximum.
     * Une pièce par type, sauf AUTRE (5). Erreurs : FICHIER_TROP_GROS, FORMAT_NON_ACCEPTE, TROP_DE_PIECES.
     * Stockage dans MinIO (ajouter la dépendance dans pom.xml).
     * TODO 3 (moyen) : vérifier que la candidature est au candidat et encore en BROUILLON (voir la fiche, section 3).
     * TODO 4 (difficile) : si le type est PHOTO_IDENTITE, normaliser la photo (400 PHOTO_INUTILISABLE).
     * TODO 5 (moyen) : calculer et enregistrer l'empreinte SHA-256 du fichier.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Object ajouter(@PathVariable("candidatureId") UUID candidatureId,
                          @RequestParam("type") String type,
                          @RequestParam("fichier") MultipartFile fichier) { throw pasFait(); }

    /** TODO 2 : retirer une pièce (rôle candidat). 409 CANDIDATURE_NON_MODIFIABLE hors brouillon (TODO 3). */
    @DeleteMapping("/{pieceId}")
    public Object retirer(@PathVariable("candidatureId") UUID candidatureId, @PathVariable("pieceId") UUID pieceId) { throw pasFait(); }

    /** TODO 2 : télécharger le contenu d'une pièce (rôles candidat et agent), dans son format. */
    @GetMapping("/{pieceId}/contenu")
    public Object contenu(@PathVariable("candidatureId") UUID candidatureId, @PathVariable("pieceId") UUID pieceId) { throw pasFait(); }
}
