package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.RegleDistante;
import cm.concourscam.candidature.RegleEligibilite.Profil;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Compare le profil du candidat aux règles du concours : il doit satisfaire toutes les règles.
 * Chaque type de règle a sa stratégie ; pour en ajouter un, écrire une classe et l'inscrire dans STRATEGIES.
 */
final class Eligibilite {
    private Eligibilite() {}

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);

    private static final Map<String, RegleEligibilite> STRATEGIES = Stream
            .of(new RegleAge(), new RegleDiplome(), new RegleSerieBac())
            .collect(Collectors.toMap(RegleEligibilite::type, Function.identity()));

    static void verifier(List<RegleDistante> regles, LocalDate naissance, String diplome, String serie) {
        if (regles == null || regles.isEmpty()) return;
        Profil profil = new Profil(naissance, diplome, serie);

        // 1. Le profil contient-il de quoi contrôler ?
        for (RegleDistante r : regles) {
            RegleEligibilite s = STRATEGIES.get(r.type());
            if (s != null) s.exigerProfil(profil);
        }
        // 2. Contrôle des règles.
        for (RegleDistante r : regles) {
            RegleEligibilite s = STRATEGIES.get(r.type());
            if (s != null) s.controler(r, profil);
        }
    }

    private static boolean absent(String s) {
        return s == null || s.isBlank();
    }

    private static boolean liste(List<String> l) {
        return l != null && !l.isEmpty();
    }

    // ---------- les stratégies ----------

    private static final class RegleAge implements RegleEligibilite {
        public String type() { return "AGE"; }

        public void exigerProfil(Profil p) {
            if (p.naissance() == null) {
                throw ApiException.conflit("PROFIL_INCOMPLET", "Indiquez votre date de naissance dans votre profil.");
            }
        }

        public void controler(RegleDistante r, Profil p) {
            if (r.dateReferenceAge() == null) return;
            int age = Period.between(p.naissance(), r.dateReferenceAge()).getYears();
            boolean tropJeune = r.ageMin() != null && age < r.ageMin();
            boolean tropAge = r.ageMax() != null && age > r.ageMax();
            if (tropJeune || tropAge) throw ApiException.nonEligible("AGE_HORS_LIMITES", messageAge(r));
        }

        private static String messageAge(RegleDistante r) {
            String date = r.dateReferenceAge().format(DATE);
            if (r.ageMin() != null && r.ageMax() != null) {
                return "L'âge doit être compris entre " + r.ageMin() + " et " + r.ageMax() + " ans au " + date + ".";
            }
            if (r.ageMin() != null) return "L'âge minimum est de " + r.ageMin() + " ans au " + date + ".";
            return "L'âge maximum est de " + r.ageMax() + " ans au " + date + ".";
        }
    }

    private static final class RegleDiplome implements RegleEligibilite {
        public String type() { return "DIPLOME"; }

        public void exigerProfil(Profil p) {
            if (absent(p.diplome())) {
                throw ApiException.conflit("PROFIL_INCOMPLET", "Indiquez votre diplôme dans votre profil.");
            }
        }

        public void controler(RegleDistante r, Profil p) {
            if (liste(r.diplomesAcceptes()) && !r.diplomesAcceptes().contains(p.diplome())) {
                throw ApiException.nonEligible("DIPLOME_NON_ACCEPTE",
                        "Ce diplôme n'est pas accepté pour ce concours. Diplômes acceptés : "
                                + String.join(", ", r.diplomesAcceptes()) + ".");
            }
        }
    }

    private static final class RegleSerieBac implements RegleEligibilite {
        public String type() { return "SERIE_BAC"; }

        public void exigerProfil(Profil p) {
            if (absent(p.serie())) {
                throw ApiException.conflit("PROFIL_INCOMPLET", "Indiquez la série de votre diplôme dans votre profil.");
            }
        }

        public void controler(RegleDistante r, Profil p) {
            if (liste(r.seriesAcceptees())
                    && r.seriesAcceptees().stream().noneMatch(s -> s.equalsIgnoreCase(p.serie().trim()))) {
                throw ApiException.nonEligible("SERIE_NON_ACCEPTEE",
                        "Cette série n'est pas acceptée pour ce concours. Séries acceptées : "
                                + String.join(", ", r.seriesAcceptees()) + ".");
            }
        }
    }
}
