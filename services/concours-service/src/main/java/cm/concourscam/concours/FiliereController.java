package cm.concourscam.concours;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FiliereController {

    record Filiere(long id, String etablissement, String nom, String niveau, int places) {}

    private final JdbcClient db;

    FiliereController(JdbcClient db) { this.db = db; }

    /** GET /api/filieres?etablissement=ENSPY (le filtre est facultatif) */
    @GetMapping("/api/filieres")
    public List<Filiere> liste(@RequestParam(required = false) String etablissement) {
        return db.sql("""
                SELECT f.id, e.code AS etablissement, f.nom, f.niveau, f.places
                FROM filiere f
                JOIN etablissement e ON e.id = f.etablissement_id
                WHERE (CAST(:etab AS VARCHAR) IS NULL OR e.code = :etab)
                ORDER BY f.id
                """)
                .param("etab", etablissement)
                .query((rs, i) -> new Filiere(rs.getLong("id"), rs.getString("etablissement"),
                        rs.getString("nom"), rs.getString("niveau"), rs.getInt("places")))
                .list();
    }
}
