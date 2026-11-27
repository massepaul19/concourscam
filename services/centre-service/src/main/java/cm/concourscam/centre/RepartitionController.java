package cm.concourscam.centre;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Répartition des candidats validés, affectations et présences. Contrat : contracts/openapi/centre-service.yaml. */
@RestController
@RequestMapping("/api/centres")
public class RepartitionController {

    record RepartitionReq(OffsetDateTime dateEpreuve) {}
    record Resume(int affectes, int dejaAffectes) {}
    record Valide(UUID candidatureId, UUID candidatId, String numero, UUID centreId) {}
    record SalleLibre(UUID id, String nom, int capacite, int occupees) {}
    record Placement(Valide valide, UUID salleId, int place) {}
    record Affectation(UUID candidatureId, String numero, UUID concoursId, String centre, String salle,
                       int numeroPlace, OffsetDateTime dateEpreuve, boolean present) {}
    record PageAffectations(List<Affectation> content, int page, int size, long totalElements, int totalPages) {}
    record PresenceReq(UUID candidatureId) {}

    private static final String SELECT_AFFECTATION = """
            SELECT a.candidature_id, a.numero, a.concours_id, c.nom AS centre, s.nom AS salle,
                   a.place AS numero_place, a.date_epreuve, (p.id IS NOT NULL AND p.present) AS present
            FROM affectation a
            JOIN salle s ON s.id = a.salle_id
            JOIN centre c ON c.id = s.centre_id
            LEFT JOIN presence p ON p.affectation_id = a.id
            """;

    private final JdbcClient jdbc;

    private final PublicateurKafka kafka;

    RepartitionController(JdbcClient jdbc, PublicateurKafka kafka) { this.jdbc = jdbc; this.kafka = kafka; }

