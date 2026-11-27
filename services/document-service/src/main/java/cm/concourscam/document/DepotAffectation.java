package cm.concourscam.document;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Affectations connues grâce à candidat.affecte. */
@Repository
class DepotAffectation {

    record Affectation(UUID candidatureId, String numero, UUID candidatId, UUID concoursId,
                       String centre, String salle, int numeroPlace, OffsetDateTime dateEpreuve) {}

    private final JdbcClient jdbc;

    DepotAffectation(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Un message reçu deux fois ne crée pas de doublon. */
    void enregistrer(Affectation a) {
        jdbc.sql("""
                INSERT INTO affectation (candidature_id, numero, candidat_id, concours_id,
                                         centre, salle, numero_place, date_epreuve)
                VALUES (:id, :numero, :candidat, :concours, :centre, :salle, :place, :date)
                ON CONFLICT (candidature_id) DO UPDATE SET
                    centre = EXCLUDED.centre, salle = EXCLUDED.salle,
                    numero_place = EXCLUDED.numero_place, date_epreuve = EXCLUDED.date_epreuve
                """)
                .param("id", a.candidatureId()).param("numero", a.numero())
                .param("candidat", a.candidatId()).param("concours", a.concoursId())
                .param("centre", a.centre()).param("salle", a.salle())
                .param("place", a.numeroPlace()).param("date", a.dateEpreuve())
                .update();
    }

    Optional<Affectation> trouver(UUID candidatureId) {
        return jdbc.sql("SELECT * FROM affectation WHERE candidature_id = :id")
                .param("id", candidatureId)
                .query((rs, i) -> new Affectation(
                        rs.getObject("candidature_id", UUID.class), rs.getString("numero"),
                        rs.getObject("candidat_id", UUID.class), rs.getObject("concours_id", UUID.class),
                        rs.getString("centre"), rs.getString("salle"), rs.getInt("numero_place"),
                        rs.getObject("date_epreuve", OffsetDateTime.class)))
                .optional();
    }
}
