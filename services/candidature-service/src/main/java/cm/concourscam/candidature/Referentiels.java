package cm.concourscam.candidature;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Listes de valeurs et limites du contrat. Pièces et limites : valeurs provisoires. */
final class Referentiels {
    private Referentiels() {}

    static final Set<String> DIPLOMES = Set.of("BEPC", "PROBATOIRE", "BACCALAUREAT", "GCE_ADVANCED_LEVEL",
            "BTS", "DUT", "LICENCE", "MASTER");
    static final Set<String> SEXES = Set.of("MASCULIN", "FEMININ");
    static final Set<String> TYPES_PIECE = Set.of("ACTE_NAISSANCE", "DIPLOME", "PHOTO_IDENTITE", "CNI",
            "RELEVE_NOTES", "AUTRE");
    static final List<String> OBLIGATOIRES = List.of("ACTE_NAISSANCE", "DIPLOME", "PHOTO_IDENTITE");
    static final Set<String> FORMATS = Set.of("application/pdf", "image/jpeg", "image/png");
    static final long TAILLE_MAX = 5L * 1024 * 1024;
    static final int MAX_AUTRES = 5;
    static final ZoneOffset CAMEROUN = ZoneOffset.ofHours(1);
    static final Pattern TELEPHONE = Pattern.compile("^\\+237[26][0-9]{8}$");

    /** Types de pièces obligatoires qui ne sont pas encore fournis. */
    static List<String> manquantes(Collection<String> presents) {
        return OBLIGATOIRES.stream().filter(t -> !presents.contains(t)).toList();
    }

    /** Date à l'heure du Cameroun (UTC+01:00). */
    static OffsetDateTime cm(OffsetDateTime t) {
        return t == null ? null : t.withOffsetSameInstant(CAMEROUN);
    }
}