    private static ResponseStatusException pasFait() {
        return new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "À faire");
    }

    /**
     * TODO 7 (difficile) : répartir les candidats validés (rôle agent), centre choisi puis salle.
     * Écrire les tests d'abord : capacité jamais dépassée, centre respecté, relance sans déplacer les déjà placés.
     * 409 CAPACITE_INSUFFISANTE : rien n'est affecté. Réponse : { affectes, dejaAffectes }.
     */
    @PostMapping("/concours/{concoursId}/repartition")
    @Transactional
    public Resume repartir(@PathVariable("concoursId") UUID concoursId, @RequestBody RepartitionReq corps) {
        Utilisateur.courant().exiger("agent");
        new Validation().si(corps == null || corps.dateEpreuve() == null, "dateEpreuve", "Obligatoire.").lever();

        int deja = jdbc.sql("SELECT count(*) FROM affectation WHERE concours_id = :c")
                .param("c", concoursId).query(Integer.class).single();

        // Les validés pas encore placés, regroupés par centre choisi, dans l'ordre de leur numéro.
        List<Valide> aPlacer = jdbc.sql("""
                SELECT v.candidature_id, v.candidat_id, v.numero, v.centre_id FROM candidat_valide v
                WHERE v.concours_id = :c
                  AND NOT EXISTS (SELECT 1 FROM affectation a WHERE a.candidature_id = v.candidature_id)
                ORDER BY v.centre_id, v.numero""")
                .param("c", concoursId).query(Valide.class).list();
        Map<UUID, List<Valide>> parCentre = new LinkedHashMap<>();
        for (Valide v : aPlacer) parCentre.computeIfAbsent(v.centreId(), k -> new ArrayList<>()).add(v);

        // 1. On calcule tout le plan en mémoire : si une capacité manque, rien n'est écrit.
        List<Placement> plan = new ArrayList<>();
        List<String> manques = new ArrayList<>();
        for (Map.Entry<UUID, List<Valide>> e : parCentre.entrySet()) {
            List<Valide> liste = e.getValue();
            List<SalleLibre> salles = jdbc.sql("""
                    SELECT s.id, s.nom, s.capacite, coalesce(max(a.place), 0) AS occupees
                    FROM salle s LEFT JOIN affectation a ON a.salle_id = s.id AND a.concours_id = :c
                    WHERE s.centre_id = :centre GROUP BY s.id ORDER BY s.nom""")
                    .param("c", concoursId).param("centre", e.getKey()).query(SalleLibre.class).list();
            int i = 0;
            for (SalleLibre s : salles) {
                int libres = s.capacite() - s.occupees();
                for (int p = 1; p <= libres && i < liste.size(); p++, i++) {
                    plan.add(new Placement(liste.get(i), s.id(), s.occupees() + p));
                }
            }
            if (i < liste.size()) {
                String nom = jdbc.sql("SELECT nom FROM centre WHERE id = :id").param("id", e.getKey())
                        .query(String.class).optional().orElse(e.getKey().toString());
                manques.add((liste.size() - i) + " candidat(s) sans place à " + nom);
            }
        }
        if (!manques.isEmpty()) {
            throw ApiException.conflit("CAPACITE_INSUFFISANTE",
                    "Capacité insuffisante, rien n'a été affecté : " + String.join(" ; ", manques) + ".");
        }

        // 2. Tout passe : on écrit.
        for (Placement p : plan) {
            jdbc.sql("""
                    INSERT INTO affectation(concours_id, candidat_id, candidature_id, numero, salle_id, place, date_epreuve)
                    VALUES (:c, :candidat, :candidature, :numero, :salle, :place, :date)""")
                    .param("c", concoursId).param("candidat", p.valide().candidatId())
                    .param("candidature", p.valide().candidatureId()).param("numero", p.valide().numero())
                    .param("salle", p.salleId()).param("place", p.place()).param("date", corps.dateEpreuve())
                    .update();
        }
        // Publication après la validation de la transaction : jamais d'événement pour une répartition annulée.
        List<Placement> publies = List.copyOf(plan);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { publierAffectations(concoursId, publies); }
        });
        return new Resume(plan.size(), deja);
    }

    private void publierAffectations(UUID concoursId, List<Placement> places) {
        for (Placement p : places) {
            try {
                Affectation a = jdbc.sql(SELECT_AFFECTATION + " WHERE a.candidature_id = :c")
                        .param("c", p.valide().candidatureId()).query(Affectation.class).single();
                kafka.publier("candidat.affecte", a.candidatureId().toString(), PublicateurKafka.donnees(
                        "candidatureId", a.candidatureId(), "numero", a.numero(),
                        "candidatId", p.valide().candidatId(), "concoursId", concoursId,
                        "centre", a.centre(), "salle", a.salle(),
                        "numeroPlace", a.numeroPlace(), "dateEpreuve", a.dateEpreuve()));
            } catch (RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger(RepartitionController.class)
                        .warn("candidat.affecte non publié pour {} : {}", p.valide().candidatureId(), e.toString());
            }
        }
    }

    /** TODO 9 (moyen) : lister les affectations d'un concours, paginé (rôle agent). Paramètres page et taille. */
    @GetMapping("/concours/{concoursId}/affectations")
    public PageAffectations affectations(@PathVariable("concoursId") UUID concoursId,
                               @RequestParam(name = "page", defaultValue = "0") int page,
                               @RequestParam(name = "size", defaultValue = "20") int size) {
        Utilisateur.courant().exiger("agent");
        new Validation().si(page < 0, "page", "Doit être positif.")
                .si(size < 1 || size > 100, "size", "Entre 1 et 100.").lever();
        long total = jdbc.sql("SELECT count(*) FROM affectation WHERE concours_id = :c")
                .param("c", concoursId).query(Long.class).single();
        List<Affectation> contenu = jdbc.sql(SELECT_AFFECTATION
                        + " WHERE a.concours_id = :c ORDER BY a.numero LIMIT :size OFFSET :decalage")
                .param("c", concoursId).param("size", size).param("decalage", (long) page * size)
                .query(Affectation.class).list();
        return new PageAffectations(contenu, page, size, total, (int) Math.ceil((double) total / size));
    }

    /** TODO 9 : les affectations du candidat connecté (rôle candidat). */
    @GetMapping("/affectations/moi")
    public List<Affectation> mesAffectations() {
        Utilisateur u = Utilisateur.courant();
        u.exiger("candidat");
        return jdbc.sql(SELECT_AFFECTATION + " WHERE a.candidat_id = :u ORDER BY a.date_epreuve")
                .param("u", u.uuid()).query(Affectation.class).list();
    }

    /**
     * TODO 10 (moyen) : enregistrer une présence par scan du QR code (rôle surveillant). Corps : { candidatureId }.
     * 404 si le candidat n'a pas d'affectation, 409 PRESENCE_DEJA_ENREGISTREE.
     */
    @PostMapping("/presences")
    public ResponseEntity<Affectation> enregistrerPresence(@RequestBody PresenceReq corps) {
        Utilisateur u = Utilisateur.courant();
        u.exiger("surveillant");
        new Validation().si(corps == null || corps.candidatureId() == null, "candidatureId", "Obligatoire.").lever();
        UUID affectationId = jdbc.sql("SELECT id FROM affectation WHERE candidature_id = :c")
                .param("c", corps.candidatureId()).query(UUID.class).optional()
                .orElseThrow(() -> ApiException.introuvable("Ce candidat n'a pas d'affectation."));
        try {
            jdbc.sql("INSERT INTO presence(affectation_id, present, pointe_par) VALUES (:a, TRUE, :par)")
                    .param("a", affectationId).param("par", u.uuid().toString()).update();
        } catch (DuplicateKeyException e) {
            throw ApiException.conflit("PRESENCE_DEJA_ENREGISTREE", "La présence de ce candidat est déjà enregistrée.");
        }
        Affectation a = jdbc.sql(SELECT_AFFECTATION + " WHERE a.candidature_id = :c")
                .param("c", corps.candidatureId()).query(Affectation.class).single();
        return ResponseEntity.status(HttpStatus.CREATED).body(a);
    }
}
