package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.*;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Candidatures : création avec contrôle d'éligibilité, consultation, brouillon, soumission. */
@RestController
@RequestMapping("/api/candidatures")
class CandidatureController {

    private final Depot depot;
    private final Acces acces;
    private final ClientConcours concours;
    private final ClientCentre centres;
    private final ClientEtatCivil etatCivil;
    private final PublicateurKafka kafka;

    CandidatureController(Depot depot, Acces acces, ClientConcours concours, ClientCentre centres,
                           ClientEtatCivil etatCivil,
                           PublicateurKafka kafka) {
        this.depot = depot;
        this.acces = acces;
        this.concours = concours;
        this.centres = centres;
        this.etatCivil = etatCivil;
        this.kafka = kafka;
    }

    @PostMapping
    ResponseEntity<Candidature> creer(@RequestBody CandidatureCreation corps) {
        Utilisateur u = Utilisateur.courant();
        u.exiger("candidat");
        new Validation()
                .si(corps.concoursId() == null, "concoursId", "Obligatoire.")
                .si(corps.filiereId() == null, "filiereId", "Obligatoire.")
                .si(corps.centreId() == null, "centreId", "Obligatoire.")
                .lever();

        ConcoursDistant c = concours.obtenir(corps.concoursId());
        FiliereDistante filiere = filiereOfferte(c, corps.filiereId());
        if (!inscriptionsOuvertes(c)) throw inscriptionsFermees();
        if (!centres.ouvert(c.id(), corps.centreId())) {
            throw ApiException.requeteInvalide("CENTRE_NON_OUVERT", "Ce centre n'est pas ouvert pour ce concours.");
        }
        if (depot.existe(u.uuid(), c.id())) {
            throw ApiException.conflit("CANDIDATURE_EXISTANTE", "Vous avez déjà une candidature à ce concours.");
        }
        Candidat profil = depot.candidat(u.uuid()).orElseThrow(() ->
                ApiException.conflit("PROFIL_INCOMPLET", "Renseignez votre profil avant de candidater."));
        Eligibilite.verifier(c.regles(), profil.dateNaissance(), profil.diplome(), profil.serie());

        UUID id;
        try {
            id = depot.creer(u.uuid(), c, filiere);
            depot.fixerCentre(id, corps.centreId());
        } catch (DuplicateKeyException e) {
            throw ApiException.conflit("CANDIDATURE_EXISTANTE", "Vous avez déjà une candidature à ce concours.");
        }
        return ResponseEntity.created(URI.create("/api/candidatures/" + id)).body(depot.trouver(id).orElseThrow());
    }

    /** Liste des candidatures soumises d'un concours (agents). */
    @GetMapping
    Pagination.PageReponse<CandidatureResume> lister(
            @RequestParam("concoursId") UUID concoursId,
            @RequestParam(name = "filiereId", required = false) UUID filiereId,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", required = false) String sort) {
        Utilisateur u = Utilisateur.courant();
        u.exiger("agent");
        Pagination.verifier(page, size);
        ConcoursDistant c = concours.obtenir(concoursId);
        if (!acces.agentPeutVoir(u, c.etablissement().id())) {
            throw ApiException.introuvable("Concours introuvable.");
        }
        return depot.lister(concoursId, filiereId, Pagination.motif(q), sort, page, size);
    }

    @GetMapping("/moi")
    List<CandidatureResume> mesCandidatures() {
        Utilisateur u = Utilisateur.courant();
        u.exiger("candidat");
        return depot.mesCandidatures(u.uuid());
    }

    @GetMapping("/{candidatureId}")
    Candidature obtenir(@PathVariable("candidatureId") UUID id) {
        return acces.lire(id, Utilisateur.courant());
    }

    /** Change la filière d'un brouillon. */
    @PutMapping("/{candidatureId}")
    Candidature modifier(@PathVariable("candidatureId") UUID id, @RequestBody CandidatureModification corps) {
        Utilisateur u = Utilisateur.courant();
        Candidature c = acces.posseder(id, u);
        Acces.brouillon(c);
        new Validation().si(corps.filiereId() == null, "filiereId", "Obligatoire.").lever();
        FiliereDistante f = filiereOfferte(concours.obtenir(c.concours().id()), corps.filiereId());
        depot.changerFiliere(id, f);
        return depot.trouver(id).orElseThrow();
    }

