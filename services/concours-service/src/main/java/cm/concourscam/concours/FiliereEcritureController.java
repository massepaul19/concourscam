package cm.concourscam.concours;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Création et modification des filières (rôle agent). La lecture est dans FiliereController. */
@RestController
public class FiliereEcritureController {

    private static final Pattern CODE = Pattern.compile("^[A-Z0-9_-]{2,20}$");

    private final JdbcClient db;

    FiliereEcritureController(JdbcClient db) { this.db = db; }

    /** POST /api/etablissements/{id}/filieres : 201 + Location, 404 si l'établissement n'existe pas. */
    @PostMapping("/api/etablissements/{etablissementId}/filieres")
    public ResponseEntity<Dto.Filiere> creer(@PathVariable UUID etablissementId, @RequestBody Dto.Filiere f) {
        Referentiels.exigerAgent();
        long existe = db.sql("SELECT count(*) FROM etablissement WHERE id = :id")
                .param("id", etablissementId).query(Long.class).single();
        if (existe == 0) {
            throw ApiException.introuvable("Aucun établissement ne correspond à cet identifiant.");
        }
        valider(f);
        verifierDoublon(etablissementId, f.code().trim(), null);

        Map<String, Object> p = champs(f);
        p.put("etab", etablissementId);
        UUID id = db.sql("""
                INSERT INTO filiere (etablissement_id, code, intitule, description)
                VALUES (:etab, :code, :intitule, :description)
                RETURNING id
                """)
                .params(p)
                .query((rs, i) -> rs.getObject(1, UUID.class))
                .single();
        return ResponseEntity.created(URI.create("/api/filieres/" + id)).body(lire(id));
    }

    /** PUT /api/filieres/{id} : remplace code, intitulé et description. */
    @PutMapping("/api/filieres/{filiereId}")
    public Dto.Filiere modifier(@PathVariable UUID filiereId, @RequestBody Dto.Filiere f) {
        Referentiels.exigerAgent();
        Dto.Filiere actuelle = lire(filiereId);   // 404 si absente
        valider(f);
        verifierDoublon(actuelle.etablissementId(), f.code().trim(), filiereId);

        Map<String, Object> p = champs(f);
        p.put("id", filiereId);
        db.sql("UPDATE filiere SET code = :code, intitule = :intitule, description = :description WHERE id = :id")
                .params(p)
                .update();
        return lire(filiereId);
    }

    private static void valider(Dto.Filiere f) {
        new Validation()
                .requis("code", f.code(), 1, 20)
                .motif("code", f.code(), CODE, "Majuscules, chiffres, _ et - uniquement, 2 à 20 caractères.")
                .requis("intitule", f.intitule(), 2, 200)
                .optionnel("description", f.description(), 2000)
                .lever();
    }

    /** Le code est-il déjà pris par une autre filière du même établissement ? */
    private void verifierDoublon(UUID etablissementId, String code, UUID sauf) {
        long n = db.sql("""
                SELECT count(*) FROM filiere
                 WHERE etablissement_id = :etab AND code = :code
                   AND (CAST(:sauf AS UUID) IS NULL OR id <> :sauf)
                """)
                .param("etab", etablissementId)
                .param("code", code)
                .param("sauf", sauf)
                .query(Long.class).single();
        if (n > 0) {
            throw ApiException.conflit("DOUBLON", "Ce code existe déjà dans cet établissement.");
        }
    }

    private static Map<String, Object> champs(Dto.Filiere f) {
        Map<String, Object> p = new HashMap<>();
        p.put("code", f.code().trim());
        p.put("intitule", f.intitule().trim());
        p.put("description", Validation.nettoyer(f.description()));
        return p;
    }

    private Dto.Filiere lire(UUID id) {
        return db.sql(FiliereController.COLONNES + "WHERE id = :id")
                .param("id", id)
                .query(FiliereController::mapper)
                .optional()
                .orElseThrow(() -> ApiException.introuvable("Aucune filière ne correspond à cet identifiant."));
    }
}
