package cm.concourscam.deliberation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/** Collecte les erreurs de champs, puis les renvoie toutes ensemble dans un seul 400. */
final class Validation {

    private final List<Erreur.ErreurChamp> erreurs = new ArrayList<>();

    private void ajouter(String champ, String message) {
        erreurs.add(new Erreur.ErreurChamp(champ, message));
    }

    /** Texte obligatoire, entre min et max caractères. */
    Validation requis(String champ, String v, int min, int max) {
        if (v == null || v.isBlank()) {
            ajouter(champ, "Obligatoire.");
        } else if (v.trim().length() < min || v.trim().length() > max) {
            ajouter(champ, "Doit contenir entre " + min + " et " + max + " caractères.");
        }
        return this;
    }

    /** Texte facultatif, au plus max caractères. */
    Validation optionnel(String champ, String v, int max) {
        if (v != null && v.trim().length() > max) {
            ajouter(champ, "Doit contenir au plus " + max + " caractères.");
        }
        return this;
    }

    /** Valeur obligatoire, prise dans une liste. */
    Validation valeur(String champ, String v, Set<String> autorises) {
        if (v == null || v.isBlank()) {
            ajouter(champ, "Obligatoire.");
        } else if (!autorises.contains(v)) {
            ajouter(champ, "Valeur inconnue. Valeurs possibles : " + new TreeSet<>(autorises) + ".");
        }
        return this;
    }

    /** Si renseigné, le texte doit correspondre au motif. */
    Validation motif(String champ, String v, Pattern p, String message) {
        if (v != null && !v.isBlank() && !p.matcher(v.trim()).matches()) {
            ajouter(champ, message);
        }
        return this;
    }

    /** Ajoute une erreur si la condition est vraie. */
    Validation si(boolean anomalie, String champ, String message) {
        if (anomalie) ajouter(champ, message);
        return this;
    }

    void lever() {
        if (!erreurs.isEmpty()) throw ApiException.invalide(erreurs);
    }

    /** Texte sans espaces autour ; vide devient null. */
    static String nettoyer(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
