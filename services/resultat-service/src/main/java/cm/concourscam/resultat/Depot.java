package cm.concourscam.resultat;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Toutes les requêtes SQL du service. */
@Repository
class Depot {

    record Resultat(String numeroCandidature, UUID concoursId, String decision, UUID filiereId,
                    int rang, BigDecimal moyenne, Integer rangListeAttente) {}

    record Publication(UUID concoursId, String statut, Integer nombreResultats, OffsetDateTime publieLe) {}

    private static final RowMapper<Publication> PUBLICATION = (rs, i) -> new Publication(
            rs.getObject("concours_id", UUID.class), rs.getString("statut"), rs.getInt("nombre_resultats"),
            Optional.ofNullable(rs.getObject("publie_le", OffsetDateTime.class))
                    .map(d -> d.withOffsetSameInstant(ZoneOffset.ofHours(1))).orElse(null));

    private final JdbcClient jdbc;

    Depot(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Publication> publication(UUID concoursId) {
        return jdbc.sql("SELECT concours_id, statut, nombre_resultats, publie_le FROM publication WHERE concours_id = :c")
                .param("c", concoursId).query(PUBLICATION).optional();
    }

    Optional<Resultat> resultat(UUID concoursId, String numero) {
        return jdbc.sql("""
                SELECT numero, concours_id, decision, filiere_id, rang, moyenne, rang_liste_attente
                FROM resultat WHERE concours_id = :c AND numero = :n
                """)
                .param("c", concoursId).param("n", numero)
                .query((rs, i) -> new Resultat(rs.getString("numero"), rs.getObject("concours_id", UUID.class),
                        rs.getString("decision"), rs.getObject("filiere_id", UUID.class), rs.getInt("rang"),
                        rs.getBigDecimal("moyenne"), rs.getObject("rang_liste_attente", Integer.class)))
                .optional();
    }

    /** Passe de PRET à PUBLIE d'un seul coup : vide si le concours n'est pas PRET. */
    Optional<Publication> publier(UUID concoursId) {
        return jdbc.sql("""
                UPDATE publication SET statut = 'PUBLIE', publie_le = now()
                WHERE concours_id = :c AND statut = 'PRET'
                RETURNING concours_id, statut, nombre_resultats, publie_le
                """)
                .param("c", concoursId).query(PUBLICATION).optional();
    }
}
