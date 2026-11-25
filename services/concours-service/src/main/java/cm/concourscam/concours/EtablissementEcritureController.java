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

/** Création et modification des établissements (rôle agent). La lecture est dans EtablissementController. */
@RestController
public class EtablissementEcritureController {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEPHONE = Pattern.compile("^\\+237[26][0-9]{8}$");
    private static final Pattern URL = Pattern.compile("^https?://\\S+$");

    private final JdbcClient db;

    EtablissementEcritureController(JdbcClient db) { this.db = db; }

    /** POST /api/etablissements : 201 + Location, 409 DOUBLON si même nom dans la même ville. */
    @PostMapping("/api/etablissements")
    public ResponseEntity<Dto.Etablissement> creer(@RequestBody Dto.Etablissement e) {
        Referentiels.exigerAgent();
        valider(e);
        verifierDoublon(e, null);

        UUID id = db.sql("""
                INSERT INTO etablissement (nom, sigle, type, region, ville, adresse, email, telephone, site_web)
                VALUES (:nom, :sigle, :type, :region, :ville, :adresse, :email, :telephone, :siteWeb)
                RETURNING id
                """)
                .params(champs(e))
                .query((rs, i) -> rs.getObject(1, UUID.class))
                .single();

        return ResponseEntity.created(URI.create("/api/etablissements/" + id)).body(lire(id));
    }

    /** PUT /api/etablissements/{id} : remplace toutes les informations modifiables. */
    @PutMapping("/api/etablissements/{etablissementId}")
    public Dto.Etablissement modifier(@PathVariable UUID etablissementId, @RequestBody Dto.Etablissement e) {
        Referentiels.exigerAgent();
        lire(etablissementId);   // 404 si absent
        valider(e);
        verifierDoublon(e, etablissementId);

        Map<String, Object> p = champs(e);
        p.put("id", etablissementId);
        db.sql("""
                UPDATE etablissement
                   SET nom = :nom, sigle = :sigle, type = :type, region = :region, ville = :ville,
                       adresse = :adresse, email = :email, telephone = :telephone, site_web = :siteWeb
                 WHERE id = :id
                """)
                .params(p)
                .update();
        return lire(etablissementId);
    }

    private static void valider(Dto.Etablissement e) {
        new Validation()
                .requis("nom", e.nom(), 2, 200)
                .optionnel("sigle", e.sigle(), 20)
                .valeur("type", e.type(), Referentiels.TYPES)
                .valeur("region", e.region(), Referentiels.REGIONS)
                .requis("ville", e.ville(), 1, 100)
                .optionnel("adresse", e.adresse(), 300)
                .optionnel("email", e.email(), 200)
                .motif("email", e.email(), EMAIL, "Adresse e-mail invalide.")
                .motif("telephone", e.telephone(), TELEPHONE,
                        "Format : +237, puis 2 ou 6, puis 8 chiffres, sans espace.")
                .optionnel("siteWeb", e.siteWeb(), 300)
                .motif("siteWeb", e.siteWeb(), URL, "Adresse web invalide (http:// ou https://).")
                .lever();
    }

    /** Un autre établissement a-t-il le même nom dans la même ville ? (« sauf » : celui qu'on modifie) */
    private void verifierDoublon(Dto.Etablissement e, UUID sauf) {
        long n = db.sql("""
                SELECT count(*) FROM etablissement
                 WHERE lower(nom) = lower(:nom) AND lower(ville) = lower(:ville)
                   AND (CAST(:sauf AS UUID) IS NULL OR id <> :sauf)
                """)
                .param("nom", e.nom().trim())
                .param("ville", e.ville().trim())
                .param("sauf", sauf)
                .query(Long.class).single();
        if (n > 0) {
            throw ApiException.conflit("DOUBLON", "Un établissement du même nom existe déjà dans cette ville.");
        }
    }

    private static Map<String, Object> champs(Dto.Etablissement e) {
        Map<String, Object> p = new HashMap<>();   // HashMap : Map.of refuse les valeurs null
        p.put("nom", e.nom().trim());
        p.put("sigle", Validation.nettoyer(e.sigle()));
        p.put("type", e.type());
        p.put("region", e.region());
        p.put("ville", e.ville().trim());
        p.put("adresse", Validation.nettoyer(e.adresse()));
        p.put("email", Validation.nettoyer(e.email()));
        p.put("telephone", Validation.nettoyer(e.telephone()));
        p.put("siteWeb", Validation.nettoyer(e.siteWeb()));
        return p;
    }

    private Dto.Etablissement lire(UUID id) {
        return db.sql(EtablissementController.COLONNES + "WHERE id = :id")
                .param("id", id)
                .query(EtablissementController::mapper)
                .optional()
                .orElseThrow(() -> ApiException.introuvable("Aucun établissement ne correspond à cet identifiant."));
    }
}
