package cm.concourscam.deliberation;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** Aucune réponse ni erreur destinée à un correcteur ne contient le numéro de candidature. */
@RestController
@RequestMapping("/api/deliberations")
public class CopieController {

    private static final BigDecimal PAS = new BigDecimal("0.25");

    private final CopieRepository copies;
    private final CorrectionRepository corrections;
    private final EpreuveRepository epreuves;
    private final DeliberationRepository deliberations;
    private final CandidatureConnueRepository candidatures;
    private final Anonymat anonymat;

    CopieController(CopieRepository copies, CorrectionRepository corrections, EpreuveRepository epreuves,
                    DeliberationRepository deliberations, CandidatureConnueRepository candidatures,
                    Anonymat anonymat) {
        this.copies = copies;
        this.corrections = corrections;
        this.epreuves = epreuves;
        this.deliberations = deliberations;
        this.candidatures = candidatures;
        this.anonymat = anonymat;
    }

    private Epreuve epreuve(UUID id) {
        return epreuves.findById(id).orElseThrow(() -> ApiException.introuvable("Épreuve introuvable."));
    }

    private Copie copie(UUID id) {
        return copies.findById(id).orElseThrow(() -> ApiException.introuvable("Copie introuvable."));
    }

    private void exigerOuverte(UUID concoursId) {
        if (deliberations.cloturee(concoursId)) {
            throw ApiException.conflit("DELIBERATION_CLOTUREE", "La délibération est clôturée.");
        }
    }

    private static void verifierPas(BigDecimal note) {
        if (note.remainder(PAS).signum() != 0) throw ApiException.invalide("note", "Doit être un multiple de 0,25.");
    }

    @PostMapping("/epreuves/{epreuveId}/copies")
    @Transactional
    public ResponseEntity<Dto.CopieReponse> enregistrer(@PathVariable("epreuveId") UUID epreuveId,
            @Valid @RequestBody Dto.CopieRequete requete) {
        Utilisateur.courant().exigerUn("surveillant", "agent");
        Epreuve e = epreuve(epreuveId);
        exigerOuverte(e.getConcoursId());
        String numero = requete.numeroCandidature().trim();
        candidatures.findById(numero).filter(c -> e.getConcoursId().equals(c.getConcoursId()))
                .orElseThrow(() -> ApiException.introuvable("Candidature introuvable pour ce concours."));
        if (copies.existsByEpreuveIdAndNumeroCandidature(epreuveId, numero)) {
            throw ApiException.conflit("COPIE_DEJA_ENREGISTREE", "Une copie existe déjà pour ce candidat et cette épreuve.");
        }
        Copie copie = copies.save(new Copie(epreuveId, numero, anonymat.nouveauNumeroCopie()));
        return ResponseEntity.status(201)
                .body(new Dto.CopieReponse(copie.getId(), epreuveId, copie.getNumeroCopie(), copie.getStatut()));
    }

    @GetMapping("/epreuves/{epreuveId}/copies-a-corriger")
    public Pagination.PageReponse<Dto.CopieACorriger> aCorriger(@PathVariable("epreuveId") UUID epreuveId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        Utilisateur u = Utilisateur.courant();
        u.exiger("correcteur");
        Pagination.verifier(page, size);
        epreuve(epreuveId);
        Page<Copie> p = copies.aCorriger(epreuveId, List.of(StatutCopie.A_CORRIGER, StatutCopie.CORRECTION_1),
                u.uuid().toString(), PageRequest.of(page, size));
        List<Dto.CopieACorriger> contenu = p.getContent().stream()
                .map(c -> new Dto.CopieACorriger(c.getId(), c.getNumeroCopie())).toList();
        return Pagination.page(contenu, page, size, p.getTotalElements());
    }

    @PutMapping("/copies/{copieId}/correction")
    @Transactional
    public Dto.CorrectionResultat corriger(@PathVariable("copieId") UUID copieId,
            @Valid @RequestBody Dto.CorrectionRequete requete) {
        Utilisateur u = Utilisateur.courant();
        u.exiger("correcteur");
        verifierPas(requete.note());
        Copie copie = copie(copieId);
        exigerOuverte(epreuve(copie.getEpreuveId()).getConcoursId());
        String correcteur = u.uuid().toString();
        if (corrections.existsByCopieIdAndCorrecteurId(copieId, correcteur)) {
            throw ApiException.conflit("MEME_CORRECTEUR", "Vous avez déjà corrigé cette copie.");
        }
        List<Correction> existantes = corrections.findByCopieId(copieId);
        if (existantes.size() >= 2) {
            throw ApiException.conflit("COPIE_DEJA_CORRIGEE", "Cette copie a déjà deux corrections.");
        }
        corrections.save(new Correction(copieId, correcteur, requete.note()));
        if (existantes.isEmpty()) copie.premiereNote();
        else copie.secondeNote(existantes.get(0).getNote(), requete.note());
        // La note finale n'est jamais renvoyée à un correcteur.
        return new Dto.CorrectionResultat(copie.getId(), copie.getNumeroCopie(), copie.getStatut(), null);
    }

    @GetMapping("/epreuves/{epreuveId}/ecarts")
    public Pagination.PageReponse<Dto.Ecart> ecarts(@PathVariable("epreuveId") UUID epreuveId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        Utilisateur.courant().exigerUn("president_jury", "agent");
        Pagination.verifier(page, size);
        epreuve(epreuveId);
        Page<Copie> p = copies.findByEpreuveIdAndStatut(epreuveId, StatutCopie.ARBITRAGE_REQUIS,
                PageRequest.of(page, size, Sort.by("numeroCopie")));
        List<Dto.Ecart> contenu = p.getContent().stream().map(c -> {
            List<Correction> k = corrections.findByCopieId(c.getId()).stream()
                    .sorted(Comparator.comparing(Correction::getSaisieLe)).toList();
            BigDecimal n1 = k.get(0).getNote();
            BigDecimal n2 = k.get(1).getNote();
            return new Dto.Ecart(c.getId(), c.getNumeroCopie(), n1, n2, n1.subtract(n2).abs());
        }).toList();
        return Pagination.page(contenu, page, size, p.getTotalElements());
    }

    @PutMapping("/copies/{copieId}/arbitrage")
    @Transactional
    public Dto.CorrectionResultat arbitrer(@PathVariable("copieId") UUID copieId,
            @Valid @RequestBody Dto.ArbitrageRequete requete) {
        Utilisateur.courant().exiger("president_jury");
        verifierPas(requete.note());
        Copie copie = copie(copieId);
        exigerOuverte(epreuve(copie.getEpreuveId()).getConcoursId());
        copie.arbitrer(requete.note(), requete.motif());
        return new Dto.CorrectionResultat(copie.getId(), copie.getNumeroCopie(), copie.getStatut(),
                copie.getNoteFinale());
    }
}
