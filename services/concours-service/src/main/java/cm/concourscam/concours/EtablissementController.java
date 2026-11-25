package cm.concourscam.concours;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EtablissementController {

    record Etablissement(long id, String code, String nom, String ville, String type) {}

    private final JdbcClient db;

    EtablissementController(JdbcClient db) { this.db = db; }

    @GetMapping("/api/etablissements")
    public List<Etablissement> liste() {
        return db.sql("SELECT id, code, nom, ville, type FROM etablissement ORDER BY id")
                .query((rs, i) -> new Etablissement(rs.getLong("id"), rs.getString("code"),
                        rs.getString("nom"), rs.getString("ville"), rs.getString("type")))
                .list();
    }
}
