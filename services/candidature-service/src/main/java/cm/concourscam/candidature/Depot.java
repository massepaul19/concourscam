package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.*;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Toutes les requêtes SQL du service. */
@Repository
class Depot {

    private static final Map<String, String> TRI = Map.of(
            "dateSoumission", "c.date_soumission",
            "numero", "c.numero",
            "nom", "cd.nom");

    private static final String SELECT_CANDIDATURE = """
            SELECT c.id, c.numero, c.statut, c.candidat_id, c.concours_id, c.concours_intitule, c.concours_session,
                   c.etablissement_id, c.etablissement_nom, c.etablissement_sigle, c.frais_inscription,
                   c.filiere_id, c.filiere_code, c.filiere_intitule, c.date_creation, c.date_soumission, c.motif_rejet,
                   cd.nom, cd.prenoms, cd.date_naissance, cd.diplome, cd.serie
            FROM candidature c JOIN candidat cd ON cd.id = c.candidat_id
            """;

    private static final RowMapper<Candidat> CANDIDAT = (rs, i) -> new Candidat(
            uuid(rs, "id"), rs.getString("email"), rs.getString("nom"), rs.getString("prenoms"),
            rs.getObject("date_naissance", LocalDate.class), rs.getString("lieu_naissance"),
            rs.getString("sexe"), rs.getString("nationalite"), rs.getString("telephone"),
            rs.getString("diplome"), rs.getString("serie"),
            rs.getObject("annee_obtention_diplome", Integer.class),
            Referentiels.cm(rs.getObject("date_creation", OffsetDateTime.class)),
            Referentiels.cm(rs.getObject("date_modification", OffsetDateTime.class)));

    private static final RowMapper<Candidature> DETAIL = (rs, i) -> new Candidature(
            uuid(rs, "id"), rs.getString("numero"), rs.getString("statut"), resume(rs),
            new ConcoursReference(uuid(rs, "concours_id"), rs.getString("concours_intitule"),
                    rs.getString("concours_session"),
                    new EtablissementResume(uuid(rs, "etablissement_id"), rs.getString("etablissement_nom"),
                            rs.getString("etablissement_sigle")),
                    rs.getObject("frais_inscription", Integer.class)),
            filiere(rs), List.of(), Referentiels.manquantes(List.of()),
            Referentiels.cm(rs.getObject("date_creation", OffsetDateTime.class)),
            Referentiels.cm(rs.getObject("date_soumission", OffsetDateTime.class)),
            rs.getString("motif_rejet"));

    private static final RowMapper<CandidatureResume> RESUME = (rs, i) -> new CandidatureResume(
            uuid(rs, "id"), rs.getString("numero"), rs.getString("statut"), resume(rs),
            new ConcoursCourt(uuid(rs, "concours_id"), rs.getString("concours_intitule"),
                    rs.getString("concours_session")),
            filiere(rs), Referentiels.manquantes(List.of()),
            Referentiels.cm(rs.getObject("date_soumission", OffsetDateTime.class)));

    private final JdbcClient jdbc;

    private final ClientDocument documents;

    Depot(JdbcClient jdbc, ClientDocument documents) {
        this.documents = documents;
        this.jdbc = jdbc;
    }

    // ---------- profil du candidat ----------

    Optional<Candidat> candidat(UUID id) {
        return jdbc.sql("SELECT * FROM candidat WHERE id = :id").param("id", id).query(CANDIDAT).optional();
    }

