package cm.concourscam.deliberation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Moyennes pondérées et classement par filière. Ne sauvegarde rien : le contrôleur s'en charge. */
@Component
public class CalculClassement {

    /** PROVISOIRE : liste d'attente = 25 % des places (exemple du contrat : 120 admis, 30 en attente). */
    static final BigDecimal TAUX_LISTE_ATTENTE = new BigDecimal("0.25");

    private final EpreuveRepository epreuves;
    private final CopieRepository copies;
    private final CandidatureConnueRepository candidatures;
    private final QuotaRepository quotas;

    CalculClassement(EpreuveRepository epreuves, CopieRepository copies,
                     CandidatureConnueRepository candidatures, QuotaRepository quotas) {
        this.epreuves = epreuves;
        this.copies = copies;
        this.candidatures = candidatures;
        this.quotas = quotas;
    }

    private record Candidat(String numero, UUID filiereId, BigDecimal moyenne, BigDecimal noteForte) {}

    public List<ResultatCandidat> calculer(UUID concoursId) {
        List<Epreuve> programme = epreuves.findByConcoursIdOrderByDateEpreuve(concoursId);
        if (programme.isEmpty()) {
            throw ApiException.conflit("CORRECTIONS_INCOMPLETES", "Aucune épreuve n'est définie pour ce concours.");
        }

        Map<UUID, Map<String, BigDecimal>> notes = new HashMap<>();
        boolean incomplet = false;
        boolean arbitrage = false;
        for (Epreuve e : programme) {
            Map<String, BigDecimal> parNumero = new HashMap<>();
            for (Copie c : copies.findByEpreuveId(e.getId())) {
                switch (c.getStatut()) {
                    case A_CORRIGER, CORRECTION_1 -> incomplet = true;
                    case ARBITRAGE_REQUIS -> arbitrage = true;
                    default -> parNumero.put(c.getNumeroCandidature(), c.getNoteFinale());
                }
            }
            notes.put(e.getId(), parNumero);
        }
        if (incomplet) {
            throw ApiException.conflit("CORRECTIONS_INCOMPLETES", "Toutes les copies doivent avoir deux corrections.");
        }
        if (arbitrage) {
            throw ApiException.conflit("ARBITRAGES_EN_ATTENTE", "Des copies attendent l'arbitrage du président du jury.");
        }

        Epreuve forte = programme.stream().max(Comparator.comparing(Epreuve::getCoefficient)).orElseThrow();
        BigDecimal somme = programme.stream().map(Epreuve::getCoefficient).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Candidat> candidats = new ArrayList<>();
        for (CandidatureConnue cc : candidatures.findByConcoursId(concoursId)) {
            String numero = cc.getNumeroCandidature();
            boolean present = programme.stream().anyMatch(e -> notes.get(e.getId()).containsKey(numero));
            if (!present) continue;   // PROVISOIRE : absent à toutes les épreuves = non classé
            BigDecimal total = BigDecimal.ZERO;
            for (Epreuve e : programme) {
                // PROVISOIRE : copie absente pour une épreuve = 0
                BigDecimal note = notes.get(e.getId()).getOrDefault(numero, BigDecimal.ZERO);
                total = total.add(note.multiply(e.getCoefficient()));
            }
            candidats.add(new Candidat(numero, cc.getFiliereId(), total.divide(somme, 2, RoundingMode.HALF_UP),
                    notes.get(forte.getId()).getOrDefault(numero, BigDecimal.ZERO)));
        }

        Map<UUID, Integer> places = quotas.findByConcoursId(concoursId).stream()
                .collect(Collectors.toMap(Quota::getFiliereId, Quota::getPlaces));
        if (places.isEmpty() || candidats.stream().anyMatch(c -> !places.containsKey(c.filiereId()))) {
            throw ApiException.conflit("QUOTAS_MANQUANTS", "Chaque filière des candidats doit avoir un quota.");
        }

        // Ex æquo : note de l'épreuve de plus forte pondération, puis numéro de candidature
        // (PROVISOIRE : la date de naissance n'est pas connue de ce service).
        Comparator<Candidat> ordre = Comparator.comparing(Candidat::moyenne, Comparator.reverseOrder())
                .thenComparing(Candidat::noteForte, Comparator.reverseOrder())
                .thenComparing(Candidat::numero);

        List<ResultatCandidat> sortie = new ArrayList<>();
        Map<UUID, List<Candidat>> parFiliere = candidats.stream().collect(Collectors.groupingBy(Candidat::filiereId));
        for (Map.Entry<UUID, List<Candidat>> entree : parFiliere.entrySet()) {
            List<Candidat> classes = entree.getValue().stream().sorted(ordre).toList();
            int p = places.get(entree.getKey());
            int attente = BigDecimal.valueOf(p).multiply(TAUX_LISTE_ATTENTE).setScale(0, RoundingMode.CEILING).intValue();
            for (int i = 0; i < classes.size(); i++) {
                int rang = i + 1;
                Candidat c = classes.get(i);
                Decision decision;
                Integer rangAttente = null;
                if (rang <= p) {
                    decision = Decision.ADMIS;
                } else if (rang <= p + attente) {
                    decision = Decision.LISTE_ATTENTE;
                    rangAttente = rang - p;
                } else {
                    decision = Decision.REFUSE;
                }
                sortie.add(new ResultatCandidat(concoursId, entree.getKey(), c.numero(), c.moyenne(), rang,
                        decision, rangAttente));
            }
        }
        return sortie;
    }
}
