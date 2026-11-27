package cm.concourscam.notification;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Pagination du contrat : page (dès 0), size (1 à 100), sort (champ,asc|desc). */
final class Pagination {
    private Pagination() {}

    public record PageReponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}

    static void verifier(int page, int size) {
        List<Erreur.ErreurChamp> erreurs = new ArrayList<>();
        if (page < 0) erreurs.add(new Erreur.ErreurChamp("page", "Doit être supérieur ou égal à 0."));
        if (size < 1 || size > 100) erreurs.add(new Erreur.ErreurChamp("size", "Doit être compris entre 1 et 100."));
        if (!erreurs.isEmpty()) throw ApiException.invalide(erreurs);
    }

    /** Traduit « champ,direction » en SQL, uniquement à partir d'une liste blanche de colonnes. */
    static String tri(String sort, Map<String, String> colonnes, String defaut) {
        String valeur = (sort == null || sort.isBlank()) ? defaut : sort;
        String[] p = valeur.split(",", -1);
        String colonne = colonnes.get(p[0].trim());
        String sens = p.length > 1 ? p[1].trim().toLowerCase() : "asc";
        if (colonne == null || p.length > 2 || !(sens.equals("asc") || sens.equals("desc"))) {
            throw ApiException.invalide("sort", "Format : champ,asc ou champ,desc. Champs possibles : "
                    + new TreeSet<>(colonnes.keySet()) + ".");
        }
        return colonne + " " + sens.toUpperCase();
    }

    /** Motif pour ILIKE à partir du texte cherché (null si aucune recherche). */
    static String motif(String q) {
        if (q == null || q.isBlank()) return null;
        if (q.length() > 100) throw ApiException.invalide("q", "100 caractères au maximum.");
        return "%" + q.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    static <T> PageReponse<T> page(List<T> contenu, int page, int size, long total) {
        return new PageReponse<>(contenu, page, size, total, (int) Math.ceil((double) total / size));
    }
}
