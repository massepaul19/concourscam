package cm.concourscam.concours;

import java.net.URI;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Création, modification et changements d'état des concours (rôle agent). La lecture est dans ConcoursController. */
@RestController
public class ConcoursEcritureController {

    private static final Set<String> TYPES_REGLE = Set.of("AGE", "DIPLOME", "SERIE_BAC");
    private static final Set<String> DIPLOMES = Set.of("BEPC", "PROBATOIRE", "BACCALAUREAT",
            "GCE_ADVANCED_LEVEL", "BTS", "DUT", "LICENCE", "MASTER");

    /** Corps de POST et PUT /api/concours (schéma ConcoursSaisie du contrat). */
    public record ConcoursSaisie(UUID etablissementId, String intitule, String description, String session,
                                 Integer fraisInscription, Dto.Calendrier calendrier,
                                 List<Dto.RegleEligibilite> regles, List<Dto.FiliereOfferte> filieres) {}

    private final JdbcClient db;
    private final ConcoursController lecture;

    ConcoursEcritureController(JdbcClient db, ConcoursController lecture) {
        this.db = db;
        this.lecture = lecture;
    }

    // ---------- POST /api/concours ----------

    @PostMapping("/api/concours")
    @Transactional
    public ResponseEntity<Dto.Concours> creer(@RequestBody ConcoursSaisie s) {
        Referentiels.exigerAgent();
        valider(s);
        verifierEtablissementEtFilieres(s);

        UUID id = db.sql("""
                INSERT INTO concours (etablissement_id, intitule, description, session, frais_inscription,
                       ouverture_inscriptions, cloture_inscriptions, debut_epreuves, fin_epreuves,
                       publication_resultats)
                VALUES (:etab, :intitule, :description, :session, :frais, :ouv, :clo, :debut, :fin, :pub)
                RETURNING id
                """)
                .params(champs(s))
                .query((rs, i) -> rs.getObject(1, UUID.class))
                .single();
        ecrireListes(id, s);
        return ResponseEntity.created(URI.create("/api/concours/" + id)).body(lecture.detail(id));
    }

    // ---------- PUT /api/concours/{id} ----------

    @PutMapping("/api/concours/{concoursId}")
    @Transactional
    public Dto.Concours modifier(@PathVariable UUID concoursId, @RequestBody ConcoursSaisie s) {
        Referentiels.exigerAgent();
        if (!"BROUILLON".equals(statut(concoursId))) {
            throw ApiException.conflit("CONCOURS_NON_MODIFIABLE",
                    "Ce concours n'est plus modifiable car il n'est plus en brouillon.");
        }
        valider(s);
        verifierEtablissementEtFilieres(s);

        Map<String, Object> p = champs(s);
        p.put("id", concoursId);
        db.sql("""
                UPDATE concours
                   SET etablissement_id = :etab, intitule = :intitule, description = :description,
                       session = :session, frais_inscription = :frais,
                       ouverture_inscriptions = :ouv, cloture_inscriptions = :clo,
                       debut_epreuves = :debut, fin_epreuves = :fin, publication_resultats = :pub,
                       date_modification = now()
                 WHERE id = :id
                """)
                .params(p)
                .update();
        db.sql("DELETE FROM regle_eligibilite WHERE concours_id = :id").param("id", concoursId).update();
        db.sql("DELETE FROM filiere_offerte WHERE concours_id = :id").param("id", concoursId).update();
        ecrireListes(concoursId, s);
        return lecture.detail(concoursId);
    }

    // ---------- PUT /api/concours/{id}/calendrier ----------

    @PutMapping("/api/concours/{concoursId}/calendrier")
    @Transactional
    public Dto.Concours calendrier(@PathVariable UUID concoursId, @RequestBody Dto.Calendrier c) {
        Referentiels.exigerAgent();
        if ("CLOTURE".equals(statut(concoursId))) {
            throw ApiException.conflit("CONCOURS_NON_MODIFIABLE",
                    "Ce concours est clôturé : son calendrier n'est plus modifiable.");
        }
        Validation v = new Validation();
        champsCalendrier(v, c);
        v.lever();
        verifierOrdre(c);

        db.sql("""
                UPDATE concours
                   SET ouverture_inscriptions = :ouv, cloture_inscriptions = :clo, debut_epreuves = :debut,
                       fin_epreuves = :fin, publication_resultats = :pub, date_modification = now()
                 WHERE id = :id
                """)
                .params(calendrierParams(c, concoursId))
                .update();
        return lecture.detail(concoursId);
    }

