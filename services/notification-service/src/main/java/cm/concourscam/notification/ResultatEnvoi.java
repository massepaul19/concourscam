package cm.concourscam.notification;

/** Résultat d'un envoi : ok, ou échec avec la raison. */
public record ResultatEnvoi(boolean ok, String erreur) {
    public static ResultatEnvoi succes() { return new ResultatEnvoi(true, null); }
    public static ResultatEnvoi echec(String raison) { return new ResultatEnvoi(false, raison); }
}
