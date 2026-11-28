package cm.concourscam.document;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Toutes les requêtes SQL du service. */
@Repository
class Depot {

    record Piece(UUID id, String type, String nomFichier, String typeMime, long taille,
                 OffsetDateTime dateAjout, boolean normalisee) {}

    record Doublon(UUID pieceId, UUID candidatureId, String numero,
                   UUID autreCandidatureId, String autreNumero, String type) {}

    private static final String SELECT_PIECE =
            "SELECT id, type, nom_fichier, type_mime, taille, date_ajout, normalisee FROM piece ";

    private static final RowMapper<Piece> PIECE = (rs, i) -> new Piece(
            rs.getObject("id", UUID.class), rs.getString("type"), rs.getString("nom_fichier"),
            rs.getString("type_mime"), rs.getLong("taille"),
            rs.getObject("date_ajout", OffsetDateTime.class).withOffsetSameInstant(ZoneOffset.ofHours(1)),
            rs.getBoolean("normalisee"));

    private final JdbcClient jdbc;

    Depot(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Piece> pieces(UUID candidatureId) {
        return jdbc.sql(SELECT_PIECE + "WHERE candidature_id = :c ORDER BY date_ajout, id")
                .param("c", candidatureId).query(PIECE).list();
    }

    record PieceDeCandidature(UUID candidatureId, UUID id, String type, String nomFichier, String typeMime,
                              long taille, OffsetDateTime dateAjout, boolean normalisee) {}

    /** candidatId : ses propres pièces. agent : celles de l'établissement (etab null = pas de filtre). */
    List<PieceDeCandidature> piecesVisibles(List<UUID> ids, UUID candidatId, boolean agent, String etab) {
        return jdbc.sql("""
                SELECT candidature_id, id, type, nom_fichier, type_mime, taille, date_ajout, normalisee
                FROM piece
                WHERE candidature_id IN (:ids)
                  AND (candidat_id::text = CAST(:candidat AS text)
                       OR (:agent AND (CAST(:etab AS text) IS NULL OR etablissement_id::text = :etab)))
                ORDER BY candidature_id, date_ajout, id
                """)
                .param("ids", ids)
                .param("candidat", candidatId == null ? null : candidatId.toString())
                .param("agent", agent).param("etab", etab)
                .query((rs, i) -> {
                    Piece x = PIECE.mapRow(rs, i);
                    return new PieceDeCandidature(rs.getObject("candidature_id", UUID.class), x.id(), x.type(),
                            x.nomFichier(), x.typeMime(), x.taille(), x.dateAjout(), x.normalisee());
                })
                .list();
    }

    Optional<Piece> piece(UUID candidatureId, UUID pieceId) {
        return jdbc.sql(SELECT_PIECE + "WHERE id = :id AND candidature_id = :c")
                .param("id", pieceId).param("c", candidatureId).query(PIECE).optional();
    }

    long compter(UUID candidatureId, String type) {
        return jdbc.sql("SELECT count(*) FROM piece WHERE candidature_id = :c AND type = :t")
                .param("c", candidatureId).param("t", type).query(Long.class).single();
    }

    /** Pour un type autre que AUTRE, remplace l'ancienne pièce et renvoie son identifiant. */
    @Transactional
    Optional<UUID> ajouter(ClientCandidature.Dossier d, UUID pieceId, String type, String nomFichier,
                           String typeMime, long taille, String empreinte, boolean normalisee) {
        Optional<UUID> ancienne = Optional.empty();
        if (!"AUTRE".equals(type)) {
            ancienne = jdbc.sql("DELETE FROM piece WHERE candidature_id = :c AND type = :t RETURNING id")
                    .param("c", d.id()).param("t", type).query(UUID.class).optional();
        }
        jdbc.sql("""
                INSERT INTO piece (id, candidature_id, candidat_id, concours_id, etablissement_id, numero,
                                   type, nom_fichier, type_mime, taille, empreinte, normalisee)
                VALUES (:id, :c, :candidat, :concours, :etab, :numero, :type, :nom, :mime, :taille, :empreinte, :normalisee)
                """)
                .param("id", pieceId).param("c", d.id()).param("candidat", d.candidat().id())
                .param("concours", d.concours().id()).param("etab", d.concours().etablissement().id())
                .param("numero", d.numero()).param("type", type).param("nom", nomFichier)
                .param("mime", typeMime).param("taille", taille).param("empreinte", empreinte).param("normalisee", normalisee)
                .update();
        return ancienne;
    }

    void supprimer(UUID pieceId) {
        jdbc.sql("DELETE FROM piece WHERE id = :id").param("id", pieceId).update();
    }

    /** Une ligne par paire. etablissementId null = pas de filtre (développement). */
    List<Doublon> doublons(UUID concoursId, String etablissementId) {
        return jdbc.sql("""
                SELECT p.id AS piece_id, p.candidature_id, p.numero,
                       q.candidature_id AS autre_id, q.numero AS autre_numero, p.type
                FROM piece p
                JOIN piece q ON q.empreinte = p.empreinte AND q.type = p.type
                            AND q.concours_id = p.concours_id AND q.candidat_id <> p.candidat_id
                            AND p.candidature_id < q.candidature_id
                WHERE p.concours_id = :concours
                  AND (CAST(:etab AS text) IS NULL OR p.etablissement_id::text = :etab)
                ORDER BY p.numero, autre_numero
                """)
                .param("concours", concoursId).param("etab", etablissementId)
                .query((rs, i) -> new Doublon(rs.getObject("piece_id", UUID.class),
                        rs.getObject("candidature_id", UUID.class), rs.getString("numero"),
                        rs.getObject("autre_id", UUID.class), rs.getString("autre_numero"),
                        rs.getString("type")))
                .list();
    }
}
