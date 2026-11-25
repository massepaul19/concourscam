package cm.concourscam.concours;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ConcoursController {

    record Concours(long id, String nom, String etablissement, String filiere,
                    int annee, String dateCloture, String dateEpreuve,
                    int fraisInscription, String statut) {}

    private final JdbcClient db;

    ConcoursController(JdbcClient db) { this.db = db; }

    /** GET /api/concours?statut=OUVERT (le filtre est facultatif) */
    @GetMapping("/api/concours")
    public List<Concours> liste(@RequestParam(required = false) String statut) {
        return db.sql("""
                SELECT c.id, c.nom, e.code AS etablissement, f.nom AS filiere,
                       c.annee, c.date_cloture::text AS date_cloture,
                       c.date_epreuve::text AS date_epreuve,
                       c.frais_inscription, c.statut
                FROM concours c
                JOIN etablissement e ON e.id = c.etablissement_id
                JOIN filiere f ON f.id = c.filiere_id
                WHERE (CAST(:statut AS VARCHAR) IS NULL OR c.statut = :statut)
                ORDER BY c.date_cloture, c.id
                """)
                .param("statut", statut)
                .query((rs, i) -> new Concours(rs.getLong("id"), rs.getString("nom"),
                        rs.getString("etablissement"), rs.getString("filiere"),
                        rs.getInt("annee"), rs.getString("date_cloture"),
                        rs.getString("date_epreuve"), rs.getInt("frais_inscription"),
                        rs.getString("statut")))
                .list();
    }
}
