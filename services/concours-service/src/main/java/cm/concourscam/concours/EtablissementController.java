package cm.concourscam.concours;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EtablissementController {

    private static final Map<String, String> TRIS = Map.of("nom", "nom", "sigle", "sigle", "ville", "ville",
            "region", "region", "type", "type", "dateCreation", "date_creation");

    private static final String COLONNES = "SELECT id, nom, sigle, type, region, ville, adresse, email, "
            + "telephone, site_web, date_creation FROM etablissement ";

    private static final String FILTRES = """
            WHERE (CAST(:region AS VARCHAR) IS NULL OR region = :region)
              AND (CAST(:type AS VARCHAR) IS NULL OR type = :type)
              AND (CAST(:motif AS VARCHAR) IS NULL OR nom ILIKE :motif OR sigle ILIKE :motif OR ville ILIKE :motif)
            """;

    private final JdbcClient db;

    EtablissementController(JdbcClient db) { this.db = db; }

    private static Dto.Etablissement mapper(ResultSet rs, int i) throws SQLException {
        return new Dto.Etablissement(rs.getObject("id", UUID.class), rs.getString("nom"), rs.getString("sigle"),
                rs.getString("type"), rs.getString("region"), rs.getString("ville"), rs.getString("adresse"),
                rs.getString("email"), rs.getString("telephone"), rs.getString("site_web"),
                Dto.cm(rs.getObject("date_creation", OffsetDateTime.class)));
    }

    /** GET /api/etablissements?region=&type=&q=&page=&size=&sort= */
    @GetMapping("/api/etablissements")
    public Pagination.PageReponse<Dto.Etablissement> liste(
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {

        Referentiels.verifier("region", region, Referentiels.REGIONS);
        Referentiels.verifier("type", type, Referentiels.TYPES);
        Pagination.verifier(page, size);
        String tri = Pagination.tri(sort, TRIS, "nom,asc");

        Map<String, Object> p = new HashMap<>();
        p.put("region", region);
        p.put("type", type);
        p.put("motif", Pagination.motif(q));
        p.put("size", size);
        p.put("offset", (long) page * size);

        long total = db.sql("SELECT count(*) FROM etablissement " + FILTRES).params(p)
                .query(Long.class).single();
        List<Dto.Etablissement> contenu = db
                .sql(COLONNES + FILTRES + " ORDER BY " + tri + ", id LIMIT :size OFFSET :offset")
                .params(p).query(EtablissementController::mapper).list();
        return Pagination.page(contenu, page, size, total);
    }

    /** GET /api/etablissements/{etablissementId} */
    @GetMapping("/api/etablissements/{etablissementId}")
    public Dto.Etablissement detail(@PathVariable UUID etablissementId) {
        return db.sql(COLONNES + "WHERE id = :id")
                .param("id", etablissementId)
                .query(EtablissementController::mapper)
                .optional()
                .orElseThrow(() -> ApiException.introuvable("Aucun établissement ne correspond à cet identifiant."));
    }

    /** GET /api/etablissements/{etablissementId}/filieres */
    @GetMapping("/api/etablissements/{etablissementId}/filieres")
    public List<Dto.Filiere> filieres(@PathVariable UUID etablissementId) {
        detail(etablissementId);   // 404 si l'établissement n'existe pas
        return db.sql(FiliereController.COLONNES + "WHERE etablissement_id = :id ORDER BY intitule")
                .param("id", etablissementId)
                .query(FiliereController::mapper)
                .list();
    }
}