    // ---------- POST /api/concours/{id}/publication ----------

    @PostMapping("/api/concours/{concoursId}/publication")
    @Transactional
    public Dto.Concours publier(@PathVariable UUID concoursId) {
        Referentiels.exigerAgent();
        if (!"BROUILLON".equals(statut(concoursId))) {
            throw ApiException.conflit("CONCOURS_NON_MODIFIABLE",
                    "Ce concours n'est pas en brouillon : il ne peut pas être publié.");
        }
        Dto.Calendrier c = db.sql("""
                SELECT ouverture_inscriptions, cloture_inscriptions, debut_epreuves, fin_epreuves,
                       publication_resultats FROM concours WHERE id = :id
                """)
                .param("id", concoursId)
                .query((rs, i) -> new Dto.Calendrier(
                        rs.getObject("ouverture_inscriptions", OffsetDateTime.class),
                        rs.getObject("cloture_inscriptions", OffsetDateTime.class),
                        rs.getObject("debut_epreuves", LocalDate.class),
                        rs.getObject("fin_epreuves", LocalDate.class),
                        rs.getObject("publication_resultats", OffsetDateTime.class)))
                .single();
        String probleme = problemeOrdre(c);
        if (probleme != null) {
            throw ApiException.conflit("CONCOURS_INCOMPLET", "Le calendrier n'est pas valide : " + probleme);
        }
        long filieres = db.sql("SELECT count(*) FROM filiere_offerte WHERE concours_id = :id")
                .param("id", concoursId).query(Long.class).single();
        if (filieres == 0) {
            throw ApiException.conflit("CONCOURS_INCOMPLET", "Il faut au moins une filière offerte avec des places.");
        }
        changerStatut(concoursId, "PUBLIE");
        return lecture.detail(concoursId);
    }

    // ---------- POST /api/concours/{id}/cloture ----------

    @PostMapping("/api/concours/{concoursId}/cloture")
    @Transactional
    public Dto.Concours cloturer(@PathVariable UUID concoursId) {
        Referentiels.exigerAgent();
        if (!"PUBLIE".equals(statut(concoursId))) {
            throw ApiException.conflit("ETAT_INVALIDE", "Seul un concours publié peut être clôturé.");
        }
        changerStatut(concoursId, "CLOTURE");
        return lecture.detail(concoursId);
    }

    // ---------- Validation ----------

    private static void valider(ConcoursSaisie s) {
        Validation v = new Validation()
                .si(s.etablissementId() == null, "etablissementId", "Obligatoire.")
                .requis("intitule", s.intitule(), 3, 250)
                .optionnel("description", s.description(), 5000)
                .requis("session", s.session(), 1, 20)
                .si(s.fraisInscription() == null || s.fraisInscription() < 0,
                        "fraisInscription", "Entier supérieur ou égal à 0, obligatoire.");
        champsCalendrier(v, s.calendrier());

        List<Dto.RegleEligibilite> regles = orVide(s.regles());
        for (int i = 0; i < regles.size(); i++) {
            regle(v, "regles[" + i + "]", regles.get(i));
        }

        Set<UUID> vues = new HashSet<>();
        List<Dto.FiliereOfferte> filieres = orVide(s.filieres());
        for (int i = 0; i < filieres.size(); i++) {
            String c = "filieres[" + i + "]";
            Dto.FiliereOfferte f = filieres.get(i);
            if (f == null) { v.si(true, c, "Obligatoire."); continue; }
            v.si(f.filiereId() == null, c + ".filiereId", "Obligatoire.")
                    .si(f.nombrePlaces() < 1, c + ".nombrePlaces", "Doit être supérieur ou égal à 1.")
                    .si(f.filiereId() != null && !vues.add(f.filiereId()), c + ".filiereId", "Filière en double.");
        }
        v.lever();
        if (s.calendrier() != null) verifierOrdre(s.calendrier());
    }

