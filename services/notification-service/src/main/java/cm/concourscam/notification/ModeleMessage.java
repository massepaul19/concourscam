package cm.concourscam.notification;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

/** Les textes des messages. Un SMS ne dépasse pas 160 caractères. */
public final class ModeleMessage {

    private static final int MAX_SMS = 160;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH'h'mm");

    private ModeleMessage() {
    }

    /** Texte d'un type de message. ANNONCE n'a pas de modèle : le texte vient de l'agent. */
    public static String texte(TypeNotification type, String numero) {
        return limiter(switch (type) {
            case ACCUSE_RECEPTION -> "ConcoursCam : votre candidature " + numero + " est bien reçue.";
            case PAIEMENT_CONFIRME -> "ConcoursCam : le paiement de votre candidature " + numero + " est confirmé. Merci.";
            case DOSSIER_VALIDE -> "ConcoursCam : votre dossier " + numero + " est validé. Vous recevrez bientôt votre convocation.";
            case DOSSIER_REJETE -> "ConcoursCam : votre dossier " + numero + " est rejeté. Connectez-vous pour en voir le motif.";
            case CONVOCATION -> "ConcoursCam : votre convocation pour la candidature " + numero + " est disponible. Connectez-vous pour la consulter.";
            case RESULTATS -> "ConcoursCam : les résultats du concours sont publiés. Connectez-vous pour les consulter.";
            case ANNONCE -> throw new IllegalArgumentException("ANNONCE n'a pas de modèle : le texte vient de l'agent.");
        });
    }

    /** Convocation détaillée : centre, salle, place et date de l'épreuve. */
    public static String convocation(String numero, String centre, String salle, int place, OffsetDateTime date) {
        return limiter("ConcoursCam : convocation " + numero + ", " + centre + ", " + salle
                + ", place " + place + ", le " + DATE.format(date) + ".");
    }

    private static String limiter(String s) {
        return s.length() <= MAX_SMS ? s : s.substring(0, MAX_SMS - 3) + "...";
    }
}