    void enregistrerCandidat(UUID id, String email, Candidat c) {
        jdbc.sql("""
                INSERT INTO candidat (id, email, nom, prenoms, date_naissance, lieu_naissance, sexe, nationalite,
                                      telephone, diplome, serie, annee_obtention_diplome)
                VALUES (:id, :email, :nom, :prenoms, :naissance, :lieu, :sexe, :nationalite,
                        :telephone, :diplome, :serie, :annee)
                ON CONFLICT (id) DO UPDATE SET
                    email = EXCLUDED.email, nom = EXCLUDED.nom, prenoms = EXCLUDED.prenoms,
                    date_naissance = EXCLUDED.date_naissance, lieu_naissance = EXCLUDED.lieu_naissance,
                    sexe = EXCLUDED.sexe, nationalite = EXCLUDED.nationalite, telephone = EXCLUDED.telephone,
                    diplome = EXCLUDED.diplome, serie = EXCLUDED.serie,
                    annee_obtention_diplome = EXCLUDED.annee_obtention_diplome,
                    date_modification = now()
                """)
                .param("id", id)
                .param("email", email)
                .param("nom", Validation.nettoyer(c.nom()))
                .param("prenoms", Validation.nettoyer(c.prenoms()))
                .param("naissance", c.dateNaissance())
                .param("lieu", Validation.nettoyer(c.lieuNaissance()))
                .param("sexe", c.sexe())
                .param("nationalite", Validation.nettoyer(c.nationalite()))
                .param("telephone", Validation.nettoyer(c.telephone()))
                .param("diplome", c.diplome())
                .param("serie", Validation.nettoyer(c.serie()))
                .param("annee", c.anneeObtentionDiplome())
                .update();
    }

    // ---------- candidatures ----------

    boolean existe(UUID candidatId, UUID concoursId) {
        Long n = jdbc.sql("SELECT count(*) FROM candidature WHERE candidat_id = :c AND concours_id = :k")
                .param("c", candidatId).param("k", concoursId).query(Long.class).single();
        return n > 0;
    }

    /** Crée un brouillon. Les infos du concours sont copiées : concours-service reste le propriétaire des données. */
    UUID creer(UUID candidatId, ConcoursDistant concours, FiliereDistante filiere) {
        UUID id = UUID.randomUUID();
        long seq = jdbc.sql("SELECT nextval('seq_candidature')").query(Long.class).single();
        String numero = "CC-" + concours.session() + "-" + String.format("%06d", seq);
        jdbc.sql("""
                INSERT INTO candidature (id, numero, candidat_id, concours_id, concours_intitule, concours_session,
                                         etablissement_id, etablissement_nom, etablissement_sigle, frais_inscription,
                                         filiere_id, filiere_code, filiere_intitule)
                VALUES (:id, :numero, :candidat, :concours, :intitule, :session,
                        :etab, :etabNom, :etabSigle, :frais, :filiere, :code, :filiereIntitule)
                """)
                .param("id", id).param("numero", numero).param("candidat", candidatId)
                .param("concours", concours.id()).param("intitule", concours.intitule())
                .param("session", concours.session())
                .param("etab", concours.etablissement().id())
                .param("etabNom", concours.etablissement().nom())
                .param("etabSigle", concours.etablissement().sigle())
                .param("frais", concours.fraisInscription() == null ? 0 : concours.fraisInscription())
                .param("filiere", filiere.filiereId()).param("code", filiere.code())
                .param("filiereIntitule", filiere.intitule())
                .update();
        return id;
    }

    Optional<Candidature> trouver(UUID id) {
        return jdbc.sql(SELECT_CANDIDATURE + " WHERE c.id = :id").param("id", id)
                .query(DETAIL).optional()
                .map(c -> c.avecPieces(documents.pieces(List.of(id)).getOrDefault(id, List.of())));
    }

    List<CandidatureResume> mesCandidatures(UUID candidatId) {
        return completer(jdbc.sql(SELECT_CANDIDATURE + " WHERE c.candidat_id = :id ORDER BY c.date_creation DESC")
                .param("id", candidatId).query(RESUME).list());
    }

