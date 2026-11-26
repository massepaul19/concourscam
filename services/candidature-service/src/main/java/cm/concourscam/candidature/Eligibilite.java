package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.RegleDistante;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Compare le profil du candidat aux règles du concours. Il doit satisfaire toutes les règles. */
final class Eligibilite {
    private Eligibilite() {}

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);

    static void verifier(List<RegleDistante> regles, LocalDate naissance, String diplome, String serie) {
        if (regles == null || regles.isEmpty()) return;

        // 1. Le profil contient-il de quoi contrôler ?
        for (RegleDistante r : regles) {
            if ("AGE".equals(r.type()) && naissance == null) {
                throw ApiException.conflit("PROFIL_INCOMPLET", "Indiquez votre date de naissance dans votre profil.");
            }
            if ("DIPLOME".equals(r.type()) && (diplome == null || diplome.isBlank())) {
                throw ApiException.conflit("PROFIL_INCOMPLET", "Indiquez votre diplôme dans votre profil.");
            }
            if ("SERIE_BAC".equals(r.type()) && (serie == null || serie.isBlank())) {
                throw ApiException.conflit("PROFIL_INCOMPLET", "Indiquez la série de votre diplôme dans votre profil.");
            }
        }

        // 2. Contrôle des règles.
        for (RegleDistante r : regles) {
            if ("AGE".equals(r.type()) && r.dateReferenceAge() != null) {
                int age = Period.between(naissance, r.dateReferenceAge()).getYears();
                boolean tropJeune = r.ageMin() != null && age < r.ageMin();
                boolean tropAge = r.ageMax() != null && age > r.ageMax();
                if (tropJeune || tropAge) {
                    throw ApiException.nonEligible("AGE_HORS_LIMITES", messageAge(r));
                }
            } else if ("DIPLOME".equals(r.type()) && liste(r.diplomesAcceptes())) {
                if (!r.diplomesAcceptes().contains(diplome)) {
                    throw ApiException.nonEligible("DIPLOME_NON_ACCEPTE",
                            "Ce diplôme n'est pas accepté pour ce concours. Diplômes acceptés : "
                                    + String.join(", ", r.diplomesAcceptes()) + ".");
                }
            } else if ("SERIE_BAC".equals(r.type()) && liste(r.seriesAcceptees())) {
                boolean ok = r.seriesAcceptees().stream().anyMatch(s -> s.equalsIgnoreCase(serie.trim()));
                if (!ok) {
                    throw ApiException.nonEligible("SERIE_NON_ACCEPTEE",
                            "Cette série n'est pas acceptée pour ce concours. Séries acceptées : "
                                    + String.join(", ", r.seriesAcceptees()) + ".");
                }
            }
        }
    }

    private static boolean liste(List<String> l) {
        return l != null && !l.isEmpty();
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
