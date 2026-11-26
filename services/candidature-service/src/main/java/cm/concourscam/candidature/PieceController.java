package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.Candidature;
import cm.concourscam.candidature.Dto.Piece;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import org.apache.tika.Tika;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Pièces justificatives d'une candidature. */
@RestController
@RequestMapping("/api/candidatures/{candidatureId}/pieces")
class PieceController {

    private static final Tika TIKA = new Tika();

    private final Acces acces;
    private final Depot depot;
    private final Stockage stockage;

    PieceController(Acces acces, Depot depot, Stockage stockage) {
        this.acces = acces;
        this.depot = depot;
        this.stockage = stockage;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<Piece> ajouter(@PathVariable("candidatureId") UUID candidatureId,
                                  @RequestParam("type") String type,
                                  @RequestParam("fichier") MultipartFile fichier) throws IOException {
        Candidature c = acces.posseder(candidatureId, Utilisateur.courant());
        Acces.brouillon(c);
        new Validation().valeur("type", type, Referentiels.TYPES_PIECE).lever();
        if (fichier.isEmpty()) throw ApiException.invalide("fichier", "Le fichier est vide.");
        if (fichier.getSize() > Referentiels.TAILLE_MAX) {
            throw ApiException.requeteInvalide("FICHIER_TROP_GROS", "Le fichier dépasse 5 Mo.");
        }
        byte[] donnees = fichier.getBytes();
        String mime = TIKA.detect(donnees);                       // d'après le contenu, pas le nom
        if (!Referentiels.FORMATS.contains(mime)) {
            throw ApiException.requeteInvalide("FORMAT_NON_ACCEPTE", "Formats acceptés : PDF, JPEG, PNG.");
        }
        if ("AUTRE".equals(type) && depot.compterPieces(candidatureId, "AUTRE") >= Referentiels.MAX_AUTRES) {
            throw ApiException.requeteInvalide("TROP_DE_PIECES", "Cinq pièces de type AUTRE au maximum.");
        }

        UUID pieceId = UUID.randomUUID();
        stockage.enregistrer(Stockage.cle(candidatureId, pieceId), donnees, mime);
        Optional<UUID> ancienne;
        try {
            ancienne = depot.ajouterPiece(candidatureId, pieceId, type, nomSur(fichier.getOriginalFilename()),
                    mime, donnees.length);
        } catch (RuntimeException e) {
            stockage.supprimer(Stockage.cle(candidatureId, pieceId));
            throw e;
        }
        ancienne.ifPresent(a -> stockage.supprimer(Stockage.cle(candidatureId, a)));
        return ResponseEntity
                .created(URI.create("/api/candidatures/" + candidatureId + "/pieces/" + pieceId))
                .body(depot.piece(pieceId));
    }

    @DeleteMapping("/{pieceId}")
    ResponseEntity<Void> retirer(@PathVariable("candidatureId") UUID candidatureId,
                                 @PathVariable("pieceId") UUID pieceId) {
        Candidature c = acces.posseder(candidatureId, Utilisateur.courant());
        Acces.brouillon(c);
        trouverPiece(c, pieceId);
        depot.supprimerPiece(pieceId);
        stockage.supprimer(Stockage.cle(candidatureId, pieceId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{pieceId}/contenu")
    ResponseEntity<byte[]> contenu(@PathVariable("candidatureId") UUID candidatureId,
                                   @PathVariable("pieceId") UUID pieceId) {
        Candidature c = acces.lire(candidatureId, Utilisateur.courant());
        Piece p = trouverPiece(c, pieceId);
        byte[] donnees = stockage.lire(Stockage.cle(candidatureId, pieceId));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(p.typeMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(p.nomFichier(), StandardCharsets.UTF_8).build().toString())
                .body(donnees);
    }

    private static Piece trouverPiece(Candidature c, UUID pieceId) {
        return c.pieces().stream().filter(p -> p.id().equals(pieceId)).findFirst()
                .orElseThrow(() -> ApiException.introuvable("Aucune pièce ne correspond à cet identifiant."));
    }

    /** Nom de fichier sans dossier, 200 caractères au maximum. */
    private static String nomSur(String original) {
        String n = original == null ? "" : original.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1).trim();
        if (n.isEmpty()) n = "fichier";
        return n.length() > 200 ? n.substring(0, 200) : n;
    }
}
