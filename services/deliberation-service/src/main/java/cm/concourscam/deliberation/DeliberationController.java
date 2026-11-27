package cm.concourscam.deliberation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/deliberations/concours/{concoursId}")
public class DeliberationController {

    private final QuotaRepository quotas;
    private final DeliberationRepository deliberations;
    private final ResultatCandidatRepository resultats;
    private final CalculClassement calcul;
    private final EvenementsDeliberation evenements;

    DeliberationController(QuotaRepository quotas, DeliberationRepository deliberations,
                           ResultatCandidatRepository resultats, CalculClassement calcul,
                           EvenementsDeliberation evenements) {
        this.quotas = quotas;
        this.deliberations = deliberations;
        this.resultats = resultats;
        this.calcul = calcul;
        this.evenements = evenements;
    }

    private static Dto.DeliberationReponse reponse(Deliberation d) {
        return new Dto.DeliberationReponse(d.getConcoursId(), d.getStatut(), d.getCalculeLe(), d.getClotureeLe());
    }

    private static int compter(List<ResultatCandidat> l, Decision decision) {
        return (int) l.stream().filter(r -> r.getDecision() == decision).count();
    }

    private Pagination.PageReponse<Dto.LigneClassement> lignes(UUID concoursId, UUID filiereId, Decision decision,
                                                              int page, int size) {
        Pageable p = PageRequest.of(page, size, Sort.by("filiereId", "rang"));
        Page<ResultatCandidat> r;
        if (filiereId != null && decision != null) {
            r = resultats.findByConcoursIdAndFiliereIdAndDecision(concoursId, filiereId, decision, p);
        } else if (filiereId != null) {
            r = resultats.findByConcoursIdAndFiliereId(concoursId, filiereId, p);
        } else if (decision != null) {
            r = resultats.findByConcoursIdAndDecision(concoursId, decision, p);
        } else {
            r = resultats.findByConcoursId(concoursId, p);
        }
        List<Dto.LigneClassement> contenu = r.getContent().stream()
                .map(x -> new Dto.LigneClassement(x.getRang(), x.getNumeroCandidature(), x.getFiliereId(),
                        x.getMoyenne(), x.getDecision(), x.getRangListeAttente()))
                .toList();
        return Pagination.page(contenu, page, size, r.getTotalElements());
    }

    @GetMapping("/quotas")
    public List<Dto.QuotaDto> lireQuotas(@PathVariable("concoursId") UUID concoursId) {
        Utilisateur.courant().exigerUn("agent", "president_jury");
        return quotas.findByConcoursId(concoursId).stream()
                .map(q -> new Dto.QuotaDto(q.getFiliereId(), q.getPlaces())).toList();
    }

    @PutMapping("/quotas")
    @Transactional
    public List<Dto.QuotaDto> fixerQuotas(@PathVariable("concoursId") UUID concoursId,
            @RequestBody List<Dto.QuotaDto> demandes) {
        Utilisateur.courant().exiger("agent");
        if (demandes == null || demandes.isEmpty()) {
            throw ApiException.invalide("quotas", "Au moins un quota est obligatoire.");
        }
        Set<UUID> vues = new HashSet<>();
        for (Dto.QuotaDto q : demandes) {
            if (q == null || q.filiereId() == null) throw ApiException.invalide("filiereId", "Obligatoire.");
            if (q.places() < 0) throw ApiException.invalide("places", "Doit être supérieur ou égal à 0.");
            if (!vues.add(q.filiereId())) throw ApiException.invalide("filiereId", "Filière en double.");
        }
        if (deliberations.cloturee(concoursId)) {
            throw ApiException.conflit("DELIBERATION_CLOTUREE", "La délibération est clôturée.");
        }
        quotas.deleteByConcoursId(concoursId);
        quotas.flush();   // les suppressions doivent précéder les insertions (contrainte d'unicité)
        quotas.saveAll(demandes.stream().map(q -> new Quota(concoursId, q.filiereId(), q.places())).toList());
        return demandes;
    }

    @PostMapping("/calcul")
    @Transactional
    public Dto.ResumeCalcul calculer(@PathVariable("concoursId") UUID concoursId) {
        Utilisateur.courant().exiger("president_jury");
        if (deliberations.cloturee(concoursId)) {
            throw ApiException.conflit("DELIBERATION_CLOTUREE", "La délibération est clôturée.");
        }
        List<ResultatCandidat> calcules = calcul.calculer(concoursId);
        resultats.deleteByConcoursId(concoursId);
        resultats.flush();
        resultats.saveAll(calcules);
        Deliberation d = deliberations.findById(concoursId).orElseGet(() -> new Deliberation(concoursId));
        d.marquerCalculee();
        deliberations.save(d);
        return new Dto.ResumeCalcul(concoursId, calcules.size(), compter(calcules, Decision.ADMIS),
                compter(calcules, Decision.LISTE_ATTENTE), compter(calcules, Decision.REFUSE), d.getCalculeLe());
    }

    @GetMapping("/classement")
    public Pagination.PageReponse<Dto.LigneClassement> classement(@PathVariable("concoursId") UUID concoursId,
            @RequestParam(name = "filiereId", required = false) UUID filiereId,
            @RequestParam(name = "decision", required = false) Decision decision,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        Utilisateur.courant().exigerUn("president_jury", "agent");
        Pagination.verifier(page, size);
        Deliberation d = deliberations.findById(concoursId)
                .orElseThrow(() -> ApiException.conflit("CALCUL_NON_FAIT", "Le calcul n'a pas été fait."));
        if (d.getStatut() == StatutDeliberation.OUVERTE) {
            throw ApiException.conflit("CALCUL_NON_FAIT", "Le calcul n'a pas été fait.");
        }
        return lignes(concoursId, filiereId, decision, page, size);
    }

    @PostMapping("/cloture")
    @Transactional
    public Dto.DeliberationReponse cloturer(@PathVariable("concoursId") UUID concoursId) {
        Utilisateur.courant().exiger("president_jury");
        Deliberation d = deliberations.findById(concoursId)
                .orElseThrow(() -> ApiException.conflit("CALCUL_NON_FAIT", "Le calcul n'a pas été fait."));
        d.cloturer();
        deliberations.save(d);
        evenements.publierCloture(d,
                resultats.countByConcoursIdAndDecision(concoursId, Decision.ADMIS),
                resultats.countByConcoursIdAndDecision(concoursId, Decision.LISTE_ATTENTE),
                resultats.countByConcoursIdAndDecision(concoursId, Decision.REFUSE));
        return reponse(d);
    }

    @GetMapping
    public Dto.DeliberationReponse etat(@PathVariable("concoursId") UUID concoursId) {
        Utilisateur.courant().exigerUn("agent", "president_jury");
        return reponse(deliberations.findById(concoursId).orElseGet(() -> new Deliberation(concoursId)));
    }

    @GetMapping("/resultats-definitifs")
    public Pagination.PageReponse<Dto.LigneClassement> resultatsDefinitifs(
            @PathVariable("concoursId") UUID concoursId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        Utilisateur.courant().exiger("service");
        Pagination.verifier(page, size);
        Deliberation d = deliberations.findById(concoursId)
                .orElseThrow(() -> ApiException.introuvable("Délibération introuvable."));
        if (d.getStatut() != StatutDeliberation.CLOTUREE) {
            throw ApiException.conflit("DELIBERATION_NON_CLOTUREE", "La délibération n'est pas clôturée.");
        }
        return lignes(concoursId, null, null, page, size);
    }
}
