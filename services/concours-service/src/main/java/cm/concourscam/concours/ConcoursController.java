package cm.concourscam.concours;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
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
public class ConcoursController {

    private static final Map<String, String> TRIS = Map.of("intitule", "c.intitule", "session", "c.session",
            "statut", "c.statut", "fraisInscription", "c.frais_inscription",
            "clotureInscriptions", "c.cloture_inscriptions", "etablissement", "e.nom");

    /** Calculé par le serveur : publié, et l'instant présent est dans la période d'inscription. */
    private static final String OUVERTES =
            "(c.statut = 'PUBLIE' AND now() BETWEEN c.ouverture_inscriptions AND c.cloture_inscriptions)";

    private static final String DE = "FROM concours c JOIN etablissement e ON e.id = c.etablissement_id ";

    private static final String FILTRES = """
            WHERE (:agent OR c.statut <> 'BROUILLON')
              AND (CAST(:statut AS VARCHAR) IS NULL OR c.statut = :statut)
              AND (CAST(:etabId AS UUID) IS NULL OR c.etablissement_id = :etabId)
              AND (CAST(:region AS VARCHAR) IS NULL OR e.region = :region)
              AND (CAST(:session AS VARCHAR) IS NULL OR c.session = :session)
              AND (CAST(:motif AS VARCHAR) IS NULL OR c.intitule ILIKE :motif OR e.nom ILIKE :motif)
              AND (NOT :ouvertes OR """ + OUVERTES + ")\n";

    private final JdbcClient db;

    ConcoursController(JdbcClient db) { this.db = db; }

    /** GET /api/concours?inscriptionsOuvertes=&etablissementId=&region=&session=&statut=&q=&page=&size=&sort= */
    @GetMapping("/api/concours")
    public Pagination.PageReponse<Dto.ConcoursResume> liste(
            @RequestParam(required = false) Boolean inscriptionsOuvertes,
            @RequestParam(required = false) UUID etablissementId,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String session,
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {

        Referentiels.verifier("region", region, Referentiels.REGIONS);
        Referentiels.verifier("statut", statut, Referentiels.STATUTS);
        if ("BROUILLON".equals(statut) && !Referentiels.estAgent()) {
            throw ApiException.invalide("statut", "BROUILLON n'est accepté que pour un agent.");
        }
        Pagination.verifier(page, size);
        String tri = Pagination.tri(sort, TRIS, "clotureInscriptions,asc");

        Map<String, Object> p = new HashMap<>();
        p.put("agent", Referentiels.estAgent());
        p.put("statut", statut);
        p.put("etabId", etablissementId);
        p.put("region", region);
        p.put("session", session);
        p.put("motif", Pagination.motif(q));
        p.put("ouvertes", Boolean.TRUE.equals(inscriptionsOuvertes));
        p.put("size", size);
        p.put("offset", (long) page * size);

        long total = db.sql("SELECT count(*) " + DE + FILTRES).params(p).query(Long.class).single();

        List<Dto.ConcoursResume> contenu = db.sql("""
                SELECT c.id, c.intitule, c.session, c.frais_inscription, c.statut, c.cloture_inscriptions,
                       e.id AS etab_id, e.nom AS etab_nom, e.sigle AS etab_sigle,
                """ + OUVERTES + """
                        AS inscriptions_ouvertes,
                       (SELECT COALESCE(SUM(fo.nombre_places), 0) FROM filiere_offerte fo
                         WHERE fo.concours_id = c.id) AS total_places
                """ + DE + FILTRES + " ORDER BY " + tri + ", c.id LIMIT :size OFFSET :offset")
                .params(p)
                .query((rs, i) -> new Dto.ConcoursResume(rs.getObject("id", UUID.class),
                        rs.getString("intitule"), rs.getString("session"),
                        new Dto.EtablissementResume(rs.getObject("etab_id", UUID.class),
                                rs.getString("etab_nom"), rs.getString("etab_sigle")),
                        rs.getString("statut"), rs.getBoolean("inscriptions_ouvertes"),
                        rs.getInt("frais_inscription"),
                        Dto.cm(rs.getObject("cloture_inscriptions", OffsetDateTime.class)),
                        rs.getInt("total_places")))
                .list();
        return Pagination.page(contenu, page, size, total);
    }

    /** GET /api/concours/{concoursId} : 404 si absent, ou brouillon pour un non-agent. */
    @GetMapping("/api/concours/{concoursId}")
    public Dto.Concours detail(@PathVariable UUID concoursId) {
        Dto.Concours base = db.sql("SELECT c.*, e.nom AS etab_nom, e.sigle AS etab_sigle, " + OUVERTES
                        + " AS inscriptions_ouvertes " + DE
                        + "WHERE c.id = :id AND (:agent OR c.statut <> 'BROUILLON')")
                .param("id", concoursId)
                .param("agent", Referentiels.estAgent())
                .query((rs, i) -> new Dto.Concours(rs.getObject("id", UUID.class),
                        new Dto.EtablissementResume(rs.getObject("etablissement_id", UUID.class),
                                rs.getString("etab_nom"), rs.getString("etab_sigle")),
                        rs.getString("intitule"), rs.getString("description"), rs.getString("session"),
                        rs.getInt("frais_inscription"), rs.getString("statut"),
                        rs.getBoolean("inscriptions_ouvertes"),
                        new Dto.Calendrier(
                                Dto.cm(rs.getObject("ouverture_inscriptions", OffsetDateTime.class)),
                                Dto.cm(rs.getObject("cloture_inscriptions", OffsetDateTime.class)),
                                rs.getObject("debut_epreuves", LocalDate.class),
                                rs.getObject("fin_epreuves", LocalDate.class),
                                Dto.cm(rs.getObject("publication_resultats", OffsetDateTime.class))),
                        List.of(), List.of(),
                        Dto.cm(rs.getObject("date_creation", OffsetDateTime.class)),
                        Dto.cm(rs.getObject("date_modification", OffsetDateTime.class))))
                .optional()
                .orElseThrow(() -> ApiException.introuvable("Aucun concours ne correspond à cet identifiant."));

        List<Dto.RegleEligibilite> regles = db.sql("""
                SELECT type, age_min, age_max, date_reference_age, diplomes_acceptes, series_acceptees
                FROM regle_eligibilite WHERE concours_id = :id ORDER BY type, id
                """)
                .param("id", concoursId)
                .query((rs, i) -> new Dto.RegleEligibilite(rs.getString("type"),
                        rs.getObject("age_min", Integer.class), rs.getObject("age_max", Integer.class),
                        rs.getObject("date_reference_age", LocalDate.class),
                        tableau(rs, "diplomes_acceptes"), tableau(rs, "series_acceptees")))
                .list();

        List<Dto.FiliereOfferte> filieres = db.sql("""
                SELECT f.id, f.code, f.intitule, fo.nombre_places
                FROM filiere_offerte fo JOIN filiere f ON f.id = fo.filiere_id
                WHERE fo.concours_id = :id ORDER BY f.intitule
                """)
                .param("id", concoursId)
                .query((rs, i) -> new Dto.FiliereOfferte(rs.getObject("id", UUID.class),
                        rs.getInt("nombre_places"), rs.getString("code"), rs.getString("intitule")))
                .list();

        return base.avec(regles, filieres);
    }

    private static List<String> tableau(ResultSet rs, String colonne) throws SQLException {
        Array a = rs.getArray(colonne);
        return a == null ? null : List.of((String[]) a.getArray());
    }
}
