package cm.concourscam.concours;

import java.util.Set;
import java.util.TreeSet;

/** Listes de valeurs du contrat, et rôle de l'utilisateur. */
final class Referentiels {
    private Referentiels() {}

    static final Set<String> REGIONS = Set.of("ADAMAOUA", "CENTRE", "EST", "EXTREME_NORD", "LITTORAL",
            "NORD", "NORD_OUEST", "OUEST", "SUD", "SUD_OUEST");
    static final Set<String> TYPES = Set.of("GRANDE_ECOLE", "INSTITUT", "BTS", "AUTRE");
    static final Set<String> STATUTS = Set.of("BROUILLON", "PUBLIE", "CLOTURE");

    static void verifier(String champ, String valeur, Set<String> autorises) {
        if (valeur != null && !autorises.contains(valeur)) {
            throw ApiException.invalide(champ, "Valeur inconnue. Valeurs possibles : " + new TreeSet<>(autorises) + ".");
        }
    }

    /** Provisoire : sera lu dans le jeton Keycloak quand la sécurité sera branchée. */
    static boolean estAgent() { return Boolean.parseBoolean(System.getenv("CONCOURS_AGENT_LOCAL")); }

    /** 403 si l'appelant n'est pas agent. */
    static void exigerAgent() {
        if (!estAgent()) throw ApiException.refuse("Cette action est réservée aux agents.");
    }
}
