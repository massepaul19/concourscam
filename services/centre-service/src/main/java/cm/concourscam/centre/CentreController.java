package cm.concourscam.centre;

import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** Centres, salles et centres ouverts. Contrat : contracts/openapi/centre-service.yaml. */
@RestController
@RequestMapping("/api/centres")
public class CentreController {

    record CentreReq(String nom, String ville, String adresse) {}
    record Centre(UUID id, String nom, String ville, String adresse) {}
    record SalleReq(String nom, Integer capacite) {}
    record Salle(UUID id, UUID centreId, String nom, int capacite) {}

    private final JdbcClient jdbc;

    CentreController(JdbcClient jdbc) { this.jdbc = jdbc; }

    // ---------- centres ----------

    /** Public. Avec concoursId : seulement les centres ouverts pour ce concours. */
    @GetMapping
    public List<Centre> lister(@RequestParam(name = "concoursId", required = false) UUID concoursId) {
        if (concoursId == null) {
            return jdbc.sql("SELECT id, nom, ville, adresse FROM centre ORDER BY ville, nom")
                    .query(Centre.class).list();
        }
        return jdbc.sql("""
                SELECT c.id, c.nom, c.ville, c.adresse FROM centre c
                JOIN centre_concours cc ON cc.centre_id = c.id
                WHERE cc.concours_id = :concours ORDER BY c.ville, c.nom""")
                .param("concours", concoursId).query(Centre.class).list();
    }

    @PostMapping
    public ResponseEntity<Centre> creer(@RequestBody CentreReq r) {
        Utilisateur.courant().exiger("agent");
        valider(r);
        try {
            UUID id = jdbc.sql("INSERT INTO centre(nom, ville, adresse) VALUES (:nom, :ville, :adresse) RETURNING id")
                    .param("nom", r.nom().trim()).param("ville", r.ville().trim())
                    .param("adresse", Validation.nettoyer(r.adresse())).query(UUID.class).single();
            return ResponseEntity.created(URI.create("/api/centres/" + id)).body(lire(id));
        } catch (DuplicateKeyException e) {
            throw ApiException.conflit("CENTRE_EXISTANT", "Un centre de ce nom existe déjà dans cette ville.");
        }
    }

    @PutMapping("/{centreId}")
    public Centre modifier(@PathVariable("centreId") UUID centreId, @RequestBody CentreReq r) {
        Utilisateur.courant().exiger("agent");
        valider(r);
        try {
            int n = jdbc.sql("UPDATE centre SET nom = :nom, ville = :ville, adresse = :adresse WHERE id = :id")
                    .param("nom", r.nom().trim()).param("ville", r.ville().trim())
                    .param("adresse", Validation.nettoyer(r.adresse())).param("id", centreId).update();
            if (n == 0) throw ApiException.introuvable("Centre introuvable.");
        } catch (DuplicateKeyException e) {
            throw ApiException.conflit("CENTRE_EXISTANT", "Un centre de ce nom existe déjà dans cette ville.");
        }
        return lire(centreId);
    }

    /** 409 CENTRE_UTILISE si le centre est ouvert pour un concours (plus tard : s'il a des affectations). */
    @DeleteMapping("/{centreId}")
    public ResponseEntity<Void> supprimer(@PathVariable("centreId") UUID centreId) {
        Utilisateur.courant().exiger("agent");
        try {
            int n = jdbc.sql("DELETE FROM centre WHERE id = :id").param("id", centreId).update();
            if (n == 0) throw ApiException.introuvable("Centre introuvable.");
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflit("CENTRE_UTILISE", "Ce centre est utilisé par un concours.");
        }
        return ResponseEntity.noContent().build();
    }

    // ---------- salles ----------

    @GetMapping("/{centreId}/salles")
    public List<Salle> listerSalles(@PathVariable("centreId") UUID centreId) {
        Utilisateur u = Utilisateur.courant();
        if (!u.estAgent() && !u.roles().contains("surveillant")) u.exiger("agent");
        lire(centreId);
        return jdbc.sql("SELECT id, centre_id, nom, capacite FROM salle WHERE centre_id = :c ORDER BY nom")
                .param("c", centreId).query(Salle.class).list();
    }

