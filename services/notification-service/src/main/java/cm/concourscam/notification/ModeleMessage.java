package cm.concourscam.notification;

/** Les textes des messages. Un SMS ne dépasse pas 160 caractères. */
public final class ModeleMessage {

    private ModeleMessage() {
    }

    /**
     * TODO 3 (facile) : renvoyer le texte de chaque type, en français, commençant par « ConcoursCam : ».
     * Exemple pour ACCUSE_RECEPTION : « ConcoursCam : votre candidature CC-2027-000001 est bien reçue. »
     * Types à écrire : ACCUSE_RECEPTION, PAIEMENT_CONFIRME, DOSSIER_VALIDE, DOSSIER_REJETE, CONVOCATION, RESULTATS.
     * (ANNONCE n'a pas de modèle : le texte vient de l'agent.)
     * Pour CONVOCATION, le texte reçoit aussi la salle, la place et la date : ajoute les paramètres qu'il faut.
     */
    public static String texte(TypeNotification type, String numero) {
        throw new UnsupportedOperationException("TODO 3");
    }
}