    private static void champsCalendrier(Validation v, Dto.Calendrier c) {
        if (c == null) { v.si(true, "calendrier", "Obligatoire."); return; }
        v.si(c.ouvertureInscriptions() == null, "calendrier.ouvertureInscriptions", "Obligatoire.")
                .si(c.clotureInscriptions() == null, "calendrier.clotureInscriptions", "Obligatoire.")
                .si(c.debutEpreuves() == null, "calendrier.debutEpreuves", "Obligatoire.")
                .si(c.finEpreuves() == null, "calendrier.finEpreuves", "Obligatoire.");
    }

    private static void regle(Validation v, String c, Dto.RegleEligibilite r) {
        if (r == null) { v.si(true, c, "Obligatoire."); return; }
        v.valeur(c + ".type", r.type(), TYPES_REGLE)
                .si(r.ageMin() != null && (r.ageMin() < 0 || r.ageMin() > 100), c + ".ageMin", "Entre 0 et 100.")
                .si(r.ageMax() != null && (r.ageMax() < 0 || r.ageMax() > 100), c + ".ageMax", "Entre 0 et 100.")
                .si(r.ageMin() != null && r.ageMax() != null && r.ageMin() > r.ageMax(),
                        c + ".ageMin", "Doit être inférieur ou égal à ageMax.");
        if ("AGE".equals(r.type())) {
            v.si(r.dateReferenceAge() == null, c + ".dateReferenceAge", "Obligatoire pour une règle AGE.")
                    .si(r.ageMin() == null && r.ageMax() == null, c + ".ageMin",
                            "ageMin et/ou ageMax obligatoire pour une règle AGE.");
        }
        List<String> diplomes = r.diplomesAcceptes();
        if ("DIPLOME".equals(r.type())) {
            v.si(diplomes == null || diplomes.isEmpty(), c + ".diplomesAcceptes", "Au moins un diplôme.");
        }
        if (diplomes != null) {
            for (String d : diplomes) {
                v.si(d == null || !DIPLOMES.contains(d), c + ".diplomesAcceptes", "Diplôme inconnu : " + d + ".");
            }
        }
        List<String> series = r.seriesAcceptees();
        if ("SERIE_BAC".equals(r.type())) {
            v.si(series == null || series.isEmpty(), c + ".seriesAcceptees", "Au moins une série.");
        }
        if (series != null) {
            for (String x : series) {
                v.si(x == null || x.isBlank() || x.length() > 10 || x.contains(","),
                        c + ".seriesAcceptees", "Série invalide (1 à 10 caractères, sans virgule).");
            }
        }
    }

    /** ouverture < clôture < début <= fin < publication. Renvoie null si l'ordre est bon. */
    private static String problemeOrdre(Dto.Calendrier c) {
        if (!c.ouvertureInscriptions().isBefore(c.clotureInscriptions())) {
            return "ouvertureInscriptions doit être antérieure à clotureInscriptions.";
        }
        if (!Dto.cm(c.clotureInscriptions()).toLocalDate().isBefore(c.debutEpreuves())) {
            return "clotureInscriptions doit être antérieure à debutEpreuves.";
        }
        if (c.debutEpreuves().isAfter(c.finEpreuves())) {
            return "debutEpreuves doit être antérieure ou égale à finEpreuves.";
        }
        if (c.publicationResultats() != null
                && !c.finEpreuves().isBefore(Dto.cm(c.publicationResultats()).toLocalDate())) {
            return "finEpreuves doit être antérieure à publicationResultats.";
        }
        return null;
    }

    private static void verifierOrdre(Dto.Calendrier c) {
        String probleme = problemeOrdre(c);
        if (probleme != null) throw refus400("CALENDRIER_INVALIDE", probleme);
    }

