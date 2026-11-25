package cm.concourscam.concours;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FiliereController {

    static final String COLONNES = "SELECT id, etablissement_id, code, intitule, description FROM filiere ";

    private final JdbcClient db;

    FiliereController(JdbcClient db) { this.db = db; }

    static Dto.Filiere mapper(ResultSet rs, int i) throws SQLException {
        return new Dto.Filiere(rs.getObject("id", UUID.class), rs.getObject("etablissement_id", UUID.class),
                rs.getString("code"), rs.getString("intitule"), rs.getString("description"));
    }

    /** GET /api/filieres/{filiereId} */
    @GetMapping("/api/filieres/{filiereId}")
    public Dto.Filiere detail(@PathVariable UUID filiereId) {
        return db.sql(COLONNES + "WHERE id = :id")
                .param("id", filiereId)
                .query(FiliereController::mapper)
                .optional()
                .orElseThrow(() -> ApiException.introuvable("Aucune filière ne correspond à cet identifiant."));
    }
}