    /** Candidatures soumises d'un concours, pour les agents. */
    Pagination.PageReponse<CandidatureResume> lister(UUID concoursId, UUID filiereId, String motif,
                                                     String sort, int page, int size) {
        String tri = Pagination.tri(sort, TRI, "dateSoumission,desc");
        StringBuilder where = new StringBuilder(" WHERE c.concours_id = :concours AND c.statut = 'SOUMISE'");
        Map<String, Object> p = new HashMap<>();
        p.put("concours", concoursId);
        if (filiereId != null) {
            where.append(" AND c.filiere_id = :filiere");
            p.put("filiere", filiereId);
        }
        if (motif != null) {
            where.append(" AND (cd.nom ILIKE :q OR cd.prenoms ILIKE :q OR c.numero ILIKE :q)");
            p.put("q", motif);
        }
        long total = jdbc.sql("SELECT count(*) FROM candidature c JOIN candidat cd ON cd.id = c.candidat_id" + where)
                .params(p).query(Long.class).single();
        List<CandidatureResume> liste = jdbc.sql(SELECT_CANDIDATURE + where
                        + " ORDER BY " + tri + ", c.id LIMIT :limit OFFSET :offset")
                .params(p).param("limit", size).param("offset", (long) page * size)
                .query(RESUME).list();
        return Pagination.page(completer(liste), page, size, total);
    }

    void changerFiliere(UUID id, FiliereDistante f) {
        jdbc.sql("UPDATE candidature SET filiere_id = :f, filiere_code = :code, filiere_intitule = :intitule WHERE id = :id")
                .param("f", f.filiereId()).param("code", f.code()).param("intitule", f.intitule())
                .param("id", id).update();
    }

    /** Renvoie 0 si la candidature n'était plus en BROUILLON. */
    int soumettre(UUID id) {
        return jdbc.sql("UPDATE candidature SET statut = 'SOUMISE', date_soumission = now() "
                        + "WHERE id = :id AND statut = 'BROUILLON'")
                .param("id", id).update();
    }

    void fixerCentre(UUID id, UUID centreId) {
        jdbc.sql("UPDATE candidature SET centre_id = :centre WHERE id = :id")
                .param("centre", centreId).param("id", id).update();
    }

    /** Change le statut si le dossier est encore dans l'un des statuts de départ ; renvoie 0 sinon. */
    int decider(UUID id, String nouveauStatut, String motif, List<String> depart) {
        return jdbc.sql("UPDATE candidature SET statut = :nouveau, motif_rejet = :motif, date_decision = now() "
                        + "WHERE id = :id AND statut IN (:depart)")
                .param("nouveau", nouveauStatut).param("motif", motif)
                .param("id", id).param("depart", depart).update();
    }

    record DonneesEvenement(UUID candidatId, UUID concoursId, UUID centreId, UUID filiereId) {}

    DonneesEvenement donneesEvenement(UUID id) {
        return jdbc.sql("SELECT candidat_id, concours_id, centre_id, filiere_id FROM candidature WHERE id = :id")
                .param("id", id).query(DonneesEvenement.class).single();
    }

    /** paiement.confirme : SOUMISE devient PAYEE. Renvoie 0 si le dossier n'est pas SOUMISE (message rejoué). */
    int marquerPayee(UUID id) {
        return jdbc.sql("UPDATE candidature SET statut = 'PAYEE' WHERE id = :id AND statut = 'SOUMISE'")
                .param("id", id).update();
    }

    java.time.OffsetDateTime dateDecision(UUID id) {
        return jdbc.sql("SELECT date_decision FROM candidature WHERE id = :id")
                .param("id", id).query(java.time.OffsetDateTime.class).single();
    }

    /** piecesManquantes d'une liste, avec un seul appel à document-service. */
    private List<CandidatureResume> completer(List<CandidatureResume> liste) {
        var parDossier = documents.pieces(liste.stream().map(CandidatureResume::id).toList());
        return liste.stream().map(c -> c.avecPieces(parDossier.getOrDefault(c.id(), List.of()))).toList();
    }

    // ---------- lecture des lignes ----------

    private static UUID uuid(ResultSet rs, String colonne) throws SQLException {
        return rs.getObject(colonne, UUID.class);
    }

    private static CandidatResume resume(ResultSet rs) throws SQLException {
        return new CandidatResume(uuid(rs, "candidat_id"), rs.getString("nom"), rs.getString("prenoms"),
                rs.getObject("date_naissance", LocalDate.class), rs.getString("diplome"), rs.getString("serie"));
    }

    private static FiliereReference filiere(ResultSet rs) throws SQLException {
        return new FiliereReference(uuid(rs, "filiere_id"), rs.getString("filiere_code"),
                rs.getString("filiere_intitule"));
    }
}