    @PostMapping("/{centreId}/salles")
    public ResponseEntity<Salle> creerSalle(@PathVariable("centreId") UUID centreId, @RequestBody SalleReq r) {
        Utilisateur.courant().exiger("agent");
        validerSalle(r);
        lire(centreId);
        try {
            UUID id = jdbc.sql("INSERT INTO salle(centre_id, nom, capacite) VALUES (:c, :nom, :cap) RETURNING id")
                    .param("c", centreId).param("nom", r.nom().trim()).param("cap", r.capacite())
                    .query(UUID.class).single();
            return ResponseEntity.created(URI.create("/api/centres/" + centreId + "/salles/" + id))
                    .body(new Salle(id, centreId, r.nom().trim(), r.capacite()));
        } catch (DuplicateKeyException e) {
            throw ApiException.conflit("SALLE_EXISTANTE", "Ce centre a déjà une salle de ce nom.");
        }
    }

    @PutMapping("/{centreId}/salles/{salleId}")
    public Salle modifierSalle(@PathVariable("centreId") UUID centreId, @PathVariable("salleId") UUID salleId,
                               @RequestBody SalleReq r) {
        Utilisateur.courant().exiger("agent");
        validerSalle(r);
        try {
            int n = jdbc.sql("UPDATE salle SET nom = :nom, capacite = :cap WHERE id = :id AND centre_id = :c")
                    .param("nom", r.nom().trim()).param("cap", r.capacite())
                    .param("id", salleId).param("c", centreId).update();
            if (n == 0) throw ApiException.introuvable("Salle introuvable.");
        } catch (DuplicateKeyException e) {
            throw ApiException.conflit("SALLE_EXISTANTE", "Ce centre a déjà une salle de ce nom.");
        }
        return new Salle(salleId, centreId, r.nom().trim(), r.capacite());
    }

    @DeleteMapping("/{centreId}/salles/{salleId}")
    public ResponseEntity<Void> supprimerSalle(@PathVariable("centreId") UUID centreId,
                                               @PathVariable("salleId") UUID salleId) {
        Utilisateur.courant().exiger("agent");
        int n = jdbc.sql("DELETE FROM salle WHERE id = :id AND centre_id = :c")
                .param("id", salleId).param("c", centreId).update();
        if (n == 0) throw ApiException.introuvable("Salle introuvable.");
        return ResponseEntity.noContent().build();
    }

    // ---------- centres ouverts ----------

    /** Remplace la liste des centres ouverts pour le concours. TODO : vérifier que le concours existe (concours-service). */
    @PutMapping("/concours/{concoursId}/ouverts")
    @Transactional
    public ResponseEntity<Void> fixerOuverts(@PathVariable("concoursId") UUID concoursId, @RequestBody List<UUID> centres) {
        Utilisateur.courant().exiger("agent");
        if (centres == null || centres.isEmpty()) throw ApiException.invalide("centres", "Au moins un centre.");
        List<UUID> distincts = centres.stream().distinct().toList();
        int existants = jdbc.sql("SELECT count(*) FROM centre WHERE id IN (:ids)")
                .param("ids", distincts).query(Integer.class).single();
        if (existants != distincts.size()) throw ApiException.introuvable("Un des centres n'existe pas.");
        jdbc.sql("DELETE FROM centre_concours WHERE concours_id = :c").param("c", concoursId).update();
        for (UUID id : distincts) {
            jdbc.sql("INSERT INTO centre_concours(concours_id, centre_id) VALUES (:c, :id)")
                    .param("c", concoursId).param("id", id).update();
        }
        return ResponseEntity.noContent().build();
    }

    // ---------- outils ----------

    private Centre lire(UUID id) {
        return jdbc.sql("SELECT id, nom, ville, adresse FROM centre WHERE id = :id").param("id", id)
                .query(Centre.class).optional().orElseThrow(() -> ApiException.introuvable("Centre introuvable."));
    }

    private static void valider(CentreReq r) {
        new Validation().requis("nom", r.nom(), 2, 120).requis("ville", r.ville(), 2, 80)
                .optionnel("adresse", r.adresse(), 200).lever();
    }

    private static void validerSalle(SalleReq r) {
        new Validation().requis("nom", r.nom(), 1, 80)
                .si(r.capacite() == null || r.capacite() < 1 || r.capacite() > 2000, "capacite", "Entre 1 et 2000.")
                .lever();
    }
}
