package cm.concourscam.document;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.apache.tika.Tika;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Pièces justificatives. Contrat : contracts/openapi/document-service.yaml. */
@RestController
@RequestMapping("/api/candidatures/{candidatureId}/pieces")
public class PieceController {

    private static final Tika TIKA = new Tika();
    private static final Set<String> TYPES = Set.of("ACTE_NAISSANCE", "DIPLOME", "PHOTO_IDENTITE", "CNI",
            "RELEVE_NOTES", "AUTRE");
    private static final Set<String> FORMATS = Set.of("application/pdf", "image/jpeg", "image/png");
    private static final long TAILLE_MAX = 5L * 1024 * 1024;
    private static final int MAX_AUTRES = 5;

    private final ClientCandidature candidatures;
    private final Depot depot;
    private final Stockage stockage;

    PieceController(ClientCandidature candidatures, Depot depot, Stockage stockage) {
        this.candidatures = candidatures;
        this.depot = depot;
        this.stockage = stockage;
    }

    @GetMapping
    List<Depot.Piece> lister(@PathVariable("candidatureId") UUID candidatureId,
                             @RequestHeader("Authorization") String jeton) {
        candidatures.lire(candidatureId, jeton);
        return depot.pieces(candidatureId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<Depot.Piece> ajouter(@PathVariable("candidatureId") UUID candidatureId,
                                        @RequestParam("type") String type,
                                        @RequestParam("fichier") MultipartFile fichier,
                                        @RequestHeader("Authorization") String jeton) throws IOException {
        ClientCandidature.Dossier d = modifiable(candidatureId, jeton);
        if (!TYPES.contains(type)) throw ApiException.invalide("type", "Valeur invalide.");
        if (fichier.isEmpty()) throw ApiException.invalide("fichier", "Le fichier est vide.");
        if (fichier.getSize() > TAILLE_MAX) {
            throw ApiException.requeteInvalide("FICHIER_TROP_GROS", "Le fichier dépasse 5 Mo.");
        }
        byte[] donnees = fichier.getBytes();
        String mime = TIKA.detect(donnees);   // d'après le contenu, pas le nom
        if (!FORMATS.contains(mime)) {
            throw ApiException.requeteInvalide("FORMAT_NON_ACCEPTE", "Formats acceptés : PDF, JPEG, PNG.");
        }
        if ("AUTRE".equals(type) && depot.compter(candidatureId, type) >= MAX_AUTRES) {
            throw ApiException.requeteInvalide("TROP_DE_PIECES", "Cinq pièces de type AUTRE au maximum.");
        }
        if ("PHOTO_IDENTITE".equals(type)) {
            if (!mime.startsWith("image/")) {
                throw ApiException.requeteInvalide("PHOTO_INUTILISABLE", "La photo doit être une image JPEG ou PNG.");
            }
            donnees = NormalisateurPhoto.normaliser(donnees);
            mime = "image/jpeg";
        }

        UUID pieceId = UUID.randomUUID();
        stockage.enregistrer(Stockage.cle(candidatureId, pieceId), donnees, mime);
        Optional<UUID> ancienne;
        try {
            ancienne = depot.ajouter(d, pieceId, type, nomSur(fichier.getOriginalFilename()), mime,
                    donnees.length, empreinte(donnees), "PHOTO_IDENTITE".equals(type));
        } catch (RuntimeException e) {
            stockage.supprimer(Stockage.cle(candidatureId, pieceId));
            throw e;
        }
        ancienne.ifPresent(a -> stockage.supprimer(Stockage.cle(candidatureId, a)));
        return ResponseEntity
                .created(URI.create("/api/candidatures/" + candidatureId + "/pieces/" + pieceId))
                .body(trouver(candidatureId, pieceId));
    }

    @DeleteMapping("/{pieceId}")
    ResponseEntity<Void> retirer(@PathVariable("candidatureId") UUID candidatureId,
                                 @PathVariable("pieceId") UUID pieceId,
                                 @RequestHeader("Authorization") String jeton) {
        modifiable(candidatureId, jeton);
        trouver(candidatureId, pieceId);
        depot.supprimer(pieceId);
        stockage.supprimer(Stockage.cle(candidatureId, pieceId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{pieceId}/contenu")
    ResponseEntity<byte[]> contenu(@PathVariable("candidatureId") UUID candidatureId,
                                   @PathVariable("pieceId") UUID pieceId,
                                   @RequestHeader("Authorization") String jeton) {
        candidatures.lire(candidatureId, jeton);
        Depot.Piece p = trouver(candidatureId, pieceId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(p.typeMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(p.nomFichier(), StandardCharsets.UTF_8).build().toString())
                .body(stockage.lire(Stockage.cle(candidatureId, pieceId)));
    }

    /** Écriture : seulement le candidat propriétaire, dossier en BROUILLON. */
    private ClientCandidature.Dossier modifiable(UUID candidatureId, String jeton) {
        Utilisateur u = Utilisateur.courant();
        u.exiger("candidat");
        ClientCandidature.Dossier d = candidatures.lire(candidatureId, jeton);
        if (!d.candidat().id().equals(u.uuid())) {
            throw ApiException.introuvable("Aucune candidature ne correspond à cet identifiant.");
        }
        if (!"BROUILLON".equals(d.statut())) {
            throw ApiException.conflit("CANDIDATURE_NON_MODIFIABLE", "Cette candidature n'est plus modifiable.");
        }
        return d;
    }

    private Depot.Piece trouver(UUID candidatureId, UUID pieceId) {
        return depot.piece(candidatureId, pieceId)
                .orElseThrow(() -> ApiException.introuvable("Aucune pièce ne correspond à cet identifiant."));
    }

    private static String empreinte(byte[] donnees) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(donnees));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String nomSur(String original) {
        String n = original == null ? "" : original.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1).trim();
        if (n.isEmpty()) n = "fichier";
        return n.length() > 200 ? n.substring(0, 200) : n;
    }
}