    @PostMapping("/{candidatureId}/soumission")
    Candidature soumettre(@PathVariable("candidatureId") UUID id) {
        Utilisateur u = Utilisateur.courant();
        Candidature c = acces.posseder(id, u);
        Acces.brouillon(c);
        if (!inscriptionsOuvertes(concours.obtenir(c.concours().id()))) throw inscriptionsFermees();
        if (!c.piecesManquantes().isEmpty()) {
            throw ApiException.conflit("PIECES_MANQUANTES",
                    "Pièces obligatoires manquantes : " + String.join(", ", c.piecesManquantes()) + ".");
        }
        Candidat profil = depot.candidat(u.uuid()).orElseThrow(() ->
                ApiException.conflit("PROFIL_INCOMPLET", "Renseignez votre profil avant de soumettre."));
        String refus = etatCivil.verifier(profil);
        if (refus != null) throw ApiException.conflit("ACTE_NON_VERIFIE", refus);
        if (depot.soumettre(id) == 0) {
            throw ApiException.conflit("CANDIDATURE_NON_MODIFIABLE", "Cette candidature n'est plus modifiable.");
        }
        Integer frais = c.concours().fraisInscription();
        java.util.Map<String, Object> evt = PublicateurKafka.donnees(
                "candidatureId", id, "numero", c.numero(), "candidatId", u.uuid(),
                "concoursId", c.concours().id(), "etablissementId", c.concours().etablissement().id(),
                "fraisInscription", frais == null ? 0 : frais, "telephone", profil.telephone(),
                "email", profil.email() != null ? profil.email() : u.email());
        if (evt.get("email") == null) evt.remove("email");
        kafka.publier("candidature.soumise", id.toString(), evt);
        return depot.trouver(id).orElseThrow();
    }

    /** Provisoire : tant que paiement-service n'existe pas, un dossier SOUMISE peut être validé. */
    @org.springframework.beans.factory.annotation.Value("${candidature.paiement-obligatoire:false}")
    private boolean paiementObligatoire;

    /** Le dossier, vu par un agent de l'établissement du concours (sinon 404). */
    private Candidature dossierDeLAgent(UUID id, Utilisateur u) {
        u.exiger("agent");
        Candidature c = depot.trouver(id).orElseThrow(Acces::introuvable);
        if (!acces.agentPeutVoir(u, c.concours().etablissement().id())) throw Acces.introuvable();
        return c;
    }

    @PostMapping("/{candidatureId}/validation")
    Dto.DecisionDossier valider(@PathVariable("candidatureId") UUID id) {
        Candidature c = dossierDeLAgent(id, Utilisateur.courant());
        if ("SOUMISE".equals(c.statut()) && paiementObligatoire) {
            throw ApiException.conflit("PAIEMENT_REQUIS", "Les frais d'inscription ne sont pas payés.");
        }
        List<String> depart = paiementObligatoire ? List.of("PAYEE") : List.of("PAYEE", "SOUMISE");
        if (!depart.contains(c.statut()) || depot.decider(id, "VALIDEE", null, depart) == 0) {
            throw ApiException.conflit("STATUT_INVALIDE", "Ce dossier ne peut pas être validé (statut " + c.statut() + ").");
        }
        Depot.DonneesEvenement ev = depot.donneesEvenement(id);
        kafka.publier("dossier.valide", id.toString(), PublicateurKafka.donnees(
                "candidatureId", id, "numero", c.numero(), "candidatId", ev.candidatId(),
                "concoursId", ev.concoursId(), "centreId", ev.centreId(), "filiereId", ev.filiereId()));
        return new Dto.DecisionDossier(id, c.numero(), "VALIDEE", depot.dateDecision(id), null);
    }

    @PostMapping("/{candidatureId}/rejet")
    Dto.DecisionDossier rejeter(@PathVariable("candidatureId") UUID id, @RequestBody Dto.RejetRequete corps) {
        Utilisateur u = Utilisateur.courant();
        u.exiger("agent");
        new Validation().requis("motif", corps.motif(), 10, 500).lever();
        Candidature c = dossierDeLAgent(id, u);
        List<String> depart = List.of("SOUMISE", "PAYEE");
        String motif = corps.motif().trim();
        if (!depart.contains(c.statut()) || depot.decider(id, "REJETEE", motif, depart) == 0) {
            throw ApiException.conflit("STATUT_INVALIDE", "Ce dossier ne peut pas être rejeté (statut " + c.statut() + ").");
        }
        Depot.DonneesEvenement ev = depot.donneesEvenement(id);
        kafka.publier("dossier.rejete", id.toString(), PublicateurKafka.donnees(
                "candidatureId", id, "numero", c.numero(), "candidatId", ev.candidatId(),
                "concoursId", ev.concoursId()));
        return new Dto.DecisionDossier(id, c.numero(), "REJETEE", depot.dateDecision(id), motif);
    }

    private static boolean inscriptionsOuvertes(ConcoursDistant c) {
        return "PUBLIE".equals(c.statut()) && c.inscriptionsOuvertes();
    }

    private static ApiException inscriptionsFermees() {
        return ApiException.conflit("INSCRIPTIONS_FERMEES", "Les inscriptions à ce concours ne sont pas ouvertes.");
    }

    private static FiliereDistante filiereOfferte(ConcoursDistant c, UUID filiereId) {
        if (c.filieres() != null) {
            for (FiliereDistante f : c.filieres()) {
                if (f.filiereId().equals(filiereId)) return f;
            }
        }
        throw ApiException.requeteInvalide("FILIERE_INVALIDE", "Cette filière n'est pas offerte par ce concours.");
    }
}