    private static ApiException refus400(String code, String detail) {
        return new ApiException(400, code, "Requête invalide", detail, null);
    }

    /** 404 si l'établissement n'existe pas ; 400 FILIERE_INVALIDE si une filière n'est pas la sienne. */
    private void verifierEtablissementEtFilieres(ConcoursSaisie s) {
        long n = db.sql("SELECT count(*) FROM etablissement WHERE id = :id")
                .param("id", s.etablissementId()).query(Long.class).single();
        if (n == 0) throw ApiException.introuvable("Aucun établissement ne correspond à cet identifiant.");
        for (Dto.FiliereOfferte f : orVide(s.filieres())) {
            long ok = db.sql("SELECT count(*) FROM filiere WHERE id = :f AND etablissement_id = :e")
                    .param("f", f.filiereId()).param("e", s.etablissementId()).query(Long.class).single();
            if (ok == 0) {
                throw refus400("FILIERE_INVALIDE",
                        "La filière " + f.filiereId() + " n'appartient pas à l'établissement du concours.");
            }
        }
    }

    // ---------- Accès à la base ----------

    private String statut(UUID id) {
        return db.sql("SELECT statut FROM concours WHERE id = :id")
                .param("id", id)
                .query(String.class)
                .optional()
                .orElseThrow(() -> ApiException.introuvable("Aucun concours ne correspond à cet identifiant."));
    }

    private void changerStatut(UUID id, String statut) {
        db.sql("UPDATE concours SET statut = :statut, date_modification = now() WHERE id = :id")
                .param("statut", statut).param("id", id).update();
    }

    private static Map<String, Object> calendrierParams(Dto.Calendrier c, UUID id) {
        Map<String, Object> p = new HashMap<>();   // HashMap : Map.of refuse les valeurs null
        p.put("ouv", c.ouvertureInscriptions());
        p.put("clo", c.clotureInscriptions());
        p.put("debut", c.debutEpreuves());
        p.put("fin", c.finEpreuves());
        p.put("pub", c.publicationResultats());
        if (id != null) p.put("id", id);
        return p;
    }

    private static Map<String, Object> champs(ConcoursSaisie s) {
        Map<String, Object> p = calendrierParams(s.calendrier(), null);
        p.put("etab", s.etablissementId());
        p.put("intitule", s.intitule().trim());
        p.put("description", Validation.nettoyer(s.description()));
        p.put("session", s.session().trim());
        p.put("frais", s.fraisInscription());
        return p;
    }

    /** Écrit les règles et les filières offertes (les anciennes ont déjà été supprimées pour un PUT). */
    private void ecrireListes(UUID id, ConcoursSaisie s) {
        for (Dto.RegleEligibilite r : orVide(s.regles())) {
            Map<String, Object> p = new HashMap<>();
            p.put("c", id);
            p.put("type", r.type());
            p.put("ageMin", r.ageMin());
            p.put("ageMax", r.ageMax());
            p.put("dateRef", r.dateReferenceAge());
            p.put("dip", liste(r.diplomesAcceptes()));
            p.put("ser", liste(r.seriesAcceptees()));
            db.sql("""
                    INSERT INTO regle_eligibilite (concours_id, type, age_min, age_max, date_reference_age,
                           diplomes_acceptes, series_acceptees)
                    VALUES (:c, :type, :ageMin, :ageMax, :dateRef,
                            string_to_array(CAST(:dip AS TEXT), ','), string_to_array(CAST(:ser AS TEXT), ','))
                    """)
                    .params(p)
                    .update();
        }
        for (Dto.FiliereOfferte f : orVide(s.filieres())) {
            db.sql("INSERT INTO filiere_offerte (concours_id, filiere_id, nombre_places) VALUES (:c, :f, :n)")
                    .param("c", id).param("f", f.filiereId()).param("n", f.nombrePlaces())
                    .update();
        }
    }

    private static String liste(List<String> l) {
        return (l == null || l.isEmpty()) ? null : String.join(",", l);
    }

    private static <T> List<T> orVide(List<T> l) {
        return l == null ? List.of() : l;
    }
}
